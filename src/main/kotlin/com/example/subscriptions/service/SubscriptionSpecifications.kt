// Набор JPA-спецификаций для динамической фильтрации.
// Позволяет собирать запросы к БД по параметрам из API.

package com.example.subscriptions.service

import com.example.subscriptions.entity.Subscription
import com.example.subscriptions.entity.SubscriptionStatus
import org.springframework.data.jpa.domain.Specification
import java.time.LocalDate

object SubscriptionSpecifications {
    fun byFilters(
        userName: String?,
        serviceName: String?,
        status: SubscriptionStatus?,
        activeFrom: LocalDate?,
        activeTo: LocalDate?,
    ): Specification<Subscription> {
        var spec = Specification.where<Subscription>(null)

        userName?.let {
            spec = spec.and { root, _, cb -> cb.equal(root.get<String>("userName"), it) }
        }

        serviceName?.takeIf { it.isNotBlank() }?.let {
            spec = spec.and { root, _, cb -> cb.equal(root.get<String>("serviceName"), it) }
        }

        status?.let {
            spec = spec.and { root, _, cb -> cb.equal(root.get<SubscriptionStatus>("status"), it) }
        }

        // Фильтрация по периоду активности подписки.
        activeFrom?.let {
            spec = spec.and { root, _, cb -> cb.greaterThanOrEqualTo(root.get("startDate"), it) }
        }

        activeTo?.let {
            spec = spec.and { root, _, cb -> cb.lessThanOrEqualTo(root.get("endDate"), it) }
        }

        return spec
    }
}
