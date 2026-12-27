// Публичная страница «Удаление аккаунта» — требование Google Play для приложений,
// позволяющих создавать аккаунты. Открывается без авторизации, работает на телефоне.
//
//   GET  /delete-account              — HTML-форма
//   POST /api/delete-account-request  — приём заявки
//
// Заявка реально попадает в общую систему синхронизации: пользователю ставится
// deletionRequestedAt и создаётся админ-уведомление DELETE_REQUEST — точно так же,
// как это делает кнопка «Удалить аккаунт» внутри приложения. Само удаление
// выполняется админом (кнопка «Подтвердить удаление»), как и заведено в сервисе.

const CORS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...CORS, "Content-Type": "application/json" },
  });
}

function normalizePhone(phone: string): string {
  return phone.replace(/\D/g, "").slice(-9);
}

function phoneMatches(data: unknown, phone: string): boolean {
  const d = (data ?? {}) as Record<string, unknown>;
  return typeof d.phone === "string" && normalizePhone(d.phone) === phone;
}

// ---------- Простой лимит: не больше 5 заявок в час с одного IP ----------
// Состояние хранится в Durable Object — у Worker память между инстансами не сохраняется.

const RATE_LIMIT_MAX = 5;
const RATE_LIMIT_WINDOW = 60 * 60 * 1000;

type WorkerEnv = { DO: Fetcher };

async function dispatchToDO(env: WorkerEnv, path: string, body: Record<string, unknown>): Promise<Response> {
  const req = new Request(`https://internal${path}`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Rork-DO-Class": "VerificationDO",
      "X-Rork-DO-Id": "verification-store",
    },
    body: JSON.stringify(body),
  });
  return env.DO.fetch(req);
}

async function isRateLimited(env: WorkerEnv, ip: string): Promise<boolean> {
  try {
    const resp = await dispatchToDO(env, "/rate-check", {
      key: `del:${ip}`,
      windowMs: RATE_LIMIT_WINDOW,
      max: RATE_LIMIT_MAX,
    });
    const result = await resp.json() as { allowed?: boolean };
    return result.allowed === false;
  } catch {
    return false; // сбой лимитера не должен ломать приём заявок
  }
}

// ---------- Отправка в облако (тот же sync, что и у приложения) ----------

const SUPABASE_URL = "https://mrdvfhicgecaobahxvul.supabase.co";
const SUPABASE_ANON_KEY = "sb_publishable_h26iYaVvi_dFfMapZxfVuw_f4qUdc0o";

interface PulledRecord {
  collection: string;
  record_id: string;
  data: unknown;
}

async function syncCall(body: Record<string, unknown>): Promise<{
  ok: boolean;
  records?: PulledRecord[];
}> {
  const resp = await fetch(`${SUPABASE_URL}/functions/v1/sync`, {
    method: "POST",
    headers: { "Content-Type": "application/json", apikey: SUPABASE_ANON_KEY },
    body: JSON.stringify(body),
  });
  if (!resp.ok) return { ok: false };
  const parsed = (await resp.json()) as { records?: PulledRecord[] };
  return { ok: true, records: parsed.records ?? [] };
}

/** Повторная заявка на тот же номер в течение суток не создаёт дублей. */
function hasRecentRequest(records: PulledRecord[], phone: string, now: number): boolean {
  return records.some((r) => {
    if (r.collection !== "admin_notifications") return false;
    const d = (r.data ?? {}) as Record<string, unknown>;
    if (typeof d.body !== "string" || !d.body.includes(phone)) return false;
    return typeof d.timestamp === "number" && now - d.timestamp < 24 * 60 * 60 * 1000;
  });
}

