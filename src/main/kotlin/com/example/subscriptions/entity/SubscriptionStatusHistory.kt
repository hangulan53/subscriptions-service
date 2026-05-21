// JPA-сущность истории изменений статуса.
// Нужна для аудита: кто и когда перевел подписку в новый статус.

package com.example.subscriptions.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity
@Table(name = "subscription_status_history")
class SubscriptionStatusHistory(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @ManyToOne(optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    var subscription: Subscription,

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 32)
    var oldStatus: SubscriptionStatus? = null,

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 32)
    var newStatus: SubscriptionStatus,

    @Column(name = "changed_at", nullable = false)
    var changedAt: LocalDateTime = LocalDateTime.now(),
)
