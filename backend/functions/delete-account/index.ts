/**
 * Delete-account edge function for the Nur Dostavka app.
 *
 * Permanently deletes a user account and all related personal data from the
 * Supabase `records` table. Auth: caller must send the project anon key in the
 * `apikey` header (direct PostgREST access is blocked by RLS; the service role
 * client here is the only path to the data).
 *
 * Request:  POST { "phone": "+992..." }
 * Response: { ok: true, deleted: { users: n, orders: n, ... } }
 *
 * Deletion rules:
 *  - users:                deleted (all accounts with the normalized phone)
 *  - fcm_tokens:           deleted (push tokens of the user)
 *  - notifications:        deleted (user's app notifications)
 *  - messages:             deleted (support chat of the user, threadId == userId)
 *  - orders:               deleted when the user was the SENDER (by id or phone)
 *  - multi_orders:         deleted when the user was the SENDER
 *  - order_chat:           deleted for the user's own messages and for deleted orders
 *  - order_history:        deleted for deleted orders
 *  - topups:               deleted (courier balance top-ups)
 *  - transactions:         deleted (courier balance history)
 *  - admin_notifications:  deleted when pointing at the user or deleted entities
 *  - orders where the user was only the COURIER are kept for the sender, but
 *    the courier identity is anonymized (courierId/courierName cleared).
 */

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

const PAGE = 1000;

type AnyRec = Record<string, unknown>;

interface Row {
  record_id: string;
  data: unknown;
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function normalizePhone(phone: unknown): string {
  return String(phone ?? "").replace(/\D/g, "").slice(-9);
}

function d(row: Row): AnyRec {
  return (row.data ?? {}) as AnyRec;
}

function isSet(v: unknown): v is string {
  return typeof v === "string" && v.length > 0;
}

async function fetchAll(supabase: ReturnType<typeof createClient>, collection: string): Promise<Row[]> {
  const rows: Row[] = [];
  let from = 0;
  while (true) {
    const { data, error } = await supabase
      .from("records")
      .select("record_id, data")
      .eq("collection", collection)
      .range(from, from + PAGE - 1);
    if (error) throw new Error(`fetch ${collection}: ${error.message}`);
    if (!data || data.length === 0) break;
    rows.push(...(data as Row[]));
    if (data.length < PAGE) break;
    from += PAGE;
  }
  return rows;
}

async function deleteRecords(
  supabase: ReturnType<typeof createClient>,
  collection: string,
  ids: string[],
): Promise<number> {
  for (let i = 0; i < ids.length; i += 100) {
    const chunk = ids.slice(i, i + 100);
    const { error } = await supabase
      .from("records")
      .delete()
      .eq("collection", collection)
      .in("record_id", chunk);
    if (error) throw new Error(`delete ${collection}: ${error.message}`);
  }
  return ids.length;
}

/** Clears the courier identity on orders where the deleted user was the courier. */
async function anonymizeCourierOrders(supabase: ReturnType<typeof createClient>, rows: Row[]): Promise<void> {
  for (const row of rows) {
    const data = d(row);
    const { error } = await supabase
      .from("records")
      .update({
        data: {
          ...data,
          courierId: null,
          courierName: null,
          courierProgress: 0,
        },
      })
      .eq("collection", "orders")
      .eq("record_id", row.record_id);
    if (error) console.error("anonymize order failed:", row.record_id, error.message);
  }
}

async function anonymizeCourierMultiOrders(supabase: ReturnType<typeof createClient>, rows: Row[]): Promise<void> {
  for (const row of rows) {
    const { error } = await supabase
      .from("records")
      .update({ data: { ...d(row), courierId: null, courierName: null } })
      .eq("collection", "multi_orders")
      .eq("record_id", row.record_id);
    if (error) console.error("anonymize multi_order failed:", row.record_id, error.message);
  }
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return json({ ok: false, error: "method_not_allowed" }, 405);
  }

  const apiKey = req.headers.get("apikey");
  if (!apiKey || apiKey !== Deno.env.get("SUPABASE_ANON_KEY")) {
    return json({ ok: false, error: "unauthorized" }, 401);
  }

  let body: { phone?: string };
  try {
    body = await req.json() as { phone?: string };
  } catch {
    return json({ ok: false, error: "invalid_json" }, 400);
  }

  const normalized = normalizePhone(body.phone);
  if (!normalized) {
    return json({ ok: false, error: "invalid_phone" }, 400);
  }

