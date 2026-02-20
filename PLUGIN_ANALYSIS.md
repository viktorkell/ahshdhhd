# BAuction - Анализ плагина аукциона для Minecraft

## Общая информация

| Параметр | Значение |
|---|---|
| Название | BAuction |
| Версия | 1.3.3 |
| Автор | By1337 |
| Платформа | Paper/Spigot (Bukkit API) |
| API версия | 1.16+ |
| Java | 16+ |
| Сборка | Maven (multi-module) |
| Главный класс | `org.by1337.bauction.Main` |
| Команда | `/bauc` (алиасы: `/ah`, `/auc`) |

## Назначение

BAuction - это плагин **аукциона (Auction House)** для серверов Minecraft. Позволяет игрокам выставлять предметы на продажу, покупать предметы других игроков, просматривать каталог товаров с фильтрацией по категориям и сортировкой. Поддерживает как файловое хранилище, так и MySQL с синхронизацией между серверами через BungeeCord.

---

## Архитектура

### Модульная структура

```
BAuction-parent (pom.xml)
└── Core/            - Единственный модуль, содержит весь код плагина
```

### Ключевые пакеты

| Пакет | Назначение |
|---|---|
| `org.by1337.bauction` | Главный класс (`Main.java`) |
| `org.by1337.bauction.action` | Процессы покупки/продажи (BuyItemProcess, TakeItemProcess и т.д.) |
| `org.by1337.bauction.api.event` | API событий для внешних плагинов |
| `org.by1337.bauction.boost` | Система бустов (доп. слоты, время продажи) |
| `org.by1337.bauction.command.impl` | Реализация команд |
| `org.by1337.bauction.config` | Конфигурация и адаптеры |
| `org.by1337.bauction.db.kernel` | Ядро базы данных (FileDataBase, MysqlDb, SellItem, UnsoldItem, User) |
| `org.by1337.bauction.db.event` | Внутренние события БД |
| `org.by1337.bauction.hook.econ` | Интеграция с экономикой (Vault, PlayerPoints, BVault) |
| `org.by1337.bauction.lang` | Локализация (ru/en) |
| `org.by1337.bauction.menu` | GUI-меню (инвентарь Minecraft) |
| `org.by1337.bauction.network` | Сетевой слой для BungeeCord синхронизации |
| `org.by1337.bauction.search` | Поиск предметов (Trie - префиксное дерево) |
| `org.by1337.bauction.serialize` | Сериализация данных в бинарный формат |
| `org.by1337.bauction.placeholder` | Интеграция с PlaceholderAPI |
| `org.by1337.bmenu` | Встроенная библиотека меню (шейдится в пакет bauction) |

---

## Зависимости

### Обязательные
- **BLib** (`org.by1337.blib`) - библиотека автора, предоставляет: сериализацию ItemStack, систему команд, конфигурацию YAML, placeholder-систему, NBT-работу
- **PlaceholderAPI** - для плейсхолдеров в меню и сообщениях

### Опциональные (softdepend)
- **Vault** - экономика (основной вариант)
- **PlayerPoints** - альтернативная экономика (поинты)
- **BVault** - ещё одна альтернатива (от того же автора)

---

## Функциональность

### 1. Продажа предметов

**Команда:** `/ah sell <цена> [full|количество]`

- Игрок берёт предмет в руку и вводит команду
- Указывает цену (в пределах `offer-min-price` ... `offer-max-price`)
- Может продать весь стак (`full`) или часть (`количество`)
- Поддерживается продажа поштучно (`saleByThePiece`) если включено `allow-buy-count`
- Предмет проверяется на чёрный список (по тегам)
- Проверяется лимит слотов (по умолчанию 10 + бусты)
- Проверяется размер предмета (max 70KB, сжатие при >30KB)
- Время жизни офера по умолчанию 2 дня + бусты

**Код:** `SellCmd.java:36-88`

### 2. Покупка предметов

Два режима покупки:

#### a) Покупка целого стака (BuyItemProcess)
- Проверяет баланс покупателя
- Списывает деньги с покупателя
- Начисляет деньги продавцу (включая кросс-серверную передачу через MySQL)
- Передаёт предмет покупателю
- Уведомляет продавца если онлайн

**Код:** `BuyItemProcess.java:52-90`

#### b) Покупка части стака (BuyItemCountProcess)
- Позволяет купить N штук из стака
- Пересчитывает цену (priceForOne * count)
- Создаёт новый SellItem с остатком
- Обновляет статистику обоих игроков

**Код:** `FileDataBase.java:312-390`

### 3. Система меню (GUI)

7 типов меню, зарегистрированных как провайдеры:

