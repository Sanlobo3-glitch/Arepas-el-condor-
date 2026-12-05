-- Protección contra pedidos duplicados por reintentos.
-- Los pedidos históricos conservan request_id y request_fingerprint en NULL.

ALTER TABLE public.orders
ADD COLUMN IF NOT EXISTS request_id uuid,
ADD COLUMN IF NOT EXISTS request_fingerprint text;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'orders_request_fields_check'
          AND conrelid = 'public.orders'::regclass
    ) THEN
        ALTER TABLE public.orders
        ADD CONSTRAINT orders_request_fields_check
        CHECK (
            (request_id IS NULL AND request_fingerprint IS NULL)
            OR
            (request_id IS NOT NULL AND request_fingerprint IS NOT NULL)
        );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conname = 'orders_customer_request_unique'
          AND conrelid = 'public.orders'::regclass
    ) THEN
        ALTER TABLE public.orders
        ADD CONSTRAINT orders_customer_request_unique
        UNIQUE (customer_id, request_id);
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION public.create_customer_order_idempotent(
    p_request_id uuid,
    p_customer_name text,
    p_customer_phone text,
    p_delivery_address text,
    p_neighborhood text,
    p_delivery_notes text,
    p_items jsonb
)
RETURNS jsonb
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = ''
AS $function$
DECLARE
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
    v_fingerprint text;
    v_existing_fingerprint text;
    v_existing_status text;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Debes iniciar una sesión para realizar el pedido.';
    END IF;

    IF COALESCE((auth.jwt() ->> 'is_anonymous')::boolean, false) IS NOT TRUE THEN
        RAISE EXCEPTION 'Esta operación requiere una sesión de cliente de la aplicación.';
    END IF;

    IF p_request_id IS NULL THEN
        RAISE EXCEPTION 'Falta el identificador único de esta solicitud.';
    END IF;

    IF NULLIF(btrim(p_customer_name), '') IS NULL
       OR length(btrim(p_customer_name)) > 120 THEN
        RAISE EXCEPTION 'Escribe un nombre válido (máximo 120 caracteres).';
    END IF;

    IF NULLIF(btrim(p_customer_phone), '') IS NULL
       OR length(regexp_replace(p_customer_phone, '[^0-9]', '', 'g')) < 7
       OR length(regexp_replace(p_customer_phone, '[^0-9]', '', 'g')) > 15 THEN
        RAISE EXCEPTION 'Escribe un número de WhatsApp válido.';
    END IF;

    IF NULLIF(btrim(p_delivery_address), '') IS NULL
       OR length(btrim(p_delivery_address)) > 250 THEN
        RAISE EXCEPTION 'Escribe una dirección válida (máximo 250 caracteres).';
    END IF;

    IF p_neighborhood IS NOT NULL
       AND length(btrim(p_neighborhood)) > 120 THEN
        RAISE EXCEPTION 'El barrio no puede superar 120 caracteres.';
    END IF;

    IF p_delivery_notes IS NOT NULL
       AND length(btrim(p_delivery_notes)) > 500 THEN
        RAISE EXCEPTION 'Las observaciones no pueden superar 500 caracteres.';
    END IF;

    IF jsonb_typeof(p_items) <> 'array'
       OR jsonb_array_length(p_items) < 1
       OR jsonb_array_length(p_items) > 50 THEN
        RAISE EXCEPTION 'El pedido debe contener entre 1 y 50 productos.';
    END IF;

    -- La huella impide reutilizar una clave con datos diferentes.
    v_fingerprint := encode(
        extensions.digest(
            jsonb_build_object(
                'customer_name', btrim(p_customer_name),
                'customer_phone', btrim(p_customer_phone),
                'delivery_address', btrim(p_delivery_address),
                'neighborhood', NULLIF(btrim(COALESCE(p_neighborhood, '')), ''),
                'delivery_notes', NULLIF(btrim(COALESCE(p_delivery_notes, '')), ''),
                'items', p_items
            )::text,
            'sha256'
        ),
        'hex'
    );

    -- Reclama la clave antes de crear el pedido.
    -- La restricción UNIQUE serializa los reintentos simultáneos.
    INSERT INTO public.orders (
        customer_id,
        customer_name,
        customer_phone,
        delivery_address,
        neighborhood,
        delivery_notes,
        status,
        route_id,
        request_id,
        request_fingerprint
    )
    VALUES (
        v_user_id,
        btrim(p_customer_name),
        btrim(p_customer_phone),
        btrim(p_delivery_address),
        NULLIF(btrim(COALESCE(p_neighborhood, '')), ''),
        NULLIF(btrim(COALESCE(p_delivery_notes, '')), ''),
        'pending',
        NULL,
        p_request_id,
        v_fingerprint
    )
    ON CONFLICT (customer_id, request_id) DO NOTHING
    RETURNING id, order_number
    INTO v_order_id, v_order_number;

    -- Si la clave ya existía, devolver el pedido original.
    IF v_order_id IS NULL THEN
        SELECT id, order_number, request_fingerprint, status
        INTO v_order_id, v_order_number, v_existing_fingerprint, v_existing_status
        FROM public.orders
        WHERE customer_id = v_user_id
          AND request_id = p_request_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'No se pudo recuperar la solicitud anterior. Intenta nuevamente.';
        END IF;

        IF v_existing_fingerprint IS DISTINCT FROM v_fingerprint THEN
            RAISE EXCEPTION 'La clave de solicitud ya fue utilizada con datos diferentes.';
        END IF;

        SELECT
            COALESCE(SUM(line_total_cop), 0),
            COUNT(*)::integer
        INTO v_total, v_item_count
        FROM public.order_items
        WHERE order_id = v_order_id;

        RETURN jsonb_build_object(
            'order_id', v_order_id,
            'order_number', v_order_number,
            'total_cop', v_total,
            'line_count', v_item_count,
            'status', v_existing_status
        );
    END IF;

    -- Mantiene la actualización del perfil que hacía la función original.
    INSERT INTO public.customer_profiles (user_id, full_name, phone)
    VALUES (v_user_id, btrim(p_customer_name), btrim(p_customer_phone))
    ON CONFLICT (user_id) DO UPDATE
    SET full_name = EXCLUDED.full_name,
        phone = EXCLUDED.phone,
        updated_at = now();

    -- Mantiene las validaciones de productos y cantidades originales.
    FOR v_item IN
        SELECT value FROM jsonb_array_elements(p_items)
    LOOP
        IF COALESCE(v_item ->> 'product_id', '') = ''
           OR COALESCE(v_item ->> 'quantity', '') !~ '^[0-9]{1,5}$' THEN
            RAISE EXCEPTION 'Uno de los productos del pedido tiene datos inválidos.';
        END IF;

        v_quantity := (v_item ->> 'quantity')::integer;

        IF v_quantity < 1 OR v_quantity > 10000 THEN
            RAISE EXCEPTION 'La cantidad de un producto está fuera del límite permitido.';
        END IF;

        SELECT * INTO v_product
        FROM public.products
        WHERE id = (v_item ->> 'product_id')::uuid
          AND active = true;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Uno de los productos ya no está disponible.';
        END IF;

        v_remaining := v_quantity;

        WHILE v_remaining > 0 LOOP
            v_chunk := least(v_remaining, 100);

            INSERT INTO public.order_items (
                order_id,
                product_id,
                product_name,
                quantity,
                unit_price_cop,
                units_per_sale
            )
            VALUES (
                v_order_id,
                v_product.id,
                v_product.name,
                v_chunk,
                v_product.price_cop,
                v_product.units_per_sale
            );

            v_total := v_total
                + (v_chunk::bigint * v_product.price_cop::bigint);
            v_item_count := v_item_count + 1;
            v_remaining := v_remaining - v_chunk;
        END LOOP;
    END LOOP;

    RETURN jsonb_build_object(
        'order_id', v_order_id,
        'order_number', v_order_number,
        'total_cop', v_total,
        'line_count', v_item_count,
        'status', 'pending'
    );
END;
$function$;

REVOKE ALL ON FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.create_customer_order_idempotent(
    uuid, text, text, text, text, text, jsonb
) TO authenticated;
