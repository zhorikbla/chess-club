# Аннотации Spring: что читает и что делает

Материал темы 04.08 посвящен аннотациям. Аннотация сама обычно не выполняет бизнес-операцию. Это метаданные на классе/методе/поле. Их читает конкретная часть Java/Spring/JPA: компилятор, component scan, MVC, Bean Validation, proxy-инфраструктура или ORM.

## Базовый принцип: кто именно смотрит на аннотацию

| Аннотация | Кто ее обрабатывает | Что это дает в шахматном проекте |
|---|---|---|
| `@Override` | Компилятор Java | Проверяет, что метод действительно переопределяет метод родителя/интерфейса; не настраивает Spring |
| `@SpringBootApplication` | Spring Boot при запуске | Запускает конфигурацию, автоконфигурацию и поиск компонентов от главного пакета |
| `@Service`, `@Repository`, `@RestController`, `@Component` | Spring component scan | Регистрирует класс как bean нужной роли |
| `@Configuration`, `@Bean` | Spring container | Объявляет конфигурацию и создает bean из результата метода |
| `@RequestMapping`, `@GetMapping`, `@PostMapping` | Spring MVC | Связывает HTTP path/method с методом контроллера |
| `@PathVariable`, `@RequestParam`, `@RequestBody` | Spring MVC argument resolvers / message converters | Говорит, откуда взять аргумент метода и как превратить его в Java-тип |
| `@AuthenticationPrincipal` | Spring Security + MVC | Берет уже аутентифицированного пользователя из `SecurityContext` |
| `@Valid`, `@NotBlank`, `@Email`, `@Min` | Bean Validation через Spring MVC | Проверяет DTO до выполнения бизнес-метода |
| `@Entity`, `@Id`, `@Column`, `@Version` | Hibernate/JPA provider | Отображает класс/поля на таблицу и отслеживает версию строки |
| `@Transactional` | Spring transaction infrastructure/proxy | Открывает/фиксирует/откатывает транзакцию вокруг вызова сервиса |
| `@Query`, `@Param` | Spring Data JPA | Задает repository-запрос и связывает безопасные параметры |
| `@RestControllerAdvice`, `@ExceptionHandler` | Spring MVC exception resolution | Перехватывает ошибки контроллеров и возвращает единый HTTP JSON |
| `@Value` | Spring bean creation/property resolution | Подставляет настройку из Environment в аргумент/поле |

## Почему аннотация может не работать

Аннотация работает, только если соответствующий механизм ее видит:

1. Класс попал в сканируемый пакет или зарегистрирован явно.
2. Объект создан и управляется Spring, если аннотации нужны Spring. Объект через `new SomeService()` может обойти container и proxy.
3. Подключен нужный модуль: например, Bean Validation для `@Valid`/`@NotBlank`, Spring Data JPA для `@Entity`.
4. Вызов проходит через нужный механизм. Например, транзакция обычно создается при вызове Spring bean через proxy; внутренний вызов `this.otherTransactionalMethod()` может обойти proxy.
5. Аннотация поставлена на подходящий элемент: метод, поле, параметр или тип — ровно в том месте, которое ожидает framework.

## `@Transactional` пошагово

1. При запуске Spring видит сервисный bean и проверяет транзакционные метаданные.
2. Для bean создается proxy-обертка.
3. Контроллер вызывает метод сервиса через proxy.
4. Proxy получает транзакцию у transaction manager (тот работает через JPA/DataSource), затем вызывает настоящий метод.
5. Если метод успешно вернулся, proxy фиксирует транзакцию; если возникла ошибка, применяет правило rollback.
6. Proxy возвращает результат контроллеру.

Аннотация не помещает всю логику в «магическую строку» и не заменяет БД. Она сообщает Spring, как обернуть вызов метода.

## `@GetMapping` пошагово

