/**
 * Sync edge function for the Nur Dostavka app.
 *
 * Implements last-write-wins record sync over the `records` table:
 *  - pushes: upserts of records changed on the device (only applied when the
 *    incoming client_updated_at is >= the stored one)
 *  - pull: all records with version > lastVersion, ordered ascending
 *  - push notifications: when a brand-new order (status SEARCHING) is pushed,
 *    every registered courier device gets an FCM "new order" notification —
 *    delivered even when the app is fully closed
 *
 * Auth: callers must send the project anon key in the `apikey` header.
 * Direct PostgREST access is blocked by RLS (no policies), so the service
 * role client here is the only path to the data.
 *
 * FCM sending requires the FCM_SERVICE_ACCOUNT secret (a Firebase service
 * account JSON with project_id, client_email, private_key). Without it the
 * function works normally and silently skips notifications.
 */

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
};

const PAGE_SIZE = 1000;

interface PushRecord {
  collection: string;
  recordId: string;
  clientUpdatedAt: number;
  data: unknown;
}

interface SyncRequest {
  lastVersion?: number;
  pushes?: PushRecord[];
}

interface PulledRow {
  collection: string;
  record_id: string;
  client_updated_at: number;
  data: unknown;
  version: number;
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

// ---------- Firebase Cloud Messaging ----------

interface ServiceAccount {
  project_id: string;
  client_email: string;
  private_key: string;
}

interface FcmTokenRecord {
  token?: string;
  userId?: string;
  role?: string;
  language?: string;
}

let cachedAccessToken: { token: string; expiresAt: number } | null = null;

function b64url(input: string): string {
  return btoa(input).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function bytesToB64url(bytes: Uint8Array): string {
  let bin = "";
  for (const b of bytes) bin += String.fromCharCode(b);
  return b64url(bin);
}

/**
 * Mints an OAuth2 access token for the FCM v1 API by signing a JWT with the
 * service account private key (RS256 via WebCrypto). Cached until shortly
 * before expiry.
 */
async function getFcmCredentials(): Promise<
  { accessToken: string; projectId: string } | null
> {
  const raw = Deno.env.get("FCM_SERVICE_ACCOUNT");
  if (!raw) return null;

  let sa: ServiceAccount;
  try {
    sa = JSON.parse(raw);
  } catch {
    console.error("FCM_SERVICE_ACCOUNT is not valid JSON");
    return null;
  }
  if (!sa.project_id || !sa.client_email || !sa.private_key) {
    console.error("FCM_SERVICE_ACCOUNT is missing required fields");
    return null;
  }

  if (cachedAccessToken && cachedAccessToken.expiresAt > Date.now() + 60_000) {
    return { accessToken: cachedAccessToken.token, projectId: sa.project_id };
  }

  try {
    const now = Math.floor(Date.now() / 1000);
    const header = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
    const claims = b64url(JSON.stringify({
      iss: sa.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: "https://oauth2.googleapis.com/token",
      iat: now,
      exp: now + 3600,
    }));

    const pem = sa.private_key.replace(/\\n/g, "\n");
    const pemBody = atob(
      pem.replace(/-----BEGIN PRIVATE KEY-----/, "").replace(/-----END PRIVATE KEY-----/, "").trim(),
    );
    const der = new Uint8Array(pemBody.length);
    for (let i = 0; i < pemBody.length; i++) der[i] = pemBody.charCodeAt(i);

    const key = await crypto.subtle.importKey(
      "pkcs8",
      der,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["sign"],
    );
    const signature = new Uint8Array(
      await crypto.subtle.sign(
        "RSASSA-PKCS1-v1_5",
        key,
        new TextEncoder().encode(`${header}.${claims}`),
      ),
    );
    const jwt = `${header}.${claims}.${bytesToB64url(signature)}`;

    const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: new URLSearchParams({
        grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
        assertion: jwt,
      }),
    });
    if (!tokenRes.ok) {
      console.error("FCM oauth token exchange failed:", await tokenRes.text());
      return null;
    }
    const tokenJson = await tokenRes.json();
    cachedAccessToken = {
      token: tokenJson.access_token,
      expiresAt: Date.now() + (tokenJson.expires_in ?? 3600) * 1000,
    };
    return { accessToken: cachedAccessToken.token, projectId: sa.project_id };
  } catch (e) {
    console.error("FCM credential minting failed:", e);
    return null;
  }
}

const ORDER_PUSH_TEXT: Record<string, { title: string; body: string }> = {
  RU: {
    title: "Новый заказ!",
    body: "Появился новый заказ — зайдите в приложение и заберите его",
  },
  TJ: {
    title: "Фармоиши нав!",
    body: "Фармоиши нав пайдо шуд — ба барнома ворид шавед ва онро гиред",
  },
  UZ: {
    title: "Yangi buyurtma!",
    body: "Yangi buyurtma paydo bo‘ldi — ilovaga kiring va uni olib boring",
  },
};

/**
 * Sends one "new order" notification to every registered courier device.
 * Excludes the devices of the senders who created the order(s). Best effort —
 * never throws: a push failure must not break the sync round trip.
 */
