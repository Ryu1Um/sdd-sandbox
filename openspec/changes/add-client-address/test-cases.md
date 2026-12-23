# Тест-кейсы: адрес клиента

Источники: сценарии из `specs/client-management/spec.md` и таблица ручек из `design.md`.
Автотесты: `src/test/java/com/example/sandbox/client/ClientApiTest.java`, запуск `gradle test` на JDK 25.

Общие условия для всех тест-кейсов:

- перед каждым тестом таблица клиентов пуста;
- адрес А: «г. Москва, ул. Ленина, 1», адрес Б: «г. Казань, ул. Баумана, 5»;
- «корректные данные»: имя, уникальный email и телефон, проходящие проверку;
- в негативных тест-кейсах некорректен только адрес, чтобы ответ 400 был вызван именно им.

## Тест-кейсы по сценариям

### Сохранение адреса при создании клиента

#### TC-01. Создание клиента с адресом
- **Предусловия:** нет.
- **Шаги:** 1) отправить `POST /api/clients` с корректными данными и адресом А; 2) отправить `GET` по адресу из заголовка `Location`.
- **Ожидаемый результат:** 1) 201, `address` равен А; 2) 200, `address` равен А.
- **Автотест:** `createsClientWithAddress`

#### TC-02. Одинаковый адрес у разных клиентов
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** отправить `POST /api/clients` с другим email и адресом А.
- **Ожидаемый результат:** 201, в базе два клиента.
- **Автотест:** `allowsSameAddressForDifferentClients`

### Замена адреса при обновлении клиента

#### TC-03. Обновление адреса
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** 1) отправить `PUT /api/clients/{id}` с корректными данными и адресом Б; 2) отправить `GET /api/clients/{id}`.
- **Ожидаемый результат:** 1) 200, `address` равен Б; 2) 200, `address` равен Б.
- **Автотест:** `updatesAddress`

### Адрес в ответах на чтение

#### TC-04. Получение клиента по идентификатору
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** отправить `GET /api/clients/{id}`.
- **Ожидаемый результат:** 200, `address` равен А.
- **Автотест:** `returnsAddressWhenReadingClient`

#### TC-05. Получение списка клиентов
- **Предусловия:** существуют два клиента: первый с адресом А, второй с адресом Б.
- **Шаги:** отправить `GET /api/clients`.
- **Ожидаемый результат:** 200, в списке два элемента, у первого клиента адрес А, у второго адрес Б.
- **Автотест:** `returnsOwnAddressForEachClientInList`

### Обязательность адреса

#### TC-06. Создание без адреса
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными без поля `address`.
- **Ожидаемый результат:** 400, клиент не создан.
- **Автотест:** `rejectsCreateWithoutAddress`

#### TC-07. Создание с адресом null
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными и `"address": null`.
- **Ожидаемый результат:** 400, клиент не создан.
- **Автотест:** `rejectsCreateWithNullAddress`

#### TC-08. Создание с пустым адресом
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными и `"address": ""`.
- **Ожидаемый результат:** 400, клиент не создан.
- **Автотест:** `rejectsCreateWithEmptyAddress`

#### TC-09. Создание с адресом из пробелов
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными и адресом из трёх пробелов.
- **Ожидаемый результат:** 400, клиент не создан.
- **Автотест:** `rejectsCreateWithBlankAddress`

#### TC-10. Обновление без адреса
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** отправить `PUT /api/clients/{id}` с новыми корректными именем, email и телефоном без поля `address`.
- **Ожидаемый результат:** 400, все поля клиента в базе прежние.
- **Автотест:** `rejectsUpdateWithoutAddress`

### Максимальная длина адреса

#### TC-11. Адрес предельной длины
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными и адресом ровно из 500 символов.
- **Ожидаемый результат:** 201, адрес в ответе и в базе совпадает с переданным.
- **Автотест:** `acceptsAddressOfMaxLength`

#### TC-12. Создание со слишком длинным адресом
- **Предусловия:** нет.
- **Шаги:** отправить `POST /api/clients` с корректными данными и адресом из 501 символа.
- **Ожидаемый результат:** 400, клиент не создан.
- **Автотест:** `rejectsCreateWithTooLongAddress`

#### TC-13. Обновление со слишком длинным адресом
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** отправить `PUT /api/clients/{id}` с новыми корректными данными и адресом из 501 символа.
- **Ожидаемый результат:** 400, все поля клиента в базе прежние.
- **Автотест:** `rejectsUpdateWithTooLongAddress`

## Дополнительные тест-кейсы

Отдельных сценариев для них в спецификации нет. TC-14 следует из текста требования «Обязательность адреса», TC-15 из примечания под таблицей в `design.md`.

#### TC-14. Обновление с адресом null, пустым или из пробелов
- **Предусловия:** существует клиент с адресом А.
- **Шаги:** отправить `PUT /api/clients/{id}` с новыми корректными данными и адресом `null`; повторить с пустой строкой и с тремя пробелами.
- **Ожидаемый результат:** каждый раз 400, все поля клиента в базе прежние.
- **Автотест:** `rejectsUpdateWithEmptyAddress` (3 набора данных)

#### TC-15. Некорректный адрес для несуществующего клиента
- **Предусловия:** клиента с идентификатором 999999 нет.
- **Шаги:** отправить `PUT /api/clients/999999` с пустым адресом.
- **Ожидаемый результат:** 400, а не 404.
- **Автотест:** `validatesAddressBeforeLookingUpClient`

## Покрытие ручек

Каждый код ответа из таблицы в `design.md`:

| Ручка | Код | Автотесты |
|---|---|---|
| `GET /api/clients` | 200 | `returnsOwnAddressForEachClientInList`, `readsClients` |
| `GET /api/clients/{id}` | 200 | `returnsAddressWhenReadingClient`, `readsClients` |
| `GET /api/clients/{id}` | 404 | `returnsNotFoundForUnknownClient` |
| `POST /api/clients` | 201 | `createsClientWithAddress`, `allowsSameAddressForDifferentClients`, `acceptsAddressOfMaxLength`, `createsClient` |
| `POST /api/clients` | 400 | `rejectsCreateWithoutAddress`, `rejectsCreateWithNullAddress`, `rejectsCreateWithEmptyAddress`, `rejectsCreateWithBlankAddress`, `rejectsCreateWithTooLongAddress`, `rejectsInvalidRequest` |
| `POST /api/clients` | 409 | `rejectsDuplicateEmailOnCreateAndUpdate` |
| `PUT /api/clients/{id}` | 200 | `updatesAddress`, `updatesClient` |
| `PUT /api/clients/{id}` | 400 | `rejectsUpdateWithoutAddress`, `rejectsUpdateWithEmptyAddress`, `rejectsUpdateWithTooLongAddress`, `validatesAddressBeforeLookingUpClient` |
| `PUT /api/clients/{id}` | 404 | `returnsNotFoundForUnknownClient` |
| `PUT /api/clients/{id}` | 409 | `rejectsDuplicateEmailOnCreateAndUpdate` |
| `DELETE /api/clients/{id}` | 204, тело пустое | `deletesClient` |
| `DELETE /api/clients/{id}` | 404 | `returnsNotFoundForUnknownClient` |
