# Nagram V

Неофициальный клиент Telegram для Android на основе [NagramX](https://github.com/risin42/NagramX/tree/2db685af00a4352c877ecf96474cbf0494284715). Для установки нужны Android 8.1 или новее и процессор ARM64. Nagram V можно установить рядом с NagramX.

[Скачать APK с GitHub](https://github.com/Kirill4Smirnov/NagramV/releases/latest) · [Настроить обновления через F-Droid](#установка-через-f-droid)

## Установка через F-Droid

1. В F-Droid откройте **Настройки → Репозитории → +**.
2. Отсканируйте [QR-код](https://raw.githubusercontent.com/Kirill4Smirnov/NagramV/fdroid/repo/index.png) или скопируйте весь адрес ниже, включая `fingerprint`.
3. Подтвердите добавление источника, обновите список приложений и найдите **Nagram V**.

```text
https://raw.githubusercontent.com/Kirill4Smirnov/NagramV/fdroid/repo?fingerprint=DB8F533B02A3C9315338C8A9BF3EFB34AE8DC053F10A3E7A9871CC26CC42C487
```

В F-Droid и GitHub Releases опубликован один и тот же APK. Если вы скачали его с GitHub, следующие обновления можно устанавливать через F-Droid без переустановки приложения.

## Первый вход

Введите номер телефона и подтвердите вход в Telegram. Начиная со сборки 13.4.6 (3) вводить `api_id` и `api_hash` не нужно.

Если вы раньше указали собственные данные API, приложение сохранит этот выбор. Чтобы вернуться к настройкам по умолчанию, на экране ввода номера откройте **⋮ → Выбрать API → Встроенный API Nagram V**. Сохраните выбор и подтвердите перезапуск приложения.

## Частые вопросы

**Почему релиз не устанавливается поверх тестовой версии?**

У сборок `staging` из GitHub Actions другая подпись. Для перехода на релиз придётся удалить тестовую Nagram V. **При удалении пропадут секретные чаты и локальные данные.** Сначала убедитесь, что сможете снова войти в Telegram.

**Зачем нужно постоянное уведомление?**

Так работает фоновая служба, которая получает сообщения без Firebase. В настройках можно выбрать UnifiedPush.

## Разработка

- [Сборка APK и запуск тестов](docs/build.md)
- [Как добавить функцию](docs/features.md)
- [Как перенести изменения из Telegram](docs/updating.md)
- [Публикация в F-Droid и GitHub Releases](docs/fdroid.md)

В этой ветке используется [Telegram 13.4.6](https://github.com/TelegramMessenger/Telegram-Android/commit/4a0740dc2a41e53bbb563eee9dafdcf3999bb8d7) с адаптациями из [NagramXX](https://github.com/JArthur02/NagramXX/tree/33148e8d7754e57e8327becf4efd7d6e7ad10d91). Спасибо [авторам NagramX и исходных проектов](https://github.com/risin42/NagramX#acknowledgments) и участникам NagramXX.

Лицензия — [GPL-3.0](LICENSE).
