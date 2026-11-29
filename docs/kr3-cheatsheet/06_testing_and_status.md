# 6. Проверки, тесты и что осталось

## Что говорит материал темы 04.10

Лекция разводит уровни проверки: сервисные unit-тесты, MVC-тесты HTTP-контракта, JPA-тесты запросов и интеграционные тесты с PostgreSQL. Один успешный запуск приложения не доказывает правильность всех веток.

| Уровень | Что запускается | Что проверяем |
|---|---|---|
| Unit, JUnit + Mockito | Один класс; repository/service подменяются mock-объектами | Бизнес-правила, правильные и ошибочные сценарии |
| `@WebMvcTest` + `MockMvc` | MVC-слой без настоящего HTTP-сервера; сервис заменяется mock | URL, HTTP-метод, JSON, статусы, валидация, 404/401/403 |
| `@DataJpaTest` | JPA-срез и тестовая БД | Entity mapping, repository query, ограничения, сохранение |
| `@SpringBootTest` | Полный Spring-контекст; можно поднять сервер на случайном порту | Взаимодействие слоев вместе |
| PostgreSQL + Testcontainers | Настоящий PostgreSQL в тестовом контейнере | SQL-совместимость, миграции, специфичное поведение PostgreSQL |

`@Test` помечает проверку; `@BeforeEach` создает подготовку для каждого теста; `@Mock`/`@MockitoBean` подменяет зависимость; `when(...).thenReturn(...)` задает результат mock; `verify(...)` проверяет, что метод был вызван; `assertEquals`/`assertThrows` проверяют результат/ошибку.

## Скелет unit-теста бизнес-правила

```java
@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {
    @Mock RegistrationRepository registrations;
    @Mock TournamentRepository tournaments;
    @InjectMocks RegistrationService service;

    @Test
    void duplicateActiveRegistrationIsRejected() {
        // Arrange: подготовить пользователя/турнир и результат mock-репозитория.
        // Act: вызвать service.create(...).
        // Assert: проверить ожидаемое исключение.
    }
}
```

Это только форма: настоящий `RegistrationService` имеет больше зависимостей, поэтому конструктор/моки надо сверить с его текущим кодом. Названия теста описывают ожидаемое поведение, а не техническую строку кода.

## Скелет проверки HTTP-контракта

```java
@WebMvcTest(RegistrationController.class)
class RegistrationControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RegistrationService service;

    @Test
    void unknownRegistrationReturns404() throws Exception {
        // when(service.findByPublicId(id)).thenThrow(...)
        // mvc.perform(get("/api/registrations/{id}", id))
        //     .andExpect(status().isNotFound());
    }
}
```

`MockMvc` выполняет тестовый запрос внутри MVC без запуска отдельного сетевого сервера. Для защищенных маршрутов надо подключить или осознанно настроить Security теста, иначе проверяется не тот HTTP-контракт.

## Скелет проверки repository

```java
@DataJpaTest
class RegistrationRepositoryTest {
    @Autowired RegistrationRepository repository;

    @Test
    void savesRegistration() {
        // entity = ...
        // saved = repository.saveAndFlush(entity)
        // assertNotNull(saved.getId())
    }
}
```

Для теста запросов нужны связанные пользователь и турнир, удовлетворяющие внешним ключам. В production используется PostgreSQL и Flyway; тестовая БД должна учитывать важные особенности PostgreSQL, если тест проверяет ее SQL.

## Тесты, добавленные в проект

Выполнено `mvn test` в Java 21 Maven-контейнере: **5 тестов, 0 ошибок, 0 падений**.

| Файл | Что проверяет | Тип |
|---|---|---|
| `ApplicationContextSmokeTest` | Spring-контекст поднимается, `RegistrationService` создаётся | Контекстный smoke-тест |
| `TournamentServiceTest` | Турнир с некорректным диапазоном дат отклоняется; репозитории не вызываются | Unit-тест сервиса с Mockito |
| `RegistrationRepositorySearchTest` | Поиск заявки по имени, статусу, архивности и рейтинговому допуску, включая страницу результатов | `@DataJpaTest` на H2 в PostgreSQL mode |
| `PasswordSecurityTest` | Политика не принимает короткий пароль; BCrypt-хеш можно проверить исходным паролем | Unit-тест безопасности |

Dockerfile выполняет `mvn package`, поэтому тесты запускаются при сборке backend-образа. Тестовый профиль `application-test.yml` использует отдельную временную H2-БД, отключает Flyway и не подключается к рабочему PostgreSQL. Покрытие пока базовое: MVC-ответы и интеграционные сценарии на настоящем PostgreSQL отдельно не проверялись.

## Честный статус проекта

Тесты проверяют выбранные важные части, но не каждую ветку приложения. При расширении функциональности стоит добавлять проверки для новых бизнес-правил, HTTP-ошибок и SQL-запросов. Успешная сборка сама по себе не доказывает правильность всех пользовательских сценариев.

## Минимальный список того, что спросить себя на защите

1. Почему контроллер не должен содержать SQL и бизнес-правила?
2. Чем DTO отличается от JPA entity?
3. Что именно проверяет `@Transactional`, и где проходит граница транзакции?
4. Как Hibernate узнает, какую таблицу/колонку соответствует полю entity?
5. Чем `@PathVariable` отличается от `@RequestParam` и `@RequestBody`?
6. Что происходит с запросом после `chain.doFilter()`?
7. Чем authentication отличается от authorization; когда будет 401, а когда 403?
8. Почему JWT сам по себе не отменяет серверную refresh-сессию?
9. Почему кнопка, скрытая в React, не защищает endpoint?
10. Чем отличаются unit, MVC, JPA и интеграционные тесты?
