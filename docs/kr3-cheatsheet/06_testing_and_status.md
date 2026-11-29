# 6. Тесты: что написано и как они работают

В проекте есть **5 автоматических проверок в 4 тестовых классах**. Это начальный набор: он проверяет несколько важных границ, но не каждую кнопку и не каждый endpoint.

## Как запустить

Из папки `backend`:

```bash
mvn test
```

При запуске Docker-сборки backend выполняется `mvn package`; эта команда включает тестовую фазу Maven. Поэтому если тест падает, образ backend не должен собраться.

Maven Surefire находит классы/методы с JUnit `@Test`, запускает их и завершает сборку с ошибкой, если тест упал. Итоговая строка вида `Tests run: 5, Failures: 0, Errors: 0` означает: пять методов тестов выполнено, ожидаемых проверок с неверным результатом нет и необработанных ошибок теста нет.

## Шаблон любого теста: Arrange → Act → Assert

1. **Arrange** — подготовь входные данные и зависимости.
2. **Act** — выполни ровно действие, которое проверяешь.
3. **Assert** — сравни реальный результат с ожидаемым.

Тест не должен лишь «запустить класс». Он должен закончиться утверждением: например, «этот запрос вернул одну заявку» или «короткий пароль получил ошибку валидации».

## Тест 1: Spring-контекст стартует

Файл: `backend/src/test/java/ru/mirea/chessclub/ApplicationContextSmokeTest.java`.

```java
@SpringBootTest
@ActiveProfiles("test")
class ApplicationContextSmokeTest {
    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void springContextStartsWithRegistrationService() {
        assertNotNull(applicationContext.getBean(RegistrationService.class));
    }
}
```

- `@SpringBootTest` просит Spring Boot собрать настоящий `ApplicationContext` приложения. Если обязательный bean не может создаться или конфигурация сломана, тест упадёт до assertion.
- `@ActiveProfiles("test")` включает `backend/src/test/resources/application-test.yml`.
- В профиле тестов настроена отдельная in-memory БД H2; Flyway отключён, схему для этого тестового контекста создаёт Hibernate. Рабочую базу проект не трогает.
- `@Autowired ApplicationContext` получает сам Spring-контейнер.
- **Act:** тест просит контейнер найти `RegistrationService` по типу.
- **Assert:** `assertNotNull` проверяет, что сервис зарегистрирован как bean и контекст поднялся.

Это smoke-тест: он доказывает, что большой набор конфигурации хотя бы стартует. Он не вызывает endpoint и не проверяет создание заявки.

## Тест 2: сервис отвергает турнир с неправильными датами

Файл: `backend/src/test/java/ru/mirea/chessclub/service/TournamentServiceTest.java`.

```java
@ExtendWith(MockitoExtension.class)
class TournamentServiceTest {
    @Mock TournamentRepository tournamentRepository;
    @Mock AuditEventService auditEventService;
    @InjectMocks TournamentService tournamentService;

    @Test
    void createRejectsEndDateBeforeStartDate() {
        // Создаём запрос, где конец раньше начала.
        // Вызываем tournamentService.create(...).
        // Проверяем BAD_REQUEST и отсутствие вызовов репозитория/аудита.
    }
}
```

Что реально происходит в тесте:

1. `@ExtendWith(MockitoExtension.class)` подключает Mockito к JUnit.
2. `@Mock` создаёт заглушки `TournamentRepository` и `AuditEventService`. Они не подключаются к настоящей БД.
3. `@InjectMocks` создаёт `TournamentService` и передаёт заглушки в его конструктор.
4. **Arrange:** создаётся `TournamentRequest`, где `startDate = 10 мая`, а `endDate = 9 мая`.
5. **Act:** `assertThrows(...)` запускает `tournamentService.create(request, null)` и ловит ожидаемый `ResponseStatusException`.
6. **Assert:** `assertEquals(BAD_REQUEST, exception.getStatusCode())` проверяет HTTP-смысл ошибки; `verifyNoInteractions(...)` проверяет, что сервис отклонил вход до записи турнира и до записи аудита.

Почему `actor` здесь `null` безопасен: ошибка дат должна сработать раньше, чем код дойдёт до записи аудита. Если сервис внезапно попытается сохранить аудит, тест это обнаружит.

Это **unit-тест**: тестируем один сервис, внешние зависимости заменены Mockito-заглушками. Он не запускает Spring и PostgreSQL.

## Тест 3: поиск заявок через JPA

Файл: `backend/src/test/java/ru/mirea/chessclub/repository/RegistrationRepositorySearchTest.java`.

Это `@DataJpaTest`: Spring поднимает JPA и репозитории без всего web-приложения. Тест использует H2 в режиме совместимости с PostgreSQL, а не реальный PostgreSQL.

Пошагово:

