
create table if not exists public.order_notification_deliveries (
  id uuid primary key default gen_random_uuid(),
  event_id bigint not null references public.order_events(id) on delete cascade,
  device_token_id uuid not null references public.device_tokens(id) on delete cascade,
  order_id uuid not null references public.orders(id) on delete cascade,
  delivery_status text not null default 'processing'
    check (delivery_status in ('processing','sent','failed')),
  error_code text,
  sent_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint order_notification_deliveries_event_device_key unique (event_id, device_token_id)
);

create index if not exists order_notification_deliveries_order_id_idx
  on public.order_notification_deliveries(order_id);

alter table public.order_notification_deliveries enable row level security;
revoke all on public.order_notification_deliveries from anon, authenticated;
grant all on public.order_notification_deliveries to service_role;

create or replace function private.enqueue_order_status_notification()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog
as $function$
declare
  v_secret text;
begin
  if new.event_type <> 'status_changed' then
    return new;
  end if;

  select decrypted_secret
    into v_secret
  from vault.decrypted_secrets
  where name = 'ORDER_NOTIFY_WEBHOOK_SECRET'
  limit 1;

  if v_secret is null or length(v_secret) = 0 then
    raise warning 'Order status notification secret is unavailable; event % was not dispatched', new.id;
    return new;
  end if;

  perform net.http_post(
    url := 'https://bznceibkjlkwuhwedckm.supabase.co/functions/v1/notify-order-status',
    body := jsonb_build_object('event_id', new.id),
    headers := jsonb_build_object(
      'Content-Type', 'application/json',
      'x-order-notify-secret', v_secret
    ),
    timeout_milliseconds := 5000
  );

  return new;
exception
  when others then
    raise warning 'Order status notification dispatch failed for event % (SQLSTATE %)', new.id, SQLSTATE;
    return new;
end;
$function$;

drop trigger if exists orders_notify_status_change on public.order_events;

create trigger orders_notify_status_change
after insert on public.order_events
for each row
when (new.event_type = 'status_changed')
execute function private.enqueue_order_status_notification();
