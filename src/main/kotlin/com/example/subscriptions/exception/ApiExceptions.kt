// Кастомные исключения доменной логики.
// Позволяют явно различать ошибки бизнес-правил и ошибки поиска сущностей.

package com.example.subscriptions.exception

class NotFoundException(message: String) : RuntimeException(message)

class BusinessRuleException(message: String) : RuntimeException(message)
