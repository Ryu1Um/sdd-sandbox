# Tasks: Страна клиента

**Input**: документы из `specs/001-client-country/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/clients-api.md, quickstart.md

**Tests**: обязательны (FR-008 и принцип III конституции).

- Задачи с тестами нельзя пропускать, откладывать или отмечать выполненными без запуска тестов.
- История завершена, только когда проходят все её тесты и неизменённый `ClientApiTest`.
- Отключать тест или ослаблять его проверки ради прохождения сборки нельзя.

**Organization**: задачи сгруппированы по пользовательским историям.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: можно выполнять параллельно (другие файлы, нет зависимости от незавершённых задач)
- **[Story]**: история из spec.md. В скобках у тестов указан сценарий: `US1-2` значит история 1, сценарий 2.

**Сокращения путей**:

- `MAIN` = `src/main/java/com/example/sandbox/client`
- `TEST` = `src/test/java/com/example/sandbox/client`

## Phase 1: Setup

**Purpose**: убедиться, что исходное состояние рабочее

- [X] T001 Запустить `gradlew test` на JDK 25 (`JAVA_HOME` должен указывать на него, см. `specs/001-client-country/quickstart.md`) и убедиться, что 7 тестов `TEST/ClientApiTest.java` проходят до изменений

---

## Phase 2: Foundational

**Purpose**: провести поле `country` через сущность, запрос и ответ. Без этого не компилируются тесты историй

- [X] T002 [P] Добавить поле `country` в `MAIN/Client.java`; ограничения колонки по `client.country` в `specs/001-client-country/data-model.md`
- [X] T003 [P] Добавить `String country` последним компонентом в `MAIN/ClientResponse.java`
- [X] T004 [P] Создать `MAIN/PresenceAwareStringDeserializer.java` (Jackson 3, пакет `tools.jackson`): отсутствие поля даёт `null`, явный `null` даёт `Optional.empty()`, строка даёт `Optional.of(...)`; см. решение 1 в `specs/001-client-country/research.md`
- [X] T005 Добавить `Optional<String> country` с `@JsonDeserialize(using = PresenceAwareStringDeserializer.class)` последним компонентом в `MAIN/ClientRequest.java` (зависит от T004)
- [X] T006 Добавить в `MAIN/ClientMapper.java` метод, раскрывающий `Optional<String>` в `String` (`null` и пустой `Optional` дают `null`) (зависит от T002, T003, T005)
- [X] T007 Создать каркас `TEST/ClientCountryApiTest.java` по образцу `ClientApiTest`: `@SpringBootTest`, `@AutoConfigureMockMvc`, очистка репозитория, создание клиента с заданной страной через репозиторий, сборка JSON в трёх вариантах (без поля, `null`, значение) (зависит от T002)

**Checkpoint**: проект компилируется, `ClientApiTest` проходит без изменений

---

## Phase 3: User Story 1 - Существующие интеграции продолжают работать (Priority: P1) 🎯 MVP

**Goal**: запросы прежнего формата работают как раньше и не стирают страну

**Independent Test**: создать и обновить клиента запросами без `country`; страна, заданная через репозиторий, сохраняется

### Tests for User Story 1

> До T009 тест `keepsCountryWhenUpdateOmitsIt` MUST падать. Остальные могут проходить сразу.

- [X] T008 [US1] Добавить в `TEST/ClientCountryApiTest.java` тесты `createsClientWithoutCountry` (US1-1), `keepsCountryWhenUpdateOmitsIt` (US1-2), `keepsCountryEmptyWhenUpdateOmitsIt` (US1-3); в US1-2 проверить также, что остальные поля обновились; запустить и убедиться, что `keepsCountryWhenUpdateOmitsIt` падает, потому что страна стёрта

### Implementation for User Story 1

- [X] T009 [US1] В `MAIN/ClientMapper.java` задать для `country` в методе `update` стратегию `NullValuePropertyMappingStrategy.IGNORE`; только для этого поля, чтобы телефон по-прежнему очищался (решение 3 в `specs/001-client-country/research.md`); запустить `ClientCountryApiTest` и `ClientApiTest`, все тесты проходят

**Checkpoint**: тесты US1 и `ClientApiTest` проходят

---

## Phase 4: User Story 2 - Указать и увидеть страну клиента (Priority: P1)

**Goal**: страна принимается при создании и видна во всех ответах

**Independent Test**: создать клиента со страной, прочитать его по идентификатору и в списке

> Поведение обеспечивает Phase 2, отдельной реализации нет. Если тест падает, исправлять нужно T002–T006.

- [X] T010 [US2] Добавить в `TEST/ClientCountryApiTest.java` тесты `createsClientWithCountry` (US2-1), `readsClientCountryById` (US2-2), `readsCountryInList` (US2-3, у клиента без страны поле присутствует и равно `null`) и пограничный `createsClientWithNullCountry`; запустить `ClientCountryApiTest`, все тесты проходят

**Checkpoint**: US1 и US2 работают

---

## Phase 5: User Story 3 - Изменить или очистить страну (Priority: P2)

**Goal**: страну можно заменить, задать впервые и очистить явным `null`

**Independent Test**: обновить клиента с одной страны на другую, затем очистить её

> Поведение обеспечивают Phase 2 и T009. Тесты подтверждают, что T009 не помешал очистке.

- [X] T011 [US3] Добавить в `TEST/ClientCountryApiTest.java` тесты `changesCountry` (US3-1, с повторным чтением), `setsCountryOnUpdate` (US3-2), `clearsCountryOnExplicitNull` (US3-3) и пограничный `returnsNotFoundWhenUpdatingUnknownClientWithCountry`; запустить `ClientCountryApiTest`, все тесты проходят

**Checkpoint**: US1–US3 работают

---

## Phase 6: User Story 4 - Защита от некорректной страны (Priority: P2)

**Goal**: некорректный код отклоняется с 400, данные не меняются

**Independent Test**: отправить создание и обновление с некорректными кодами и проверить, что данные прежние

### Tests for User Story 4

> До T014 оба теста MUST падать.

- [X] T012 [US4] Добавить в `TEST/ClientCountryApiTest.java` параметризованные тесты `rejectsInvalidCountryOnCreate` (US4-1, клиент не создан) и `rejectsInvalidCountryOnUpdate` (US4-2, все поля прежние) со значениями `ZZ`, `RUS`, `ru`, `Россия`, пустая строка, пробелы; запустить и убедиться, что оба теста падают

### Implementation for User Story 4

- [X] T013 [P] [US4] Создать аннотацию `MAIN/CountryCode.java` (`TYPE_USE`) и валидатор `MAIN/CountryCodeValidator.java` по списку `Locale.getISOCountries(IsoCountryCode.PART1_ALPHA2)`; `null` считается корректным; правило `client.country` в `specs/001-client-country/data-model.md`
- [X] T014 [US4] Заменить тип поля на `Optional<@CountryCode String>` в `MAIN/ClientRequest.java`; правило `client.country` в `specs/001-client-country/data-model.md` (зависит от T012, T013); запустить `ClientCountryApiTest` и `ClientApiTest`, все тесты проходят

### Уточнение требований (после `/speckit-clarify`)

> Поведение уже обеспечивает T014, поэтому тесты проходят сразу. Что они ловят ошибку, проверено
> прогоном на копии проекта без `@CountryCode`.

- [X] T017 [US4] Добавить в `TEST/ClientCountryApiTest.java` тесты `rejectsNonStringCountry` (US4-3), `rejectsInvalidCountryBeforeLookingForClient` (US4-4), `rejectsInvalidCountryBeforeCheckingEmail` (US4-5), а в тесты US4-1 и US4-2 добавить коды с пробелами по краям; запустить полный `gradlew test`, все тесты проходят

**Checkpoint**: все 14 сценариев покрыты и проходят

---

## Phase 7: Polish & Cross-Cutting Concerns

- [X] T015 Запустить полный `gradlew test`; убедиться, что все тесты проходят, а `TEST/ClientApiTest.java` не изменён (`git diff`)
- [X] T016 Выполнить ручную проверку из `specs/001-client-country/quickstart.md` и сверить ответы с `specs/001-client-country/contracts/clients-api.md`

---

## Dependencies & Execution Order

- **Phase 1 → Phase 2 → истории → Phase 7**. Phase 2 блокирует все истории.
- **US1, US2, US4** зависят только от Phase 2.
- **US3** проверяется после T009, иначе очистка не проверена вместе с правилом сохранения.
- Внутри истории сначала тест, затем реализация.
- T008, T010, T011, T012 и T017 меняют один файл, поэтому выполняются последовательно. То же для T005 и T014
  (`ClientRequest.java`), T006 и T009 (`ClientMapper.java`).

### Parallel Example

```text
Phase 2: T002 (Client.java), T003 (ClientResponse.java), T004 (PresenceAwareStringDeserializer.java)
US4:     T013 (CountryCode.java, CountryCodeValidator.java) параллельно с T012
```

## Implementation Strategy

1. **MVP**: Phase 1–3. Поле есть, прежние интеграции не ломаются.
2. Затем US2 и US3: в основном тесты, подтверждающие поведение.
3. Затем US4.

**Выпускать только вместе с US4**: до неё API принимает несуществующие коды вроде `ZZ`, а ужесточить проверку после
выпуска нельзя без новой версии эндпоинта (принцип II конституции).

## Phase 8: Convergence

- [X] T018 CRITICAL: описать и обосновать в `specs/001-client-country/plan.md` (Constitution Check и Complexity Tracking) отступление от принципа II: запрос с некорректным `country`, который раньше принимался, потому что поле игнорировалось, теперь получает 400; сослаться на FR-007 и решение заказчика от 2026-12-23, код не менять per Constitution II (contradicts)
