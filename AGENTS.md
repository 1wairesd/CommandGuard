# CommandGuard — правила работы с репозиторием

CommandGuard — кроссплатформенный блокировщик команд и менеджер таб-комплита для Minecraft-сетей
(Paper/Spigot 1.16.5+ и Velocity 3.x). Это отдельный git-репозиторий со своим Gradle Wrapper:
собирай его из каталога `CommandGuard`, а не корневым Gradle соседнего BatMine.

Отвечай пользователю на русском, если он не попросил иначе. Исходники, javadoc, комментарии,
`config.yml` и коммиты — на английском; русский текст живёт только в `lang/ru_RU.yml` и документации.

## 1. Модули и направление зависимостей

| Модуль | Java | Назначение |
| --- | --- | --- |
| `api` | 11 | Публичный контракт: `CGAPI`, `CGAPIProvider`, интерфейсы менеджеров, immutable data-объекты. Публикуется в Maven/JitPack |
| `common` | 11 | Реализации менеджеров, `CGCore`, конфиг и миграции, lang, проверка обновлений. Не знает о Spigot и Velocity |
| `spigot` | 17 | Paper/Spigot: backend, слушатели, `/cg`, plugin messaging, `ActionExecutor` |
| `velocity` | 21 | Velocity: backend, слушатель, `/cgv`, plugin messaging, `ActionExecutor` |

```
spigot   → common → api
velocity → common → api
```

- В `api` и `common` запрещены типы Bukkit и Velocity; `Bukkit.*` — только внутри `spigot`, классы
  Velocity — только внутри `velocity`. Платформенные операции идут через `Platform`/`BackendPlatform`.
- Java 11 в `api`/`common` — реальный минимум: код оттуда исполняется и на Spigot-сервере, и на
  прокси, поэтому не используй в нём языковые возможности новее 11.
- Точки входа (`BukkitCommandGuard`, `VelocityCommandGuard`) — тонкие оболочки: вся проводка в
  `BukkitBackend` / `VelocityBackend`. `CGCore` собирает менеджеры, сам регистрируется в
  `CGAPIProvider` в конструкторе и снимается в `unload()`.
- Менеджеры создаются только в `CGCore`; зависимости передаются через конструктор. Не заводи
  `static` instance плагина, `static` prefix или сервис-локаторы — prefix берётся из `LangManager`.
- `CGAPI` — интерфейс без статики; `CGAPIProvider` — единственное место хранения инстанса.
  Data-объекты (`TabGroup`, `UseCommandResult`) immutable, без сеттеров.
- `api` — публичный артефакт для сторонних плагинов: меняй существующие сигнатуры только осознанно,
  расширяй API добавлением, а не переименованием. Javadoc у публичных методов обязателен.
- `velocity-plugin.json` генерируется annotationProcessor из `@Plugin`; в ресурсы его не класть.
  Версия для `@Plugin` приходит из шаблона `velocity/src/main/templates/.../BuildConstants.java`
  (подстановка `${version}`), а для `plugin.yml` — из `processResources.expand("version")`.
- `ViaVersion` и `ProtocolLib` — опциональные (`softdepend`): интеграции не должны ломать запуск
  без них, проверяй `getPlugin(...) != null` перед использованием.
- Упаковка: `jar` отключён, распространяются только `shadowJar`
  (`CommandGuard-Spigot-<version>.jar`, `CommandGuard-Velocity-<version>.jar`); сторонние библиотеки
  (simpleyaml, snakeyaml, bStats) релоцируются, серверные API — только `compileOnly`.

## 2. Сборка и проверка

Запускай Gradle Wrapper из корня `CommandGuard`: в Windows `.\gradlew.bat`, в Linux/macOS `./gradlew`.
Тулкины (11/17/21) докачиваются foojay-резолвером; сам Gradle и CI работают на JDK 21.
PowerShell 5.1: разделитель команд — `;`, не `&&`.

```powershell
.\gradlew.bat :spigot:compileJava :velocity:compileJava   # то же, что делает CI в build.yml
.\gradlew.bat :spigot:build :velocity:build              # shadowJar в spigot/build/libs и velocity/build/libs
.\gradlew.bat :api:compileJava :common:compileJava
```

- Автотестов в репозитории нет (`src/test` отсутствует, JUnit не подключён). Компиляция и сборка не
  доказывают поведение в игре: в отчёте пиши, что проверено только сборкой, и коротко называй
  ручной сценарий, который осталось прогнать на сервере/прокси.
- После изменения ресурсов или `build.gradle.kts` собирай `:spigot:build` / `:velocity:build` и
  проверяй итоговый jar: наличие `plugin.yml`/`velocity-plugin.json` (последний только у Velocity),
  `lang/`, `config.yml` и отсутствие случайно упакованных серверных API.

## 3. Где искать место для изменения

