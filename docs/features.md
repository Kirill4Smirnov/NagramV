# Добавление функции

В проекте есть рабочий пример — строка версии в настройках. [AndroidUtil.getVersionText](../TMessagesProj/src/main/java/tw/nekomimi/nekogram/utils/AndroidUtil.java) читает данные Android и BuildConfig. [BuildLabel](../features/src/main/java/dev/nagramv/features/about/BuildLabel.java) формирует строку. [Тесты](../features/src/test/java/dev/nagramv/features/about/BuildLabelTest.java) проверяют поведение релизной и диагностической сборок.

1. Создай ветку от `main`, например `git switch -c feature/compact-dates`.
2. Для логики без Android заведи пакет `dev.nagramv.features.<имя>` в `features/src/main/java`. Передавай только нужные значения. Тесты положи в соответствующий пакет `features/src/test/java`. Запускай через `./gradlew -p features test`.
3. Для кода, который работает с Android, `TLRPC`, аккаунтом или UI, используй `TMessagesProj/src/main/java/dev/nagramv/<имя>/`. Обращение к этой логике из существующего экрана оставь коротким. Если фича целиком состоит из UI, её можно реализовать в этом пакете без отдельного JVM-класса.
4. Для новой настройки посмотри [NaConfig](../TMessagesProj/src/main/kotlin/xyz/nextalone/nagram/NaConfig.kt) и [NekoGeneralSettingsActivity](../TMessagesProj/src/main/java/tw/nekomimi/nekogram/settings/NekoGeneralSettingsActivity.java). Заранее выбери, будет ли она общей для приложения или привязанной к аккаунту. Для строк используй отдельный `values/strings_nagramv.xml` и одноимённые файлы в каталогах переводов.
5. Проверь включённое и выключенное состояние, перезапуск и переключение аккаунтов. Собери приложение и проверь, что при выключенной функции сохранилось поведение исходного экрана.

Направление зависимости одно — `:TMessagesProj` использует `:features`. Для простого форматирования или фильтрации достаточно обычного метода. При переносе Telegram потребуется перепроверить место вызова и допущения, которые оно делает о данных клиента.
