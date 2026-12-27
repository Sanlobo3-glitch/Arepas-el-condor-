grant select, insert on public.order_payments to authenticated;
grant update (voided_at) on public.order_payments to authenticated;