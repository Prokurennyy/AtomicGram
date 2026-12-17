# AtomicGram

Неофициальный клиент Telegram для Windows: строгий, чёрно-белый, без лишнего.
Работает через Telegram API и является частью экосистемы Telegram.

**Статус:** 0.1.0 dev, заложена база. Готовых сборок пока нет.

## На чём основан

AtomicGram — форк [MawGram](https://github.com/mawwki/MawGram), который основан на
[exDesktop](https://github.com/metawka/exDesktop) и
[Telegram Desktop](https://github.com/telegramdesktop/tdesktop). Часть функций пришла из
[AyuGram Desktop](https://github.com/AyuGram/AyuGramDesktop) и
[exteraGram](https://github.com/exteraSquad/exteraGram). Спасибо их авторам.

Обновлено до MawGram 0.6.9.16 (`d31aaa6f`) от 17.12.2026.

## Чем отличается от MawGram

| | MawGram | AtomicGram |
|---|---|---|
| Ключ Telegram API | при тестовом ключе берётся ключ Telegram Desktop | только свой |
| Ghost mode, сохранение исчезающих медиа | есть | убраны |
| Коты и звуки интерфейса | есть | убраны |
| Синхронизация настроек | через бота проекта | убрана, остались локальные пресеты |
| Списки значков и доверенных плагинов | с серверов проекта | не скачиваются |
| Обновления | из репозитория MawGram | из своего, пока выключены |
| Стекло, кошелёк, звёзды, подарки | включены | скрыты, можно включить |
| Плагины из неизвестных источников | разрешены | запрещены, можно разрешить |

## Документация

- [Сборка](docs/own/BUILD.md)
- [Как устроен свой core](docs/own/CORE.md)

## Лицензия

[GPL-3.0](LICENSE) с исключением для OpenSSL, как у Telegram Desktop ([LEGAL](LEGAL)).
