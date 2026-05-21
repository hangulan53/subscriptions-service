// Unit-тесты.

package com.example.subscriptions.service

import com.example.subscriptions.dto.CreateSubscriptionRequest
import com.example.subscriptions.entity.Subscription
import com.example.subscriptions.entity.SubscriptionStatus
import com.example.subscriptions.entity.SubscriptionStatusHistory
import com.example.subscriptions.exception.BusinessRuleException
import com.example.subscriptions.exception.NotFoundException
import com.example.subscriptions.repository.SubscriptionRepository
import com.example.subscriptions.repository.SubscriptionStatusHistoryRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Optional

class SubscriptionServiceImplTest {
    private val subscriptionRepository: SubscriptionRepository = mock()
    private val historyRepository: SubscriptionStatusHistoryRepository = mock()
    private val service = SubscriptionServiceImpl(subscriptionRepository, historyRepository)

    @Test
    fun `create should fail when end date before start date`() {
        val request = createRequest(
            startDate = LocalDate.of(2026, 5, 20),
            endDate = LocalDate.of(2026, 5, 19),
            status = SubscriptionStatus.ACTIVE,
        )

        assertThrows(BusinessRuleException::class.java) { service.create(request) }
        verify(subscriptionRepository, never()).save(any())
    }

    @Test
    fun `create should fail when status is canceled`() {
        val request = createRequest(status = SubscriptionStatus.CANCELED)

        assertThrows(BusinessRuleException::class.java) { service.create(request) }
        verify(subscriptionRepository, never()).save(any())
    }

    @Test
    fun `create should force expired status when end date in past`() {
        val request = createRequest(
            startDate = LocalDate.now().minusMonths(2),
            endDate = LocalDate.now().minusDays(1),
            status = SubscriptionStatus.ACTIVE,
        )

        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val created = service.create(request)

        assertEquals(SubscriptionStatus.EXPIRED, created.status)
        verify(historyRepository, times(1)).save(any())
    }

    @Test
    fun `create should keep paused status when end date is in future`() {
        val request = createRequest(
            startDate = LocalDate.now(),
            endDate = LocalDate.now().plusMonths(2),
            status = SubscriptionStatus.PAUSED,
        )

        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val created = service.create(request)

        assertEquals(SubscriptionStatus.PAUSED, created.status)
    }

    @Test
    fun `getById should throw when subscription not found`() {
        whenever(subscriptionRepository.findById(999L)).thenReturn(Optional.empty())

        assertThrows(NotFoundException::class.java) { service.getById(999L) }
    }

    @Test
    fun `getById should auto-expire outdated active subscription`() {
        val sub = subscription(
            id = 10L,
            status = SubscriptionStatus.ACTIVE,
            endDate = LocalDate.now().minusDays(2),
        )
        whenever(subscriptionRepository.findById(10L)).thenReturn(Optional.of(sub))
        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val result = service.getById(10L)

        assertEquals(SubscriptionStatus.EXPIRED, result.status)
        verify(subscriptionRepository).save(any())
        verify(historyRepository).save(any())
    }

    @Test
    fun `change status should fail to reactivate expired subscription`() {
        val sub = subscription(
            id = 11L,
            status = SubscriptionStatus.EXPIRED,
            endDate = LocalDate.now().minusDays(1),
        )
        whenever(subscriptionRepository.findById(11L)).thenReturn(Optional.of(sub))

        assertThrows(BusinessRuleException::class.java) {
            service.changeStatus(11L, SubscriptionStatus.ACTIVE)
        }
    }

    @Test
    fun `cancel should set canceled status and save history`() {
        val sub = subscription(id = 20L, status = SubscriptionStatus.ACTIVE, endDate = LocalDate.now().plusDays(10))
        whenever(subscriptionRepository.findById(20L)).thenReturn(Optional.of(sub))
        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val updated = service.cancel(20L)

        assertEquals(SubscriptionStatus.CANCELED, updated.status)
        verify(historyRepository).save(any())
    }

    @Test
    fun `extend should fail for canceled subscription`() {
        val sub = subscription(id = 30L, status = SubscriptionStatus.CANCELED)
        whenever(subscriptionRepository.findById(30L)).thenReturn(Optional.of(sub))

        assertThrows(BusinessRuleException::class.java) {
            service.extend(30L, LocalDate.now().plusDays(10))
        }
    }

