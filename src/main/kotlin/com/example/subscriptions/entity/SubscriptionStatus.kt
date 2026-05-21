// Перечисление возможных статусов подписки.
// Используется для контроля жизненного цикла подписки в коде и БД.

package com.example.subscriptions.entity

enum class SubscriptionStatus {
    ACTIVE,
    PAUSED,
    CANCELED,
    EXPIRED
}
