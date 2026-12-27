create or replace function private.enqueue_new_order_notification()
returns trigger
language plpgsql
security definer
set search_path = 'pg_catalog'
as $function$
declare
  v_secret text;
begin
  if new.event_type <> 'created' then
    return new;
  end if;

  select decrypted_secret
    into v_secret
  from vault.decrypted_secrets
  where name = 'ORDER_NOTIFY_WEBHOOK_SECRET'
  limit 1;

  if v_secret is null or length(v_secret) = 0 then
    raise warning 'New order notification secret is unavailable; event % was not dispatched', new.id;
    return new;
  end if;

  perform net.http_post(
    url := 'https://bznceibkjlkwuhwedckm.supabase.co/functions/v1/notify-new-order',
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
    raise warning 'New order notification dispatch failed for event % (SQLSTATE %)', new.id, SQLSTATE;
    return new;
end;
$function$;

drop trigger if exists orders_notify_new_order on public.order_events;

create trigger orders_notify_new_order
after insert on public.order_events
for each row
when (new.event_type = 'created')
execute function private.enqueue_new_order_notification();