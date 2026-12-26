# Arepas El Cóndor — contexto técnico permanente (clientes)

Última integración documental: 26 de diciembre de 2026. Versión del código: 1.2.4 (versionCode 7). Confirmar siempre el estado real del código, Git y Supabase antes de continuar.

## 1. Instrucciones obligatorias para asistentes

1. Leer este documento y `docs/ESTADO_Y_HOJA_DE_RUTA.md`.
2. Revisar `git status`, `git log` y la rama actual.
3. Leer los archivos fuente reales antes de editarlos.
4. No repetir tareas completadas ni asumir que un commit histórico es el HEAD actual.
5. No modificar pedidos reales, precios, productos ni datos de producción sin autorización.
6. Crear respaldos antes de modificar archivos.
7. Preferir cambios pequeños y acotados.
8. Compilar y probar cada etapa; no afirmar éxito sin evidencia.
9. Actualizar la documentación al completar una etapa.
10. No mezclar este proyecto con la aplicación administrativa.

La documentación reúne decisiones históricas publicadas en GitHub y avances más recientes documentados en Termux. Si hay discrepancias, verificar el código y el estado del backend; no inventar una resolución.

## 2. Identidad, repositorio y entorno

- Nombre: Arepas El Cóndor — aplicación para clientes.
- Carpeta: `~/ArepasElCondor`
- Repositorio: `Sanlobo3-glitch/Arepas-el-condor-`
- Rama de trabajo principal: `main`
- Paquete: `com.arepaselcondor.app`
- Kotlin + Jetpack Compose.
- Backend: Supabase REST/RPC.
- Proyecto Supabase: `bznceibkjlkwuhwedckm`
- URL conocida: `https://bznceibkjlkwuhwedckm.supabase.co`
- Desarrollo habitual: teléfono Android y Termux, sin PC ni ADB.

### Herramientas

- Java 17.
- Gradle Wrapper del proyecto; documentación histórica indica Gradle 8.9.
- SDK local conocido: `/data/data/com.termux/files/home/Android/Sdk`.
- Configuración local AAPT2 conocida en `~/.gradle/gradle.properties`:
  `android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2`
- No publicar rutas privadas de Termux ni modificar Gradle, AGP, Kotlin o SDK sin justificación y autorización.

Compilar:

```bash
cd ~/ArepasElCondor
bash ./gradlew --no-daemon assembleDebug
```

Copiar APK:

```bash
cp app/build/outputs/apk/debug/app-debug.apk /storage/emulated/0/Download/ArepasElCondor.apk
```

## 3. Identidad visual y catálogo comercial histórico

Colores aprobados:
- Verde `#39833C`
- Amarillo `#E5D900`
- Naranja `#B45309`
- Crema `#FFF8ED`
- Oscuro `#382316`

Logo oficial: `logo_condor.png`. La mascota de la marca es una mazorca, no un ave. Splash históricamente configurado en 2200 ms. No cambiar identidad visual ni textos aprobados sin autorización.

Precios históricos aprobados en COP (no asumir que siguen siendo los precios vigentes del catálogo remoto; consultar Supabase antes de mostrarlos como actuales):

| Producto | Presentación histórica | Precio histórico |
|---|---|---:|
| Arepa tradicional | Unidad | $150 |
| Arepa pequeña | Unidad | $125 |
| Arepa mediana | Paquete x7 | $3.000 |
| Arepa grande | Paquete x5 | $3.000 |
| Arepa para rellenar | Paquete x5 | $5.000 |
| Boyaquense grande | Paquete x5 | $8.000 |
| Boyaquense pequeña | Paquete x10 | $10.000 |
| Arepa con queso | Paquete x2 | $6.000 |
| Peto | Libra | $1.500 |
| Masa blanca | Libra | $1.500 |
| Masa amarilla | Libra | $1.500 |

Corrección comercial expresa: Arepa grande paquete x5 se corrigió a $3.000, no $5.000. No restablecer precios estáticos si el catálogo de Supabase es la fuente vigente.

## 4. Arquitectura y archivos principales

