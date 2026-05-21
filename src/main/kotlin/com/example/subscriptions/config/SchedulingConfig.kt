// Конфигурационный файл для планировщика задач.
// Нужен, чтобы методы с @Scheduled действительно запускались по расписанию.

package com.example.subscriptions.config

import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling

@Configuration
@EnableScheduling
class SchedulingConfig
