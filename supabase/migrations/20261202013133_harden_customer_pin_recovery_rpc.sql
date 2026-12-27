
create or replace function private.request_customer_pin_recovery()
returns uuid language plpgsql security definer set search_path = '' as $$
declare
  v_user_id uuid := auth.uid();
  v_phone text;
  v_request_id uuid;
begin
  if v_user_id is null then raise exception 'authentication_required' using errcode = '28000'; end if;
  select p.phone_normalized into v_phone from public.customer_profiles p where p.user_id = v_user_id;
  if v_phone is null or length(v_phone) < 7 then raise exception 'customer_phone_required' using errcode = '22023'; end if;
  perform pg_advisory_xact_lock(hashtextextended(v_user_id::text, 0));
  select r.id into v_request_id from private.customer_pin_recovery_requests r
   where r.customer_user_id = v_user_id and r.status = 'pending'
   order by r.requested_at desc limit 1;
  if v_request_id is null then
    insert into private.customer_pin_recovery_requests(customer_user_id, phone_snapshot)
    values (v_user_id, v_phone) returning id into v_request_id;
  end if;
  return v_request_id;
end;
$$;

create or replace function private.admin_find_customer_pin_recovery(p_phone text)
returns table (request_id uuid, customer_user_id uuid, customer_name text, customer_phone text, requested_at timestamptz)
language plpgsql security definer set search_path = '' as $$
declare
  v_admin_id uuid := auth.uid();
  v_phone text := regexp_replace(coalesce(p_phone, ''), '[^0-9]', '', 'g');
begin
  if v_admin_id is null or not exists (
    select 1 from private.platform_admins pa where pa.user_id = v_admin_id and pa.active = true
  ) then raise exception 'platform_admin_required' using errcode = '42501'; end if;
  if length(v_phone) < 7 or length(v_phone) > 15 then raise exception 'invalid_phone' using errcode = '22023'; end if;
  return query
    select r.id, p.user_id, p.full_name, p.phone, r.requested_at
    from private.customer_pin_recovery_requests r
    join public.customer_profiles p on p.user_id = r.customer_user_id
    where r.status = 'pending' and p.phone_normalized = v_phone and r.phone_snapshot = v_phone
    order by r.requested_at desc;
end;
$$;

create or replace function private.admin_approve_customer_pin_reset(p_request_id uuid, p_verification_note text)
returns bigint language plpgsql security definer set search_path = '' as $$
declare
  v_admin_id uuid := auth.uid();
  v_customer_id uuid;
  v_version bigint;
  v_note text := btrim(coalesce(p_verification_note, ''));
begin
  if v_admin_id is null or not exists (
    select 1 from private.platform_admins pa where pa.user_id = v_admin_id and pa.active = true
  ) then raise exception 'platform_admin_required' using errcode = '42501'; end if;
  if length(v_note) < 10 or length(v_note) > 500 then
    raise exception 'verification_note_required' using errcode = '22023';
  end if;
  select r.customer_user_id into v_customer_id
  from private.customer_pin_recovery_requests r
  where r.id = p_request_id and r.status = 'pending' for update;
  if v_customer_id is null then raise exception 'pending_recovery_not_found' using errcode = 'P0002'; end if;
  update public.customer_profiles p
  set pin_reset_version = p.pin_reset_version + 1, updated_at = now()
  where p.user_id = v_customer_id returning p.pin_reset_version into v_version;
  if v_version is null then raise exception 'customer_profile_not_found' using errcode = 'P0002'; end if;
  update private.customer_pin_recovery_requests
  set status = 'approved', resolved_at = now(), resolved_by = v_admin_id, verification_note = v_note
  where id = p_request_id;
  return v_version;
end;
$$;

revoke all on function private.request_customer_pin_recovery() from public, anon, authenticated;
revoke all on function private.admin_find_customer_pin_recovery(text) from public, anon, authenticated;
revoke all on function private.admin_approve_customer_pin_reset(uuid, text) from public, anon, authenticated;
grant usage on schema private to authenticated;
grant execute on function private.request_customer_pin_recovery() to authenticated;
grant execute on function private.admin_find_customer_pin_recovery(text) to authenticated;
grant execute on function private.admin_approve_customer_pin_reset(uuid, text) to authenticated;

create or replace function public.request_customer_pin_recovery()
returns uuid language sql security invoker set search_path = '' as
$$ select private.request_customer_pin_recovery(); $$;

create or replace function public.admin_find_customer_pin_recovery(p_phone text)
returns table (request_id uuid, customer_user_id uuid, customer_name text, customer_phone text, requested_at timestamptz)
language sql security invoker set search_path = '' as
$$ select * from private.admin_find_customer_pin_recovery(p_phone); $$;

create or replace function public.admin_approve_customer_pin_reset(p_request_id uuid, p_verification_note text)
returns bigint language sql security invoker set search_path = '' as
$$ select private.admin_approve_customer_pin_reset(p_request_id, p_verification_note); $$;

revoke all on function public.request_customer_pin_recovery() from public, anon;
revoke all on function public.admin_find_customer_pin_recovery(text) from public, anon;
revoke all on function public.admin_approve_customer_pin_reset(uuid, text) from public, anon;
grant execute on function public.request_customer_pin_recovery() to authenticated;
grant execute on function public.admin_find_customer_pin_recovery(text) to authenticated;
grant execute on function public.admin_approve_customer_pin_reset(uuid, text) to authenticated;

create policy customer_pin_recovery_deny_direct_access
on private.customer_pin_recovery_requests for all to public using (false) with check (false);
create policy platform_admins_deny_direct_access
on private.platform_admins for all to public using (false) with check (false);
