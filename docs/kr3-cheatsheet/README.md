# Шпаргалка к КР №3: шахматный клуб

Шпаргалка сопоставляет темы раздела 4 лекционного PDF (примерно слайд 330 и далее) с нашим проектом. Примеры лекций часто используют Student Manager; в нашей предметной области вместо студента основная запись — заявка на турнир, а справочник — турнир.

## Что уже реализовано по функциональным требованиям

По текущему коду реализованы основные функциональные группы КР №3; это проверка по исходникам, а не подтверждение каждого сценария вручную:

| Требование | Где это находится |
|---|---|
| Вход, роли, access/refresh, смена пароля | `backend/.../controller/AuthController.java`, `service/AuthService.java`, `config/SecurityConfig.java`, `frontend/src/pages/LoginPage.jsx` |
| Заявки: CRUD, UUID, код, статус, рейтинг-допуск, archive, version | `domain/RegistrationEntity.java`, `controller/RegistrationController.java`, `service/RegistrationService.java`, `frontend/src/pages/RegistrationsPage.jsx` |
| Турниры как справочник | `domain/TournamentEntity.java`, `controller/TournamentController.java`, `service/TournamentService.java`, `frontend/src/pages/TournamentsPage.jsx` |
| Поиск, фильтры, сортировка, пагинация | `repository/RegistrationRepository.java`, `controller/RegistrationController.java` и React-фильтры |
| Заметки и теги | `RegistrationController`, `RegistrationService`, entities `RegistrationNoteEntity`; экран заявки |
| Массовые операции | `RegistrationController` (`/bulk`, `/bulk/tags`) и экран заявок |
| CSV импорт и экспорт | `RegistrationCsvService`, endpoints `/import/preview`, `/import/apply`, `/export`; экран заявок |
| Аналитика и аудит | `AnalyticsController`, `AuditEventController`, соответствующие сервисы и React-страницы |
| Администрирование учетных записей | `AdminUserController`, `AdminUserService`, `UsersPage.jsx` |
| Валидация и единый JSON ошибок | DTO с Bean Validation, `ApiExceptionHandler`, ответы 400/401/403/404/409 |
| PostgreSQL и миграции | `backend/src/main/resources/db/migration/`, `backend/docker-compose.yml` |
| Web-клиент | `frontend/src/`; Dockerfile собирает React и кладёт его в Spring Boot static |

**Тесты:** в `backend/src/test` добавлены проверки запуска Spring-контекста, правила дат турнира, фильтрации заявок через JPA и проверки политики/хеширования пароля. Они запускаются на H2; Dockerfile выполняет `mvn package` без пропуска тестов. Это базовый набор, он не заменяет интеграционные проверки на настоящем PostgreSQL и тесты всех HTTP-сценариев.

Авторизованные пользовательские сценарии (вход, создание заявки и CRUD из UI) в этой проверке отдельно не проходились; проверены production-сборка, запуск Compose, доступность статики и health endpoint. Поэтому не называем каждый пользовательский сценарий вручную подтвержденным.

## С чего начать

Сначала прочитай [00 — как собран именно наш проект: слои, Bean, JPA и один запрос от React до БД](00_our_project_map_beans_jpa.md). Там термины объяснены через конкретные классы `RegistrationController`, `RegistrationService`, `RegistrationRepository` и `RegistrationEntity`.

После этого используй подробные файлы по темам:

1. [Web, Spring Core и Spring Boot](01_web_spring_core_boot.md)
2. [Spring MVC, REST, DTO, валидация и ошибки](02_mvc_rest_validation.md)
3. [JPA, репозитории, транзакции и миграции](03_jpa_transactions.md)
4. [React, REST-клиент, аудит и полный путь данных](04_react_http_flow.md)
5. [Аннотации Spring: кто их обрабатывает и как](05a_annotations_in_project.md)
6. [Spring Security, роли и JWT](05_security_jwt.md)
7. [Тестирование и что осталось](06_testing_and_status.md)

## Сценарий запуска

Из корня проекта:

```bash
docker compose --env-file .env --project-name chess-club -f backend/docker-compose.yml up -d --build --wait
```

- React + API: `http://localhost:8080/`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- Health: `http://localhost:8080/api/health`
- Локальная разработка React: `cd frontend && npm run dev`; Vite направляет `/api` на `localhost:8080`.

Для входа используй учетные данные администратора из локального `.env`; пароль в шпаргалку не записывай.

## Самое важное объяснение проекта в 30 секунд

React показывает данные и отправляет HTTP-запрос. Spring Security проверяет access JWT и роль. Spring MVC выбирает метод контроллера и преобразует JSON в DTO. Контроллер передает работу сервису. Сервис проверяет бизнес-правила и границу транзакции. Репозиторий через Spring Data JPA читает или меняет PostgreSQL. Сервис возвращает DTO; Spring сериализует его в JSON; React обновляет состояние и перерисовывает страницу.
