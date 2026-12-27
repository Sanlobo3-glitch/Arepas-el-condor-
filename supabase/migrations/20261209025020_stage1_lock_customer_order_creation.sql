
BEGIN;

ALTER FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) SECURITY DEFINER;

ALTER FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) OWNER TO postgres;

ALTER FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) SET search_path = '';

REVOKE ALL ON FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) TO authenticated;

REVOKE ALL ON FUNCTION public.create_customer_order(
    text, text, text, text, text, jsonb
) FROM PUBLIC, anon, authenticated;

REVOKE INSERT ON TABLE public.orders
FROM PUBLIC, anon, authenticated;

REVOKE INSERT ON TABLE public.order_items
FROM PUBLIC, anon, authenticated;

DROP POLICY IF EXISTS orders_insert_self_pending
ON public.orders;

DROP POLICY IF EXISTS order_items_insert_own_order_valid_price
ON public.order_items;

DO $$
BEGIN
    IF has_table_privilege('authenticated', 'public.orders', 'INSERT') THEN
        RAISE EXCEPTION 'Sigue habilitada la inserción directa en orders';
    END IF;

    IF has_table_privilege('authenticated', 'public.order_items', 'INSERT') THEN
        RAISE EXCEPTION 'Sigue habilitada la inserción directa en order_items';
    END IF;

    IF NOT has_function_privilege(
        'authenticated',
        'public.create_customer_order_idempotent(uuid,text,text,text,text,text,jsonb)',
        'EXECUTE'
    ) THEN
        RAISE EXCEPTION 'La función idempotente no quedó habilitada';
    END IF;

    IF has_function_privilege(
        'authenticated',
        'public.create_customer_order(text,text,text,text,text,jsonb)',
        'EXECUTE'
    ) THEN
        RAISE EXCEPTION 'La función antigua sigue habilitada';
    END IF;
END;
$$;

COMMIT;
