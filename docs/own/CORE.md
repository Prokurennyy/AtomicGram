# Ядро AtomicGram для Android

Ветки: `android` — наша версия, `android-upstream` — чистые снимки Telegram.
Свой код лежит в `TMessagesProj/src/main/java/app/atomicgram/core`:

| Файл | Что внутри |
| --- | --- |
| `OwnIdentity` | имя, пакет, адреса, что из сервисов включено |
| `OwnPolicy` | что приложение делает само, без спроса |
| `OwnUpdater` | обновления из наших релизов на GitHub |

Собираем модуль `TMessagesProj_AppStandalone`. Остальные `_App*` не трогаем.

## Правила

1. Новое пишем в своём пакете, в чужих файлах оставляем только вызов.
2. Внешний вид сначала показываем в веб-превью, потом пишем код.
3. Эффекты по умолчанию в экономном наборе, включить можно в «Энергосбережении».
4. Ключи Telegram только свои и только в секретах. Чужие ключи, чужой Firebase, чужие обновления не используем.
5. Приложение ставится рядом с обычным Telegram: свой пакет, свой системный аккаунт, свои строки в контактах.

## Чего пока нет

- **Push через Google.** Нужен свой проект Firebase. Пока приложение держит своё соединение в фоне;
  Samsung может его усыплять, тогда уведомления придут с задержкой.
- **Карты.** Нужен свой ключ Google Maps.
- **Ключи доступа (passkeys), вход по номеру через Google и покупки в Google Play.** Работают только у официального приложения.
- **Вид AtomicGram:** тема «Вакуум», список, поле «остров».

## Забрать новую версию Telegram

```bash
git fetch https://github.com/DrKLO/Telegram master
git branch -f android-upstream "$(git commit-tree FETCH_HEAD^{tree} -p android-upstream -m 'Telegram for Android X.Y.Z')"
git checkout android && git merge android-upstream
python3 tools/own/icons.py && python3 tools/own/check.py
```