1. Spring MVC при запуске находит `@RestController` bean.
2. Читает `@RequestMapping` на классе и `@GetMapping` на методе.
3. Когда приходит запрос с соответствующим HTTP-методом и путем, `DispatcherServlet` выбирает этот метод.
4. Аргументы собираются из URL, query, JSON-тела или Security context согласно параметрическим аннотациям.
5. Метод выполняется и возвращает DTO.
6. `@RestController` означает, что DTO сериализуется в тело HTTP-ответа, обычно в JSON.

## `@Entity` пошагово

1. Hibernate при старте сканирует JPA entity.
2. По `@Entity`, `@Table`, `@Id`, `@Column` строит метаданные отображения.
3. `ddl-auto: validate` сверяет отображение с уже созданной Flyway схемой.
4. Репозиторий загружает/сохраняет managed entity через EntityManager.
5. Hibernate формирует SQL и передает его PostgreSQL через JDBC.

## `@Valid` и ограничения пошагово

Spring MVC создает объект из JSON благодаря `@RequestBody`, затем видит `@Valid` и запускает Bean Validation. Например, пустой `fullName` не проходит `@NotBlank`, рейтинг ниже нуля — `@Min(0)`. Ошибка приводит к HTTP 400 и обрабатывается `ApiExceptionHandler`; сервис не должен записать такой запрос.

## Справочник аннотаций, которые реально есть в исходниках

Ниже перечислены аннотации из `backend/src/main/java` и `backend/src/test/java`. Части аннотаций имеют много применений: таблица объясняет смысл, а не повторяет одну строку на каждое место.

### Запуск и Spring beans

| Аннотация | Где в проекте | Что означает |
|---|---|---|
| `@SpringBootApplication` | `ChessClubBackendApplication` | Главная метка приложения: включает Boot-конфигурацию, автоконфигурацию и поиск компонентов от пакета `ru.mirea.chessclub`. |
| `@Configuration` | `SecurityConfig`, `CorsConfig`, `PasswordConfig`, `OpenApiConfig` | Класс содержит настройки, которые Spring обрабатывает при сборке контекста. |
| `@Bean` | `SecurityConfig`, `CorsConfig`, `PasswordConfig` | Регистрирует объект, возвращённый методом, как bean. Например, `PasswordConfig` создаёт `BCryptPasswordEncoder`; `SecurityConfig` собирает `SecurityFilterChain`. |
| `@Component` | JWT/correlation filters, `SecurityErrorWriter`, `AdminBootstrap` | Делает обычный класс Spring-компонентом. `@Service` и `@RestController` — специализированные разновидности компонентов. |
| `@Service` | `*Service` | Регистрирует bean бизнес-слоя. Spring может обернуть его proxy для `@Transactional`. |
| `@RestController` | `*Controller` | Регистрирует HTTP-контроллер. Возвращаемые DTO отправляются как тело ответа, обычно JSON. Это сочетание `@Controller` + `@ResponseBody`. |
| `@Value` | `AuthService`, `JwtService`, `CorsConfig`, `AdminBootstrap` | Подставляет значение настройки из `Environment`/`application.yml`/окружения. Например, секрет JWT берётся из `app.jwt.secret-base64`, а не зашит в метод. |
| `@Autowired` | тестовые классы | Просит Spring внедрить bean. В приложении в основном используется constructor injection без этой аннотации: у класса один конструктор, Spring автоматически передаёт аргументы. |
| `@Override` | `main`, фильтры, `ApplicationRunner` | Аннотация компилятора Java: проверяет, что метод действительно переопределяет метод родителя/интерфейса. Spring её не обрабатывает. |

**Чего у нас нет:** прикладные репозитории не помечены `@Repository`. Spring Data всё равно создаёт их beans, потому что интерфейсы расширяют `JpaRepository` и находятся в области сканирования. Не путай название пакета `repository` с обязательной аннотацией.

### HTTP-маршруты и обработка параметров