| ID меню | Класс | Назначение |
|---|---|---|
| `home` | `HomeMenu` | Главное меню аукциона |
| `itemViewer` | `ItemViewerMenu` | Просмотр конкретного предмета |
| `selectCount` | `SelectCountMenu` | Выбор количества для покупки |
| `itemsForSale` | `ItemsForSaleMenu` | Список предметов на продажу (игрока) |
| `unsoldItems` | `UnsoldItemsMenu` | Непроданные предметы |
| `playerItemsView` | `PlayerItemsView` | Просмотр предметов конкретного игрока |
| `viewShulker` | `ViewShulkerMenu` | Просмотр содержимого шалкера |

Меню конфигурируются через YAML-файлы в папке `menu/`.

### 4. Категории и сортировка

#### Категории (фильтрация по тегам):
- Всё подряд (any)
- Инструменты (is_tool)
- Оружие (is_weapon)
- Блоки (is_block)
- Механизмы (tnt, redstone, piston...)
- Алхимия (brewing_stand, nether_wart...)
- Еда (is_edible)
- Зелья (potion, splash_potion...)
- Зачарование (enchanted_book, anvil...)
- Броня (is_armor)
- Уникальные предметы (spawner, is_spawn_agg)
- Донатные предметы
- Драгоценности (diamond, netherite, gold...)
- **Поиск** (специальная категория для `/ah search`)

#### Сортировка:
- Сначала новые / старые (по `sale_time`)
- Сначала дорогие / дешёвые (по `price`)
- Сначала дорогие / дешёвые за штуку (по `price_for_one`)

### 5. Система тегов

Каждый предмет получает набор тегов (`TagUtil`):
- Материал (например, `diamond_sword`)
- Зачарования (например, `sharpness`)
- Эффекты зелий
- Специальные теги: `is_tool`, `is_weapon`, `is_armor`, `is_block`, `is_edible`, `is_fuel`, `is_solid`, `is_record`, `has_gravity`, `is_flammable`, `is_burnable`

Теги используются для фильтрации по категориям и для чёрного списка.

### 6. Поиск

- Реализован через **Trie (префиксное дерево)**
- Класс `TrieManager` загружает названия предметов на языке сервера
- Команда `/ah search <название>` ищет по префиксу
- Tab-completion работает через Trie
- Поддерживается флаг `-полное_совпадение` для точного поиска

### 7. Система бустов

Бусты назначаются через permissions:
```yaml
boosts:
  - name: donat-1
    permission: 'auc.boost.donat1'
    external-slots: 2          # доп. слоты
    external-sell-time: '1d'   # доп. время продажи
```

`BoostManager` проверяет бусты каждые 5 секунд для онлайн-игроков и при входе.

### 8. PlaceholderAPI

Плейсхолдеры через `%bauction_...%`:
- `%bauction_ah_size_any%` - общее количество предметов
- `%bauction_ah_size_<category>%` - количество по категории
- `%bauction_player_deal_sum%` - сумма сделок игрока
- `%bauction_player_deal_count%` - количество сделок
- `%bauction_player_selling_item_count%` - количество выставленных предметов
- `%bauction_player_not_sold_item_count%` - количество непроданных
- `%bauction_player_external_slots_count%` - бонусные слоты
- `%bauction_player_external_sell_time%` - бонусное время продажи

---

## Хранение данных

### Файловое хранилище (по умолчанию)

- Данные в `plugins/BAuction/data/`
- `items.bauc` - предметы на продаже (бинарный формат)
- `users.bauc` - пользователи
- `unsoldItems.bauc` - непроданные предметы
- Сериализация через `DataOutputStream`/`DataInputStream`
- Класс `FileUtil` для чтения/записи

### MySQL

- Таблицы: `sell_items`, `unsold_items`, `users`, `logs`, `give_money`
- SQL-запросы выполняются асинхронно через очередь (`ConcurrentLinkedQueue`)
- Обрабатывается до 200 SQL-запросов за тик
- Система логов для синхронизации между серверами
- Поддержка миграций (`datafix/db/`)

---

## Сетевой слой (BungeeCord)

### PacketConnection

- Использует **Plugin Messaging Channel** (`BungeeCord` канал, подканал `bauction:main`)
- Пересылает пакеты через `Forward` на `ONLINE` серверы
- Собственный протокол с `ByteBuffer` и VarInt

### Типы пакетов:
- `PacketAddSellItem` - добавление предмета на продажу
- `PacketRemoveSellItem` - удаление предмета
- `PacketAddUnsoldItem` - добавление непроданного предмета
- `PacketRemoveUnsoldItem` - удаление непроданного
- `PacketUpdateUser` - обновление пользователя
- `PacketGiveMoneyRequest/Response` - кросс-серверная передача денег
- `PacketPingRequest/Response` - пинг между серверами
- `PacketSendMessage` - отправка сообщений между серверами

