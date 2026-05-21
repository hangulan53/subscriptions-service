// Основная реализация бизнес-логики подписок.
// Здесь проверяются правила статусов, выполняются операции и вызываются репозитории.

package com.example.subscriptions.service

import com.example.subscriptions.dto.CreateSubscriptionRequest
import com.example.subscriptions.entity.Subscription
import com.example.subscriptions.entity.SubscriptionStatus
import com.example.subscriptions.entity.SubscriptionStatusHistory
import com.example.subscriptions.exception.BusinessRuleException
import com.example.subscriptions.exception.NotFoundException
import com.example.subscriptions.repository.SubscriptionRepository
import com.example.subscriptions.repository.SubscriptionStatusHistoryRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

@Service
class SubscriptionServiceImpl(
    private val subscriptionRepository: SubscriptionRepository,
    private val historyRepository: SubscriptionStatusHistoryRepository,
) : SubscriptionService {

    @Transactional
    override fun create(request: CreateSubscriptionRequest): Subscription {
        validateDates(request.startDate, request.endDate)
        validateCreateStatus(request.status)

        val status = if (request.endDate.isBefore(LocalDate.now())) {
            SubscriptionStatus.EXPIRED
        } else {
            request.status
        }

        val subscription = subscriptionRepository.save(
            Subscription(
                userName = request.userName.trim(),
                serviceName = request.serviceName.trim(),
                status = status,
                startDate = request.startDate,
                endDate = request.endDate,
                cost = request.cost,
            )
        )

        historyRepository.save(
            SubscriptionStatusHistory(
                subscription = subscription,
                oldStatus = null,
                newStatus = status,
            )
        )

        return subscription
    }

    @Transactional
    override fun getById(id: Long): Subscription {
        val subscription = subscriptionRepository.findById(id)
            .orElseThrow { NotFoundException("Subscription $id not found") }

        val actualStatus = calculateActualStatus(subscription)
        if (actualStatus != subscription.status) {
            val oldStatus = subscription.status
            subscription.status = actualStatus
            val saved = subscriptionRepository.save(subscription)
            historyRepository.save(
                SubscriptionStatusHistory(
                    subscription = saved,
                    oldStatus = oldStatus,
                    newStatus = actualStatus,
                )
            )
            return saved
        }

        return subscription
    }

    @Transactional(readOnly = true)
    override fun getAll(
        userName: String?,
        serviceName: String?,
        status: SubscriptionStatus?,
        activeFrom: LocalDate?,
        activeTo: LocalDate?,
        pageable: Pageable,
    ): Page<Subscription> {
        if (activeFrom != null && activeTo != null && activeFrom.isAfter(activeTo)) {
            throw BusinessRuleException("activeFrom must be before or equal to activeTo")
        }
        return subscriptionRepository.findAll(
            SubscriptionSpecifications.byFilters(userName, serviceName, status, activeFrom, activeTo),
            pageable,
        )
    }

    @Transactional
    override fun changeStatus(id: Long, newStatus: SubscriptionStatus): Subscription {
        val subscription = getById(id)
        val oldStatus = subscription.status

        validateStatusTransition(subscription, newStatus)

        if (subscription.status != newStatus) {
            subscription.status = newStatus
            val saved = subscriptionRepository.save(subscription)
            historyRepository.save(
                SubscriptionStatusHistory(
                    subscription = saved,
                    oldStatus = oldStatus,
                    newStatus = newStatus,
                )
            )
            return saved
        }

        return subscription
    }

    @Transactional
    override fun cancel(id: Long): Subscription = changeStatus(id, SubscriptionStatus.CANCELED)

    @Transactional
    override fun pause(id: Long): Subscription = changeStatus(id, SubscriptionStatus.PAUSED)

    @Transactional
    override fun extend(id: Long, newEndDate: LocalDate): Subscription {
        val subscription = getById(id)

        if (subscription.status == SubscriptionStatus.CANCELED) {
            throw BusinessRuleException("Canceled subscription cannot be extended")
        }

        if (!newEndDate.isAfter(subscription.endDate)) {
            throw BusinessRuleException("New endDate must be later than current endDate")
        }

        val oldStatus = subscription.status
        subscription.endDate = newEndDate
        subscription.status = SubscriptionStatus.ACTIVE
        val saved = subscriptionRepository.save(subscription)

        historyRepository.save(
            SubscriptionStatusHistory(
                subscription = saved,
                oldStatus = oldStatus,
                newStatus = SubscriptionStatus.ACTIVE,
            )
        )

        return saved
    }

    @Transactional(readOnly = true)
    override fun getHistory(id: Long, pageable: Pageable): Page<SubscriptionStatusHistory> {
        getById(id)
        return historyRepository.findBySubscriptionId(id, pageable)
    }

    @Transactional(readOnly = true)
    override fun getActiveByUser(userName: String, pageable: Pageable): Page<Subscription> {
        val spec = SubscriptionSpecifications.byFilters(
            userName = userName,
            serviceName = null,
            status = SubscriptionStatus.ACTIVE,
            activeFrom = null,
            activeTo = null,
        )
        return subscriptionRepository.findAll(spec, pageable)
    }

    @Transactional
    @Scheduled(cron = "0 0 * * * *")
    override fun expireOutdated(): Int {
        val today = LocalDate.now()
        val page = subscriptionRepository.findAll(
            SubscriptionSpecifications.byFilters(null, null, null, null, null),
            Pageable.unpaged(),
        )

        var expiredCount = 0
        page.content.forEach { subscription ->
            if (subscription.status != SubscriptionStatus.CANCELED && subscription.endDate.isBefore(today)) {
                val oldStatus = subscription.status
                if (oldStatus != SubscriptionStatus.EXPIRED) {
                    subscription.status = SubscriptionStatus.EXPIRED
                    subscriptionRepository.save(subscription)
                    historyRepository.save(
                        SubscriptionStatusHistory(
                            subscription = subscription,
                            oldStatus = oldStatus,
                            newStatus = SubscriptionStatus.EXPIRED,
                        )
                    )
                    expiredCount++
                }
            }
        }
        return expiredCount
    }

    private fun validateDates(startDate: LocalDate, endDate: LocalDate) {
        if (endDate.isBefore(startDate)) {
            throw BusinessRuleException("endDate must be after or equal to startDate")
        }
    }

    private fun validateCreateStatus(status: SubscriptionStatus) {
        if (status != SubscriptionStatus.ACTIVE && status != SubscriptionStatus.PAUSED) {
            throw BusinessRuleException("Only ACTIVE or PAUSED status can be set on creation")
        }
    }

    private fun calculateActualStatus(subscription: Subscription): SubscriptionStatus {
        return if (
            subscription.status != SubscriptionStatus.CANCELED &&
            subscription.endDate.isBefore(LocalDate.now())
        ) {
            SubscriptionStatus.EXPIRED
        } else {
            subscription.status
        }
    }

    private fun validateStatusTransition(subscription: Subscription, targetStatus: SubscriptionStatus) {
        val currentStatus = subscription.status

        if (currentStatus == SubscriptionStatus.CANCELED && targetStatus != SubscriptionStatus.CANCELED) {
            throw BusinessRuleException("Canceled subscription cannot be reactivated or changed")
        }

        if (currentStatus == SubscriptionStatus.EXPIRED && targetStatus == SubscriptionStatus.ACTIVE) {
            throw BusinessRuleException("Expired subscription cannot be activated without extension")
        }

        if (currentStatus == SubscriptionStatus.EXPIRED && targetStatus == SubscriptionStatus.PAUSED) {
            throw BusinessRuleException("Expired subscription cannot be paused")
        }
    }
}