- `MainActivity.kt`: pantalla principal y coordinación.
- `SupabaseConfig.kt`: única fuente de la URL y la clave publicable de Supabase (desde el 26 de diciembre de 2026; antes estaban copiadas en cinco archivos).
- `CartStorage.kt`: persistencia local del carrito.
- `CustomerAvatar.kt`: foto de perfil del cliente.
- `AppUpdateManager.kt` / `AppUpdateCard.kt`: auto-actualización de la APK.
- `CondorFirebaseMessagingService.kt`: recepción push FCM.
- `SupabaseCatalog.kt`: lectura y tratamiento del catálogo.
- `SupabaseOrders.kt`: creación/consulta de pedidos y recuperación de datos.
- `SupabaseSession.kt`: autenticación anónima y persistencia segura.
- `CustomerOrderDialog.kt`: formulario y confirmación del pedido.
- `CustomerOrdersDialog.kt`: historial del cliente.
- `UiComponents.kt`: componentes visuales.
- `AndroidManifest.xml`.
- `supabase/migrations/`: migraciones SQL versionadas.

Inspeccionar rutas y código real antes de asumir que los nombres o funciones permanecen sin cambios.

## 5. Catálogo dinámico

La versión documentada en Termux obtiene el catálogo desde `public.products` en Supabase.

- Solo muestra productos activos.
- Ordena mediante `sort_order` y nombre.
- El modelo contempla categoría, nombre, presentación, precio, unidad de venta y cantidad de unidades por paquete.
- Unidades de venta contempladas: unidad, paquete y libra.
- Las fotos se obtienen de la URL registrada para el producto.
- Existe caché local del último catálogo válido para tolerar fallos temporales.
- Si el servidor devuelve un catálogo vacío válido, se elimina la caché anterior para no mostrar productos que administración haya ocultado.

Verificar en código el comportamiento ante errores HTTP, respuestas vacías y caché antes de modificarlo. La administración modifica el catálogo compartido; los cambios deben reflejarse en el cliente sin alterar pedidos históricos.

## 6. Carrito y cantidades

Modelo histórico: `CondorProduct(category,name,presentation,price,saleUnit,arepasPerSale)`.

Categorías:
- Arepas.
- Otras presentaciones.
- Productos por libra.

El carrito maneja cantidades, cantidades manuales, incrementos rápidos (+10, +20, +50, +100), precios y totales. Debe distinguir productos vendidos por unidad, paquetes y libras. No alterar cálculos sin revisar implementación y probar casos manuales, incluidos pedidos grandes.

Antecedente de corrección: se reportó un comportamiento en el que escribir 50 y pulsar agregar mostraba 51 y continuaba sumando de uno en uno. Se realizaron cambios posteriores de cantidades manuales; validar el comportamiento real antes de darlo por resuelto.

## 7. Sesión y recuperación automática de datos

La app utiliza autenticación anónima de Supabase. La sesión se conserva cifrada con Android Keystore. Identificadores locales históricos:
- `condor_secure_session`
- `condor_session_key`

La recuperación documentada en Termux usa `loadCustomerData(session)` en `SupabaseOrders.kt` y consulta datos de `customer_profiles` (nombre/teléfono) y/o el pedido más reciente (dirección, barrio y notas). Al abrir el formulario, `CustomerOrderDialog.kt` intenta recuperar datos y completa solo campos vacíos; no debe sobrescribir lo que el cliente ya escribió.

Históricamente se informó que:
- La recuperación fue compilada y probada en el teléfono.
- Los datos guardados aparecieron correctamente.
- La recuperación no crea pedidos.
- Si falla, el cliente puede completar manualmente y reintentar.
- La recuperación depende de conservar la sesión anónima del dispositivo; borrar datos, reinstalar o cambiar de teléfono puede perder esa identidad.

No afirmar que la sesión se puede restaurar en otro dispositivo mediante un PIN local.

## 8. Pedidos e idempotencia

