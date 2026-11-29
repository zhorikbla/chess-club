# Сначала это: как собран именно наш проект

Этот файл — карта проекта для защиты. Если забудешь термины, объясняй путь одного запроса: кнопка в React → HTTP → контроллер → сервис → репозиторий/JPA → PostgreSQL → JSON назад в React.

## 1. Самые простые определения

| Слово | По-простому | Пример в проекте |
|---|---|---|
| Класс | Чертёж, по которому создают объекты | `RegistrationService` — описание сервиса |
| Объект | Конкретный экземпляр класса в памяти | Реальный экземпляр `RegistrationService`, работающий во время запуска |
| Bean | Объект, которым создаёт и управляет Spring | `RegistrationService`, `RegistrationController`, настройки `SecurityConfig` |
| Зависимость | Другой объект, нужный классу для работы | `RegistrationService` нужны репозитории и `AuditEventService` |
| IoC | Создание и связывание объектов поручили контейнеру | Контроллер не вызывает `new RegistrationService(...)` |
| DI | Spring передал классу нужную зависимость | Репозиторий приходит в конструктор сервиса |
| JPA | Стандарт Java для связи объектов с реляционной БД | Аннотации на `RegistrationEntity` и `JpaRepository` |
| Hibernate | Реализация JPA, которая выполняет ORM-работу | Превращает загрузку заявки в SQL к PostgreSQL |
| DTO | Отдельная форма данных для HTTP-запроса/ответа | `RegistrationCreateRequest`, `RegistrationResponse` |

Класс сам по себе не bean. Например, `new RegistrationEntity(...)` создаёт объект заявки, но bean-ом его не делает. Bean — это объект для инфраструктуры приложения, которым управляет Spring. Entity — это объект предметных данных, которым управляет JPA внутри persistence context.

## 2. Аналогия с Node/Express

В Node можно представить такую цепочку:

```text
React fetch
  → Express route/controller
  → функция бизнес-логики
  → Prisma/repository
  → PostgreSQL
```

У нас роли похожи, хотя Spring организует код вокруг классов и управляемых объектов:

| Наш Spring-код | Близкая идея в Node | Задача |
|---|---|---|
| `RegistrationController` | Express route/controller | HTTP: URL, параметры, тело, код ответа |
| `RegistrationService` | функция/модуль бизнес-логики | Проверить правила заявки и решить, что делать |
| `RegistrationRepository` | Prisma/DAO или SQL-модуль | Прочитать/сохранить данные |
| Hibernate/JPA | ORM, например Prisma Client | Сопоставить Java-объекты и таблицы; отправить SQL |
| Spring Bean | Объект, созданный DI-контейнером | Получить настроенные зависимости и инфраструктурные обёртки |

Это сравнение только для ориентира: JPA — стандарт, Hibernate — ORM-движок, а Spring Data JPA добавляет удобные репозитории.

## 3. Как Spring собирает приложение при запуске

Точка входа — `backend/src/main/java/ru/mirea/chessclub/ChessClubBackendApplication.java`:

```java
@SpringBootApplication
public class ChessClubBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(ChessClubBackendApplication.class, args);
    }
}
```

Упрощённо при `SpringApplication.run(...)` Spring Boot:

1. Создаёт `ApplicationContext` — контейнер/реестр, где будут лежать beans.
2. Ищет компоненты в пакете `ru.mirea.chessclub` и его подпакетах.
3. Видит `@RestController`, `@Service`, `@Component`, `@Configuration` и регистрирует классы.
4. Находит Spring Data интерфейсы вроде `RegistrationRepository` и создаёт для них реализации-прокси.
5. Подбирает настройки из `application.yml` и переменных окружения.
6. Настраивает JPA/Hibernate, подключение PostgreSQL, Spring Security и встроенный Tomcat.

`@SpringBootApplication` объединяет три функции: конфигурацию, автоконфигурацию Boot и поиск компонентов. Поиск начинается от пакета класса запуска, поэтому backend-классы лежат ниже `ru.mirea.chessclub`.

