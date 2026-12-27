# Nagram V

Личный Android-клиент на основе [NagramX](https://github.com/risin42/NagramX/tree/2db685af00a4352c877ecf96474cbf0494284715). Стартовая версия — Telegram 12.10.0 (7031), слой API 229. Код и история NagramX сохранены. Новые версии [Telegram Android](https://github.com/TelegramMessenger/Telegram-Android) переносятся через обычный Git merge.

## Первые шаги

Открывай корень проекта в Android Studio. Для Git-команд нужен Git 2.43+ и Python 3.10+, для Gradle — JDK 21. На NixOS можно войти в окружение через `nix-shell`. В свежем клоне нужна история Git без ограничения глубины.

```sh
./scripts/telegram fetch
./scripts/telegram check
./scripts/telegram list
./scripts/telegram preview 62b56a07c
```

Последняя команда показывает конфликты при переходе на 12.10.1. Она сравнивает последний коммит с указанным SHA и не меняет рабочие файлы. После переноса релиза выбери следующий SHA из списка.

* [Как обновлять Telegram](docs/updating.md) — ветки, конфликты, подмодули и проверка перед слиянием.
* [Как добавить функцию](docs/features.md) — куда вынести логику и как подключить её к экрану.
* [Пример настройки](local.properties.example) — локальные параметры сборки.

## Быстрые проверки без Android SDK

```sh
python3 -m unittest discover -s scripts/tests -v
./gradlew -p features test
```

Обе команды запускаются и в [GitHub Actions](.github/workflows/checks.yml). Ручной запуск workflow дополнительно проверяет сборку arm64 с тестовыми значениями API. Публикации APK нет.

## Сборка для телефона

1. Установи Android SDK Platform 37.0, Build Tools 36.0.0, NDK 27.2.12479018 и CMake 3.31.6. Укажи SDK через `ANDROID_HOME` или `sdk.dir` в `local.properties`. На NixOS для этих пакетов есть `nix-shell --arg android true`. Он использует настройки nixpkgs для лицензии Android SDK и несвободных пакетов. Если используешь этот режим, оставь `sdk.dir` закомментированным.
2. Получи свои `api_id` и `api_hash` на [my.telegram.org](https://my.telegram.org/apps). Скопируй `local.properties.example` в `local.properties` или дополни файл, созданный Android Studio. Заполни `TELEGRAM_APP_ID` и `TELEGRAM_APP_HASH`. Можно передать их через одноимённые переменные окружения.
3. Для большинства современных телефонов подойдёт arm64. Для другого устройства уточни ABI командой `adb shell getprop ro.product.cpu.abi`.

```sh
git submodule update --init --recursive --depth=1 --jobs 4
NATIVE_TARGET=arm64-v8a ./gradlew :TMessagesProj:assembleDebug
```

APK появится в `TMessagesProj/build/outputs/apk/debug/`. Пакет `dev.nagramv.app` устанавливается рядом с NagramX. Для него потребуется отдельный вход. Не удаляй старое приложение ради проверки новой сборки.

Для постоянного использования задай свой `KEYSTORE_FILE` и параметры подписи из примера, затем собирай `:TMessagesProj:assembleRelease`. Сохрани резервную копию ключа. У debug и release один ID приложения и разные подписи. Для перехода между ними понадобится удалить установленную сборку Nagram V вместе с её локальными данными. Для обновлений одной линии используй один ключ и увеличивай `NAGRAMV_VERSION_CODE` в `gradle.properties`.

## Отличия от NagramX

* Обновления APK из канала NagramX отключены. Для установки новых сборок используй собственный APK.
* Google Maps использует локальный `GOOGLE_MAPS_API_KEY`. Для FCM нужен собственный `TMessagesProj/google-services.json` под пакет форка. Без него проверь фоновые уведомления или настрой UnifiedPush. Сбор Crashlytics и вход через passkeys выключены.
* В коде и интерфейсе остались ссылки на оригинальный проект. Свою версию сборки и номер базового Telegram можно увидеть в настройках.

Лицензия форка — [GPL-3.0](LICENSE). Благодарности [авторам NagramX и проектам, на которых он основан](https://github.com/risin42/NagramX#acknowledgments).
