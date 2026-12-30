# Как перенести обновление Telegram

Начните с [актуальной ветки Nagram V](build.md#исходный-код) без локальных изменений. Скрипту [telegram](../scripts/telegram) нужна полная история основного репозитория. Подмодули можно клонировать с `--depth=1`.

## Выбрать версию

```sh
./scripts/telegram fetch
./scripts/telegram check
./scripts/telegram list
```

При первом запуске `fetch` добавит официальный репозиторий под именем `telegram`. В выводе `list` между строками «База» и «Вершина» перечислены новые релизы от старых к новым. Если база и вершина совпадают, переносить нечего.

Иногда между релизами Telegram меняет только ревизии подмодулей. Все коммиты с момента последнего слияния можно посмотреть через `git log --first-parent --oneline HEAD..telegram/master`.

## Посмотреть изменения

Подставьте вместо `<sha>` хеш одного коммита из списка. Команда `preview` покажет файлы с конфликтами и оставит рабочую копию без изменений.

```sh
target='<sha>'
base=$(git merge-base HEAD telegram/master)
git diff --dirstat=files,0 "$base" "$target"
git diff "$base" "$target" -- .gitmodules gradle.properties TMessagesProj/build.gradle
./scripts/telegram preview "$target"
```

## Начать слияние

```sh
./scripts/telegram start "$target"
git status
git diff --name-only --diff-filter=U
```

Команда `start` создаст ветку с именем вида `sync/telegram-4a0740dc2a41` и остановится перед коммитом. Если Git сообщил о конфликтах, продолжайте в этой ветке. Повторно запускать `start` не нужно.

Для сравнения версий файла используйте `git show :1:путь` для общего предка, `git show :2:путь` для Nagram V и `git show :3:путь` для Telegram. После правки добавьте файл через `git add -- путь`. Чтобы отменить незавершённое слияние, выполните `git merge --abort`, затем `git switch -`.

## Что проверить вручную

| Участок | Что проверить |
| --- | --- |
| Gradle | `APP_VERSION_NAME` и `APP_VERSION_CODE` берутся из Telegram. У форка сохраняются `APP_PACKAGE`, собственный `NAGRAMV_VERSION_CODE`, зависимость от `:features` и сборка без Firebase. |
| Вход | Соединение, вход по номеру и по QR используют одну пару из [NekoXConfig](../TMessagesProj/src/main/java/tw/nekomimi/nekogram/NekoXConfig.java). Проверьте первый вход и возврат со своего API на встроенный. |
| Данные | Откройте старый диалог после обновления. Проверьте историю, переводы сообщений и миграцию базы. |
| Звонки и медиа | Сверьте Media3, WebRTC и зависимости CMake. При обновлении tgcalls проверьте [патч битрейта](../patches/tgcalls/0001-custom-audio-bitrate.patch) и [его применение к копиям исходников](../TMessagesProj/jni/voip/nagramv_calls.cmake). |
| Интерфейс | Проверьте строки Nagram, вкладки, настройки приватности и ссылку на обновления Nagram V. |
| Настройки N | Проверьте, что в меню остался поиск и нет кнопки облачной синхронизации. Экспортируйте настройки без ключей API, измените тему и восстановите её из файла. |

## Проверить результат и сохранить историю

Проверьте адреса в `.gitmodules`, затем обновите подмодули.

```sh
git submodule sync
git submodule update --init --depth=1 --jobs 4
git diff --cached --stat
./scripts/telegram check
```

Во время слияния `check` сверяет версию, код Telegram, `TLRPC.LAYER` и ревизии подмодулей в индексе с `MERGE_HEAD`. После коммита он сравнивает их с общим предком текущей ветки и `telegram/master`.

Запустите [тесты](build.md#тесты-без-ключей) и [соберите APK](build.md#тестовый-apk). На устройстве проверьте отправку сообщений и медиа, фоновое уведомление, звонок и работу новых функций после перезапуска.

```sh
git commit
./scripts/telegram check
git push -u origin HEAD
```

При включении обновления в основную ветку сохраните коммит слияния. При squash Git теряет связь с уже перенесённой версией Telegram. Стратегия `-s ours` пометит изменения принятыми без переноса кода. Если основная ветка за это время изменилась, влейте её в ветку обновления и повторите проверки.

## История переноса

[NagramX](https://github.com/risin42/NagramX/commit/a6c7d0aec95f829a63aaa7bc591b8e809af84636) включал Telegram 12.10.0 без родительской связи в Git. Коммит `58c7b1641` связал истории на `7df875ed1` с двумя последующими исправлениями сборки.

В коммите `8d0785007` объединены Nagram V и [Telegram 13.4.6](https://github.com/TelegramMessenger/Telegram-Android/commit/4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7) (7421, слой 237). Все 28 ревизий подмодулей совпали с Telegram. Из [NagramXX](https://github.com/JArthur02/NagramXX/tree/33148e8d7754e57e8327becf4efd7d6e7ad10d91) заимствованы адаптации для [13.0.3](https://github.com/JArthur02/NagramXX/commit/be097a6e5) и [13.4.6](https://github.com/JArthur02/NagramXX/commit/87a9a2403), включая код приложения, настройки Gradle, генераторы ресурсов и патч битрейта звонков.
