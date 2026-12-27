
-- Optional customer PIN is device-local. The database stores only reset state and recovery audit.
alter table public.customer_profiles
  add column if not exists phone_normalized text
    generated always as (nullif(regexp_replace(coalesce(phone, ''), '[^0-9]', '', 'g'), '')) stored,
  add column if not exists pin_reset_version bigint not null default 0
    check (pin_reset_version >= 0);

create index if not exists customer_profiles_phone_normalized_idx
  on public.customer_profiles (phone_normalized)
  where phone_normalized is not null;

create schema if not exists private;

create table if not exists private.platform_admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  active boolean not null default true,
  created_at timestamptz not null default now()
);

alter table private.platform_admins enable row level security;
revoke all on private.platform_admins from public, anon, authenticated;

create table if not exists private.customer_pin_recovery_requests (
  id uuid primary key default gen_random_uuid(),
  customer_user_id uuid not null references auth.users(id) on delete cascade,
  phone_snapshot text not null,
  status text not null default 'pending'
    check (status in ('pending', 'approved', 'rejected', 'cancelled')),
  requested_at timestamptz not null default now(),
  resolved_at timestamptz,
  resolved_by uuid references auth.users(id),
  verification_note text,
  constraint customer_pin_recovery_resolution_check check (
    (status = 'pending' and resolved_at is null and resolved_by is null)
    or
    (status <> 'pending' and resolved_at is not null and resolved_by is not null)
  )
);

create unique index if not exists customer_pin_recovery_one_pending_per_customer
  on private.customer_pin_recovery_requests(customer_user_id)
  where status = 'pending';

create index if not exists customer_pin_recovery_phone_pending_idx
  on private.customer_pin_recovery_requests(phone_snapshot, requested_at desc)
  where status = 'pending';

alter table private.customer_pin_recovery_requests enable row level security;
revoke all on private.customer_pin_recovery_requests from public, anon, authenticated;

-- A customer can request recovery only for their own authenticated session/profile.
create or replace function public.request_customer_pin_recovery()
returns uuid
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_phone text;
  v_request_id uuid;
begin
  if v_user_id is null then
    raise exception 'authentication_required' using errcode = '28000';
  end if;

  select p.phone_normalized
    into v_phone
  from public.customer_profiles p
  where p.user_id = v_user_id;

  if v_phone is null or length(v_phone) < 7 then
    raise exception 'customer_phone_required' using errcode = '22023';
  end if;

  perform pg_advisory_xact_lock(hashtextextended(v_user_id::text, 0));

  select r.id into v_request_id
  from private.customer_pin_recovery_requests r
  where r.customer_user_id = v_user_id
    and r.status = 'pending'
  order by r.requested_at desc
  limit 1;

  if v_request_id is null then
    insert into private.customer_pin_recovery_requests(customer_user_id, phone_snapshot)
    values (v_user_id, v_phone)
    returning id into v_request_id;
  end if;

  return v_request_id;
end;
$$;

-- Platform admins can locate only customers who have explicitly opened a recovery request.
create or replace function public.admin_find_customer_pin_recovery(p_phone text)
returns table (
  request_id uuid,
  customer_user_id uuid,
  customer_name text,
  customer_phone text,
  requested_at timestamptz
)
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_admin_id uuid := auth.uid();
  v_phone text := regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g');
begin
  if v_admin_id is null or not exists (
    select 1 from private.platform_admins pa
    where pa.user_id = v_admin_id and pa.active = true
  ) then
    raise exception 'platform_admin_required' using errcode = '42501';
  end if;

  if length(v_phone) < 7 or length(v_phone) > 15 then
    raise exception 'invalid_phone' using errcode = '22023';
  end if;

  return query
  select r.id, p.user_id, p.full_name, p.phone, r.requested_at
  from private.customer_pin_recovery_requests r
  join public.customer_profiles p on p.user_id = r.customer_user_id
  where r.status = 'pending'
    and p.phone_normalized = v_phone
    and r.phone_snapshot = v_phone
  order by r.requested_at desc;
end;
$$;

-- Approval increments a server-side version. The customer app compares it with
-- its locally stored version and then clears the old device PIN.
create or replace function public.admin_approve_customer_pin_reset(
  p_request_id uuid,
  p_verification_note text
)
returns bigint
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_admin_id uuid := auth.uid();
  v_customer_id uuid;
  v_version bigint;
  v_note text := btrim(coalesce(p_verification_note, ''));
begin
  if v_admin_id is null or not exists (
    select 1 from private.platform_admins pa
    where pa.user_id = v_admin_id and pa.active = true
  ) then
    raise exception 'platform_admin_required' using errcode = '42501';
  end if;

  if length(v_note) < 10 or length(v_note) > 500 then
    raise exception 'verification_note_required' using errcode = '22023';
  end if;

  select r.customer_user_id into v_customer_id
  from private.customer_pin_recovery_requests r
  where r.id = p_request_id and r.status = 'pending'
  for update;

  if v_customer_id is null then
    raise exception 'pending_recovery_not_found' using errcode = 'P0002';
  end if;

  update public.customer_profiles p
  set pin_reset_version = p.pin_reset_version + 1,
      updated_at = now()
  where p.user_id = v_customer_id
  returning p.pin_reset_version into v_version;

  if v_version is null then
    raise exception 'customer_profile_not_found' using errcode = 'P0002';
  end if;

  update private.customer_pin_recovery_requests
  set status = 'approved',
      resolved_at = now(),
      resolved_by = v_admin_id,
      verification_note = v_note
  where id = p_request_id;

  return v_version;
end;
$$;

revoke all on function public.request_customer_pin_recovery() from public, anon;
revoke all on function public.admin_find_customer_pin_recovery(text) from public, anon;
revoke all on function public.admin_approve_customer_pin_reset(uuid, text) from public, anon;

grant execute on function public.request_customer_pin_recovery() to authenticated;
grant execute on function public.admin_find_customer_pin_recovery(text) to authenticated;
grant execute on function public.admin_approve_customer_pin_reset(uuid, text) to authenticated;
