# Arepas El Cóndor — estado y hoja de ruta (clientes)

Última integración documental: 7 de diciembre de 2026. Los estados aquí reflejan lo documentado en GitHub y Termux; confirmar con código, backend y pruebas antes de declarar una función verificada actualmente.

## 1. Estado funcional documentado

| Área | Estado documentado | Nota |
|---|---|---|
| Catálogo dinámico desde `public.products` | Implementado | Activos, orden, precio, presentación e imagen |
| Caché del catálogo | Implementado | Revisar comportamiento ante fallos y catálogo vacío |
| Carrito y cantidades manuales | Implementado | Volver a probar cantidades y botones |
| Formulario de pedido | Implementado | Nombre, WhatsApp, dirección, barrio y notas |
| Sesión anónima persistente | Implementado | Android Keystore |
| Recuperación automática de datos | Implementada y probada históricamente | Depende de conservar la sesión |
| Creación idempotente | Implementada en el código documentado | RPC `create_customer_order_idempotent` |
| Historial de pedidos | Implementado en la versión documentada en Termux | Verificar aislamiento y detalles |
| Fotos y nuevo diseño | Integrados según referencias Git | Verificar HEAD y aspecto actual |
| PIN opcional | No implementado | Decisión futura |
| Seguimiento completo por etapas | Requiere verificación | Hay estados propuestos históricamente |
| Notificaciones | No implementadas/documentadas como futuras | Requieren diseño backend |

## 2. Pruebas y antecedentes documentados

- La recuperación automática se reportó compilada y probada en el teléfono; completó campos vacíos y no creó pedidos.
- El pedido N.º 2 fue verificado históricamente en Supabase mediante consulta de solo lectura: 40 arepas tradicionales, $150 COP por unidad, total $6.000 COP, estado `pending`.
- Se informó compilación exitosa en etapas anteriores. No asumir que el código actual compila hasta ejecutar la compilación después de los cambios vigentes.
- La prevención de duplicados se incorporó mediante RPC idempotente; requiere pruebas controladas de reintento sin crear pedidos reales innecesarios.

## 3. Próximas verificaciones prioritarias

1. **Estado del repositorio:** revisar rama, HEAD, remoto, `git status` y diferencias con `origin/main`.
2. **Catálogo:** cambiar en administración precio, presentación, imagen, orden y visibilidad en un entorno autorizado; comprobar reflejo en cliente.
3. **Caché/conectividad:** probar primera carga, caída de Internet, último catálogo válido y recuperación de conexión. Comprobar especialmente la respuesta vacía válida.
4. **Cantidades:** probar entrada manual (por ejemplo 50) y cada incremento (+10, +20, +50, +100); comprobar que no se sume una unidad inesperada ni se dupliquen cantidades.
5. **Totales:** comprobar unidad, paquete y libra, precio unitario, cantidad por paquete y total COP.
6. **Formulario:** verificar validaciones, recuperación de datos y que los datos escritos manualmente no sean sobrescritos.
7. **Pedidos:** usar solo un entorno/datos de prueba autorizado; comparar líneas, cantidades, precios y total con backend.
8. **Idempotencia:** simular reintento de una misma solicitud y confirmar que no crea un segundo pedido. No realizar pruebas destructivas en producción.
9. **Historial:** verificar que cada cliente solo vea sus pedidos, que detalles y fechas sean correctos y que los estados correspondan al backend.
10. **Ciclo de vida:** revisar cierre/reapertura del formulario, confirmación visible, número de pedido y limpieza del carrito solo después de confirmación.
11. **Seguridad:** revisar RLS, permisos, ausencia de secretos y manejo de errores.

## 4. Hoja de ruta

### Fase A — catálogo y cantidades
**Estado: implementado según código/documentación; pruebas de regresión pendientes.**
- Catálogo remoto, imágenes, unidades de venta, caché y orden.
- Confirmar cantidades manuales e incrementos.
- Confirmar sincronización de cambios desde administración.

### Fase B — envío confiable de pedidos
**Estado: idempotencia documentada como implementada; regresión pendiente.**
- Confirmar respuesta del backend antes de mostrar éxito.
- Bloquear doble pulsación mientras se envía.
- Mantener resultado y número del pedido.
- Limpiar carrito solo tras confirmación.
- Manejar desconexión y reintento sin duplicar.

