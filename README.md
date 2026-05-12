# Система организации фестивалей

Монорепозиторий: **Spring Boot 3** (Java 17) backend и **React + Vite + TypeScript** frontend.

## Возможности

- JWT (access) + refresh-токены, BCrypt, роли `ADMIN`, `ORGANIZER`, `PARTICIPANT`, `@PreAuthorize`.
- REST API с префиксом `/api/v1`, пагинация и фильтры для фестивалей.
- Liquibase-миграции PostgreSQL (8 таблиц, 3НФ).
- OpenWeatherMap по локации фестиваля; OAuth2 вход через Google (редирект на фронт с токенами).
- Архитектура слоёв: `domain`, `application`, `infrastructure`, `api`; паттерны **Strategy** (решение по заявке), **Factory** (фабрика стратегий), **Observer** (событие одобрения заявки + слушатель), **Factory** для JWT, generics, records (DTO), Optional, кастомные исключения, reflection (`DocumentedOperation` + `OperationReflectionSupport`).
- Тесты: JUnit 5, Mockito, Testcontainers (интеграционные тесты запускаются при доступном Docker).

## Требования

- JDK 17+, Maven (или `./mvnw`).
- Node.js 20+ и npm (для frontend).
- PostgreSQL 15+ **или** Docker (для Testcontainers в тестах).

## База данных

1. Создайте БД:

```sql
CREATE DATABASE festival_db;
```

2. Учётные данные по умолчанию в `src/main/resources/application.yml` (`postgres` / `12345`). Переопределите переменными:

- `DB_PASSWORD` — пароль PostgreSQL
- `JWT_SECRET` — строка **не короче 32 символов** (для HMAC JWT)
- `OPENWEATHER_API_KEY` — ключ [OpenWeatherMap](https://openweathermap.org/api)
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` — OAuth2 Web client Google
- `FRONTEND_URL` — URL фронта для редиректа после Google (по умолчанию `http://localhost:5173`)

## Запуск backend

```bash
cd backend   # корень Maven-проекта
./mvnw spring-boot:run
```

API: `http://localhost:8080/api/v1`.

Первый пользователь: `POST /api/v1/auth/register` (роль **PARTICIPANT**). Чтобы назначить **ORGANIZER** или **ADMIN**, войдите под пользователем с ролью `ADMIN` и вызовите `PATCH /api/v1/users/{id}/roles` (см. Postman). Для демо можно вручную обновить таблицы `user_roles` в PostgreSQL.

## Запуск frontend

```bash
cd frontend
npm install
npm run dev
```

Откройте `http://localhost:5173`. В режиме разработки Vite проксирует `/api`, `/oauth2`, `/login` на `http://localhost:8080` (см. `frontend/vite.config.ts`). Переменная `VITE_API_BASE` в `.env.development` указывает прямой базовый URL API для логина/регистрации без прокси.

## Сборка

Backend:

```bash
./mvnw clean verify
```

Отчёт JaCoCo: `target/site/jacoco/index.html`.

Frontend:

```bash
cd frontend && npm run build
```

## Postman

Импортируйте коллекцию `postman/Festival-API.postman_collection.json`, задайте переменную коллекции `baseUrl` = `http://localhost:8080`.

## Структура backend (кратко)

- `com.festival.backend.api` — REST, DTO (records), `GlobalExceptionHandler`
- `com.festival.backend.application` — сервисы, стратегии
- `com.festival.backend.domain` — модель, исключения, события
- `com.festival.backend.infrastructure` — JPA, JWT, OAuth2, OpenWeather, observer
- `db/changelog` — Liquibase

## Структура frontend

- `src/api/client.ts` — Axios + refresh interceptor
- `src/store/authStore.ts` — Zustand + persist
- `src/pages` — экраны, `src/components/Layout.tsx` — навигация