  const supabase = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
  );

  try {
    // ---- Locate the user(s) ----
    const users = await fetchAll(supabase, "users");
    const userRows = users.filter((r) => normalizePhone(d(r).phone) === normalized);
    const userIds = new Set(userRows.map((r) => r.record_id));

    if (userIds.size === 0) {
      // Nothing to delete (already removed) — report success (idempotent).
      return json({ ok: true, deleted: { users: 0 } });
    }

    // ---- Collect related records ----
    const orders = await fetchAll(supabase, "orders");
    const senderOrderRows = orders.filter((r) => {
      const data = d(r);
      return (
        (isSet(data.senderId) && userIds.has(data.senderId)) ||
        normalizePhone(data.senderPhone) === normalized
      );
    });
    const senderOrderIds = new Set(senderOrderRows.map((r) => r.record_id));
    const courierOnlyOrderRows = orders.filter(
      (r) => isSet(d(r).courierId) && userIds.has(d(r).courierId) && !senderOrderIds.has(r.record_id),
    );

    const multiOrders = await fetchAll(supabase, "multi_orders");
    const senderMultiRows = multiOrders.filter((r) => {
      const data = d(r);
      return (
        (isSet(data.senderId) && userIds.has(data.senderId)) ||
        normalizePhone(data.senderPhone) === normalized
      );
    });
    const courierOnlyMultiRows = multiOrders.filter(
      (r) => isSet(d(r).courierId) && userIds.has(d(r).courierId) && !senderMultiRows.includes(r),
    );

    const topups = await fetchAll(supabase, "topups");
    const topupRows = topups.filter((r) => isSet(d(r).courierId) && userIds.has(d(r).courierId));

    const transactions = await fetchAll(supabase, "transactions");
    const transactionRows = transactions.filter((r) => isSet(d(r).courierId) && userIds.has(d(r).courierId));

    const messages = await fetchAll(supabase, "messages");
    const messageRows = messages.filter((r) => isSet(d(r).threadId) && userIds.has(d(r).threadId));

    const notifications = await fetchAll(supabase, "notifications");
    const notificationRows = notifications.filter((r) => isSet(d(r).userId) && userIds.has(d(r).userId));

    const orderChat = await fetchAll(supabase, "order_chat");
    const orderChatRows = orderChat.filter((r) => {
      const data = d(r);
      return (
        (isSet(data.fromUserId) && userIds.has(data.fromUserId)) ||
        (isSet(data.orderId) && senderOrderIds.has(data.orderId))
      );
    });

    const orderHistory = await fetchAll(supabase, "order_history");
    const orderHistoryRows = orderHistory.filter(
      (r) => isSet(d(r).orderId) && senderOrderIds.has(d(r).orderId),
    );

    const fcmTokens = await fetchAll(supabase, "fcm_tokens");
    const fcmRows = fcmTokens.filter((r) => isSet(d(r).userId) && userIds.has(d(r).userId));

    const adminNotifs = await fetchAll(supabase, "admin_notifications");
    const adminNotifRows = adminNotifs.filter((r) => {
      const target = d(r).targetId;
      if (!isSet(target)) return false;
      return userIds.has(target) || senderOrderIds.has(target) || topupRows.some((t) => t.record_id === target);
    });

    // ---- Delete ----
    const deleted: Record<string, number> = {};
    deleted.users = await deleteRecords(supabase, "users", [...userIds]);
    deleted.orders = await deleteRecords(supabase, "orders", [...senderOrderIds]);
    deleted.multi_orders = await deleteRecords(
      supabase,
      "multi_orders",
      senderMultiRows.map((r) => r.record_id),
    );
    deleted.topups = await deleteRecords(supabase, "topups", topupRows.map((r) => r.record_id));
    deleted.transactions = await deleteRecords(supabase, "transactions", transactionRows.map((r) => r.record_id));
    deleted.messages = await deleteRecords(supabase, "messages", messageRows.map((r) => r.record_id));
    deleted.notifications = await deleteRecords(supabase, "notifications", notificationRows.map((r) => r.record_id));
    deleted.order_chat = await deleteRecords(supabase, "order_chat", orderChatRows.map((r) => r.record_id));
    deleted.order_history = await deleteRecords(supabase, "order_history", orderHistoryRows.map((r) => r.record_id));
    deleted.fcm_tokens = await deleteRecords(supabase, "fcm_tokens", fcmRows.map((r) => r.record_id));
    deleted.admin_notifications = await deleteRecords(supabase, "admin_notifications", adminNotifRows.map((r) => r.record_id));

    // ---- Anonymize orders kept for other parties ----
    await anonymizeCourierOrders(supabase, courierOnlyOrderRows);
    await anonymizeCourierMultiOrders(supabase, courierOnlyMultiRows);

    // Leave an anonymous tombstone ({"deleted": true}, no personal data) in
    // place of the user record so the user's devices learn that the account
    // was deleted (admin-approved) and log out on their next sync.
    for (const r of userRows) {
      const { error: tombstoneError } = await supabase.rpc("sync_push", {
        p_collection: "users",
        p_record_id: r.record_id,
        p_client_updated_at: Date.now(),
        p_data: { deleted: true },
      });
      if (tombstoneError) console.error("tombstone failed:", r.record_id, tombstoneError.message);
    }

    console.log("delete-account done:", JSON.stringify({ normalized, deleted }));
    return json({ ok: true, deleted });
  } catch (e) {
    console.error("delete-account failed:", e);
    return json({ ok: false, error: "delete_failed", detail: String(e) }, 500);
  }
});
