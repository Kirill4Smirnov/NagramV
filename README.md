# Nagram V

Клиент для Android на основе [NagramX](https://github.com/risin42/NagramX/tree/2db685af00a4352c877ecf96474cbf0494284715) и [Telegram 13.4.6](https://github.com/TelegramMessenger/Telegram-Android/commit/4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7) (7421, слой 237). Код адаптации NagramX к этой версии взят из [NagramXX](https://github.com/JArthur02/NagramXX/tree/33148e8d7754e57e8327becf4efd7d6e7ad10d91). [Подробности переноса](docs/updating.md).

## Установка через F-Droid

Для Android 8.1 и выше на arm64. Nagram V устанавливается рядом с NagramX. Сохрани старый клиент до проверки входа.

1. Открой **F-Droid → Настройки → Репозитории → +** и вставь ссылку целиком или отсканируй [QR-код](https://raw.githubusercontent.com/Kirill4Smirnov/NagramV/fdroid/repo/index.png).
2. Подтверди добавление, обнови список и найди **Nagram V**.
3. Установи клиент. Последующие версии с той же подписью будут доступны через этот источник.

```text
https://raw.githubusercontent.com/Kirill4Smirnov/NagramV/fdroid/repo?fingerprint=DB8F533B02A3C9315338C8A9BF3EFB34AE8DC053F10A3E7A9871CC26CC42C487
```

**Вход по номеру телефона** доступен по умолчанию с версии 13.4.6 (3). Введи номер, подтверди вход в Telegram и при необходимости введи пароль двухэтапной аутентификации. Вводить API-данные на телефоне не нужно. Если в предыдущей версии был выбран свой API, выбор сохраняется. Для сброса на экране ввода номера открой **⋮ → Выбрать API → Встроенный API Nagram V**.

Если установлена версия (2) из F-Droid, обнови её поверх существующей. Тот же подписанный APK доступен в [GitHub Releases](https://github.com/Kirill4Smirnov/NagramV/releases/latest).

**Переход со staging.** У тестовых APK из Actions и у первой локальной сборки другая подпись. Для перехода на F-Droid потребуется один раз удалить тестовую Nagram V. При этом исчезнут локальные данные приложения и секретные чаты. Сначала убедись, что сможешь войти снова. NagramX удалять не нужно.

Без Firebase используется встроенная служба уведомлений, в шторке может отображаться постоянное уведомление. В настройках можно выбрать UnifiedPush.

[Открыть каталог](https://github.com/Kirill4Smirnov/NagramV/tree/fdroid) · [Как выпускать обновления](docs/fdroid.md)

## Собрать свой APK

Нужны Git 2.43+, JDK 21 и Android SDK. Для приложения используются Platform 37.0, Build Tools 36.0.0, NDK 27.2.12479018 и CMake 3.31.6. Для включённой сборки Media3 также предусмотрены Platform 36, NDK 28.2.13676358 и CMake 3.22.1. На NixOS есть `nix-shell --arg android true` с этими пакетами. Для него действуют настройки nixpkgs для лицензии Android SDK и несвободных пакетов.

Для сборки APK один раз получи `api_id` и `api_hash` приложения на [my.telegram.org/apps](https://my.telegram.org/apps). В файле `.env` в корне проекта задай `API_ID` и `API_HASH` без кавычек, по одному полю на строку. У настроек `TELEGRAM_APP_ID` и `TELEGRAM_APP_HASH` из [local.properties](local.properties.example) или окружения приоритет над `.env`. Не добавляй эти значения в Git. Из готового APK их можно извлечь.

Для проверки кода без ключей запусти после подготовки подмодулей `NATIVE_TARGET=arm64-v8a ./gradlew :TMessagesProj:testDebugUnitTest`.

```sh
git submodule sync
git submodule update --init --depth=1 --jobs 4
NATIVE_TARGET=arm64-v8a ./gradlew --no-configuration-cache -Dorg.gradle.jvmargs="-Xmx8G -Dfile.encoding=UTF-8" :TMessagesProj:testDebugUnitTest :TMessagesProj:assembleStaging
./scripts/verify-apk TMessagesProj/build/outputs/apk/staging/*.apk
```

Сборка и проверка используют SDK из `ANDROID_HOME`. В Android Studio открывай корень проекта. Вложенные подмодули сторонних библиотек не нужны.

* Для подписи release укажи `KEYSTORE_FILE`, `KEYSTORE_PASS`, `ALIAS_NAME` и `ALIAS_PASS`. Запусти `NATIVE_TARGET=arm64-v8a ./gradlew --no-configuration-cache :TMessagesProj:assembleRelease`. Сохрани резервную копию ключа. Для следующих сборок увеличивай `NAGRAMV_VERSION_CODE` в `gradle.properties`.
* Для Google Maps укажи `GOOGLE_MAPS_API_KEY`. Для FCM нужен собственный `TMessagesProj/google-services.json` под пакет форка и соответствующая конфигурация Telegram API. Сбор Crashlytics и passkeys отключены.

## Сборки на GitHub

[Workflow](.github/workflows/checks.yml) запускает быстрые тесты при push и pull request. Push в ветку `sync/telegram-*` дополнительно запускает модульные тесты приложения. Без данных приложения автоматическая проверка завершается без APK.

Для сборки на GitHub добавь `API_ID` и `API_HASH` в [Actions secrets](https://github.com/Kirill4Smirnov/NagramV/settings/secrets/actions). Только на шаге сборки APK workflow передаёт их Gradle как `TELEGRAM_APP_ID` и `TELEGRAM_APP_HASH`. Файл `.env` на GitHub не нужен.

Следующий push в доверенную ветку `sync/telegram-*` соберёт APK `staging` с тестовой подписью. В публичном репозитории этот файл смогут скачать пользователи GitHub. Срок хранения — 7 дней. Перед загрузкой workflow проверяет подпись, пакет, версию, нативные библиотеки, эмодзи, локализацию и строки интерфейса. Для обновлений через F-Droid и GitHub Releases по-прежнему используется [APK с постоянной подписью](docs/fdroid.md).

Для постоянной подписи добавь также `KEYSTORE_BASE64` (содержимое своего keystore в Base64), `KEYSTORE_PASS`, `ALIAS_NAME`, `ALIAS_PASS`. Ручной **Run workflow** доступен после попадания workflow в основную ветку. Запускай с флагом **release** только на доверенной ревизии. Публичный релиз автоматически не создаётся.

Клиент проверяет [GitHub Releases этого проекта](https://github.com/Kirill4Smirnov/NagramV/releases) по тегам вида `v13.4.6-3`. Число после дефиса — код APK. Для обновления используй тот же ключ. Ссылка в клиенте ведёт на страницу релиза. Артефакты Actions в список обновлений не попадают.

## Разработка

* [Как обновлять Telegram](docs/updating.md)
* [Как добавить свою функцию](docs/features.md)

Быстрые проверки без Android SDK (на NixOS достаточно `nix-shell`).

```sh
python3 -m unittest discover -s scripts/tests -v
./gradlew -p features test
```

Лицензия форка — [GPL-3.0](LICENSE). Благодарности [авторам NagramX и исходных проектов](https://github.com/risin42/NagramX#acknowledgments) и [участникам NagramXX](https://github.com/JArthur02/NagramXX).
