// Репозиторий таблицы истории статусов.
// Используется для сохранения и чтения записей об изменениях статуса.

package com.example.subscriptions.repository

import com.example.subscriptions.entity.SubscriptionStatusHistory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository

interface SubscriptionStatusHistoryRepository : JpaRepository<SubscriptionStatusHistory, Long> {
    fun findBySubscriptionId(subscriptionId: Long, pageable: Pageable): Page<SubscriptionStatusHistory>
}
