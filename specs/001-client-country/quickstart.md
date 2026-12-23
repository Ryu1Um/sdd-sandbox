# Quickstart: проверка страны клиента

## Условия

Нужен JDK 25, и `JAVA_HOME` должен указывать на него: с более старым JDK сборка падает с ошибкой
`invalid source release: 25`.

## Автотесты

```powershell
.\gradlew.bat test
```

Ожидается: проходят неизменённый `ClientApiTest` и новый `ClientCountryApiTest`. Список сценариев
есть в [plan.md](./plan.md).

## Ручная проверка

Запустите `SandboxApplication` из IDE или командой `.\gradlew.bat bootRun`, затем откройте
`http://localhost:8080/swagger-ui.html` и выполните по порядку:

1. `POST` с `"country": "RU"`: 201, в ответе `RU`.
2. `PUT` этого клиента без `country`: 200, страна осталась `RU`.
3. `PUT` с `"country": null`: 200, страна `null`.
4. `PUT` с `"country": "ZZ"`: 400, данные прежние.

Полная таблица ответов: [contracts/clients-api.md](./contracts/clients-api.md).
