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

## Перечень для защиты на конкретных файлах

- `ChessClubBackendApplication.java`: `@SpringBootApplication`.
- `controller/*.java`: `@RestController`, `@RequestMapping`, HTTP-маппинги, `@PathVariable`, `@RequestParam`, `@RequestBody`, `@AuthenticationPrincipal`.
- `service/*.java`: `@Service`, `@Transactional`.
- `repository/*.java`: Spring Data repository интерфейсы, `@Query`, `@Param` там, где запрос задан вручную.
- `domain/*Entity.java`: `@Entity`, JPA-отображение и связи.
- `dto/*Request.java`: `@NotNull`, `@NotBlank`, `@Size`, `@Min`, `@Max`, `@Email`.
- `ApiExceptionHandler.java`: `@RestControllerAdvice`, `@ExceptionHandler`.
- `SecurityConfig.java`: `@Configuration`, `@Bean`, которые строят `SecurityFilterChain`.
