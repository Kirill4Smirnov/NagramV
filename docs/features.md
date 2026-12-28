# Как добавить функцию

Начните с [ветки, на которой собрана нужная версия](build.md#исходный-код). Например, для компактного отображения дат создайте отдельную ветку.

```sh
git switch -c feature/compact-dates
```

## Где разместить код

В Nagram V форматирование номера сборки разделено между двумя модулями. [AndroidUtil.getVersionText](../TMessagesProj/src/main/java/tw/nekomimi/nekogram/utils/AndroidUtil.java) получает версию, архитектуру и флаг логирования. [BuildLabel.format](../features/src/main/java/dev/nagramv/features/about/BuildLabel.java) собирает из них строку. [Тест](../features/src/test/java/dev/nagramv/features/about/BuildLabelTest.java) проверяет, когда в ней должен появляться хеш коммита.

Для компактных дат подойдёт такое же разделение.

- В `:features` добавьте форматирование в пакет `dev.nagramv.features.dates`. Передавайте в метод дату сообщения, текущее время и часовой пояс. Тогда переход через полночь можно проверить обычным тестом на JVM.
- В `:TMessagesProj` получите данные сообщения и настройку пользователя. Вызовите форматирование там, где экран заполняет поле даты. Если нужен отдельный Android-класс, его можно разместить в `TMessagesProj/src/main/java/dev/nagramv/dates/`.

Модуль `:features` не зависит от Android и классов Telegram. Если меняется только разметка экрана, достаточно правки в `:TMessagesProj`.

## Если нужен переключатель

Сначала решите, будет ли настройка общей для приложения или отдельной для каждого аккаунта. Примеры хранения настроек есть в [NaConfig](../TMessagesProj/src/main/kotlin/xyz/nextalone/nagram/NaConfig.kt), а добавления строки на экран — в [NekoGeneralSettingsActivity](../TMessagesProj/src/main/java/tw/nekomimi/nekogram/settings/NekoGeneralSettingsActivity.java).

Для новых строк можно создать `TMessagesProj/src/main/res/values/strings_nagramv.xml`. Переводы положите в одноимённые файлы в каталогах локалей, например `values-ru-rRU`.

## Проверка

Тесты форматирования разместите в `features/src/test/java/dev/nagramv/features/dates/` и запустите из корня проекта.

```sh
./gradlew -p features test
```

В [тестовом APK](build.md#тестовый-apk) проверьте даты по обе стороны полуночи. Выключите настройку и сравните результат с исходным экраном. После перезапуска приложения и смены аккаунта убедитесь, что выбор сохранился там, где вы ожидали.