| Аннотация | Где/что делает |
|---|---|
| `@RequestMapping` | На классе задаёт общий prefix. Например, `RegistrationController` начинается с `/api/registrations`; путь метода добавляется к нему. |
| `@GetMapping` | Метод читает данные (`GET`). Например, получить страницу заявок или журнал аудита. |
| `@PostMapping` | Метод создаёт/запускает действие (`POST`): login, новая заявка, импорт. |
| `@PutMapping` | Полное обновление данных существующего ресурса/заметки. |
| `@PatchMapping` | Частичное действие: смена статуса или архивация. |
| `@DeleteMapping` | Удаление либо предусмотренное API архивирование. В нашем API `DELETE /registrations/{id}` архивирует, а `/permanent` удаляет окончательно. |
| `@PathVariable` | Берёт значение из части пути, например UUID из `/api/registrations/{publicId}`. |
| `@RequestParam` | Берёт query-параметр после `?`, например `?status=PENDING&page=0`. |
| `@RequestBody` | Jackson читает JSON-тело запроса и создаёт DTO (`RegistrationCreateRequest`). |
| `@AuthenticationPrincipal` | Передаёт в аргумент уже установленного Spring Security пользователя из `SecurityContext`; пользователь не должен присылать свой `userId` как доверенное значение. |
| `@ResponseStatus` | Задаёт конкретный HTTP-статус при успехе: например `201 CREATED` или `204 NO_CONTENT`. |
| `@PageableDefault` | Задаёт страницу/размер/сортировку по умолчанию для аргумента `Pageable`; клиент может передать свои поддерживаемые параметры. |

В примере `@PostMapping` на `RegistrationController.createRegistration` методовый маршрут выбирает обработчик, `@RequestBody` создаёт DTO, `@Valid` проверяет его, `@AuthenticationPrincipal` даёт текущего игрока, а `@ResponseStatus(CREATED)` возвращает 201.

### Bean Validation на DTO

Эти ограничения проверяются, когда Spring MVC видит `@Valid` на `@RequestBody`. Они проверяют входные данные до бизнес-логики.

| Аннотация | Смысл и пример |
|---|---|
| `@Valid` | Запускает проверку ограничений объекта DTO; сама по себе не является ограничением. |
| `@NotNull` | Значение должно быть не `null`; подходит UUID, enum, числа и Boolean. |
| `@NotBlank` | Строка должна быть не `null`, не пустой и не состоять только из пробелов. |
| `@NotEmpty` | Строка/коллекция должны быть не `null` и не пустыми; коллекция ролей пользователя и набор UUID для массовой операции. |
| `@Size(min, max)` | Ограничивает длину строки или размер коллекции: пароль 12–128 символов, тег до 40. Сам по себе не запрещает `null`. |
| `@Email` | Проверяет, что строка похожа на email; это базовая проверка формата, а не подтверждение существования адреса. |
| `@Min(n)` | Число должно быть не меньше `n`; например, минимальный рейтинг турнира. |
| `@Max(n)` | Число должно быть не больше `n`; например, максимум мест/рейтинга турнира. |
| `@PositiveOrZero` | Число должно быть `>= 0`; используется для версии заявки в update DTO. |

Если проверка не прошла, Spring не вызывает метод контроллера с невалидным объектом: возвращается HTTP 400, а `ApiExceptionHandler` формирует единый JSON ошибки.

### JPA, Spring Data и транзакции

