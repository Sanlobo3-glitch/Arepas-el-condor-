# Arepas El Cóndor — aplicación para clientes

Aplicación Android para que los clientes consulten el catálogo de Arepas El Cóndor, armen pedidos y consulten su historial.

## Documentación obligatoria

Antes de modificar el proyecto, leer:

1. `CONTEXTO_PROYECTO_IA.md`
2. `docs/ESTADO_Y_HOJA_DE_RUTA.md`

Después, comprobar el estado real del repositorio, la rama y los archivos fuente. GitHub conserva la memoria publicada, pero los cambios locales de Termux también deben revisarse antes de sobrescribirlos.

## Identidad del proyecto

- Paquete Android: `com.arepaselcondor.app`
- Carpeta local: `~/ArepasElCondor`
- Repositorio: `Sanlobo3-glitch/Arepas-el-condor-`
- Rama principal: `main`
- Backend: Supabase, proyecto `bznceibkjlkwuhwedckm`
- Tecnologías: Kotlin, Jetpack Compose y Supabase REST/RPC.
- Versión publicada en el código: **1.2.4** (versionCode 7). Confirmar siempre en `app/build.gradle`.
- Entorno habitual: teléfono Android y Termux; no depender de PC ni ADB.

## Funcionalidades documentadas como implementadas

- Catálogo dinámico desde `public.products`: muestra productos activos y respeta `sort_order` y nombre.
- Presentaciones por unidad, paquete y libra; precio, cantidad por paquete e imagen.
- Caché local del último catálogo válido para fallos temporales. Si el servidor devuelve un catálogo vacío válido, se elimina la caché anterior para no mostrar productos ocultos.
- Carrito, cantidades manuales e incrementos rápidos.
- Formulario con nombre, WhatsApp, dirección, barrio y observaciones.
- Sesión anónima de Supabase protegida mediante Android Keystore.
- Recuperación de datos del cliente desde `customer_profiles` y/o el pedido más reciente, completando solo campos vacíos.
- Creación idempotente mediante RPC `create_customer_order_idempotent` para reducir duplicados por reintentos.
- Historial de pedidos del cliente y carga de detalles bajo demanda.
- Carrito persistente en el dispositivo (`CartStorage.kt`): sobrevive al cierre de la app.
- Foto de perfil del cliente (`CustomerAvatar.kt`) en el bucket privado `customer-avatars`, mostrada con URL firmada.
- Notificaciones push FCM de cambios de estado del pedido (ver sección 17 de `CONTEXTO_PROYECTO_IA.md`).
- Auto-actualización de la APK (`AppUpdateManager.kt` + `AppUpdateCard.kt`) desde el bucket público `app-updates`, con verificación SHA-256 y de firma antes de instalar.
- Esqueletos de carga (`CondorSkeleton`) en catálogo e historial.

El estado y las pruebas históricas se detallan en los documentos técnicos. Antes de afirmar que una función continúa operativa, comprobar el código y probarla en el teléfono.

## Archivos principales

- `app/src/main/java/com/arepaselcondor/app/MainActivity.kt`
- `SupabaseConfig.kt` (única fuente de URL y clave publicable de Supabase)
- `CartStorage.kt`
- `CustomerAvatar.kt`
- `AppUpdateManager.kt` y `AppUpdateCard.kt`
- `CondorFirebaseMessagingService.kt`
- `CustomerOrderDialog.kt`
- `CustomerOrdersDialog.kt`
- `SupabaseCatalog.kt`
- `SupabaseOrders.kt`
- `SupabaseSession.kt`
- `UiComponents.kt`
- `AndroidManifest.xml`
- `supabase/migrations/`

Los archivos fuente se encuentran dentro de `app/src/main/java/com/arepaselcondor/app/` cuando corresponda.

## Compilar desde Termux

```bash
cd ~/ArepasElCondor
bash ./gradlew --no-daemon assembleDebug
```

APK:

`app/build/outputs/apk/debug/app-debug.apk`

Copiar a Descargas:

```bash
cp app/build/outputs/apk/debug/app-debug.apk /storage/emulated/0/Download/ArepasElCondor.apk
```

## Seguridad y reglas de trabajo

- Nunca incluir `service_role`, `sb_secret`, tokens ni credenciales privadas en el APK o Git.
- Mantener RLS en Supabase; no desactivarlo para resolver errores.
- No modificar ni eliminar pedidos reales para probar.
- No declarar un pedido exitoso hasta recibir confirmación satisfactoria del backend.
- No cambiar precios, presentaciones ni decisiones aprobadas sin autorización.
- No cambiar Gradle, AGP, Kotlin ni SDK sin necesidad técnica demostrada y autorización.
- Crear respaldos antes de editar archivos importantes.
- No subir APK, respaldos ni configuraciones privadas.
- Agregar explícitamente los archivos previstos; evitar `git add .` si hay archivos locales o respaldos.
- Mantener este proyecto separado de `~/ArepasElCondorAdmin`.

## Relación con la app administrativa

La aplicación administrativa está en `~/ArepasElCondorAdmin`, paquete `com.arepaselcondor.admin`, y repositorio `Sanlobo3-glitch/Admin-Arepas-el-Condor-`. Ambas usan el mismo proyecto Supabase, pero son aplicaciones y repositorios distintos. La administración configura el catálogo que consume la app de clientes.

## Principio de continuidad

GitHub es la memoria técnica publicada del proyecto. Al terminar cada etapa registrar qué se cambió, qué se probó, resultado de compilación, errores pendientes y siguiente tarea exacta.
