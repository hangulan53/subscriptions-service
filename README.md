# Subscriptions Service

Сервис учета пользовательских подписок на сервисы/тарифы.
Проект выполнен по тестовому заданию (Kotlin + Spring Boot + PostgreSQL + Liquibase).

## 1) Что реализовано по заданию

### API

Реализованы требуемые операции:

- Создание подписки
- Изменение статуса подписки
- Просмотр подписки по ID
- Получение списка подписок
- Отмена подписки
- Приостановка подписки
- Получение активных подписок пользователя

Эндпоинты:

- `POST /api/subscriptions` - создать подписку
- `PATCH /api/subscriptions/{id}/status` - изменить статус
- `GET /api/subscriptions/{id}` - получить подписку по ID
- `GET /api/subscriptions` - список подписок с фильтрами
- `PATCH /api/subscriptions/{id}/cancel` - отменить подписку
- `PATCH /api/subscriptions/{id}/pause` - приостановить подписку
- `GET /api/users/{userName}/subscriptions/active` - активные подписки пользователя

### Функциональные требования

- Корректный жизненный цикл статусов: `ACTIVE`, `PAUSED`, `CANCELED`, `EXPIRED`
- Нельзя активировать уже истекшую подписку без продления
- Фильтры списка:
  - по пользователю (`userName`)
  - по сервису (`serviceName`)
  - по статусу (`status`)
  - по диапазону дат активности (`activeFrom`, `activeTo`)
- Пагинация и сортировка (`page`, `size`, `sort`)
- Валидация дат и стоимости

## 2) Что реализовано дополнительно

Сделаны дополнительные возможности:

- Автоперевод подписок в `EXPIRED` по scheduler
- История смены статусов в отдельной таблице
- Эндпоинт просмотра истории подписки:
  - `GET /api/subscriptions/{id}/history`
- Эндпоинт продления подписки:
  - `PATCH /api/subscriptions/{id}/extend`

## 3) Архитектура проекта

- `controller` - HTTP API
- `service` - бизнес-логика и правила жизненного цикла
- `repository` - JPA-репозитории
- `entity` - сущности БД
- `dto` - модели API и маппинг
- `exception` - централизованная обработка ошибок
- `db/changelog` - миграции Liquibase

## 4) Требования для запуска

Установить на компьютер:

1. **JDK 21**
2. **Docker**
3. **Docker Compose**

Проверка:

```bash
java -version
javac -version
docker --version
docker compose version
```

## 5) Локальный запуск

1. Клонировать репозиторий:

```bash
git clone <repo-url>
cd subscriptions-service
```

2. Поднять PostgreSQL:

```bash
docker compose up -d
```

3. Запустить тесты:

```bash
./gradlew test
```

4. Запустить приложение:

```bash
./gradlew bootRun
```

Если возникает ошибка по версии Java, выполните перед командами Gradle (только для текущей сессии терминала):

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH=$JAVA_HOME/bin:$PATH
```

## 6) Где смотреть API

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Альтернативный URL: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health: `http://localhost:8080/actuator/health`
