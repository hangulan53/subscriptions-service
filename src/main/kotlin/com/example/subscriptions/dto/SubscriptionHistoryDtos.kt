package com.example.subscriptions.dto

import com.example.subscriptions.entity.SubscriptionStatus
import com.example.subscriptions.entity.SubscriptionStatusHistory
import java.time.LocalDateTime

data class SubscriptionStatusHistoryResponse(
    val id: Long,
    val subscriptionId: Long,
    val oldStatus: SubscriptionStatus?,
    val newStatus: SubscriptionStatus,
    val changedAt: LocalDateTime,
)

fun SubscriptionStatusHistory.toResponse(): SubscriptionStatusHistoryResponse = SubscriptionStatusHistoryResponse(
    id = requireNotNull(id),
    subscriptionId = requireNotNull(subscription.id),
    oldStatus = oldStatus,
    newStatus = newStatus,
    changedAt = changedAt,
)
