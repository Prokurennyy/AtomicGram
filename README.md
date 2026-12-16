<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/hero-dark.svg"><img src="docs/readme/hero-light.svg" width="100%" alt="AtomicGram. Неофициальный клиент Telegram для Windows. Чёрный, белый и ничего лишнего."></picture>

<a href="docs/own/BUILD.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/btn-build-dark.svg"><img src="docs/readme/btn-build-light.svg" width="32%" alt="Сборка"></picture></a>
<a href="docs/own/CORE.md"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/btn-core-dark.svg"><img src="docs/readme/btn-core-light.svg" width="32%" alt="Core"></picture></a>
<a href="https://github.com/Prokurennyy/AtomicGram/actions"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/btn-actions-dark.svg"><img src="docs/readme/btn-actions-light.svg" width="32%" alt="Запуски"></picture></a>

**0.1.0 dev.** Готовых сборок пока нет. Работает через Telegram API и является частью экосистемы Telegram.

<br>

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/elements-dark.svg"><img src="docs/readme/elements-light.svg" width="100%" alt="Из чего состоит: плагины формата exteraGram, встроенный прокси через WebSocket, режим стримера, ИИ-чат со своим ключом, лента каналов, перевод сообщений и чатов."></picture>

<br>

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/removed-dark.svg"><img src="docs/readme/removed-light.svg" width="100%" alt="Чего здесь нет: ghost mode, коты, звуки интерфейса, чужие серверы, чужой ключ API. Закрыто в core, настройками не вернуть."></picture>

<br>

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/readme/steps-dark.svg"><img src="docs/readme/steps-light.svg" width="100%" alt="Путь к версии 1.0. Готово: свой core и название. В работе: первая сборка под Windows. Впереди: чёрно-белая тема, своя иконка, версия 1.0."></picture>

</div>

<details>
<summary><b>Чем отличается от MawGram</b></summary>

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

</details>

## На чём основан

AtomicGram — форк [MawGram](https://github.com/mawwki/MawGram), который основан на
[exDesktop](https://github.com/metawka/exDesktop) и
[Telegram Desktop](https://github.com/telegramdesktop/tdesktop). Часть функций пришла из
[AyuGram Desktop](https://github.com/AyuGram/AyuGramDesktop) и
[exteraGram](https://github.com/exteraSquad/exteraGram). Спасибо их авторам.

Взято с коммита MawGram `bdd1094` от 16.12.2026.

## Лицензия

[GPL-3.0](LICENSE) с исключением для OpenSSL, как у Telegram Desktop ([LEGAL](LEGAL)).