| Что меняется | Где менять |
| --- | --- |
| Правило блокировки команд, действия (`message`, `title`, `sound`, …) | `CommandManagerImpl` (common) + `ActionExecutor` нужной платформы |
| Группы таба: `priority`, `extends`, `servers` | `TabGroupManagerImpl` (common) |
| События клиента: топ/аргументы, блокировка, TabSync | `PlayerListener` / `TabCompleteListener` (spigot), `PlayerListener` (velocity) |
| Новый подкоманд `/cg` или `/cgv` | `MainCommand` соответствующей платформы + ключи в обоих `lang/*.yml` |
| Новый конфиг-ключ | `config.yml` нужного модуля (дефолт) + `ensureKey(...)` в `ConfigMigrator` |
| Публичный API для других плагинов | `api` (интерфейс) + реализация в `common` |
| Plugin messaging | `GlobalVariables` (api) — владелец имён канала и сабканалов |

- `spigot` и `velocity` не импортируют друг друга; дублирование логики между ними недопустимо —
  общее поднимай в `common`.
- Платформенные события (`BukkitCommandBlockedEvent`, `VelocityCommandBlockedEvent`) содержат только
  данные и результат, без бизнес-логики; каждый платформенный поток заканчивается делегированием в
  `CGCore` и возвратом результата через value object.
- Не добавляй класс, интерфейс, флаг или зависимость «на всякий случай». Давай методам имена по
  действию (`resolveTabGroup`, `applyBlockedActions`). Если правка меняет распределение обязанностей —
  переноси границу в затронутом коде, несвязанные переделки оставляй за рамками задачи.

## 4. Поведение, которое легко сломать

- **Таб-комплит на прокси.** В живых сетях `velocity.toml` часто имеет
  `announce-proxy-commands = false`: тогда клиент не знает команд прокси, пока CommandGuard не
  внедрит их в Brigadier-дерево в `PlayerAvailableCommandsEvent`. Фильтрация и внедрение — разные
  шаги: игрок с `commandguard.bypass.tab` (в том числе владелец `*`) не должен получать фильтр, но
  обязан получать внедрение прокси-команд, включая их аргументы и алиасы. Не ставь ранний `return`
  для bypass до шага внедрения.
- **Источник команд прокси.** В Velocity полное дерево берётся из внутреннего диспетчера
  (`VelocityCommandManager.dispatcher` через reflection, кешируется в конструкторе слушателя), с
  fallback на `CommandManager.getAliases()`; неймспейсные имена (`velocity:callback`) пропускай.
- **Потоки.** Bukkit: состояние игроков/миров и `player.updateCommands()` — только в основном потоке
  (через планировщик); plugin message приходит в сетевом потоке, поэтому кеш прокси-команд —
  `ConcurrentHashMap`, а обновление клиента — через `runTask`. Velocity: события приходят в event
  loop, массовую рассылку TabSync выполняй через `server.getScheduler()`.
- **TabSync и `ActionsSubChannel`.** Формат payload — контракт прокси ↔ бэкенд:
  `GlobalVariables.CHANNEL` = `commandguard:channel`, сабканалы `TabSync`
  (`UTF uuid` + `UTF csv-список команд`) и `ActionsSubChannel`. Менять имена или формат можно только
  синхронно в обеих платформах: в сети могут одновременно работать прокси и бэкенд разных версий.
  `ActionsSubChannel` на бэкенде выполняется только при `is_network: true`.
- **Права.** `commandguard.admin` (`/cg`, `/cgv`), `commandguard.bypass.commands`,
  `commandguard.bypass.tab`, `commandguard.tab.<group>`. На Spigot `isOp()` тоже даёт bypass
  блокировки и таб-фильтра; если меняешь условие bypass — правь его согласованно во всех местах
  (`PlayerListener`, `TabCompleteListener`, TabSync в `MainCommand`/`PlayerListener` velocity).
- **Reload.** `CGCore.reload()` перечитывает конфиг, lang и менеджеры; структуры менеджеров
  пересоздаются атомарно в `load()`. После reload прокси должен разослать TabSync игрокам, а Spigot
  — вызвать `updateCommands()`; проверь, что подписки и фоновые задачи не дублируются.

## 5. Конфиги, локализация, совместимость

- У каждой платформы свой `config.yml` с одинаковым именем и разным содержимым (`legacy_support`,
  `world_commands` — только у Spigot; per-server группы — на прокси). Не переименовывай файл.
- Новый ключ: дефолт в ресурсный `config.yml` нужного модуля + `ensureKey` в подходящем методе
  `ConfigMigrator` (`migrateCommon` / `migrateBackend` / `migrateProxy`), чтобы существующие
  пользовательские конфиги получили ключ при обновлении без потери и перезаписи значений.
  Опциональные секции вроде `world_commands` не создавай автоматически — фича должна работать при
  их отсутствии.
- Тексты для игроков не хардкодь в Java: только `lang/en_EN.yml` и `lang/ru_RU.yml` (из
  `common/src/main/resources/lang/`, при первом запуске копируются в `plugins/CommandGuard/lang/`).
  Новое сообщение добавляй в оба файла: ключи — dotted path (`cmd.reload.success`), цвета — legacy
  `&`-коды в стиле соседних строк, `%prefix%` подставляется автоматически, остальные плейсхолдеры —
  `%name%`. Существующие ключи не удаляй и не переименовывай.