| Аннотация | Смысл в нашем backend |
|---|---|
| `@Entity` | Класс является persistent entity — объектом, который Hibernate сопоставляет со строками таблицы. Пример: `RegistrationEntity`. |
| `@Table(name = ...)` | Явно задаёт таблицу, например `registrations` или `users`. |
| `@Id` | Отмечает первичный ключ entity. |
| `@GeneratedValue` | Говорит JPA, что внутренний ID генерируется стратегией базы/ORM. |
| `@Column` | Связывает поле с колонкой и/или настраивает `name`, `nullable`, длину, уникальность. |
| `@ManyToOne` | У заявки много записей могут ссылаться на одного пользователя/турнир; связь обычно хранится внешним ключом в `registrations`. |
| `@JoinColumn` | Указывает FK-колонку связи, например `user_id` или `tournament_id`; также используется для коллекций в join-таблице. |
| `@Enumerated(EnumType.STRING)` | Хранит enum словом (`PENDING`, `ADMIN`), а не номером позиции. Перестановка констант тогда не ломает смысл сохранённых данных. |
| `@ElementCollection` | Сохраняет простые значения, например `Set<String>` тегов или роли enum, в отдельную связанную таблицу; сами элементы отдельными entity не становятся. |
| `@CollectionTable` | Задаёт имя таблицы и FK для `@ElementCollection`, например `registration_tags`/`user_roles`. |
| `@Version` | Поле оптимистической блокировки. Hibernate сравнивает версию при update и обнаруживает, если заявку успели изменить параллельно. |
| `@PrePersist` | JPA lifecycle callback перед первым `INSERT`; в entity проекта задаёт UUID/код/дату, если они ещё не заданы. |
| `@PreUpdate` | Lifecycle callback перед `UPDATE`; например, обновляет `updatedAt`. |
| `@Query` | Задаёт JPQL для нестандартного метода репозитория. JPQL использует имена entity/полей Java, Hibernate переводит его в SQL. |
| `@Param` | Связывает аргумент метода с именованным `:parameter` в `@Query`. Значение связывается как параметр, а не конкатенируется в SQL. |
| `@Lock` | Задаёт блокировку строки для запроса. `RefreshSessionRepository.findByTokenHashForUpdate` использует `PESSIMISTIC_WRITE`, чтобы сериализовать конкурирующее обновление refresh-сессии. |
| `@Transactional` | Просит Spring обернуть вызов транзакцией. На сервисных write-методах связывает чтения/изменения/аудит; `readOnly = true` отмечает читающий сценарий. |

`@Transactional` использует Spring proxy: контроллер вызывает bean сервиса, proxy начинает транзакцию, вызывает метод, затем фиксирует её при успехе или откатывает при runtime-ошибке. Внутренний вызов метода того же объекта через `this` может обойти proxy.

### Ошибки и API-документация

| Аннотация | Смысл |
|---|---|
| `@RestControllerAdvice` | Глобальный обработчик ошибок MVC; `ApiExceptionHandler` переводит исключения в единый JSON. |
| `@ExceptionHandler(SomeException.class)` | Говорит, какой метод обрабатывает данный тип исключения. В проекте есть обработчики валидации, 404/409, конфликта версий, ограничений БД и непредвиденных ошибок. |
| `@SecurityRequirement(name = "bearerAuth")` | Метка OpenAPI/Swagger: показывает, что endpoint использует bearer JWT. Она **не** проверяет токен в runtime; реальные права задаются в `SecurityConfig`. |
| `@OpenAPIDefinition` | Задаёт общие сведения о документации API. |
| `@Info` | Вложенная метаинформация OpenAPI: заголовок, версия, описание. |
| `@SecurityScheme` | Описывает Swagger-схему bearer JWT, чтобы Swagger UI мог отправлять токен. Это описание для API-документации, не реализация JWT. |

### Аннотации в тестах

| Аннотация | В нашем тесте |
|---|---|
| `@Test` | JUnit должен выполнить этот метод как отдельную проверку. |
| `@SpringBootTest` | Запускает полный Spring `ApplicationContext`, чтобы проверить, собирается ли backend. По умолчанию тест не обязан поднимать сетевой сервер. |
| `@DataJpaTest` | Поднимает JPA/repository-срез с тестовой базой, а не все HTTP/security слои. |
| `@ActiveProfiles("test")` | Включает `application-test.yml`, поэтому тесты используют H2, а не локальный PostgreSQL. |
| `@ExtendWith(MockitoExtension.class)` | Подключает расширение Mockito к JUnit 5, чтобы готовить моки и `@InjectMocks`. |
| `@Mock` | Создаёт подмену зависимости без реального обращения к ней. |
| `@InjectMocks` | Создаёт тестируемый сервис и передаёт ему отмеченные `@Mock`-зависимости. |
| `@Autowired` | В Spring-тестах получает настоящие bean из поднятого тестового контекста, например repository или `ApplicationContext`. |

Mockito-аннотации не создают Spring beans: это тестовые подмены, их заполняет Mockito. `@Autowired` наоборот получает настоящий тестовый bean из Spring.
