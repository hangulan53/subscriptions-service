// Репозиторий для доступа к данным подписок.
// Дает базовые CRUD-операции и поиск по спецификациям.

package com.example.subscriptions.repository

import com.example.subscriptions.entity.Subscription
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor

interface SubscriptionRepository : JpaRepository<Subscription, Long>, JpaSpecificationExecutor<Subscription>
