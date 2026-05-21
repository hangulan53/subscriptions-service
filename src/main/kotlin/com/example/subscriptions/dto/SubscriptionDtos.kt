// DTO-модели запросов и ответов API.
// Нужны для валидации входных данных и безопасной выдачи данных наружу.

package com.example.subscriptions.dto

import com.example.subscriptions.entity.Subscription
import com.example.subscriptions.entity.SubscriptionStatus
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime

data class CreateSubscriptionRequest(
    @field:Schema(description = "Имя пользователя")
    @field:NotBlank
    @field:Size(max = 64)
    val userName: String,

    @field:Schema(description = "Название сервиса или тарифа")
    @field:NotBlank
    @field:Size(max = 128)
    val serviceName: String,

    @field:Schema(description = "Дата начала подписки в формате YYYY-MM-DD")
    @field:NotNull
    val startDate: LocalDate,

    @field:Schema(description = "Дата окончания подписки в формате YYYY-MM-DD")
    @field:NotNull
    val endDate: LocalDate,

    @field:Schema(description = "Стоимость подписки")
    @field:NotNull
    @field:DecimalMin(value = "0", inclusive = true)
    val cost: BigDecimal,

    @field:Schema(description = "Статус подписки")
    @field:NotNull
    val status: SubscriptionStatus,
)

data class SubscriptionResponse(
    val id: Long,
    val userName: String,
    val serviceName: String,
    val status: SubscriptionStatus,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val cost: BigDecimal,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
)

fun Subscription.toResponse(): SubscriptionResponse = SubscriptionResponse(
    id = requireNotNull(id),
    userName = userName,
    serviceName = serviceName,
    status = status,
    startDate = startDate,
    endDate = endDate,
    cost = cost,
    createdAt = requireNotNull(createdAt),
    updatedAt = requireNotNull(updatedAt),
)
