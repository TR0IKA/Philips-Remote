# Philips Remote

Android-пульт для Philips 65PUS8506/60 (Android TV 11): ИК (RC-6), Wi-Fi (Android TV Remote v2), Bluetooth HID.

Дизайны: Material 3 и Classic Remote (Настройки → Оформление). Клавиатура RU/EN, голосовой ввод, шорткаты,
приложения, виджеты (мини-пульт, громкость, быстрые кнопки).

## Сборка
GitHub Actions собирает `app-debug.apk` (Actions → последний запуск → Artifacts).
Локально: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.

## Первый запуск (Wi-Fi)
Настройки → Телевизоры → «Найти в сети» (или «Добавить по IP») → значок ссылки → ввести код с экрана ТВ.