### Fase C — recuperación de datos del cliente
**Estado: implementada y probada históricamente.**
- Recuperar nombre, WhatsApp, dirección, barrio y notas.
- Completar solo campos vacíos.
- Mantener edición manual y reintento ante error.
- Recordar dependencia de sesión anónima persistente.

### Fase D — historial y seguimiento
**Estado: historial implementado según documentación local; seguimiento completo por validar.**
- Ver pedidos anteriores, fecha, total, detalle y estado.
- Respetar aislamiento por identidad/RLS.
- Confirmar estados y actualización desde administración.

### Fase E — PIN opcional
**Estado: pendiente, no implementado.**
- Solo para clientes habituales que lo activen voluntariamente.
- Proteger localmente con Android Keystore.
- Diseñar vinculación y recuperación de identidad; el PIN local no restaura una sesión anónima perdida.
- No bloquear compra rápida de clientes nuevos.

### Fase F — automatizaciones
**Estado: pendiente.**
- Notificación al propietario, confirmación al cliente y avisos de cambios de estado.
- Diseñar backend, permisos, privacidad y comportamiento ante fallos antes de implementar.

### Fase G — pruebas y publicación
**Estado: pendiente de revisión final por versión.**
- Compilar en Termux.
- Probar en teléfono real.
- Verificar permisos y aislamiento de datos.
- Revisar APK y procedimiento de actualización.
- Publicar solo archivos previstos y verificar `HEAD` con `origin/main`.

## 5. Registro histórico resumido

- 2–3 de diciembre de 2026: decisiones de compra rápida, PIN opcional futuro, seguimiento y app administrativa separada.
- 4 de diciembre de 2026: recuperación automática reportada integrada y probada; pedido N.º 2 verificado en Supabase por consulta de solo lectura.
- 5 de diciembre de 2026: migración de idempotencia documentada en `supabase/migrations/20261205000100_customer_order_idempotency.sql`.
- Referencias Git conocidas: `2f193de` (cantidades/idempotencia), `41f116b` (rediseño visual), `b4c574c` (catálogo dinámico con fotos). Confirmar el historial real antes de publicar.

## 6. Reglas para continuar

- No modificar pedidos reales ni datos de producción sin autorización.
- No cambiar precios o presentaciones sin autorización.
- No desactivar RLS ni introducir secretos.
- No subir APK ni respaldos.
- Respaldar archivos antes de editar.
- Revisar diffs y ejecutar `git diff --check`.
- No afirmar pruebas que no se hayan ejecutado.
- Mantener el orden de prioridades y actualizar esta hoja al completar cada fase.

## 7. Actualización: notificaciones push FCM — 14 de diciembre de 2026

**Estado: implementación integrada y recepción real comprobada; disparo automático pendiente de validación.**

- Android recibe notificaciones FCM y registra el token del dispositivo en Supabase.
- `register-device` y `notify-order-status` están desplegadas.
- Existe un trigger sobre `order_events` que intenta encolar avisos de cambios de estado mediante `pg_net`.
- Se corrigieron permisos de lectura de `service_role` sobre `public.order_events` y `public.orders`. RLS permaneció habilitado.
- Se recuperaron manualmente dos eventos existentes del pedido N.º 13: `pending` → `confirmed` y `confirmed` → `out_for_delivery`.
- Ambas entregas respondieron HTTP 200, quedaron registradas como `sent` y el propietario confirmó la recepción de las dos notificaciones en Android.

**Limitación importante:** la recepción se comprobó mediante recuperación manual de eventos existentes después de fallos iniciales por permisos. No declarar todavía que el trigger automático funciona correctamente de principio a fin.

### Próximas tareas de notificaciones

1. Validar el disparo automático con un cambio legítimo futuro, sin crear pedidos ficticios ni alterar pedidos reales para pruebas.
2. Corregir la etiqueta de presentación de `out_for_delivery` si aparece en inglés.
3. Definir reintentos seguros y evitar notificaciones duplicadas.
4. Vigilar registros `failed` y confirmar el resultado de las entregas.

La Fase F de la hoja de ruta queda parcialmente implementada: el envío push está integrado y recibió confirmación real; la automatización completa y los reintentos siguen pendientes.
