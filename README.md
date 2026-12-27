# NUR Dostavka — доставка посылок по Душанбе

Единый репозиторий всего проекта **Нур Доставка**: Android-приложение (отправитель + курьер + админ-панель), облачный backend (Supabase), серверная логика (Cloudflare Worker) и база данных.

Языки интерфейса: русский / тоҷикӣ / o'zbekcha.
Поддержка: +992 55 488 42 42 · Telegram-бот кодов: @NurKod_bot

---

## Структура репозитория

```
├── android/                 Android-приложение (Kotlin, Jetpack Compose)
│   ├── app/src/main/java/com/rork/app/
│   │   ├── model/           Модели данных (заказы, пользователи, оферта)
│   │   ├── data/            Хранилище, синхронизация (CloudSync, SupabaseConfig)
│   │   ├── ui/screens/      Экраны: отправитель, курьер, админ-панель
│   │   ├── ui/navigation/   Навигация
│   │   ├── i18n/            Строки RU/TJ/UZ
│   │   └── push/            Push-уведомления (Firebase)
│   └── app/google-services.json   Публичная конфигурация Firebase
├── backend/                 Edge-функции Supabase (Deno)
│   ├── functions/sync/      Синхронизация данных + рассылка FCM
│   ├── functions/delete-account/  Реальное удаление аккаунта (Google Play)
│   └── sql/schema.sql       Структура базы данных
├── functions/               Cloudflare Worker (TypeScript)
│   ├── index.ts             Telegram-бот, коды верификации, прокси sync
│   ├── verification-do.ts   Durable Object: связь «телефон ↔ чат Telegram»
│   ├── privacy.ts           Страница «Политика конфиденциальности»
│   └── delete-account.ts    Веб-страница удаления аккаунта
└── rork.json                Метаданные проекта (можно игнорировать)
```

Роли отправителя и курьера — это **одно приложение**: регистрация всегда создаёт отправителя, режим курьера включается кодом из Telegram-бота. Админ-панель тоже внутри приложения (вход по номеру + мастер-код).

---

## 1. Сборка Android APK (без Rork)

**Требования:** JDK 17, Android SDK (compileSdk 36), или просто Android Studio.

### Android Studio
1. File → Open → папка `android`.
2. Дождаться Gradle Sync (зависимости скачаются сами).
3. Меню Build → Build APK(s). Готовый файл: `app/build/outputs/apk/debug/app-debug.apk`.

### Командная строка (Linux/macOS/Windows)
```bash
cd android
./gradlew assembleDebug          # APK для тестов
# или ./gradlew bundleRelease    # AAB для Google Play
```
Готовый APK: `android/app/build/outputs/apk/debug/app-debug.apk`.

### Termux (Android)
Сборка в Termux возможна (`pkg install openjdk-17 aapt2 dx` + Android SDK), но
громоздка; рекомендуемая схема: код правится в Termux/OpenCode, коммитится в
GitHub, APK собирается в GitHub Actions или на любом ПК одной командой выше.

**Пакет:** `tj.nurdostavka.app`. Push-уведомления работают сразу — конфигурация
Firebase уже в `android/app/google-services.json` (публичный файл).
Адреса Supabase и Worker зашиты в `data/SupabaseConfig.kt` и
`data/VerificationService.kt` — при переезде на свои сервера правьте их.

---

## 2. Backend: Supabase (база данных + edge-функции)

Проект: `mrdvfhicgecaobahxvul` (region see консоль). Все данные лежат в одной
таблице `records`; доступ клиентов закрыт RLS — операции идут только через
edge-функции с service-role ключом.

### База данных
SQL Editor в консоли Supabase → вставить и выполнить `backend/sql/schema.sql`.

### Edge-функции
```bash
npm i -g supabase
cd backend
supabase login
supabase functions deploy sync           --project-ref mrdvfhicgecaobahxvul
supabase functions deploy delete-account --project-ref mrdvfhicgecaobahxvul
```
Секреты (значения смотрите в `.env.example`):
```bash
supabase secrets set SUPABASE_URL=... SUPABASE_ANON_KEY=... \
  SUPABASE_SERVICE_ROLE_KEY=... FCM_SERVICE_ACCOUNT=...
```
`FCM_SERVICE_ACCOUNT` — JSON-ключ сервисного аккаунта Firebase
(Firebase Console → Project Settings → Service Accounts → Generate key).

---

## 3. Сервер: Cloudflare Worker (бот, коды, приватность)

```bash
cd functions
npm i -g wrangler
wrangler deploy                       # привязки DO возьмутся из wrangler.jsonc
wrangler secret put TELEGRAM_BOT_TOKEN
# для локальной разработки:  cp .dev.vars.example .dev.vars && wrangler dev
```
После деплоя привяжите бота к новому адресу (один раз):
`curl "https://api.telegram.org/bot<ТОКЕН>/setWebhook?url=https://<работер>.workers.dev/api/telegram"`.

Что здесь живёт: генерация и отправка кодов в Telegram (`/api/request-code`,
webhook), страница `/privacy` (ссылка для Google Play), страница удаления
аккаунта, прокси синхронизации для сетей, где Supabase недоступен.

---

## 4. Секреты — чего в репозитории НЕТ и где их взять

| Секрет | Где живёт | Как получить |
|---|---|---|
| `SUPABASE_SERVICE_ROLE_KEY` | Секрет edge-функции | Консоль Supabase → Settings → API |
| `FCM_SERVICE_ACCOUNT` | Секрет edge-функции | Firebase → Service Accounts |
| `TELEGRAM_BOT_TOKEN` | Секрет Worker | @BotFather → /mybots → API Token |

Сами ключи не публикуются — см. `.env.example` в каждой папке.

---

## Разработка в VS Code / OpenCode

1. `git clone https://github.com/parviz22sul-byte/Nur-Dostavka.git`
2. Установите JDK 17 + Android Studio (или только SDK), откройте `android/`.
3. Правки бэкенда: папки `backend/` и `functions/` — деплой командами выше.
4. Коммитьте как обычно: `git add . && git commit -m "..." && git push`.

Приложение работает и без Rork-инфраструктуры: синхронизация, коды в Telegram,
push и страница приватности обслуживаются Supabase и Cloudflare напрямую.
