// Интерфейс сервисного слоя подписок.
// Определяет набор бизнес-операций, доступных для контроллера.

package com.example.subscriptions.service

import com.example.subscriptions.dto.CreateSubscriptionRequest
import com.example.subscriptions.entity.Subscription
import com.example.subscriptions.entity.SubscriptionStatus
import com.example.subscriptions.entity.SubscriptionStatusHistory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.LocalDate

interface SubscriptionService {
    fun create(request: CreateSubscriptionRequest): Subscription
    fun getById(id: Long): Subscription
    fun getAll(
        userName: String?,
        serviceName: String?,
        status: SubscriptionStatus?,
        activeFrom: LocalDate?,
        activeTo: LocalDate?,
        pageable: Pageable,
    ): Page<Subscription>
    fun changeStatus(id: Long, newStatus: SubscriptionStatus): Subscription
    fun cancel(id: Long): Subscription
    fun pause(id: Long): Subscription
    fun extend(id: Long, newEndDate: LocalDate): Subscription
    fun getHistory(id: Long, pageable: Pageable): Page<SubscriptionStatusHistory>
    fun getActiveByUser(userName: String, pageable: Pageable): Page<Subscription>
    fun expireOutdated(): Int
}
