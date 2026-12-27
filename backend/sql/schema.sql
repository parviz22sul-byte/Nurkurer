-- ============================================================
-- NUR Dostavka: структура базы данных (Supabase / PostgreSQL)
-- Единая таблица записей + функция атомарного upsert.
-- Применять в SQL Editor проекта Supabase (или supabase db push).
-- ============================================================

-- Все данные приложения (пользователи, заказы, чаты, платежи и т.д.)
-- хранятся в одной таблице records: коллекция + id записи + JSON.
create table if not exists public.records (
  collection        text        not null,
  record_id         text        not null,
  client_updated_at bigint      not null default 0,
  data              jsonb       not null,
  version           bigint      not null default nextval('records_version_seq'::regclass),
  primary key (collection, record_id)
);

create index if not exists records_version_idx on public.records (version);

-- RLS: прямой доступ клиентов закрыт. Все операции идут через
-- edge-функции (service role) или наш Cloudflare Worker.
alter table public.records enable row level security;

-- Атомарный upsert с политикой last-write-wins:
-- входящая запись применяется, только если её client_updated_at
-- не старее хранимой.
create or replace function public.sync_push(
  p_collection text,
  p_record_id text,
  p_client_updated_at bigint,
  p_data jsonb
) returns void
language plpgsql
security definer
as $$
begin
  insert into public.records (collection, record_id, client_updated_at, data)
  values (p_collection, p_record_id, p_client_updated_at, p_data)
  on conflict (collection, record_id) do update
    set client_updated_at = excluded.client_updated_at,
        data = excluded.data,
        version = nextval('records_version_seq'::regclass)
    where excluded.client_updated_at >= records.client_updated_at;
end;
$$;
