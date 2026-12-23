# Implementation Plan: Страна клиента

**Branch**: `docs/constitution` | **Date**: 2026-12-23 | **Spec**: [spec.md](./spec.md)

## Summary

К клиенту добавляется необязательная страна (код ISO 3166-1 alpha-2). Она принимается при создании и
обновлении и возвращается во всех ответах с данными клиента. Главная сложность в обновлении:
отсутствие поля сохраняет страну, а явный `null` очищает её. Для этого поле запроса имеет тип
`Optional<String>` с локальным десериализатором, который различает эти случаи (см.
[research.md](./research.md), решение 1).

## Technical Context

**Language/Version**: Java 25

**Primary Dependencies**: Spring Boot 4.0.3 (Web MVC, Validation, Data JPA), Jackson 3, MapStruct
1.6.3, Lombok, springdoc 3.0.2. Новых зависимостей нет.

**Storage**: H2 в памяти, схему создаёт Hibernate (`create-drop`), миграций нет

**Testing**: JUnit 5, Spring Boot Test, MockMvc

**Target Platform**: JVM 25

**Project Type**: web-service

**Performance Goals**: не заданы. Проверка кода выполняется поиском в наборе в памяти.

**Constraints**: обратная совместимость HTTP API

**Scale/Scope**: одна сущность, одно новое поле, пять существующих операций

## Constitution Check

*GATE: пройден с одним обоснованным отступлением от принципа II, см. Complexity Tracking.*

| Требование | Статус | Как выполняется |
|---|---|---|
| I. Спецификация раньше кода | PASS | `spec.md` готова, код не менялся |
| II. Обратная совместимость API | PASS с отступлением | Поле запроса необязательное, поле ответа новое. Коды ответов и правила прежних полей не меняются. Запрос без страны её не стирает. Отступление: запрос с некорректным `country`, которое раньше игнорировалось, теперь получает 400 |
| III. Автотест на каждый сценарий | PASS | Все 14 сценариев сопоставлены с тестами ниже, проверка через MockMvc |
| Стек не расширяется | PASS | Новых зависимостей нет |
| Отдельные типы запроса и ответа | PASS | Меняются `ClientRequest` и `ClientResponse`, сущность наружу не отдаётся |

## Project Structure

### Documentation (this feature)

```text
specs/001-client-country/
├── plan.md
├── spec.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/
│   └── clients-api.md
├── checklists/
│   └── requirements.md
└── tasks.md             # создаёт /speckit-tasks
```

### Source Code (repository root)

```text
src/main/java/com/example/sandbox/client/
├── Client.java                           # + country
├── ClientRequest.java                    # + country (Optional, проверка, десериализатор)
├── ClientResponse.java                   # + country
├── ClientMapper.java                     # правило «нет поля → не менять»
├── CountryCode.java                      # новый: аннотация проверки
├── CountryCodeValidator.java             # новый: проверка по списку ISO
└── PresenceAwareStringDeserializer.java  # новый: отличает отсутствие поля от null

src/test/java/com/example/sandbox/client/
├── ClientApiTest.java                    # без изменений, проверяет совместимость
└── ClientCountryApiTest.java             # новый: 14 сценариев
```

**Structure Decision**: всё остаётся в существующем пакете `client`. `ClientController`,
`ClientService`, `ClientRepository` и `ClientExceptionHandler` не меняются.

## Покрытие сценариев тестами

Все тесты находятся в `ClientCountryApiTest`.

| Сценарий | Тест |
|---|---|
| US1-1 создание без страны | `createsClientWithoutCountry` |
| US1-2 обновление без поля сохраняет страну | `keepsCountryWhenUpdateOmitsIt` |
| US1-3 обновление без поля, страны не было | `keepsCountryEmptyWhenUpdateOmitsIt` |
| US2-1 создание со страной | `createsClientWithCountry` |
| US2-2 чтение по идентификатору | `readsClientCountryById` |
| US2-3 список | `readsCountryInList` |
| US3-1 замена страны | `changesCountry` |
| US3-2 страна указана впервые | `setsCountryOnUpdate` |
| US3-3 очистка через `null` | `clearsCountryOnExplicitNull` |
| US4-1 некорректная страна при создании | `rejectsInvalidCountryOnCreate` (параметризованный, 8 значений) |
| US4-2 некорректная страна при обновлении | `rejectsInvalidCountryOnUpdate` (параметризованный, 8 значений) |
| US4-3 страна передана не строкой | `rejectsNonStringCountry` (параметризованный, 4 значения) |
| US4-4 некорректная страна и неизвестный клиент | `rejectsInvalidCountryBeforeLookingForClient` |
| US4-5 некорректная страна и занятый email | `rejectsInvalidCountryBeforeCheckingEmail` |

Пограничные случаи: явный `null` при создании проверяет `createsClientWithNullCountry`, обновление
несуществующего клиента со страной проверяет `returnsNotFoundWhenUpdatingUnknownClientWithCountry`.

## Complexity Tracking

| Отступление | Почему нужно | Почему отвергнуты более простые варианты |
|---|---|---|
| Принцип II: запрос с некорректным `country` раньше принимался, потому что система игнорировала неизвестное поле, а теперь получает 400 | Страна должна проверяться при вводе (FR-004), иначе в данные попадут несуществующие коды. Поле не входило в контракт, поэтому совместимость гарантируется запросам, где есть только имя, email и телефон (FR-007). Решение заказчика от 2026-12-23 | Молча отбрасывать некорректную страну: клиент API не узнает об ошибке, а история US4 теряет смысл. Новая версия эндпоинта: вторая версия API ради поля, которого не было в контракте |

**Кого затрагивает**: только интеграции, которые уже присылали `country` со значением не из ISO 3166-1
alpha-2. Есть ли такие, не проверялось. Им нужно передавать корректный код или убрать поле.