## 4. Bean и внедрение зависимостей — на конкретном коде

Вот сокращённая форма `RegistrationService`:

```java
@Service
public class RegistrationService {
    private final RegistrationRepository registrationRepository;

    public RegistrationService(RegistrationRepository registrationRepository) {
        this.registrationRepository = registrationRepository;
    }
}
```

Построчно:

1. `@Service` сообщает Spring: «этот класс — компонент бизнес-логики, создай для него bean».
2. `RegistrationRepository` — зависимость: без неё сервис не сможет читать и сохранять заявки.
3. Конструктор прямо перечисляет, что нужно для создания сервиса.
4. Spring видит параметр типа `RegistrationRepository`, находит соответствующий bean-репозиторий и передаёт его в конструктор.
5. `final` говорит Java, что после конструктора ссылку на репозиторий нельзя заменить.

Мы не пишем `new RegistrationService(...)` сами: тогда пришлось бы вручную создавать и связывать все зависимости. Кроме того, Spring должен обернуть сервис для `@Transactional`. Spring создаёт объект при запуске, внедряет зависимости, а контроллер получает ссылку на него через свой конструктор.

У единственного конструктора Spring Boot не обязательно писать `@Autowired`: одного конструктора достаточно, и Spring использует его для DI.

По умолчанию сервис и контроллер — singleton beans: один объект на контекст приложения, одновременно используемый запросами. Поэтому нельзя хранить в изменяемых полях сервиса «текущего пользователя» или данные конкретного запроса. Такие значения приходят в аргументы метода и живут локально.

### Откуда конкретно берутся beans

- **Component scan:** `@Service` на `RegistrationService`, `@RestController` на контроллерах, `@Component` на фильтрах — Spring находит классы и создаёт beans.
- **`@Bean`-метод:** `PasswordConfig.passwordEncoder()` вручную создаёт `BCryptPasswordEncoder` и возвращает его как интерфейс `PasswordEncoder`. Так в контейнер подключают библиотечный класс или явно настроенный объект.
- **Spring Data:** для `RegistrationRepository extends JpaRepository<...>` Spring Data автоматически создаёт proxy-реализацию интерфейса.
- **Не bean:** `RegistrationEntity` — не singleton-компонент Spring. Hibernate создаёт/загружает entity для конкретных строк таблицы и отслеживает их в persistence context.

Итог: Spring beans — сервисы, контроллеры, конфигурационные объекты, фильтры и репозитории. Entity — данные, которые JPA загружает и сохраняет.

### Что Spring делает с аннотациями под капотом

Аннотация — это метаданные, записанные в `.class`-файле. Она сама не запускает бизнес-код. При старте приложения Spring и подключённые framework-модули смотрят на эти метаданные и заранее настраивают нужное поведение. У разных аннотаций разные обработчики.

На примере `RegistrationService`:

1. `SpringApplication.run(...)` создаёт контекст и запускает поиск компонентов от пакета `ru.mirea.chessclub`.
2. Classpath scanner читает метаданные классов (обычно через ASM, не создавая сразу каждый объект) и находит `@Service`. `@Service` помечена как специализированный `@Component`, поэтому подходит под поиск компонентов.
3. Spring регистрирует `BeanDefinition` — описание будущего bean: какой класс создать, какие зависимости нужны, какой scope и настройки применить. Пока это скорее «карточка сборки», а не сам сервис.
4. Spring Data отдельно находит `RegistrationRepository` и создаёт proxy-объект, потому что это интерфейс `JpaRepository`.
5. Контейнер создаёт `RegistrationService`: видит конструктор, находит bean репозитория по типу аргумента и передаёт его в конструктор. Это и есть constructor injection.
6. Bean-постпроцессоры выполняют дополнительную настройку. Для transaction-метода Spring строит proxy-обёртку; контроллеру выдаётся ссылка на управляемый bean, часто именно на proxy.
7. Готовый singleton bean хранится в `ApplicationContext`. Следующие запросы получают уже этот объект, а не новый сервис на каждый вызов.

