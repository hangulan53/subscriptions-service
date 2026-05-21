// REST-контроллер с HTTP-эндпоинтами сервиса подписок.
// Принимает запросы от клиента и делегирует бизнес-логику в сервисный слой.

package com.example.subscriptions.controller

import com.example.subscriptions.dto.CreateSubscriptionRequest
import com.example.subscriptions.dto.SubscriptionResponse
import com.example.subscriptions.dto.SubscriptionStatusHistoryResponse
import com.example.subscriptions.dto.toResponse
import com.example.subscriptions.entity.SubscriptionStatus
import com.example.subscriptions.service.SubscriptionService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.Parameters
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.MediaType
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.LocalDate

@Tag(name = "Сервис учёта пользовательских подписок")
@RestController
@Validated
@RequestMapping(value = ["/api"], produces = [MediaType.APPLICATION_JSON_VALUE])
class SubscriptionController(
    private val subscriptionService: SubscriptionService,
) {
    @Operation(summary = "Создать подписку")
    @Parameters(
        value = [
            Parameter(name = "userName", description = "Имя пользователя", schema = Schema(type = "string")),
            Parameter(name = "serviceName", description = "Название сервиса", schema = Schema(type = "string")),
            Parameter(name = "startDate", description = "Дата начала подписки в формате YYYY-MM-DD", schema = Schema(type = "string", format = "date")),
            Parameter(name = "endDate", description = "Дата окончания подписки в формате YYYY-MM-DD", schema = Schema(type = "string", format = "date")),
            Parameter(name = "cost", description = "Стоимость подписки", schema = Schema(type = "number")),
            Parameter(name = "status", description = "Статус подписки", schema = Schema(implementation = SubscriptionStatus::class)),
        ]
    )
    @PostMapping("/subscriptions")
    fun create(
        @RequestParam @NotBlank @Size(max = 64) userName: String,
        @RequestParam @NotBlank @Size(max = 128) serviceName: String,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startDate: LocalDate,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate,
        @RequestParam @DecimalMin("0", inclusive = true) @Digits(integer = 10, fraction = 2) cost: BigDecimal,
        @RequestParam status: SubscriptionStatus,
    ): SubscriptionResponse =
        subscriptionService.create(
            CreateSubscriptionRequest(
                userName = userName,
                serviceName = serviceName,
                startDate = startDate,
                endDate = endDate,
                cost = cost,
                status = status,
            )
        ).toResponse()

    @Operation(summary = "Получить подписку по ID")
    @GetMapping("/subscriptions/{id}")
    fun getById(
        @Parameter(description = "ID подписки")
        @PathVariable id: Long,
    ): SubscriptionResponse = subscriptionService.getById(id).toResponse()

    @Operation(summary = "Получить список подписок c фильтрацией")
    @Parameters(
        value = [
            Parameter(name = "userName", description = "Имя пользователя", schema = Schema(type = "string")),
            Parameter(name = "serviceName", description = "Название сервиса", schema = Schema(type = "string")),
            Parameter(name = "status", description = "Статус подписки", schema = Schema(implementation = SubscriptionStatus::class)),
            Parameter(name = "activeFrom", description = "Дата начала подписки в формате YYYY-MM-DD", schema = Schema(type = "string", format = "date")),
            Parameter(name = "activeTo", description = "Дата конца подписки в формате YYYY-MM-DD", schema = Schema(type = "string", format = "date")),
            Parameter(name = "page", description = "Номер страницы (с 0)", schema = Schema(type = "integer", defaultValue = "0")),
            Parameter(name = "size", description = "Количество элементов на странице", schema = Schema(type = "integer", defaultValue = "20")),
            Parameter(name = "sort", description = "Сортировка по полям подписки. Рекомендуется: startDate,desc или endDate,asc", schema = Schema(type = "string")),
        ]
    )
    @GetMapping("/subscriptions")
    fun getAll(
        @RequestParam(required = false) userName: String?,
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) status: SubscriptionStatus?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) activeFrom: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) activeTo: LocalDate?,
        @Parameter(hidden = true) pageable: Pageable,
    ): Page<SubscriptionResponse> =
        subscriptionService.getAll(userName, serviceName, status, activeFrom, activeTo, pageable)
            .map { it.toResponse() }

    @Operation(summary = "Изменить статус подписки")
    @Parameters(
        value = [
            Parameter(name = "id", description = "ID подписки", schema = Schema(type = "integer")),
            Parameter(name = "status", description = "Новый статус подписки", schema = Schema(implementation = SubscriptionStatus::class)),
        ]
    )
    @PatchMapping("/subscriptions/{id}/status")
    fun changeStatus(
        @PathVariable id: Long,
        @RequestParam status: SubscriptionStatus,
    ): SubscriptionResponse = subscriptionService.changeStatus(id, status).toResponse()

    @Operation(summary = "Отменить подписку")
    @PatchMapping("/subscriptions/{id}/cancel")
    fun cancel(
        @Parameter(description = "ID подписки")
        @PathVariable id: Long,
    ): SubscriptionResponse = subscriptionService.cancel(id).toResponse()

    @Operation(summary = "Приостановить подписку")
    @PatchMapping("/subscriptions/{id}/pause")
    fun pause(
        @Parameter(description = "ID подписки")
        @PathVariable id: Long,
    ): SubscriptionResponse = subscriptionService.pause(id).toResponse()

    @Operation(summary = "Продлить подписку")
    @Parameters(
        value = [
            Parameter(name = "id", description = "ID подписки", schema = Schema(type = "integer")),
            Parameter(name = "endDate", description = "Новая дата окончания в формате YYYY-MM-DD", schema = Schema(type = "string", format = "date")),
        ]
    )
    @PatchMapping("/subscriptions/{id}/extend")
    fun extend(
        @PathVariable id: Long,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endDate: LocalDate,
    ): SubscriptionResponse = subscriptionService.extend(id, endDate).toResponse()

    @Operation(summary = "Получить историю подписки по ID")
    @Parameters(
        value = [
            Parameter(name = "id", description = "ID подписки", schema = Schema(type = "integer")),
            Parameter(name = "page", description = "Номер страницы (с 0)", schema = Schema(type = "integer", defaultValue = "0")),
            Parameter(name = "size", description = "Количество элементов на странице", schema = Schema(type = "integer", defaultValue = "20")),
            Parameter(name = "sort", description = "Сортировка в формате поле, направление. Пример: changedAt,desc", schema = Schema(type = "string")),
        ]
    )
    @GetMapping("/subscriptions/{id}/history")
    fun getHistory(
        @PathVariable id: Long,
        @Parameter(hidden = true) pageable: Pageable,
    ): Page<SubscriptionStatusHistoryResponse> = subscriptionService.getHistory(id, pageable).map { it.toResponse() }

    @Operation(summary = "Получить активные подписки пользователя")
    @Parameters(
        value = [
            Parameter(name = "userName", description = "Имя пользователя", schema = Schema(type = "string")),
            Parameter(name = "page", description = "Номер страницы (с 0)", schema = Schema(type = "integer", defaultValue = "0")),
            Parameter(name = "size", description = "Количество элементов на странице", schema = Schema(type = "integer", defaultValue = "20")),
            Parameter(name = "sort", description = "Сортировка в формате поле, направление. Пример: startDate,desc", schema = Schema(type = "string")),
        ]
    )
    @GetMapping("/users/{userName}/subscriptions/active")
    fun getActiveByUser(
        @Parameter(description = "Имя пользователя")
        @PathVariable userName: String,
        @Parameter(hidden = true) pageable: Pageable,
    ): Page<SubscriptionResponse> = subscriptionService.getActiveByUser(userName, pageable).map { it.toResponse() }
}
