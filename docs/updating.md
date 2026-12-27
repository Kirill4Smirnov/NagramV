# Перенос релиза Telegram

## Текущая база

Код 12.10.0 был перенесён в [NagramX](https://github.com/risin42/NagramX/commit/a6c7d0aec95f829a63aaa7bc591b8e809af84636) без соответствующей родительской связи в Git. В Nagram V стартовая привязка сделана в `58c7b1641` к `7df875ed1` с учётом двух исправлений сборки после 12.10.0.

Для 13.4.6 родителем слияния выбран официальный [4a0740dc2](https://github.com/TelegramMessenger/Telegram-Android/commit/4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7). Для разрешения расхождений использован GPL-код [JArthur02/NagramXX, 33148e8d7](https://github.com/JArthur02/NagramXX/tree/33148e8d7754e57e8327becf4efd7d6e7ad10d91) от той же архивной базы, включая адаптации [13.0.3](https://github.com/JArthur02/NagramXX/commit/be097a6e5) и [13.4.6](https://github.com/JArthur02/NagramXX/commit/87a9a2403). Использованы исходники приложения, Gradle, генераторы ресурсов и патч битрейта звонков. Конфигурация, ключи подписи и автоматизация выпуска у Nagram V свои. Все 28 ревизий подмодулей соответствуют официальному клиенту.

Для обновлений сохраняй merge-коммиты. При squash история Telegram перестанет быть частью истории ветки. Повторное слияние с `-s ours` пометит новые изменения принятыми без переноса кода.

## Получить список обновлений

Нужен клон с полной историей коммитов. Выполняй команды из корня на чистой ветке.

```sh
git switch main
./scripts/telegram fetch
./scripts/telegram check
./scripts/telegram list
```

`fetch` добавит remote `telegram` в свежем клоне. Команда `list` выводит базу, новые релизы и вершину. Если новых релизов нет, обновление не требуется. Между релизами бывают отдельные исправления подмодулей. Их видно в `git log --first-parent --oneline HEAD..telegram/master`.

## Перенести один релиз

Укажи SHA из списка вместо `<sha>`. При частичном клонировании Git догружает недостающие файлы по сети.

```sh
target='<sha>'
base=$(git merge-base HEAD telegram/master)
git diff --dirstat=files,0 "$base" "$target"
git diff "$base" "$target" -- .gitmodules gradle.properties TMessagesProj/build.gradle
./scripts/telegram preview "$target"
./scripts/telegram start "$target"
```

`start` создаёт ветку `sync/telegram-<sha>` и останавливается перед коммитом. При конфликтах проверь `git status`, затем `git diff --name-only --diff-filter=U`. Для просмотра трёх сторон конфликта используй `git show :1:путь` (база), `git show :2:путь` (форк) и `git show :3:путь` (Telegram). После правки добавляй отдельные файлы через `git add -- <путь>`. Для отмены во время слияния выполни `git merge --abort`, затем `git switch main`. Ветка сохранится.

Проверь даже автоматически объединённые файлы.

| Область | На что обратить внимание |
| --- | --- |
| Gradle | Возьми версию и код Telegram. Сохрани `APP_PACKAGE`, отдельный `NAGRAMV_VERSION_CODE`, `:features`, сборку приложения в `:TMessagesProj` и условную конфигурацию Firebase. |
| Схема и база данных | Сверь TL-классы и слой API, поля переводов и локальную историю сообщений. Проверь миграцию со сборки предыдущей версии. |
| Мультимедиа | Сверь Media3, WebRTC, JNI и зависимости CMake. При обновлении tgcalls проверь [патч](../patches/tgcalls/0001-custom-audio-bitrate.patch) и [его применение](../TMessagesProj/jni/voip/nagramv_calls.cmake) к копиям исходников в каталоге сборки. |
| Интерфейс | Проверь строки Nagram, новые вкладки, настройки приватности, экран входа и получение обновлений из своего репозитория. |

## Проверить и завершить

После разрешения конфликтов и проверки адресов в `.gitmodules` выполни команды в своей ветке. Для последних двух команд нужны [данные приложения Telegram](../README.md#собрать-свой-apk). Проверь, что инициализация соединения, вход по номеру и по QR-коду используют один и тот же API из `NekoXConfig`. Для первого входа должен быть выбран встроенный API. Проверь также смену и сброс API в меню экрана входа.

```sh
git submodule sync
git submodule update --init --depth=1 --jobs 4
git diff --cached --stat
./scripts/telegram check
python3 -m unittest discover -s scripts/tests -v
./gradlew -p features test
NATIVE_TARGET=arm64-v8a ./gradlew :TMessagesProj:testDebugUnitTest
NATIVE_TARGET=arm64-v8a ./gradlew --no-configuration-cache -Dorg.gradle.jvmargs="-Xmx8G -Dfile.encoding=UTF-8" :TMessagesProj:assembleStaging
./scripts/verify-apk TMessagesProj/build/outputs/apk/staging/*.apk
```

Во время слияния `check` сверяет рабочие файлы с `MERGE_HEAD`, после коммита — с общей базой. Проверяются версия, код Telegram, слой `TLRPC.LAYER` и зафиксированные в индексе SHA подмодулей. На телефоне проверь вход, старый диалог, отправку сообщений и медиа, уведомления в фоне, звонок, перевод, новые функции и перезапуск приложения.

```sh
git commit
./scripts/telegram check
sync_branch=$(git branch --show-current)
git switch main
git merge --ff-only "$sync_branch"
```

Если `main` за это время ушла вперёд, сначала влей её в ветку обновления и повтори проверки.