El formulario solicita nombre, WhatsApp, dirección, barrio y observaciones. La validación histórica exige nombre, teléfono con al menos siete dígitos, dirección, barrio y carrito no vacío.

La implementación más reciente documentada en Termux usa RPC:
`create_customer_order_idempotent`

Migración:
`supabase/migrations/20261205000100_customer_order_idempotency.sql`

La app conserva un identificador de solicitud asociado a la huella del pedido, usando preferencias locales (prefijo histórico `request_` y referencia a `condor_order_retry`). Esto permite que un reintento de la misma operación no cree otro pedido. No retirar ni debilitar la idempotencia sin diseñar, implementar y probar una alternativa segura.

Reglas:
- No mostrar éxito hasta recibir confirmación del backend.
- No limpiar carrito ni datos antes de confirmar satisfactoriamente.
- Manejar doble pulsación, espera, desconexión y reintentos.
- Nunca crear pedidos de prueba en producción sin autorización.

### Antecedentes de pedidos reales (solo lectura)

Se documentaron dos pedidos reales:
- Pedido N.º 1: existe en producción. Se advirtió que una cantidad 70 correspondía a paquetes y no necesariamente a 70 arepas individuales. No modificar ni reinterpretar sin confirmación.
- Pedido N.º 2: verificado mediante consulta de solo lectura en Supabase; estado `pending`, fecha 3 de diciembre de 2026 03:36:12 UTC (2 de diciembre, 10:36 p. m. Colombia), Arepa tradicional, 40 unidades, $150 cada una, total $6.000 COP.

Estos antecedentes son históricos, no una invitación a modificar pedidos.

## 9. Historial y seguimiento

La versión documentada en Termux incluye historial de pedidos filtrado por identidad de sesión del cliente, hasta 50 pedidos y carga de líneas de detalle bajo demanda. La interfaz ha usado fecha/hora de `America/Bogota`.

El historial no equivale necesariamente a un flujo completo de seguimiento en tiempo real. Verificar qué estados muestra el código actual y cómo se actualizan.

Decisión histórica aprobada para seguimiento: estados propuestos:
1. Pedido recibido.
2. En preparación.
3. Listo para entregar.
4. En camino.
5. Entregado.

Antes de afirmar que todos están implementados, revisar la lógica administrativa, los valores reales de estado y el código del cliente. Cada cliente solo puede consultar sus propios pedidos.

## 10. PIN opcional: decisión futura, no implementada

Decisión aprobada históricamente:
- Clientes nuevos compran sin registro ni PIN obligatorio.
- Clientes habituales podrían activar PIN opcional de cuatro dígitos.
- PIN protegido localmente con Android Keystore.
- El administrador no debe conocer ni establecer el PIN.
- Si se pierde, se planteó soporte y verificación del WhatsApp registrado.
- El PIN local no restaura por sí solo una sesión anónima perdida, ni vincula automáticamente otro dispositivo.

No implementar antes de completar estabilidad del catálogo, pedidos, reintentos e historial. Diseñar recuperación y vinculación segura antes de codificar.

## 11. Relación con la aplicación administrativa

Proyecto separado:
- Carpeta: `~/ArepasElCondorAdmin`
- Repositorio: `Sanlobo3-glitch/Admin-Arepas-el-Condor-`
- Paquete: `com.arepaselcondor.admin`

Ambas apps comparten el proyecto Supabase, pero no deben compartir por copia sus archivos, paquetes, recursos ni sesiones. Administración configura catálogo, productos y operaciones; la app cliente consume el catálogo y registra pedidos.

## 12. Seguridad y Supabase

- Mantener RLS activado.
- Nunca incluir `service_role` ni `sb_secret` en Android.
- No imprimir tokens ni credenciales en logs.
- No desactivar RLS para resolver errores.
- No modificar esquema, RPC, políticas o datos de producción sin revisar antes su estado y contar con autorización.
- Usar permisos de cliente limitados a sus propios datos.
- Los permisos administrativos deben mantenerse separados.
- No crear pedidos de prueba en producción sin autorización.