export async function handleDeleteAccountRequest(request: Request, env: WorkerEnv): Promise<Response> {
  let payload: { phone?: string; hp?: string };
  try {
    payload = (await request.json()) as { phone?: string; hp?: string };
  } catch {
    return json({ success: false, error: "invalid_body" }, 400);
  }

  // Скрытое поле-ловушка для ботов: бот его заполнит — тихо отвечаем «ок».
  if (payload.hp) return json({ success: true });

  const phone = normalizePhone(payload.phone ?? "");
  if (phone.length !== 9) {
    return json({ success: false, error: "invalid_phone" }, 400);
  }

  const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
  if (await isRateLimited(env, ip)) {
    return json({ success: false, error: "rate_limited" }, 429);
  }

  const now = Date.now();
  const pull = await syncCall({ lastVersion: 0 });
  if (!pull.ok || !pull.records) {
    return json({ success: false, error: "service_unavailable" }, 502);
  }
  const records = pull.records;

  // Уже есть свежая заявка с этим номером — не дублируем.
  if (hasRecentRequest(records, phone, now)) {
    return json({ success: true, already: true });
  }

  const userRow = records.find((r) => r.collection === "users" && phoneMatches(r.data, phone));
  let bodyText = `Веб-форма · +992 ${phone}`;
  let targetId = "";

  if (userRow) {
    const user = { ...((userRow.data ?? {}) as Record<string, unknown>) };

    // Аккаунт уже удалён или это админ: отвечаем нейтрально, ничего не меняем
    // (не раскрываем статус чужого номера и не даём удалить админа через форму).
    if (user.deleted === true || user.role === "ADMIN") {
      return json({ success: true, already: true });
    }
    if (typeof user.deletionRequestedAt === "number" && user.deletionRequestedAt > 0) {
      return json({ success: true, already: true });
    }

    // Помечаем запрос на удаление — админ увидит его во вкладке «Удаление».
    user.deletionRequestedAt = now;
    targetId = String(userRow.record_id);
    bodyText = `${String(user.name ?? "")} · ${String(user.phone ?? phone)} · веб-форма`;

    const pushUser = await syncCall({
      pushes: [{ collection: "users", recordId: userRow.record_id, clientUpdatedAt: now, data: user }],
    });
    if (!pushUser.ok) return json({ success: false, error: "service_unavailable" }, 502);
  }

  // Админ-уведомление — тот же тип, что создаёт приложение.
  const notifId = crypto.randomUUID();
  const pushNotif = await syncCall({
    pushes: [
      {
        collection: "admin_notifications",
        recordId: notifId,
        clientUpdatedAt: now,
        data: {
          id: notifId,
          type: "DELETE_REQUEST",
          titleKey: "admin_delete_request_title",
          body: bodyText,
          targetId,
          timestamp: now,
          read: false,
        },
      },
    ],
  });
  if (!pushNotif.ok) return json({ success: false, error: "service_unavailable" }, 502);

  return json({ success: true });
}

// ---------- Страница ----------

export function deleteAccountPageResponse(): Response {
  return new Response(PAGE, {
    status: 200,
    headers: { "Content-Type": "text/html; charset=utf-8" },
  });
}

