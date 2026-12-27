
drop policy if exists order_items_insert_own_order_valid_price on public.order_items;

create policy order_items_insert_own_order_valid_price
on public.order_items
for insert
to authenticated
with check (
  exists (
    select 1
    from public.orders o
    where o.id = order_items.order_id
      and o.customer_id = (select auth.uid())
      and o.status = 'pending'
  )
  and exists (
    select 1
    from public.products p
    where p.id = order_items.product_id
      and p.active = true
      and p.price_cop = order_items.unit_price_cop
      and p.name = order_items.product_name
      and p.units_per_sale = order_items.units_per_sale
  )
);
