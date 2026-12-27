
create or replace function public.create_customer_order(
  p_customer_name text,
  p_customer_phone text,
  p_delivery_address text,
  p_neighborhood text,
  p_delivery_notes text,
  p_items jsonb
)
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user_id uuid := auth.uid();
  v_item jsonb;
  v_product public.products%rowtype;
  v_quantity integer;
  v_remaining integer;
  v_chunk integer;
  v_order_id uuid;
  v_order_number bigint;
  v_total bigint := 0;
  v_item_count integer := 0;
begin
  if v_user_id is null then
    raise exception 'Debes iniciar una sesión para realizar el pedido.';
  end if;

  if coalesce((auth.jwt() ->> 'is_anonymous')::boolean, false) is not true then
    raise exception 'Esta operación requiere una sesión de cliente de la aplicación.';
  end if;

  if nullif(btrim(p_customer_name), '') is null
     or length(btrim(p_customer_name)) > 120 then
    raise exception 'Escribe un nombre válido (máximo 120 caracteres).';
  end if;

  if nullif(btrim(p_customer_phone), '') is null
     or length(regexp_replace(p_customer_phone, '[^0-9]', '', 'g')) < 7
     or length(regexp_replace(p_customer_phone, '[^0-9]', '', 'g')) > 15 then
    raise exception 'Escribe un número de WhatsApp válido.';
  end if;

  if nullif(btrim(p_delivery_address), '') is null
     or length(btrim(p_delivery_address)) > 250 then
    raise exception 'Escribe una dirección válida (máximo 250 caracteres).';
  end if;

  if p_neighborhood is not null and length(btrim(p_neighborhood)) > 120 then
    raise exception 'El barrio no puede superar 120 caracteres.';
  end if;

  if p_delivery_notes is not null and length(btrim(p_delivery_notes)) > 500 then
    raise exception 'Las observaciones no pueden superar 500 caracteres.';
  end if;

  if jsonb_typeof(p_items) <> 'array'
     or jsonb_array_length(p_items) < 1
     or jsonb_array_length(p_items) > 50 then
    raise exception 'El pedido debe contener entre 1 y 50 productos.';
  end if;

  insert into public.customer_profiles (user_id, full_name, phone)
  values (v_user_id, btrim(p_customer_name), btrim(p_customer_phone))
  on conflict (user_id) do update
    set full_name = excluded.full_name,
        phone = excluded.phone,
        updated_at = now();

  insert into public.orders (
    customer_id, customer_name, customer_phone,
    delivery_address, neighborhood, delivery_notes,
    status, route_id
  )
  values (
    v_user_id, btrim(p_customer_name), btrim(p_customer_phone),
    btrim(p_delivery_address), nullif(btrim(coalesce(p_neighborhood, '')), ''),
    nullif(btrim(coalesce(p_delivery_notes, '')), ''),
    'pending', null
  )
  returning id, order_number into v_order_id, v_order_number;

  for v_item in select value from jsonb_array_elements(p_items)
  loop
    if coalesce(v_item ->> 'product_id', '') = ''
       or coalesce(v_item ->> 'quantity', '') !~ '^[0-9]{1,5}$' then
      raise exception 'Uno de los productos del pedido tiene datos inválidos.';
    end if;

    v_quantity := (v_item ->> 'quantity')::integer;

    if v_quantity < 1 or v_quantity > 10000 then
      raise exception 'La cantidad de un producto está fuera del límite permitido.';
    end if;

    select * into v_product
    from public.products
    where id = (v_item ->> 'product_id')::uuid
      and active = true;

    if not found then
      raise exception 'Uno de los productos ya no está disponible.';
    end if;

    v_remaining := v_quantity;

    while v_remaining > 0 loop
      v_chunk := least(v_remaining, 100);

      insert into public.order_items (
        order_id, product_id, product_name,
        quantity, unit_price_cop, units_per_sale
      )
      values (
        v_order_id, v_product.id, v_product.name,
        v_chunk, v_product.price_cop, v_product.units_per_sale
      );

      v_total := v_total + (v_chunk::bigint * v_product.price_cop::bigint);
      v_item_count := v_item_count + 1;
      v_remaining := v_remaining - v_chunk;
    end loop;
  end loop;

  return jsonb_build_object(
    'order_id', v_order_id,
    'order_number', v_order_number,
    'total_cop', v_total,
    'line_count', v_item_count,
    'status', 'pending'
  );
end;
$$;

revoke all on function public.create_customer_order(text, text, text, text, text, jsonb) from public;
revoke all on function public.create_customer_order(text, text, text, text, text, jsonb) from anon;
grant execute on function public.create_customer_order(text, text, text, text, text, jsonb) to authenticated;
