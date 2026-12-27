# Перенос релиза Telegram

## Откуда берётся база

В [NagramX a6c7d0ae](https://github.com/risin42/NagramX/commit/a6c7d0aec95f829a63aaa7bc591b8e809af84636) изменения 12.10.0 были перенесены без родительского коммита Telegram. Поэтому исходный `merge-base` двух проектов указывал на 11.2.3. В истории Nagram V уже есть одноразовый merge с [7df875ed1](https://github.com/TelegramMessenger/Telegram-Android/commit/7df875ed136ef9f5c6b5263fc1c7788948587f4d). Этот коммит Telegram включает 12.10.0 и исправления ссылок подмодулей и подключения jlatexmath. Дерево форка на момент привязки совпадает с архивным NagramX `2db685af`.

Теперь Git сам хранит номер последнего перенесённого коммита через родительские связи. Сохраняй merge-коммиты при интеграции. Squash, cherry-pick всего релиза и rebase с уплощением истории потеряют эту связь. Повторное слияние с `-s ours` пометит новые изменения принятыми без переноса кода.

## Подготовка

Работай из корня. В свежем клоне `fetch` добавляет remote `telegram`. В исходной рабочей копии также есть `nagramx/dev` для сравнения с архивом. Для частичного клона Git при необходимости догружает старые файлы по сети.

```sh
git switch main
./scripts/telegram fetch
./scripts/telegram list
./scripts/telegram check
```

Выбирай SHA из списка. Между релизами могут быть дополнительные коммиты с исправлениями подмодулей. Их можно увидеть через `git log --first-parent --oneline HEAD..telegram/master`. Пример первого шага с 12.10.0 на 12.10.1 (7038) приведён ниже.

```sh
target=62b56a07c
base=$(git merge-base HEAD telegram/master)
git diff --dirstat=files,0 "$base" "$target"
git diff "$base" "$target" -- .gitmodules gradle.properties TMessagesProj/build.gradle
./scripts/telegram preview "$target"
./scripts/telegram start "$target"
```

`start` требует чистое рабочее дерево, создаёт ветку `sync/telegram-<sha>` и останавливается перед коммитом. При конфликтах Git возвращает код 1. Посмотри `git status` и `git diff --name-only --diff-filter=U`. Для отмены во время слияния выполни `git merge --abort`, затем `git switch main`. Ветка остаётся на месте, чтобы ты мог вернуться в неё. Для повторного слияния в этой ветке используй `git merge --no-ff --no-commit --no-overwrite-ignore "$target"`.

## Что посмотреть в первом слиянии

| Область | Что проверить |
| --- | --- |
| `gradle.properties` | Возьми `APP_VERSION_NAME` и `APP_VERSION_CODE` из Telegram. Оставь `APP_PACKAGE` и отдельный счётчик APK форка. |
| Gradle и `buildSrc` | NagramX собирает приложение в `:TMessagesProj`. Проверь переход Billing 7.1.1 → 8.0.0 вместе с `BillingController`. Файлы `TMessagesProj_App*`, Dockerfile и генератор схемы из Telegram отсутствуют в структуре форка. Сохрани удаление ненужных файлов через `git rm -- <путь>` после просмотра их изменений. |
| `FileLog`, `ApplicationLoader` | Проверь запуск нового `ANRDetector`, инициализацию логов и наличие используемых полей `BuildConfig`. В форке часть флагов хранится в `BuildVars`. |
| `ChatAvatarContainer`, `FilterTabsView` | Сопоставь изменения в отображении заголовков и вкладок с настройками NagramX. Проверь на экране чата и в списке папок. |
| JNI | OpenH264 и libyuv переходят в подмодули. Проверь `.gitmodules`, пути CMake и новые ревизии tlottie и jlatexmath. |

Проверяй также файлы, в которых Git сам совместил изменения. Для просмотра трёх сторон конфликта используй `git show :1:путь` (база), `git show :2:путь` (форк) и `git show :3:путь` (Telegram). После правки добавляй отдельные файлы через `git add -- <путь>`. При следующих переходах отдельно проверяй изменения TL-схемы, хранилища сообщений, медиа и перенос JNI в подмодули.

## Проверка и завершение

После разбора конфликтов и проверки адресов подмодулей выполни команды в своей ветке.

```sh
git submodule sync --recursive
git submodule update --init --recursive --depth=1 --jobs 4
git diff --cached --stat
git diff --cached --check
./scripts/telegram check
python3 -m unittest discover -s scripts/tests -v
./gradlew -p features test
NATIVE_TARGET=arm64-v8a ./gradlew :TMessagesProj:assembleDebug
```

Во время слияния `check` сверяет рабочие файлы с `MERGE_HEAD`, после коммита — с общей базой. Сверяются версия, код сборки Telegram и `TLRPC.LAYER`. Для проверки совместимости на телефоне открой старый диалог, отправь сообщение и медиа, проверь уведомления в фоне, звонок, перевод, настройки NagramX и новую функцию Telegram. Повтори запуск после остановки приложения.

```sh
git commit
./scripts/telegram check
sync_branch=$(git branch --show-current)
git switch main
git merge --ff-only "$sync_branch"
```

Если `main` за это время ушла вперёд, сначала влей её в ветку обновления и повтори проверки. Новые функции удобнее добавлять отдельными коммитами после успешного переноса релиза.
