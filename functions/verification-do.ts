import { DurableObject } from "cloudflare:workers";

// Verification state for Telegram bot phone confirmation.
export class VerificationDO extends DurableObject {
  constructor(ctx: DurableObjectState, env: unknown) {
    super(ctx, env);
    this.ctx.storage.sql.exec(`
      CREATE TABLE IF NOT EXISTS verifications (
        phone TEXT PRIMARY KEY,
        phone_normalized TEXT NOT NULL,
        code TEXT,
        status TEXT NOT NULL,
        telegram_phone TEXT,
        created_at INTEGER NOT NULL,
        code_sent_at INTEGER
      )
    `);
    // Постоянная связка «номер телефона → чат Telegram»: после первой привязки
    // код можно отправлять в Telegram автоматически, без открытия бота.
    this.ctx.storage.sql.exec(`
      CREATE TABLE IF NOT EXISTS telegram_chats (
        phone_normalized TEXT PRIMARY KEY,
        chat_id INTEGER NOT NULL,
        updated_at INTEGER NOT NULL
      )
    `);
    // Простое окно ограничений для публичных форм (например, запрос удаления аккаунта).
    this.ctx.storage.sql.exec(`
      CREATE TABLE IF NOT EXISTS rate_hits (
        key TEXT NOT NULL,
        ts INTEGER NOT NULL
      )
    `);
    this.ctx.storage.sql.exec("CREATE INDEX IF NOT EXISTS idx_rate_hits_key ON rate_hits (key)");
  }

  override async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;
    const data = await request.json() as Record<string, string>;

    // Lazy cleanup of old entries (10 min TTL)
    this.ctx.storage.sql.exec(
      "DELETE FROM verifications WHERE created_at < ?",
      Date.now() - 10 * 60_000,
    );

    if (path === "/store-pending") {
      const phone = data.phone;
      const normalized = normalizePhone(phone);
      this.ctx.storage.sql.exec("DELETE FROM verifications WHERE phone = ?", phone);
      this.ctx.storage.sql.exec(
        `INSERT INTO verifications (phone, phone_normalized, code, status, telegram_phone, created_at, code_sent_at)
         VALUES (?, ?, NULL, 'pending', NULL, ?, NULL)`,
        phone, normalized, Date.now(),
      );
      return Response.json({ success: true });
    }

    if (path === "/find-by-phone") {
      const normalized = normalizePhone(data.phone);
      const rows = this.ctx.storage.sql
        .exec("SELECT phone FROM verifications WHERE phone_normalized = ? AND status = 'pending'", normalized)
        .toArray() as { phone: string }[];
      if (rows.length > 0) {
        return Response.json({ found: true, phone: rows[0].phone });
      }
      return Response.json({ found: false });
    }

    if (path === "/set-code") {
      // The master admin override code is reserved and must never be set by the Telegram bot.
      if (data.code === "0009") {
        return Response.json({ success: false, error: "reserved_code" }, { status: 403 });
      }
      this.ctx.storage.sql.exec(
        "UPDATE verifications SET code = ?, status = 'code_sent', telegram_phone = ?, code_sent_at = ? WHERE phone = ?",
        data.code, data.telegramPhone, Date.now(), data.phone,
      );
      return Response.json({ success: true });
    }

    if (path === "/save-chat") {
      const normalized = normalizePhone(data.phone);
      const chatId = Number(data.chatId);
      if (!normalized || !Number.isFinite(chatId)) {
        return Response.json({ success: false });
      }
      this.ctx.storage.sql.exec(
        `INSERT INTO telegram_chats (phone_normalized, chat_id, updated_at) VALUES (?, ?, ?)
         ON CONFLICT(phone_normalized) DO UPDATE SET chat_id = excluded.chat_id, updated_at = excluded.updated_at`,
        normalized, chatId, Date.now(),
      );
      return Response.json({ success: true });
    }

    if (path === "/get-chat") {
      const normalized = normalizePhone(data.phone);
      const rows = this.ctx.storage.sql
        .exec("SELECT chat_id FROM telegram_chats WHERE phone_normalized = ?", normalized)
        .toArray() as { chat_id: number }[];
      return Response.json({ chatId: rows.length > 0 ? rows[0].chat_id : null });
    }

    if (path === "/check-status") {
      const rows = this.ctx.storage.sql
        .exec("SELECT status FROM verifications WHERE phone = ?", data.phone)
        .toArray() as { status: string }[];
      if (rows.length === 0) return Response.json({ status: "not_found" });
      return Response.json({ status: rows[0].status });
    }

    if (path === "/verify-code") {
      const rows = this.ctx.storage.sql
        .exec("SELECT code FROM verifications WHERE phone = ?", data.phone)
        .toArray() as { code: string | null }[];
      if (rows.length === 0) return Response.json({ valid: false, error: "not_found" });
      // Universal master code 0009 always validates, including for admin's courier switch.
      if (data.code === "0009" || rows[0].code === data.code) {
        this.ctx.storage.sql.exec("UPDATE verifications SET status = 'verified' WHERE phone = ?", data.phone);
        return Response.json({ valid: true });
      }
      return Response.json({ valid: false, error: "wrong_code" });
    }

    if (path === "/rate-check") {
      // Учитываем попадание и отвечаем, не превысил ли клиент лимит за окно.
      const key = data.key ?? "unknown";
      const windowMs = Number(data.windowMs) || 60 * 60_000;
      const max = Number(data.max) || 5;
      this.ctx.storage.sql.exec("DELETE FROM rate_hits WHERE ts < ?", Date.now() - windowMs);
      const rows = this.ctx.storage.sql
        .exec("SELECT ts FROM rate_hits WHERE key = ? AND ts >= ?", key, Date.now() - windowMs)
        .toArray() as { ts: number }[];
      if (rows.length >= max) return Response.json({ allowed: false });
      this.ctx.storage.sql.exec("INSERT INTO rate_hits (key, ts) VALUES (?, ?)", key, Date.now());
      return Response.json({ allowed: true });
    }

    return new Response("not found", { status: 404 });
  }
}

function normalizePhone(phone: string): string {
  return phone.replace(/\D/g, "").slice(-9);
}
