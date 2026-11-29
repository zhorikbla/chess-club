# 2. Spring MVC, REST, DTO, валидация и ошибки

## Что происходит после того, как Tomcat принял запрос

`DispatcherServlet` — единая входная точка Spring MVC. По маршруту, HTTP-методу и дополнительным условиям Spring выбирает подходящий метод контроллера. `HandlerMapping` ищет обработчик, `HandlerAdapter` подготавливает аргументы и вызывает найденный метод. Это выбор Java-метода, а не поиск записи в БД.

Пример из шахматного проекта:

```java
@GetMapping("/{publicId}")
public RegistrationResponse getRegistration(@PathVariable UUID publicId) {
    return registrationService.findByPublicId(publicId);
}
```

- `@GetMapping` задает HTTP GET и часть пути;
- `{publicId}` — переменная в URL;
- `@PathVariable` берет значение из этой части пути и преобразует в `UUID`;
- контроллер передает ID сервису;
- DTO ответа Spring превращает в JSON.

Контроллеры проекта находятся в `backend/src/main/java/ru/mirea/chessclub/controller/`.

## Откуда MVC берет аргументы

- `@PathVariable UUID id` — из `/api/registrations/{id}`.
- `@RequestParam String search` — из `?search=иван`.
- `@RequestBody SomeRequest request` — из JSON-тела POST/PUT/PATCH; Jackson создает Java-объект.
- `@AuthenticationPrincipal UserEntity user` — из контекста аутентификации после проверки токена.
- `Pageable pageable` — из query-параметров `page`, `size`, `sort`.

`@RequestParam(required = false)` означает, что фильтр может отсутствовать. `@PageableDefault` задает страницу и сортировку, если клиент их не передал.

## DTO — граница между HTTP и внутренней моделью

DTO (Data Transfer Object) — объект входа или ответа API. Он описывает JSON-контракт, который видит клиент. Например, `RegistrationCreateRequest` получает `tournamentId`, а `RegistrationResponse` возвращает имя игрока, рейтинг, турнир, статус, даты и UUID заявки.

JPA entity не следует отдавать из контроллера напрямую: в ней есть внутренние связи и persistence-состояние. Сервис/маппер превращает entity в DTO. Клиент получает только нужные поля, а изменение внутренней схемы БД меньше ломает React.

Найти DTO можно в `backend/src/main/java/ru/mirea/chessclub/dto/`.

## REST и HTTP-методы в нашем API

| Операция | Запрос проекта | Смысл |
|---|---|---|
| Список заявок | `GET /api/registrations?...` | Чтение с фильтрами и страницами |
| Мои заявки | `GET /api/registrations/mine` | Чтение записей текущего пользователя |
| Создание заявки | `POST /api/registrations` | Создать новую запись; обычно ответ `201 Created` |
| Изменение заявки | `PUT /api/registrations/{uuid}` | Изменить редактируемые поля с проверкой версии |
| Смена статуса | `PATCH /api/registrations/{uuid}/status` | Изменить только статус |
| Архив | `DELETE /api/registrations/{uuid}` | Мягко архивировать, а не стирать строку |
| Восстановление | `POST /api/registrations/{uuid}/restore` | Вернуть из архива |
| Окончательное удаление | `DELETE /api/registrations/{uuid}/permanent` | Удалить архивную запись по праву администратора |

`PUT` обычно передает обновляемый набор данных ресурса; `PATCH` — частичное изменение; `DELETE` выражает удаление, которое в этом проекте обычно означает архивирование. Поведение определено серверным контрактом, а не только названием метода.

## Пагинация, фильтры и сортировка

Пример URL:

```text
/api/registrations?page=0&size=20&status=PENDING&sort=registeredAt,desc
```

`page=0` — первая страница (нумерация с нуля); `size=20` — размер страницы; `sort=registeredAt,desc` — поле и направление. Сервер возвращает объект `Page`: `content`, `number`, `totalPages`, `totalElements`, `first`, `last`.

Клиент передает фильтры, но SQL/JPQL строит backend. Сервер проверяет разрешенные поля сортировки, чтобы нельзя было вставить произвольный текст в запрос.

## Валидация входа

В DTO используются аннотации Bean Validation: `@NotNull`, `@NotBlank`, `@Email`, `@Min`, `@Max`, `@Size`. Контроллер ставит `@Valid` перед `@RequestBody`; перед вызовом бизнес-метода Spring проверяет данные. Невалидный запрос не должен доходить до операции записи.

UI может дополнительно проверять форму для удобства, но это не защита: любой клиент можно обойти. Источник окончательного решения — backend.

## Ошибки и HTTP-статусы

`ApiExceptionHandler` (`@RestControllerAdvice`) преобразует ошибки в единый JSON:

- `400` — неверный JSON или нарушены ограничения полей;
- `401` — клиент не вошел или access-токен отсутствует/недействителен;
- `403` — пользователь вошел, но права не подходят;
- `404` — записи с таким UUID нет;
- `409` — конфликт состояния или версии, например одновременное изменение;
- `500` — неожиданная внутренняя ошибка; stack trace клиенту не отправляется.

React получает JSON ошибки в `frontend/src/api.js`, извлекает `message` и показывает уведомление.

## Как объяснить API от клика до таблицы

1. Компонент React вызывает `apiRequest('/registrations?...')`.
2. `apiRequest` добавляет `Authorization: Bearer <accessToken>`.
3. Запрос приходит в Tomcat, затем в фильтр JWT и Spring MVC.
4. Контроллер разбирает query-параметры и вызывает сервис.
5. Сервис вызывает репозиторий, который получает страницу из PostgreSQL через JPA.
6. Строки entity преобразуются в `RegistrationResponse`.
7. Spring сериализует `Page<RegistrationResponse>` в JSON.
8. React кладет `content` в состояние через `setPage`; React перерисовывает таблицу.
