# CeStudio Control — «Управление сервером»

Android-приложение для управления сервером CeStudio: две кнопки «Включить» и «Выключить», статус сервера, счётчики посетителей и состояние бота.

## Скачать

APK: [Releases](https://github.com/Karishka-sr/cestudio-control/releases/latest)

## Как пользоваться

1. Установи APK на Android.
2. URL сервера уже заполнен; если сервер переехал — впиши новый URL.
3. PIN: напиши боту **@siteipusers_bot** команду `/admin` — он пришлёт PIN и ссылку на панель.
4. Нажми «Войти», затем «Включить» или «Выключить». Статус и счётчики обновляются кнопкой «Обновить статус».

## Сборка

Сборка идёт в GitHub Actions (workflow **Build APK**): Gradle 8.7, Android SDK 34, JDK 17.

Локально: `gradle assembleRelease` (нужен Android SDK 34).
