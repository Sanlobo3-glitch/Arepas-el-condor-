
insert into storage.buckets (
  id, name, public, file_size_limit, allowed_mime_types
)
values (
  'app-updates',
  'app-updates',
  true,
  52428800,
  array['application/vnd.android.package-archive', 'application/json']::text[]
)
on conflict (id) do update
set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

create policy "app_updates_public_read"
on storage.objects
for select
to anon, authenticated
using (bucket_id = 'app-updates');

create policy "app_updates_admin_insert"
on storage.objects
for insert
to authenticated
with check (
  bucket_id = 'app-updates'
  and exists (
    select 1
    from public.admin_users au
    where au.user_id = (select auth.uid())
      and au.active = true
      and au.role in ('owner', 'admin')
  )
);

create policy "app_updates_admin_update"
on storage.objects
for update
to authenticated
using (
  bucket_id = 'app-updates'
  and exists (
    select 1
    from public.admin_users au
    where au.user_id = (select auth.uid())
      and au.active = true
      and au.role in ('owner', 'admin')
  )
)
with check (
  bucket_id = 'app-updates'
  and exists (
    select 1
    from public.admin_users au
    where au.user_id = (select auth.uid())
      and au.active = true
      and au.role in ('owner', 'admin')
  )
);

create policy "app_updates_admin_delete"
on storage.objects
for delete
to authenticated
using (
  bucket_id = 'app-updates'
  and exists (
    select 1
    from public.admin_users au
    where au.user_id = (select auth.uid())
      and au.active = true
      and au.role in ('owner', 'admin')
  )
);
