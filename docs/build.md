# Сборка Nagram V

Если нужен готовый клиент, [скачайте релиз](https://github.com/Kirill4Smirnov/NagramV/releases/latest).

## Исходный код

Telegram 13.4.6 пока находится в отдельной ветке.

```sh
git clone --branch sync/telegram-4a0740dc2a41 https://github.com/Kirill4Smirnov/NagramV.git
cd NagramV
git submodule update --init --depth=1 --jobs 4
```

Остальные команды выполняйте из корня проекта. В Android Studio откройте этот же каталог.

## Инструменты

На NixOS выполните `nix-shell --arg android true`. В nixpkgs должны быть разрешены несвободные пакеты и принята лицензия Android SDK. Точный состав окружения задан в [shell.nix](../shell.nix).

Для ручной установки нужны Git 2.43+, JDK 21, Python 3 и Android SDK. Укажите путь к SDK в `ANDROID_HOME`. Установите те же пакеты, что и в [GitHub Actions](../.github/workflows/checks.yml).

| Пакет SDK | Версии |
| --- | --- |
| Platforms | 37.0 и 36 |
| Build Tools | 36.0.0 |
| NDK | 27.2.12479018 и 28.2.13676358 |
| CMake | 3.31.6 и 3.22.1 |

## Тесты без ключей

Для проверки скриптов и модуля `:features` достаточно Git, Python и JDK. На NixOS подойдёт обычный `nix-shell`.

```sh
python3 -m unittest discover -s scripts/tests -v
./gradlew -p features test
```

Для тестов приложения понадобятся также Android SDK и подмодули.

```sh
NATIVE_TARGET=arm64-v8a ./gradlew :TMessagesProj:testDebugUnitTest
```

## Данные приложения Telegram

Получите `api_id` и `api_hash` на [my.telegram.org/apps](https://my.telegram.org/apps). Создайте в корне проекта файл `.env` и подставьте свои значения без кавычек.

```dotenv
API_ID=<числовой идентификатор>
API_HASH=<32 шестнадцатеричных символа>
```

Gradle сначала ищет `TELEGRAM_APP_ID` и `TELEGRAM_APP_HASH` в [local.properties](../local.properties.example) и переменных окружения. К `.env` он обращается, только если оба значения пусты. При смене ключей проверьте, нет ли старых настроек в этих двух местах.

Файл `.env` исключён из Git. Оба значения можно извлечь из готового APK.

## Тестовый APK

```sh
NATIVE_TARGET=arm64-v8a ./gradlew --no-configuration-cache \
  -Dorg.gradle.jvmargs="-Xmx8G -Dfile.encoding=UTF-8" :TMessagesProj:assembleStaging
./scripts/verify-apk TMessagesProj/build/outputs/apk/staging/*.apk
```

APK лежит в `TMessagesProj/build/outputs/apk/staging/`. У тестовой сборки тот же пакет `dev.nagramv.app`, что у релиза, но другая подпись. Если на телефоне уже установлен релиз, используйте второе устройство или эмулятор ARM64.

## GitHub Actions

[Проверки](../.github/workflows/checks.yml) зависят от события и наличия [секретов репозитория](https://github.com/Kirill4Smirnov/NagramV/settings/secrets/actions).

| Событие | Что запускается |
| --- | --- |
| Любой push или pull request | Тесты скриптов и модуля `:features` |
| Push в `sync/telegram-*` | Дополнительно тесты Android и, при наличии обоих секретов, сборка `staging` |
| Ручной запуск без флага `release` | Тесты и сборка `staging` |
| Ручной запуск с флагом `release` | Тесты и сборка с ключом подписи из секретов GitHub |

В GitHub нужны `API_ID` и `API_HASH`. На шаге сборки workflow передаёт их Gradle как `TELEGRAM_APP_ID` и `TELEGRAM_APP_HASH`. Если задан только один секрет, задание Android завершится ошибкой. Для ручного запуска нужны оба.

Проверенный APK доступен в разделе **Artifacts** на странице [запуска](https://github.com/Kirill4Smirnov/NagramV/actions) в течение семи дней. Публикация обновлений в [F-Droid и GitHub Releases](fdroid.md) выполняется отдельно.

## Подпись и дополнительные сервисы

Для своей сборки `release` задайте `KEYSTORE_FILE`, `KEYSTORE_PASS`, `ALIAS_NAME` и `ALIAS_PASS` по [примеру](../local.properties.example). Сохраните резервную копию ключа для следующих обновлений.

```sh
NATIVE_TARGET=arm64-v8a ./gradlew --no-configuration-cache :TMessagesProj:assembleRelease
```

При ручном запуске с флагом `release` вместо пути к файлу используется секрет `KEYSTORE_BASE64` с содержимым хранилища ключей в Base64. Остальные три секрета называются так же, как локальные параметры. Запускайте сборку с подписью только на проверенном коде.

Для Google Maps задайте `GOOGLE_MAPS_API_KEY`. Для Firebase Cloud Messaging нужен файл `TMessagesProj/google-services.json` для вашего пакета и настройка уведомлений в Telegram API. В стандартной сборке отключены сбор отчётов Crashlytics и вход по ключу доступа.