### Как разные аннотации включают разные механизмы

| Метка в коде | Что читает её при настройке | Что происходит позже |
|---|---|---|
| `@Service`, `@Component`, `@RestController` | Component scanner и контекст Spring | Spring создаёт beans и внедряет зависимости. |
| `@Bean` | Обработчик `@Configuration` | Spring вызывает метод настройки, сохраняет его результат в контейнере. Например, получает `PasswordEncoder`. |
| `@Autowired` | `AutowiredAnnotationBeanPostProcessor` | Контейнер находит bean-кандидат и вставляет его в нужное место. При единственном конструкторе явная метка не обязательна. |
| `@Transactional` | Транзакционная инфраструктура Spring | Вызов через proxy запускает `TransactionInterceptor`, который начинает транзакцию, вызывает настоящий метод и затем делает commit или rollback. |
| `@GetMapping`/`@PostMapping` | Spring MVC, в том числе `RequestMappingHandlerMapping` | На старте создаётся таблица маршрутов; при HTTP-запросе `DispatcherServlet` выбирает нужный метод контроллера. |
| `@Entity`, `@Column`, связи | Hibernate/JPA provider, не обычный Spring component scanner | Hibernate строит отображение entity↔таблица и генерирует SQL, когда репозиторий просит прочитать/сохранить данные. |
| `@Valid`, `@NotNull` | Bean Validation provider, вызванный Spring MVC | Входной DTO проверяется до вызова бизнес-метода; ошибки превращаются в HTTP 400. |
| `@Override` | Компилятор Java при компиляции | Компилятор выдаёт ошибку, если метод ничего не переопределяет. Здесь runtime-обработчика Spring нет. |

### Как вызов проходит через proxy `@Transactional`

Контроллер вызывает `registrationService.create(...)`. В поле контроллера находится управляемая Spring ссылка; для метода с `@Transactional` это может быть CGLIB proxy сервиса. Proxy:

1. находит транзакционные настройки метода;
2. просит `PlatformTransactionManager` начать или присоединиться к транзакции;
3. вызывает настоящий метод `RegistrationService.create(...)`;
4. если метод завершился нормально, фиксирует транзакцию; если runtime-ошибка вышла наружу, обычно откатывает;
5. возвращает контроллеру результат или исключение.

Внутри настоящего метода `registrationRepository.save(...)` идёт в proxy Spring Data. Тот вызывает JPA `EntityManager`, Hibernate формирует SQL, JDBC-драйвер передаёт его PostgreSQL. В этой же транзакции записывается событие аудита. Поэтому заявка и аудит обычно фиксируются вместе.

Proxy срабатывает, когда вызов приходит **снаружи через Spring bean**. Если метод того же объекта вызывает другой метод через `this.otherMethod()`, такой внутренний вызов обычно обходит proxy — это частая причина, почему `@Transactional` нельзя мысленно воспринимать как магию на любой строке.

Главная мысль: Spring не «видит `@Transactional` при каждом чтении строки». Он читает метаданные при настройке приложения, строит обёртку, а уже обёртка перехватывает конкретный вызов метода.

## 5. Зачем отдельные Controller, Service и Repository

### Controller — граница HTTP

`RegistrationController` знает про `/api/registrations`, HTTP-методы, JSON, query-параметры и статус ответа. Например:

```java
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
public RegistrationResponse createRegistration(
        @Valid @RequestBody RegistrationCreateRequest request,
        @AuthenticationPrincipal UserEntity currentUser
) {
    return registrationService.create(currentUser, request);
}
```