async function notifyCouriersAboutNewOrder(
  supabase: ReturnType<typeof createClient>,
  excludeUserIds: Set<string>,
): Promise<void> {
  try {
    const creds = await getFcmCredentials();
    if (!creds) return; // Firebase not configured yet — skip silently

    const { data: tokenRows, error } = await supabase
      .from("records")
      .select("record_id, data")
      .eq("collection", "fcm_tokens")
      .limit(1000);
    if (error || !tokenRows?.length) return;

    for (const row of tokenRows) {
      const record = (row.data ?? {}) as FcmTokenRecord;
      if (!record.token) continue;
      if (record.role !== "COURIER") continue;
      if (record.userId && excludeUserIds.has(record.userId)) continue;

      const text = ORDER_PUSH_TEXT[record.language ?? "RU"] ?? ORDER_PUSH_TEXT.RU;
      const sendRes = await fetch(
        `https://fcm.googleapis.com/v1/projects/${creds.projectId}/messages:send`,
        {
          method: "POST",
          headers: {
            Authorization: `Bearer ${creds.accessToken}`,
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            message: {
              token: record.token,
              notification: { title: text.title, body: text.body },
              android: {
                priority: "HIGH",
                notification: { channel_id: "new_orders" },
              },
              data: { type: "new_order" },
            },
          }),
        },
      );
      if (sendRes.status === 404 || sendRes.status === 410) {
        // Token no longer registered (app removed / device reset) — clean up.
        await supabase
          .from("records")
          .delete()
          .eq("collection", "fcm_tokens")
          .eq("record_id", row.record_id);
      } else if (!sendRes.ok) {
        console.error("FCM send failed:", sendRes.status, await sendRes.text());
      }
    }
  } catch (e) {
    console.error("FCM notify failed:", e);
  }
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (req.method !== "POST") {
    return json({ error: "method_not_allowed" }, 405);
  }

  const apiKey = req.headers.get("apikey");
  if (!apiKey || apiKey !== Deno.env.get("SUPABASE_ANON_KEY")) {
    return json({ error: "unauthorized" }, 401);
  }

  let body: SyncRequest;
  try {
    body = await req.json() as SyncRequest;
  } catch {
    return json({ error: "invalid_json" }, 400);
  }

  const supabase = createClient(
    Deno.env.get("SUPABASE_URL")!,
    Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!,
  );

  // ---- Apply pushes (last-write-wins by client_updated_at) ----
  const pushes = body.pushes ?? [];
  const newOrderSenderIds = new Set<string>();
  let hasNewOrder = false;

  for (const p of pushes) {
    if (!p || typeof p.collection !== "string" || typeof p.recordId !== "string" || p.data === undefined) {
      continue;
    }

    // A brand-new SEARCHING order (no row on the server yet) means couriers
    // should be notified. Existence is checked BEFORE the upsert so re-pushed
    // or updated orders never trigger a second notification.
    if (p.collection === "orders") {
      const data = p.data as Record<string, unknown> | null;
      if (data?.status === "SEARCHING") {
        const { data: existing } = await supabase
          .from("records")
          .select("record_id")
          .eq("collection", "orders")
          .eq("record_id", p.recordId)
          .maybeSingle();
        if (!existing) {
          hasNewOrder = true;
          const senderId = data.senderId;
          if (typeof senderId === "string" && senderId) {
            newOrderSenderIds.add(senderId);
          }
        }
      }
    }

    const { error } = await supabase.rpc("sync_push", {
      p_collection: p.collection,
      p_record_id: p.recordId,
      p_client_updated_at: typeof p.clientUpdatedAt === "number" ? p.clientUpdatedAt : 0,
      p_data: p.data,
    });
    if (error) {
      console.error("sync_push error:", error);
      return json({ error: "push_failed", detail: error.message }, 500);
    }
  }

  // ---- Push notification about the new order(s) ----
  if (hasNewOrder) {
    await notifyCouriersAboutNewOrder(supabase, newOrderSenderIds);
  }

  // ---- Pull everything newer than lastVersion ----
  const lastVersion =
    typeof body.lastVersion === "number" && body.lastVersion > 0 ? body.lastVersion : 0;

  const records: PulledRow[] = [];
  let cursor = lastVersion;
  while (true) {
    const { data, error } = await supabase
      .from("records")
      .select("collection, record_id, client_updated_at, data, version")
      .gt("version", cursor)
      .order("version", { ascending: true })
      .limit(PAGE_SIZE);

    if (error) {
      console.error("sync pull error:", error);
      return json({ error: "pull_failed", detail: error.message }, 500);
    }
    if (!data || data.length === 0) break;

    for (const row of data as PulledRow[]) {
      records.push({
        collection: row.collection,
        record_id: row.record_id,
        client_updated_at: row.client_updated_at,
        data: row.data,
        version: row.version,
      });
      cursor = row.version;
    }
    if (data.length < PAGE_SIZE) break;
  }

  // ---- Server's absolute max version ----
  // The client compares it with its own lastVersion to detect server-side
  // data loss (e.g. the project was restored to an older backup) and
  // re-seeds the cloud from its local data.
  const { data: maxRows } = await supabase
    .from("records")
    .select("version")
    .order("version", { ascending: false })
    .limit(1);
  const serverVersion = Number(maxRows?.[0]?.version ?? 0);

  return json({ version: cursor, serverVersion, records });
});
