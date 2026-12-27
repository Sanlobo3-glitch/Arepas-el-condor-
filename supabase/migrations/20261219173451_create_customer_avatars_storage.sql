
create table public.customer_avatars (
  user_id uuid primary key references auth.users(id) on delete cascade,
  avatar_path text not null,
  updated_at timestamptz not null default now(),
  constraint customer_avatars_path_matches_user
    check (avatar_path = user_id::text || '/avatar.jpg')
);

alter table public.customer_avatars enable row level security;

grant select, insert, update, delete on public.customer_avatars to authenticated;

create policy customer_avatars_select_own
on public.customer_avatars for select to authenticated
using (user_id = (select auth.uid()));

create policy customer_avatars_insert_own
on public.customer_avatars for insert to authenticated
with check (user_id = (select auth.uid()));

create policy customer_avatars_update_own
on public.customer_avatars for update to authenticated
using (user_id = (select auth.uid()))
with check (user_id = (select auth.uid()));

create policy customer_avatars_delete_own
on public.customer_avatars for delete to authenticated
using (user_id = (select auth.uid()));

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('customer-avatars', 'customer-avatars', false, 2097152, array['image/jpeg'])
on conflict (id) do update
set public = false,
    file_size_limit = 2097152,
    allowed_mime_types = array['image/jpeg'];

create policy customer_avatars_object_select_own
on storage.objects for select to authenticated
using (
  bucket_id = 'customer-avatars'
  and (storage.foldername(name))[1] = (select auth.uid())::text
);

create policy customer_avatars_object_insert_own
on storage.objects for insert to authenticated
with check (
  bucket_id = 'customer-avatars'
  and (storage.foldername(name))[1] = (select auth.uid())::text
);

create policy customer_avatars_object_update_own
on storage.objects for update to authenticated
using (
  bucket_id = 'customer-avatars'
  and (storage.foldername(name))[1] = (select auth.uid())::text
)
with check (
  bucket_id = 'customer-avatars'
  and (storage.foldername(name))[1] = (select auth.uid())::text
);

create policy customer_avatars_object_delete_own
on storage.objects for delete to authenticated
using (
  bucket_id = 'customer-avatars'
  and (storage.foldername(name))[1] = (select auth.uid())::text
);