const PAGE = `<!doctype html>
<html lang="ru">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="robots" content="noindex">
<title>Удаление аккаунта — NUR Dostavka</title>
<style>
  :root { color-scheme: light; }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Arial, sans-serif;
    background: #f4f5f7;
    color: #1a1a2e;
    line-height: 1.65;
  }
  .wrap { max-width: 760px; margin: 0 auto; padding: 24px 18px 64px; }
  .logo {
    text-align: center;
    padding: 28px 16px 20px;
    background: #1a1a2e;
    color: #fff;
    border-radius: 0 0 20px 20px;
    margin: -24px -18px 24px;
  }
  .logo .mark { font-size: 30px; font-weight: 800; letter-spacing: 2px; color: #f5c542; }
  .logo .sub { font-size: 14px; opacity: .85; margin-top: 4px; }
  h1 { font-size: 24px; margin: 8px 0 4px; }
  h2 { font-size: 18px; margin: 28px 0 8px; color: #1a1a2e; }
  p, li { font-size: 15px; }
  ul, ol { padding-left: 22px; margin: 8px 0; }
  li { margin: 4px 0; }
  .card {
    background: #fff;
    border-radius: 14px;
    padding: 18px 20px;
    box-shadow: 0 1px 3px rgba(26,26,46,.08);
    margin-bottom: 16px;
  }
  .meta { font-size: 13px; color: #6b7280; }
  label { font-size: 14px; font-weight: 600; display: block; margin-bottom: 6px; }
  .phoneRow { display: flex; align-items: stretch; }
  .phoneRow .prefix {
    display: flex; align-items: center;
    padding: 0 12px;
    background: #eef0f4;
    border: 1px solid #d7dbe2;
    border-right: none;
    border-radius: 12px 0 0 12px;
    font-weight: 700; font-size: 16px; color: #1a1a2e;
  }
  .phoneRow input {
    flex: 1; min-width: 0;
    padding: 14px 12px;
    font-size: 18px;
    border: 1px solid #d7dbe2;
    border-radius: 0 12px 12px 0;
    outline: none;
    letter-spacing: .5px;
  }
  .phoneRow input:focus { border-color: #1a1a2e; }
  .btn {
    width: 100%;
    margin-top: 14px;
    padding: 16px;
    font-size: 17px;
    font-weight: 700;
    color: #fff;
    background: #d33;
    border: none;
    border-radius: 12px;
    cursor: pointer;
  }
  .btn:active { transform: scale(.99); }
  .btn:disabled { opacity: .6; cursor: default; }
  .status { display: none; margin-top: 14px; padding: 12px 14px; border-radius: 10px; font-size: 15px; }
  .status.err { display: block; background: #fdecec; color: #a11; }
  .ok-box { display: none; background: #e9f9ef; border: 1px solid #b7e4c7; border-radius: 14px; padding: 18px 20px; }
  .ok-box h2 { margin: 0 0 6px; color: #14713d; font-size: 18px; }
  .warn {
    background: #fff7e6;
    border: 1px solid #f2d18b;
    border-radius: 14px;
    padding: 16px 20px;
  }
  .warn b { color: #9a6b00; }
  .footer { margin-top: 24px; text-align: center; font-size: 13px; color: #6b7280; }
  .footer a { color: #1a1a2e; font-weight: 600; text-decoration: none; }
  .hp { position: absolute; left: -9999px; opacity: 0; height: 0; width: 0; }
  @media (min-width: 640px) { .wrap { padding: 32px 24px 80px; } h1 { font-size: 28px; } }
</style>
</head>
<body>
<div class="logo">
  <div class="mark">NUR DOSTAVKA</div>
  <div class="sub">Сервис доставки посылок · Душанбе</div>
</div>
<div class="wrap">

<h1>Удаление аккаунта</h1>
<p class="meta">NUR Dostavka · запрос на удаление аккаунта и персональных данных</p>

<div class="ok-box" id="okBox">
  <h2>✅ Запрос отправлен</h2>
  <p>Ваш запрос на удаление аккаунта принят и передан администратору сервиса.
  После проверки администратор подтвердит удаление — обычно это занимает до 24 часов.
  Все данные аккаунта будут удалены без возможности восстановления.</p>
  <p class="meta" id="okExtra"></p>
</div>

<div class="card" id="formCard">
  <label for="phone">Ваш номер телефона</label>
  <div class="phoneRow">
    <div class="prefix">+992</div>
    <input id="phone" type="tel" inputmode="numeric" autocomplete="tel" placeholder="55 488 42 42" maxlength="13">
  </div>
  <input class="hp" id="hp" type="text" name="company" tabindex="-1" autocomplete="off">
  <button class="btn" id="btn" type="button">Запросить удаление аккаунта</button>
  <div class="status" id="status"></div>
  <p class="meta" style="margin-bottom:0">Удалить аккаунт также можно в приложении:
  профиль → «Удалить аккаунт».</p>
</div>

<div class="card">
  <h2 style="margin-top:0">Как это работает</h2>
  <ol>
    <li>Введите номер телефона, на который зарегистрирован ваш аккаунт.</li>
    <li>Нажмите кнопку «Запросить удаление аккаунта» — заявка уйдёт администратору сервиса.</li>
    <li>Администратор проверит заявку и подтвердит удаление (обычно в течение 24 часов).</li>
    <li>После подтверждения ваша учётная запись и персональные данные удаляются с сервера.</li>
    <li>При попытке входа с удалённым номером приложение покажет, что аккаунт больше не существует.</li>
  </ol>
</div>

<div class="card">
  <h2 style="margin-top:0">Какие данные удаляются</h2>
  <ul>
    <li>учётная запись: имя, номер телефона, код входа;</li>
    <li>заказы и мульти-заказы, созданные вами;</li>
    <li>чаты с поддержкой и чаты по заказам;</li>
    <li>история заказов;</li>
    <li>пополнения баланса и транзакции;</li>
    <li>уведомления;</li>
    <li>токен устройства для push-уведомлений;</li>
    <li>для курьеров — документы и фото верификации, адрес, возраст, мессенджеры.</li>
  </ul>
</div>

<div class="card">
  <h2 style="margin-top:0">Что может сохраниться и на какой срок</h2>
  <ul>
    <li>заказы, где вы выступали только курьером, остаются у отправителя — но все ваши данные
    (имя, номер телефона) из них стираются;</li>
    <li>анонимная техническая пометка «аккаунт удалён» (без личных данных) — чтобы удаление
    не восстановилось при синхронизации;</li>
    <li>технические журналы сервера — до 90 дней;</li>
    <li>данные, хранение которых требуется законодательством Республики Таджикистан,
    — на установленный законом срок.</li>
  </ul>
</div>

<div class="warn card" style="background:#fff7e6">
  ⚠️ <b>Внимание: удаление необратимо.</b> После подтверждения администратором аккаунт
  и все связанные с ним данные будут удалены навсегда. Восстановить их будет невозможно.
  Если вы хотите просто сделать перерыв — можно не удалять аккаунт, а выйти из него.
</div>

<div class="footer">
  Вопросы по удалению: <a href="tel:+992554884242">+992 55 488 42 42</a><br>
  <a href="/privacy">Политика конфиденциальности</a> · NUR Dostavka © 2026
</div>

</div>

<script>
(function () {
  var btn = document.getElementById('btn');
  var input = document.getElementById('phone');
  var status = document.getElementById('status');

  function showError(msg) {
    status.className = 'status err';
    status.textContent = msg;
  }

  function submit() {
    var digits = input.value.replace(/\\D/g, '');
    if (digits.length < 9) {
      showError('Введите номер телефона (9 цифр после +992).');
      return;
    }
    btn.disabled = true;
    btn.textContent = 'Отправляем…';
    status.className = 'status';
    fetch('/api/delete-account-request', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ phone: digits, hp: document.getElementById('hp').value })
    }).then(function (r) { return r.json().then(function (d) { return { ok: r.ok, d: d }; }); })
      .then(function (res) {
        if (res.ok && res.d && res.d.success) {
          document.getElementById('formCard').style.display = 'none';
          var extra = document.getElementById('okExtra');
          if (res.d.already) extra.textContent = 'Запрос с этого номера уже был отправлен ранее — повторно отправлять не нужно.';
          document.getElementById('okBox').style.display = 'block';
          window.scrollTo({ top: 0, behavior: 'smooth' });
        } else if (res.d && res.d.error === 'invalid_phone') {
          showError('Номер указан неверно. Проверьте и попробуйте ещё раз.');
        } else if (res.d && res.d.error === 'rate_limited') {
          showError('Слишком много попыток. Попробуйте через час.');
        } else if (res.d && res.d.error === 'service_unavailable') {
          showError('Сервис временно недоступен. Попробуйте позже или позвоните: +992 55 488 42 42.');
        } else {
          showError('Не удалось отправить запрос. Попробуйте позже.');
        }
      })
      .catch(function () {
        showError('Нет связи с сервером. Проверьте интернет и попробуйте ещё раз.');
      })
      .then(function () {
        btn.disabled = false;
        btn.textContent = 'Запросить удаление аккаунта';
      });
  }

  btn.addEventListener('click', submit);
  input.addEventListener('keydown', function (e) { if (e.key === 'Enter') submit(); });
})();
</script>
</body>
</html>`;