    @Test
    fun `extend should fail when new end date is not greater`() {
        val sub = subscription(id = 31L, status = SubscriptionStatus.EXPIRED, endDate = LocalDate.of(2026, 5, 20))
        whenever(subscriptionRepository.findById(31L)).thenReturn(Optional.of(sub))

        assertThrows(BusinessRuleException::class.java) {
            service.extend(31L, LocalDate.of(2026, 5, 20))
        }
    }

    @Test
    fun `extend should set active and update end date`() {
        val sub = subscription(id = 32L, status = SubscriptionStatus.EXPIRED, endDate = LocalDate.of(2026, 5, 20))
        whenever(subscriptionRepository.findById(32L)).thenReturn(Optional.of(sub))
        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val updated = service.extend(32L, LocalDate.of(2026, 8, 20))

        assertEquals(SubscriptionStatus.ACTIVE, updated.status)
        assertEquals(LocalDate.of(2026, 8, 20), updated.endDate)
        verify(historyRepository).save(any())
    }

    @Test
    fun `getHistory should return history page for existing subscription`() {
        val sub = subscription(id = 40L)
        val pageable = PageRequest.of(0, 10)
        val historyPage = PageImpl(
            listOf(
                SubscriptionStatusHistory(
                    id = 1L,
                    subscription = sub,
                    oldStatus = SubscriptionStatus.ACTIVE,
                    newStatus = SubscriptionStatus.PAUSED,
                )
            ),
            pageable,
            1,
        )

        whenever(subscriptionRepository.findById(40L)).thenReturn(Optional.of(sub))
        whenever(historyRepository.findBySubscriptionId(eq(40L), any())).thenReturn(historyPage)

        val result = service.getHistory(40L, pageable)

        assertEquals(1, result.totalElements)
        verify(historyRepository).findBySubscriptionId(eq(40L), any())
    }

    @Test
    fun `getAll should fail when activeFrom after activeTo`() {
        assertThrows(BusinessRuleException::class.java) {
            service.getAll(
                userName = "user-1",
                serviceName = "svc",
                status = SubscriptionStatus.ACTIVE,
                activeFrom = LocalDate.of(2026, 6, 1),
                activeTo = LocalDate.of(2026, 5, 1),
                pageable = PageRequest.of(0, 10),
            )
        }
    }

    @Test
    fun `expireOutdated should update only outdated non canceled subscriptions`() {
        val outdatedActive = subscription(id = 50L, status = SubscriptionStatus.ACTIVE, endDate = LocalDate.now().minusDays(2))
        val outdatedPaused = subscription(id = 51L, status = SubscriptionStatus.PAUSED, endDate = LocalDate.now().minusDays(3))
        val canceledOutdated = subscription(id = 52L, status = SubscriptionStatus.CANCELED, endDate = LocalDate.now().minusDays(4))
        val stillActive = subscription(id = 53L, status = SubscriptionStatus.ACTIVE, endDate = LocalDate.now().plusDays(5))

        whenever(subscriptionRepository.findAll(any<org.springframework.data.jpa.domain.Specification<Subscription>>(), any<Pageable>()))
            .thenReturn(PageImpl(listOf(outdatedActive, outdatedPaused, canceledOutdated, stillActive)))
        whenever(subscriptionRepository.save(any())).thenAnswer { it.getArgument(0) }

        val count = service.expireOutdated()

        assertEquals(2, count)
        verify(subscriptionRepository, times(2)).save(any())
        verify(historyRepository, times(2)).save(any())
    }

    private fun createRequest(
        userName: String = "user-1",
        serviceName: String = "music",
        startDate: LocalDate = LocalDate.now(),
        endDate: LocalDate = LocalDate.now().plusMonths(1),
        cost: BigDecimal = BigDecimal("100.00"),
        status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    ): CreateSubscriptionRequest = CreateSubscriptionRequest(
        userName = userName,
        serviceName = serviceName,
        startDate = startDate,
        endDate = endDate,
        cost = cost,
        status = status,
    )

    private fun subscription(
        id: Long,
        userName: String = "user-1",
        serviceName: String = "music",
        status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
        startDate: LocalDate = LocalDate.now().minusMonths(1),
        endDate: LocalDate = LocalDate.now().plusMonths(1),
        cost: BigDecimal = BigDecimal("100.00"),
    ): Subscription = Subscription(
        id = id,
        userName = userName,
        serviceName = serviceName,
        status = status,
        startDate = startDate,
        endDate = endDate,
        cost = cost,
    )
}