- Сохраняй команды и алиасы (`commandguard`/`cg`, `commandguardvelocity`/`cgv`), имена прав,
  ключи конфига и заголовок конфига `lang`. Проверяй и старый конфиг, и чистую установку.
- Ошибки логируй с контекстом через логгер платформы (`logger.log(Level.SEVERE, "...", e)`),
  `e.printStackTrace()` запрещён. Не логируй и не отправляй в bStats пользовательские данные;
  bStats-id зарегистрированы в `CGCore` (`BSTATS_BUKKIT_SERVICE_ID`, `BSTATS_VELOCITY_SERVICE_ID`).

## 6. Стиль и окружение

- Комментарии и javadoc — по-английски, как в соседнем коде; javadoc у публичных методов `api` и
  `common` — норма. Плотность комментариев и идиомы бери из соседних классов, несвязанные файлы не
  переформатируй.
- Файлы — UTF-8 без BOM; `.gitattributes` нормализует переводы строк. Правя файлы через PowerShell,
  проверяй, что кириллица в `lang/ru_RU.yml` не превратилась в mojibake.
- Мёртвый код и устаревшие ветки в затронутой области удаляй, но не «заодно» с правкой поведения.
- Временные артефакты, локальные jar и `build/` в git не попадают (`.gitignore` уже исключает
  `.gradle/`, `build/`, `.idea/`, `.kiro/`). Локальная шпаргалка `.kiro/steering/architecture.md`
  в git не входит и может отставать (например, в ней устаревший пакет) — сверяйся с кодом;
  актуальный корневой пакет — `com.wairovel.commandguard`.

## 7. Версия, релиз, документация

- Версия одна на все модули: `version=YYYY.MM.patch` в `gradle.properties` (CalVer, patch растёт в
  пределах месяца). Не меняй версию без явной просьбы.
- Релиз запускается тегом, который совпадает с версией (workflow допускает префикс `v`): tag push
  создаёт GitHub Release и публикует оба jar в Modrinth через Minotaur (`MODRINTH_TOKEN`, changelog
  берётся из release notes). Локальная публикация: `.\gradlew.bat :spigot:modrinth :velocity:modrinth`
  (нужен `MODRINTH_TOKEN`, `-Pprerelease=true` → beta). Без явной просьбы не публикуй и не ставь теги.
- `modrinthGameVersions` в корневом `build.gradle.kts` — зеркало списка версий игры в проекте
  Modrinth; при поддержке новой версии MC дополняй список осознанно и не сужай существующий.
- `README.md` (фичи, команды, права, установка) обновляй в том же изменении, если поменялись
  команды, права или поведение для пользователя. Публичная документация также живёт в соседнем
  репозитории `1wairesdIndustriesWiki/docs/CommandGuard` — если публичное поведение изменилось,
  упомяни в отчёте, что вики нужно обновить.

## 8. Коммиты и завершение работы

- Один коммит — одно логически самостоятельное изменение. Заголовок на английском в стиле
  `CommandGuard: <imperative summary>` (например, `CommandGuard: inject proxy commands for tab bypass`).
  В теле — причина и что проверено, если заголовка недостаточно. Коммит, пуш, тег и деплой — только
  по явной просьбе.
- Перед завершением: просмотри `git status` и итоговый diff (чужие правки не трогай), выполни
  `git diff --check`, прогони нужные задачи сборки и сообщи, что изменилось, что проверено сборкой
  и какой ручной сценарий остался для проверки в игре. Для изменений контракта прокси ↔ бэкенд или
  API перечисли, какие jar нужно обновить (Spigot, Velocity или оба).

## 9. SSOT — единственный источник истины

У каждого общего факта одно место-источник; остальные места — производные или ссылки на него:

| Факт | Источник | Производные |
| --- | --- | --- |
| Версия плагина | `version` в `gradle.properties` | `${version}` в `plugin.yml` и `templates/.../BuildConstants.java` |
| Канал и сабканалы plugin messaging | `api` → `GlobalVariables` | `PluginMessagingUtils`, `BungeeMessagingManager` обеих платформ |
| Право группы таба | `api` → `TabGroup.getPermission()` | `TabGroupManagerImpl`, `PermissionUtils` |
| bStats id | `CGCore.BSTATS_*_SERVICE_ID` | `BukkitBackend`, `VelocityBackend` |
| Публичный контракт | модуль `api` | реализации в `common` и платформенных модулях |
| Дефолты конфига | ресурсный `config.yml` модуля | `ConfigMigrator.ensureKey`, fallback в `getXxx(key, default)` |
| Тексты сообщений | `lang/en_EN.yml` (эталон набора ключей) | `lang/ru_RU.yml` — перевод с тем же набором ключей; fallback по отдельному ключу нет (`get` вернёт имя ключа) |

- Новый общий факт (имя канала, право, bStats id, имя команды или алиаса) заводи в `api`/`common`
  рядом с существующими (`GlobalVariables`, `TabGroup`, `CGCore`), а не литералом в обоих
  платформенных модулях.
- `README.md` и вики — производная документация, а не источник истины; при расхождении верен код,
  а документацию нужно поправить и отметить это в отчёте.
