# Сборка

GitHub собирает APK сам при каждой отправке в ветку `android`: Actions → Android → нужный запуск → Artifacts.

Секреты репозитория (Settings → Secrets and variables → Actions):

| Имя | Зачем |
| --- | --- |
| `TDESKTOP_API_ID`, `TDESKTOP_API_HASH` | ключи с my.telegram.org, общие с Windows. Без них приложение открывается, но войти нельзя |
| `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` | своя подпись. Без неё берётся тестовая из открытого кода Telegram |

Тестовая подпись известна всем, раздавать такой APK нельзя. После смены подписи приложение
придётся удалить и поставить заново.

Процессоры задаёт `OWN_ABIS` в `gradle.properties`. Сейчас только `arm64-v8a`: так сборка быстрее, а APK меньше.

Локально: Android Studio, SDK 36, NDK 27.2.12479018, ключи в `local.properties` под теми же именами.