- `@PostMapping` связывает HTTP POST с этим методом.
- `@RequestBody` просит Spring прочитать JSON и создать `RegistrationCreateRequest`.
- `@Valid` запускает проверки DTO, например `@NotNull` у `tournamentId`.
- `@AuthenticationPrincipal` берёт пользователя из Security-контекста; клиент не может подменить его полем в JSON.
- `@ResponseStatus(CREATED)` задаёт HTTP 201 при успешном создании.
- Контроллер передаёт данные сервису; он сам не проверяет свободные места и не пишет SQL.

`@RestController` = `@Controller` + `@ResponseBody`: возвращённый DTO отправляется клиенту как тело ответа, обычно JSON.

### Service — правила предметной области

`RegistrationService.create(...)` проверяет: активен ли игрок; открыта ли регистрация; не начался ли турнир; подходит ли рейтинг; нет ли активной заявки-дубля; есть ли свободные места. Если правило нарушено, сервис прекращает операцию с подходящей HTTP-ошибкой через `ResponseStatusException`.

Сервису удобно доверять эти правила, потому что он вызывается не только из конкретной кнопки интерфейса. Запрос можно отправить вручную или из другой программы: проверка в React не заменяет проверку в backend.

### Repository — доступ к данным

`RegistrationRepository` описывает операции над `RegistrationEntity`. Интерфейс расширяет `JpaRepository<RegistrationEntity, Long>`, поэтому Spring Data создаёт реализацию CRUD-методов и запросов. Сервис не знает деталей соединения с БД и не собирает SQL вручную.

### Почему не засунуть всё в Controller

Если контроллер проверяет бизнес-правила, управляет транзакцией и сам обращается к БД, HTTP-обработка смешивается с правилами приложения и доступом к данным. Отдельные слои позволяют менять React/API, не переписывая смысл бизнес-проверок, и тестировать сервис отдельно.

## 6. Один сценарий создания заявки — весь путь

React отправляет примерно такой запрос:

```http
POST /api/registrations
Authorization: Bearer <access token>
Content-Type: application/json

{"tournamentId":"<UUID турнира>"}
```

Дальше:

1. Браузер отправляет HTTP. В production React и API обслуживает один Spring Boot сервер; в dev Vite проксирует `/api` на backend.
2. Servlet filter `JwtAuthenticationFilter` читает `Authorization`, проверяет JWT и загружает текущего пользователя. `SecurityConfig` смотрит, разрешён ли ему POST.
3. `DispatcherServlet` передаёт запрос Spring MVC; `@PostMapping` выбирает `createRegistration`.
4. Jackson превращает JSON в DTO `RegistrationCreateRequest`. Bean Validation проверяет `@NotNull`.
5. `@AuthenticationPrincipal` даёт `UserEntity` текущего вошедшего пользователя. Клиент не присылает `playerId`, поэтому нельзя создать заявку «за другого игрока» подменой JSON.
6. Контроллер вызывает `registrationService.create(currentUser, request)`.
7. Сервис применяет бизнес-правила и через `TournamentRepository`/`RegistrationRepository` читает нужные записи.
8. Создаёт `RegistrationEntity`, `save(...)` передаёт её JPA, а `AuditEventService` добавляет событие `REGISTRATION_CREATED`.
9. Hibernate формирует SQL; PostgreSQL исполняет его. `@Transactional` объединяет изменение и запись аудита в одну транзакцию.
10. Сервис создаёт `RegistrationResponse` — DTO, не отдавая клиенту саму entity.
11. Spring сериализует DTO в JSON. React разбирает ответ, обновляет состояние страницы и рисует заявку.

Схема для устного ответа:

```text
POST/JSON → Security/JWT → Controller/DTO → Service/правила
          → Repository/JPA → SQL/PostgreSQL
          ← JSON/RegistrationResponse ← React обновляет экран
```

## 7. JPA: что она делает для нашего проекта

JPA — не база и не SQL-замена. Это стандарт, который описывает, как Java-объекты связаны с таблицами. Hibernate реализует этот стандарт и по метаданным генерирует SQL. Под капотом соединение с PostgreSQL всё равно проходит через JDBC-драйвер.