1. `@Autowired` получает три настоящих Spring Data repository beans: пользователей, турниров и заявок.
2. **Arrange:** сохраняется тестовый игрок Иван с рейтингом 1450.
3. Сохраняется турнир `Открытый блиц` с датой в будущем и открытой регистрацией.
4. Создаётся и сохраняется заявка игрока на турнир.
5. `saveAndFlush(...)` не только просит сохранить объект, но и принудительно отправляет ожидающий SQL в H2 до следующего запроса. Так запись точно уже доступна поиску и видны ограничения внешних ключей.
6. Создаётся `PageRequest`: страница 0 (первая), размер 10, сортировка по `registeredAt` по убыванию.
7. **Act:** вызывается реальный `RegistrationRepository.search(...)` с фильтром `PENDING`, `archived=false`, `ratingEligible=true`, поиском `иван`.
8. **Assert:** `getTotalElements()` равен 1, имя игрока в результате — `Иван Петров`.
9. Второй запрос передаёт `search=""`, то есть пустую строку без текстового поиска. Assertion снова ожидает одну заявку. Это регрессионная проверка исправления, которое требовало от PostgreSQL получить строку, а не нетипизированный `null`.

У `@DataJpaTest` транзакционный тестовый контекст обычно откатывает тестовые изменения после метода, так что Иван и турнир не добавляются в рабочую базу.

## Тесты 4 и 5: правило пароля и BCrypt

Файл: `backend/src/test/java/ru/mirea/chessclub/security/PasswordSecurityTest.java`. Это два метода `@Test`, поэтому класс даёт две проверки.

### Тест 4 — Bean Validation

1. **Arrange:** `Validation.buildDefaultValidatorFactory()` вручную создаёт стандартный Jakarta Validator; `factory.getValidator()` получает объект для проверки DTO.
2. Создаётся `ChangePasswordRequest` с новым паролем из 8 символов и другой запрос с допустимой длиной 12+.
3. **Act:** вызывается `validator.validate(request)`. Результат — множество `ConstraintViolation`; пустое множество значит, что ограничения прошли.
4. **Assert:** для короткого пароля `assertFalse(...isEmpty())` подтверждает ошибку; для допустимого `assertTrue(...isEmpty())` подтверждает, что длина подходит.
5. `try-with-resources` закрывает `ValidatorFactory` после теста.

Этот тест проверяет ограничения DTO напрямую. Он не посылает HTTP-запрос и не проверяет экран смены пароля.

### Тест 5 — пароль не хранится открытым текстом

1. **Arrange:** создаётся `BCryptPasswordEncoder` и пароль `ChessClub2027!`.
2. **Act:** `encoder.encode(rawPassword)` создаёт BCrypt-хеш с солью.
3. **Assert:** `assertNotEquals(rawPassword, passwordHash)` проверяет, что результат не равен открытому паролю; `encoder.matches(rawPassword, passwordHash)` должен вернуть `true`.

BCrypt-хеш нельзя расшифровать назад в пароль. При проверке encoder применяет алгоритм к введённому паролю и сравнивает его с хешем.

## Что означают assertion-методы в этих тестах

| Метод | Простыми словами |
|---|---|
| `assertNotNull(value)` | Результат должен существовать, не быть `null`. |
| `assertEquals(expected, actual)` | Полученное значение должно совпасть с ожидаемым. |
| `assertThrows(Type.class, action)` | Действие обязано выбросить указанное исключение; возвращает пойманное исключение, чтобы проверить статус/сообщение. |
| `assertFalse(condition)` / `assertTrue(condition)` | Проверяет, что условие ложно/истинно. |
| `assertNotEquals(a, b)` | Значения должны различаться. |
| `verifyNoInteractions(mock...)` | Mockito проверяет, что сервис вообще не вызывал указанные заглушки. |

Если assertion неверен, JUnit помечает тест failed. Если код вместо ожидаемого ответа выбросил неожиданную ошибку, тест будет error.

## Используемые тестовые аннотации

- `@Test` — метод проверяется JUnit.
- `@SpringBootTest` — полный Spring context для smoke-проверки.
- `@DataJpaTest` — слой JPA/repository и тестовая БД.
- `@ActiveProfiles("test")` — подхватывается тестовая конфигурация.
- `@Autowired` — настоящая зависимость из Spring-контекста внедряется в тест.
- `@ExtendWith(MockitoExtension.class)` — включает Mockito в JUnit.
- `@Mock` — создаёт фальшивую зависимость.
- `@InjectMocks` — создаёт тестируемый класс с этими фальшивыми зависимостями.

`@WebMvcTest`, `MockMvc` и Testcontainers описаны в лекционной классификации, но **в наших четырёх классах тестов сейчас не применяются**. Поэтому нельзя говорить, что проект автоматизированно проверяет все HTTP-коды или запускает PostgreSQL в тест-контейнере.

## Что эти 5 тестов не доказывают

- Что React-кнопки и все пользовательские пути безошибочны.
- Что каждый endpoint возвращает нужный JSON/status и корректно применяет Spring Security.
- Что SQL одинаково работает на H2 и PostgreSQL: режим PostgreSQL в H2 полезен, но не является настоящим PostgreSQL.
- Что все бизнес-правила заявок, турниров и ролей покрыты тестами.

Зато тесты дают конкретные гарантии: Spring-контекст собирается; один важный бизнес-запрет работает; один реальный repository-фильтр работает; парольные ограничения и BCrypt-проверка работают.