### Синхронизация

Двойная система синхронизации:
1. **Realtime** - через Plugin Messaging (пакеты)
2. **Fallback** - через MySQL logs (polling каждые 2 секунды)

Это обеспечивает надёжность: если пакет потерялся, данные подтянутся из MySQL.

---

## Потокобезопасность

- `DataBaseCore` помечен `@ThreadSafe`
- Используется `ReentrantReadWriteLock` для всех операций с данными
- БД загружается в отдельном потоке (`ThreadCreator`)
- SQL-запросы выполняются асинхронно
- Expired items checker работает асинхронно

---

## Система событий

### Внутренние события (Bukkit Events):
- `SellItemProcess` - перед продажей (отменяемое)
- `BuyItemProcess` - перед покупкой (отменяемое)
- `TakeItemProcess` - перед снятием с продажи (отменяемое)
- `TakeUnsoldItemProcess` - перед забором непроданного (отменяемое)
- `EventSellItem` - после продажи
- `EventBuyItem` - после покупки
- `EventBuyItemCount` - после покупки части
- `EventTakeItem` - после снятия
- `EventTakeUnsoldItem` - после забора непроданного

### Кастомная система событий (EventManager):
- `SELL_ITEM` - выставление на продажу
- `BUY_ITEM` - покупка
- `BUY_ITEM_TO_SELLER` - уведомление продавца о покупке
- `EXPIRED_ITEM` - истечение срока

Настраивается через `listener.yml` - можно назначить действия (сообщения, звуки, команды) на каждое событие.

---

## Команды

| Команда | Permission | Описание |
|---|---|---|
| `/ah` | `bauc.use` | Открыть главное меню аукциона |
| `/ah sell <цена> [full\|кол-во]` | `bauc.sell` | Выставить предмет на продажу |
| `/ah search <название>` | `bauc.search` | Поиск по названию |
| `/ah view <игрок>` | - | Просмотр предметов игрока |
| `/ah reload` | `bauc.admin` | Перезагрузка плагина |
| `/ah admin open <игрок>` | `bauc.admin` | Открыть аукцион для игрока |
| `/ah admin addTag <тег>` | `bauc.admin` | Добавить тег предмету |
| `/ah admin parse tags` | `bauc.parse` | Показать теги предмета в руке |
| `/ah admin parse nbt` | `bauc.parse` | Показать NBT предмета в руке |
| `/ah admin debug push` | `bauc.admin.debug` | Отладка - push |
| `/ah admin debug run` | `bauc.admin.debug` | Отладка - run |
| `/ah admin debug ping` | `bauc.admin.debug` | Пинг серверов |
| `/ah admin debug clear` | `bauc.admin.debug` | Очистка аукциона |
| `/ah admin debug stress` | `bauc.admin.debug` | Стресс-тест |

---

## Особенности реализации

### Сжатие предметов
- Предметы > 30KB автоматически сжимаются через BLib
- Максимальный размер предмета: 70KB (сжатый), 350KB (несжатый)
- Это важно для шалкер-боксов с большим количеством NBT-данных

### Истечение срока
- `expiredChecker` переносит просроченные предметы из `sell_items` в `unsold_items`
- `unsoldItemRemover` удаляет непроданные предметы через заданное время (по умолчанию 2 дня)
- Обработка батчами по 30 предметов за цикл

### Локализация
- Поддержка русского и английского языков
- Maven-плагин `lang-plugin` создаёт отдельные JAR для каждого языка
- Загрузка имён предметов из ассетов Minecraft (через AssetsManager/AssetsDownloader)

### Pipeline загрузки
- `PluginEnablePipeline` обеспечивает упорядоченную загрузку/выгрузку компонентов
- Каждый компонент регистрирует enable/disable шаги с зависимостями
- Корректная обработка ошибок при загрузке

### Метрики
- bStats (ID: 20300)

---

## Конфигурация

### config.yml
- Экономика (Vault/PlayerPoints/BVault)
- Бусты (доп. слоты и время через permissions)
- Лимиты (слоты, цена, размер предметов)
- Время продажи по умолчанию
- Чёрный список предметов
- Удаление просроченных предметов

### dbCfg.yml
- Тип БД (FILE/MYSQL)
- Параметры подключения MySQL
- Server ID для мультисерверной конфигурации

### sorting.yml
- Категории предметов (с тегами)
- Типы сортировки

### message.yml
- Все текстовые сообщения
- Формат времени

### listener.yml
- Действия на события (сообщения, команды, звуки)

### menu/*.yml
- Конфигурация GUI-меню (слоты, предметы, действия по клику)