У `RegistrationEntity`:

- `@Entity` — класс является объектом, который JPA может хранить;
- `@Table(name = "registrations")` — соответствует таблице `registrations`;
- `@Id` — поле первичного ключа строки;
- `@GeneratedValue` — ID генерируется базой/стратегией Hibernate;
- `@Column(name = "registration_code")` — Java-поле связано с колонкой;
- `@ManyToOne` + `@JoinColumn` — у многих заявок может быть один игрок/турнир, в таблице заявки лежат внешние ключи `user_id` и `tournament_id`;
- `@Enumerated(EnumType.STRING)` — статус сохраняется словами `PENDING`, `CONFIRMED`, а не порядковым номером enum;
- `@Version` — версия строки защищает от тихой перезаписи параллельным изменением;
- `@ElementCollection` — набор тегов хранится в отдельной таблице, хотя каждый тег не является отдельной entity.

Внутренний `Long id` нужен связи таблиц и базе. Публичный `UUID publicId` используется в API и URL, чтобы внешний клиент работал с непрогнозируемым идентификатором.

## 8. Что реально делает `JpaRepository`

```java
public interface RegistrationRepository
        extends JpaRepository<RegistrationEntity, Long> { ... }
```

- `RegistrationEntity` — с каким типом entity работать.
- `Long` — тип её первичного ключа.
- `JpaRepository` уже содержит типовые операции `save`, `findById`, `findAll`, `delete` и поддержку `Pageable`.
- При старте Spring Data создаёт объект-реализацию интерфейса. Мы не пишем этот класс вручную.
- Имя метода, например `findByPublicId(...)`, Spring Data разбирает и строит запрос.
- Для сложного поиска в `RegistrationRepository.search(...)` явно написан JPQL под `@Query`; это запрос по Java entity и полям, не по именам таблиц/колонок напрямую.

## 9. Как entity меняется и сохраняется

1. Репозиторий загружает строку. Hibernate создаёт entity и отслеживает её в persistence context — своём наборе управляемых объектов текущей транзакции.
2. Сервис меняет поле у entity.
3. При `flush` или завершении транзакции Hibernate сравнивает состояние и отправляет `UPDATE` (dirty checking).
4. При `save(entity)` Spring Data просит JPA сохранить объект; SQL может отправиться сразу или ближе к commit.
5. Если операция завершается успешно, транзакция фиксируется. Если вылетает runtime-ошибка, Spring обычно откатывает её.

Для нового объекта `save` обычно приводит к `INSERT`. Для уже управляемой entity иногда достаточно изменить поля: Hibernate обнаружит их и обновит строку при commit. В сервисах проекта `save` часто оставлен явно, чтобы намерение сохранить было видно.

## 10. Почему аннотации стоят в разных местах

Аннотация — метка для конкретного механизма, а не команда, которую Java выполняет сама. Место соответствует тому, что именно помечается:

| Где | Пример | Кто читает и зачем |
|---|---|---|
| Класс приложения | `@SpringBootApplication` | Spring Boot находит конфигурацию и компоненты |
| Класс endpoint | `@RestController`, `@RequestMapping` | Spring MVC регистрирует HTTP-обработчик |
| Метод endpoint | `@GetMapping`, `@PostMapping` | Spring MVC связывает метод и HTTP-метод/path |
| Параметр endpoint | `@RequestBody`, `@PathVariable` | Spring MVC понимает, откуда взять аргумент |
| Класс бизнес-слоя | `@Service` | Component scan регистрирует сервис bean-ом |
| Метод сервиса | `@Transactional` | Spring transaction proxy оборачивает операцию транзакцией |
| Репозиторий | `extends JpaRepository`, иногда `@Query` | Spring Data создаёт доступ к данным/запрос |
| Entity-класс и поля | `@Entity`, `@Id`, `@Column` | Hibernate строит соответствие Java↔БД |
| DTO-поля/компоненты | `@NotNull`, `@Size` | Bean Validation проверяет внешний ввод |
| Метод настроек | `@Bean` | Spring сохраняет возвращённый объект в контексте |

