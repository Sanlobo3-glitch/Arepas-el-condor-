
begin;

create table public.order_events (
  id bigint generated always as identity primary key,
  order_id uuid not null references public.orders(id) on delete restrict,
  actor_user_id uuid references auth.users(id) on delete set null,
  event_type text not null check (event_type in ('created','status_changed','route_assigned','route_removed','delivery_date_changed','admin_note')),
  old_value jsonb,
  new_value jsonb,
  note text,
  created_at timestamptz not null default now()
);

create index order_events_order_created_idx on public.order_events(order_id, created_at desc);
alter table public.order_events enable row level security;

create policy order_events_read_customer_or_admin
on public.order_events for select to authenticated
using (
  exists (
    select 1 from public.orders o
    where o.id = order_id
      and (
        o.customer_id = (select auth.uid())
        or exists (
          select 1 from public.admin_users au
          where au.user_id = (select auth.uid()) and au.active = true
        )
      )
  )
);

create or replace function private.log_order_changes()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog
as $$
declare
  v_actor uuid;
begin
  v_actor := auth.uid();

  if tg_op = 'INSERT' then
    insert into public.order_events(order_id, actor_user_id, event_type, new_value)
    values (new.id, v_actor, 'created',
      jsonb_build_object('status', new.status, 'route_id', new.route_id, 'delivery_date', new.delivery_date));
    return new;
  end if;

  if old.status is distinct from new.status then
    insert into public.order_events(order_id, actor_user_id, event_type, old_value, new_value)
    values (new.id, v_actor, 'status_changed', to_jsonb(old.status), to_jsonb(new.status));
  end if;

  if old.route_id is distinct from new.route_id then
    insert into public.order_events(order_id, actor_user_id, event_type, old_value, new_value)
    values (
      new.id, v_actor,
      case when new.route_id is null then 'route_removed' else 'route_assigned' end,
      to_jsonb(old.route_id), to_jsonb(new.route_id)
    );
  end if;

  if old.delivery_date is distinct from new.delivery_date then
    insert into public.order_events(order_id, actor_user_id, event_type, old_value, new_value)
    values (new.id, v_actor, 'delivery_date_changed', to_jsonb(old.delivery_date), to_jsonb(new.delivery_date));
  end if;

  return new;
end;
$$;

revoke all on function private.log_order_changes() from public, anon, authenticated;

create trigger orders_log_insert
after insert on public.orders
for each row execute function private.log_order_changes();

create trigger orders_log_update
after update of status, route_id, delivery_date on public.orders
for each row execute function private.log_order_changes();

create or replace view public.admin_order_queue
with (security_invoker = true)
as
select
  o.id,
  o.order_number,
  o.customer_id,
  o.customer_name,
  o.customer_phone,
  o.delivery_address,
  o.neighborhood,
  o.delivery_notes,
  o.delivery_date,
  o.route_id,
  r.route_number,
  r.name as route_name,
  o.status,
  coalesce(t.total_cop, 0)::bigint as total_cop,
  o.created_at,
  o.updated_at
from public.orders o
left join public.delivery_routes r on r.id = o.route_id
left join public.order_totals t on t.order_id = o.id;

grant select on public.order_events to authenticated;
grant select on public.admin_order_queue to authenticated;
grant usage, select on sequence public.order_events_id_seq to authenticated;

commit;
