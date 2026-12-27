# Нур Доставка (NUR Dostavka)

Приложение доставки посылок по Душанбе: отправители заказывают курьера, курьеры берут заказы. Android (Kotlin, Jetpack Compose) + облачный backend (Supabase edge functions, Cloudflare Worker).

## Структура
- `android/` — исходный код Android-приложения (Kotlin, Compose)
- `backend/` — edge-функции Supabase (sync, delete-account)
- `functions/` — Cloudflare Worker (Telegram-бот, коды верификации, прокси синхронизации, страница удаления аккаунта)