Поэтому `@Transactional` обычно стоит на бизнес-методе сервиса, который объединяет несколько шагов БД. `@GetMapping` стоит на методе контроллера, потому что это HTTP-маршрут. `@Entity` стоит на модели таблицы, потому что это инструкция ORM. Поставить все эти метки на один класс было бы неверно: они адресованы разным механизмам.

## 11. Что означает `.build()` в нашем коде

`.build()` — обычный метод библиотеки, а не ключевое слово Java и не команда Spring. Обычно он завершает настройку объекта, который до этого собирали цепочкой методов (паттерн Builder). Что именно возвращается, зависит от класса, у которого вызван метод.

### `http.build()` в `SecurityConfig`

До этой строки `SecurityConfig` постепенно настраивает `HttpSecurity`: CORS, правила доступа по URL и роли, обработку ошибок, JWT-фильтр и correlation-фильтр. `http.build()` завершает настройку и возвращает готовый `SecurityFilterChain` — объект, который Spring Security использует для обработки HTTP-запросов.

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    // цепочка вызовов настраивает http
    return http.build();
}
```

Итоговый объект становится bean-ом, потому что его возвращает метод с `@Bean`.

### `CSVFormat...build()` в `RegistrationCsvService`

При экспорте цепочка `CSVFormat.DEFAULT.builder().setHeader(...).build()` создаёт настроенный объект формата CSV с заголовками. Он передаётся `CSVPrinter`. При импорте похожая цепочка задаёт правило чтения заголовка, затем `build()` возвращает формат, с которым создаётся `CSVParser`.

### `Jwts.parser()...build()` в `JwtService`

```java
Jwts.parser()
    .verifyWith(signingKey)
    .requireIssuer(issuer)
    .build()
    .parseSignedClaims(token)
```

Здесь builder настраивает parser: каким ключом проверять подпись и какой issuer требовать. `.build()` возвращает готовый parser. Сам переданный JWT проверяется и разбирается следующим вызовом — `.parseSignedClaims(token)`.

Создание access-токена в `JwtService` использует похожую идею, но после настройки claims вызывается `.compact()`, а не `.build()`: `compact()` подписывает и сериализует данные в строку JWT.

Чтобы понять любой `.build()`, спроси: **у объекта какого типа вызван метод и какой тип он возвращает?** Название одинаковое, назначение конкретное у каждой библиотеки.

## 12. Частые вопросы преподавателя

**Что такое bean?** Объект под управлением Spring: контейнер создаёт его, передаёт зависимости и может обернуть прокси для транзакций/безопасности.

**Зачем Spring вместо `new`?** Чтобы централизованно собрать объектный граф и подключить инфраструктуру; например, транзакционный proxy работает вокруг Spring bean.

**Что такое JPA?** Стандарт Java ORM. Hibernate — его реализация, Spring Data JPA создаёт репозитории, PostgreSQL хранит данные.

**Кто выполняет SQL?** PostgreSQL. Hibernate генерирует SQL, JDBC-драйвер передаёт его базе.

**Почему контроллер не делает всю работу?** Он разбирает HTTP; сервис отвечает за бизнес-правила; репозиторий — за чтение и запись. Так правила не привязаны к кнопке/экрану.

**Почему ответ DTO, а не entity?** API получает только нужные поля в стабильном формате, а внутренняя структура БД и JPA-связи не утекут наружу.

**Что будет, если скрыть кнопку в React?** Это только UX. Запрос можно отправить напрямую; серверный Security и сервис всё равно проверяют права и правила.

**Кто создаёт реализацию `RegistrationRepository`?** Spring Data при запуске приложения, на основе интерфейса и его родителя `JpaRepository`.