El historial técnico anterior menciona una RPC `create_customer_order` con `SECURITY INVOKER`; la implementación de idempotencia posterior documenta `create_customer_order_idempotent`. Inspeccionar migraciones y funciones reales antes de cambiar o asumir cuál está activa.

## 13. Historial Git conocido

Referencias históricas:
- `41f116b`: actualización visual de la app cliente.
- `b4c574c`: catálogo dinámico desde Supabase con fotos y nuevo diseño.
- `2f193de`: corrección de cantidades manuales y prevención de pedidos duplicados.

No asumir que el HEAD actual es alguno de estos. Confirmar con `git log --oneline -5` y `git status`.

## 14. Procedimiento Git seguro

Ejecutar siempre desde `~/ArepasElCondor`, no desde `~` ni desde un repositorio padre.

```bash
cd ~/ArepasElCondor
git status --short
git log --oneline -5
```

Antes de publicar:
- Revisar cada diff.
- Agregar solo archivos previstos, no usar `git add .` a ciegas.
- Excluir `respaldos_recuperacion/`, APK, secretos y archivos locales.
- Ejecutar `git diff --check`.
- Revisar `git diff --cached --stat` y `git diff --cached`.
- Hacer commit y `git push origin main` solo tras autorización/confirmación.
- Comprobar al final que `HEAD` y `origin/main` coincidan.

## 15. Forma de trabajo con el propietario

El propietario trabaja desde Termux en Android:
- Dar bloques cortos, claros y copiables.
- No pedir PC ni ADB.
- Trabajar un paso a la vez.
- Explicar qué hace cada comando.
- Esperar el resultado de compilación y de comandos críticos.
- No afirmar que se editó el teléfono o se publicó algo si no se ha comprobado.
- Crear respaldos antes de cambios.
- No cambiar herramientas de compilación sin autorización.

## 16. Prioridades y principio de continuidad

Priorizar:
1. Estabilidad y sincronización del catálogo.
2. Cantidades manuales y cálculo correcto de totales.
3. Confirmación de pedido, idempotencia y manejo de fallos.
4. Recuperación de datos sin sobrescribir entradas.
5. Historial y estados de pedido.
6. Pruebas integrales en el teléfono.
7. Solo después evaluar PIN y automatizaciones.

GitHub es la memoria técnica publicada. Cada etapa debe registrar cambios, pruebas, compilación, errores pendientes y siguiente tarea exacta. No depender únicamente de conversaciones anteriores.

## 17. Notificaciones push FCM — estado al 14 de diciembre de 2026

### Implementación

- Firebase Cloud Messaging integrado en Android.
- Servicio: `CondorFirebaseMessagingService.kt`.
- Permiso Android `POST_NOTIFICATIONS` y canal `condor_pedidos`.
- El token FCM se registra desde `SupabaseSession` mediante la Edge Function `register-device`.
- `app/google-services.json` es local y no debe publicarse.
- Edge Function `notify-order-status`: consulta el evento, pedido y dispositivos registrados, y envía notificaciones mediante Firebase HTTP v1.
- El trigger `orders_notify_status_change` sobre `order_events` ejecuta `private.enqueue_order_status_notification()` para eventos `status_changed`.
- La función utiliza `pg_net` y un secreto almacenado en Supabase Vault.
- `order_notification_deliveries` registra entregas y evita repetir la misma combinación de evento y dispositivo.
- Los secretos `FIREBASE_SERVICE_ACCOUNT_JSON` y `ORDER_NOTIFY_WEBHOOK_SECRET` permanecen en Supabase; nunca copiarlos al repositorio ni a Android.

### Permisos backend

Se concedió `SELECT` a `service_role` sobre `public.order_events` y `public.orders`, necesarios para las consultas de `notify-order-status`. RLS continúa habilitado. No se desactivaron políticas ni se concedieron permisos generales a usuarios clientes.

### Prueba real de recepción

El 14 de diciembre de 2026 se recuperaron dos eventos existentes del pedido real N.º 13 mediante invocaciones controladas:

- Evento 19: `pending` → `confirmed`.
- Evento 20: `confirmed` → `out_for_delivery`.

