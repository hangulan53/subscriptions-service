// Точка входа в приложение Spring Boot.
// Запускает контекст, подключает конфигурацию и поднимает веб-сервер.

package com.example.subscriptions

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class SubscriptionsServiceApplication

fun main(args: Array<String>) {
	runApplication<SubscriptionsServiceApplication>(*args)
}