Ambas solicitudes respondieron HTTP 200, con `sent: 1`, `skipped: 0` y sin fallos. La tabla `order_notification_deliveries` registró ambas entregas como `sent`. El propietario confirmó que recibió las dos notificaciones en su teléfono Android.

**Alcance de la prueba:** se comprobó el recorrido de envío desde Supabase hasta la recepción en Android mediante recuperación manual de eventos existentes. Los primeros intentos automáticos habían fallado por permisos de lectura. Por tanto, todavía no se considera validado el disparo automático del trigger en un cambio futuro legítimo.

### Pendientes

1. Validar el trigger automático cuando ocurra un cambio legítimo de estado; no crear pedidos ficticios ni alterar pedidos reales solo para probar.
2. Revisar la etiqueta visible para `out_for_delivery`; actualmente puede mostrarse el texto de respaldo en inglés.
3. Diseñar reintentos seguros para entregas fallidas, conservando la deduplicación.
4. Mantener secretos fuera del código Android, logs y Git.

## 18. Carrito persistente, avatar y auto-actualización — estado al 26 de diciembre de 2026

### Carrito persistente
- `CartStorage.kt` guarda el carrito en `SharedPreferences` (`condor_cart_storage`) para que sobreviva al cierre de la app.
- Verificar al cambiar el catálogo qué ocurre si un producto guardado ya no existe o cambió de precio; no asumir que se reconcilia solo.

### Avatar del cliente
- `CustomerAvatar.kt` sube la foto comprimida a `{userId}/avatar.jpg` en el bucket privado `customer-avatars` de Supabase Storage.
- La ruta se registra en `public.customer_avatars` (`avatar_path`, upsert por `user_id`) y la imagen se muestra mediante URL firmada (`/storage/v1/object/sign/...`).
- Depende de la sesión anónima: si se pierde la sesión, se pierde el acceso al avatar anterior.

### Auto-actualización de la APK
- `AppUpdateManager.kt` consulta `app-updates/version.json` en Supabase Storage (bucket público) y compara `versionCode` con el instalado.
- Descarga la APK indicada por `apkPath`, verifica su **SHA-256** contra el publicado y la **firma** del certificado antes de ofrecer la instalación.
- Requiere el permiso `REQUEST_INSTALL_PACKAGES`; la instalación la confirma siempre el usuario en Android.
- `version-servidor.json` del repositorio es la copia de referencia: debe coincidir con el `version.json` subido al bucket y con `versionName`/`versionCode` de `app/build.gradle`. Al 26 de diciembre de 2026 los tres dicen 1.2.4 / 7.
- Limpieza: el APK descargado solo se borra tras confirmar la versión instalada, y solo dentro de la carpeta `updates`.
- Nota: este mecanismo es para distribución directa de APK; Google Play no permite auto-actualizarse así.

### Configuración única de Supabase (26 de diciembre de 2026)
- Se creó `SupabaseConfig.kt` y se eliminaron las copias de URL y clave publicable en `SupabaseCatalog`, `SupabaseOrders`, `SupabaseSession`, `CustomerAvatar` y `AppUpdateManager`.
- Compilado en Termux (`BUILD SUCCESSFUL`) y publicado en `main`. Cambio interno: no subió la versión.
- Regla nueva: ningún archivo nuevo debe copiar la URL ni la clave; usar siempre `SupabaseConfig`.

### Pendientes conocidos al 26 de diciembre de 2026
1. `app/google-services.json` es local y no se publica (decisión registrada en la sección 17): sin ese archivo el proyecto no compila desde un clon limpio. Mantener respaldo seguro fuera del repositorio.
2. No hay pruebas automatizadas; prioridad siguiente: pruebas de totales y cantidades.
3. `MainActivity.kt` supera las 1.300 líneas sin ViewModel; refactorizar por etapas pequeñas.
4. Stack: AGP 8.1.0, Kotlin 1.9.10, compile/target SDK 34. No actualizar sin autorización y compilando en cada paso.
