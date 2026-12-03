# AREPAS EL CÓNDOR
## Estado actual y hoja de ruta oficial

Última actualización: 3 de diciembre de 2026.

Este documento registra el estado real del desarrollo, las decisiones aprobadas y el orden de trabajo. Debe actualizarse al completar cada fase.

## 1. Estado actual

- Aplicación Android desarrollada en Kotlin y Jetpack Compose.
- Proyecto local: `~/ArepasElCondor`.
- Repositorio: `Sanlobo3-glitch/Arepas-el-condor-`.
- Rama principal: `main`.
- Catálogo, carrito y formulario de pedidos implementados.
- Conexión con Supabase implementada.
- Sesión anónima protegida mediante Android Keystore.
- Existe un primer pedido real verificado en Supabase. No modificarlo ni eliminarlo.
- La compilación Android ha sido exitosa.
- El repositorio tiene un commit inicial publicado.
- La documentación permanente del proyecto está en `README.md` y `CONTEXTO_PROYECTO_IA.md`.

Para conocer detalles técnicos, catálogo, precios, estructura y reglas, leer obligatoriamente `CONTEXTO_PROYECTO_IA.md`.

## 2. Decisiones funcionales aprobadas

### Clientes nuevos
- Compra rápida sin registro obligatorio.
- No exigir PIN para comprar.
- Formulario sencillo y directo.

### Clientes habituales
- Recuperación automática de sus datos.
- PIN opcional de cuatro dígitos.
- El PIN no debe impedir realizar pedidos.
- La recuperación debe ser segura y no depender exclusivamente del PIN.

### Seguimiento de pedidos
Estados aprobados:
1. Pedido recibido.
2. En preparación.
3. Listo para entregar.
4. En camino.
5. Entregado.

### Administración
- Aplicación administrativa independiente de la aplicación del cliente.
- Gestión de pedidos y estados.
- Asignación de rutas numeradas del 1 al 5.
- Historial, reportes y exportación a Excel.

## 3. Hoja de ruta

### Fase 1. Recuperación automática de datos
**Estado: PENDIENTE — PRIORIDAD INMEDIATA.**

- Integrar `loadCustomerData()` en `CustomerOrderDialog.kt`.
- Recuperar nombre, WhatsApp, dirección, barrio y notas del cliente.
- Permitir modificar los datos antes de confirmar.
- Si es un cliente nuevo, mostrar el formulario vacío.
- Si no hay historial o perfil, permitir completar manualmente.
- Si ocurre un error de conexión, no asumir que es un cliente nuevo.
- No borrar información escrita por el cliente.
- Permitir reintentar la recuperación.
- No crear pedidos durante este proceso.

Criterio de finalización: un cliente habitual recupera sus datos y un cliente nuevo puede completar el formulario normalmente.

### Fase 2. Mejorar el proceso de pedido
**Estado: PENDIENTE.**

- Revisar el formulario y el resumen del carrito.
- Evitar que aparezca nuevamente un formulario vacío después de confirmar.
- Mostrar claramente el resultado y número del pedido.
- Limpiar el carrito únicamente cuando el pedido se haya confirmado correctamente.

### Fase 3. Seguridad del envío
**Estado: PENDIENTE.**

- Prevenir envíos duplicados por pulsaciones repetidas.
- Mostrar estados de carga.
- Manejar errores de red y respuestas del servidor.
- No informar éxito si Supabase no confirmó el pedido.

### Fase 4. PIN opcional
**Estado: PENDIENTE.**

- Crear configuración voluntaria de PIN de cuatro dígitos.
- Protegerlo mediante Android Keystore.
- No almacenar ni mostrar el PIN al administrador.
- Diseñar recuperación segura mediante soporte y verificación del WhatsApp registrado.
- Resolver la vinculación de identidad si se pierde la sesión anónima o se cambia de teléfono.

### Fase 5. Historial y seguimiento
**Estado: PENDIENTE.**

- Consultar pedidos anteriores del cliente.
- Mostrar número, fecha, total y estado.
- Actualizar el seguimiento sin exponer pedidos de otros clientes.

### Fase 6. Aplicación administrativa
**Estado: PENDIENTE.**

- Crear una aplicación independiente para el propietario.
- Consultar pedidos recibidos.
- Ver información del cliente y detalle de productos.
- Cambiar estados de los pedidos.
- Mantener permisos administrativos seguros.

### Fase 7. Rutas y reportes
**Estado: PENDIENTE.**

- Asignar rutas del 1 al 5.
- Organizar pedidos por ruta.
- Consultar totales y cantidades.
- Exportar reportes a Excel e imprimirlos.

### Fase 8. Notificaciones y automatización
**Estado: PENDIENTE.**

- Avisos de nuevos pedidos al administrador.
- Confirmaciones al cliente.
- Notificaciones de cambios de estado.
- Reportes diarios y por ruta.
- Evaluar integración con WhatsApp.

### Fase 9. Pruebas y lanzamiento
**Estado: PENDIENTE.**

- Probar el flujo completo en teléfonos reales.
- Verificar compras nuevas y habituales.
- Probar errores de conexión y envíos repetidos.
- Comprobar permisos y aislamiento de datos.
- Preparar APK y procedimiento de actualización.

## 4. Registro de avances

### 2 y 3 de diciembre de 2026
- Repositorio inicial publicado en GitHub.
- Documentación permanente en preparación.
- Compilación de la aplicación verificada.
- Aprobada la compra rápida para clientes nuevos.
- Aprobado el PIN opcional para habituales.
- Aprobado el seguimiento de pedidos.
- Definida la aplicación administrativa independiente.
- Identificada la recuperación automática de datos como siguiente prioridad.

## 5. Siguiente acción obligatoria

Antes de modificar código:

1. Leer este documento y `CONTEXTO_PROYECTO_IA.md`.
2. Leer la versión actual de `CustomerOrderDialog.kt`, `SupabaseOrders.kt` y `SupabaseSession.kt` desde la rama `main`.
3. Comprender cómo se crea y conserva la sesión del cliente.
4. Revisar cómo funciona `loadCustomerData()`.
5. Diseñar el cambio mínimo para integrar la recuperación automática.
6. Hacer respaldos antes de modificar archivos.
7. Compilar con `bash ./gradlew --no-daemon assembleDebug`.
8. Probar en el teléfono.
9. Actualizar la documentación y publicar los cambios en GitHub.

No modificar la base de datos ni el pedido real existente para realizar pruebas.

## 6. Reglas para continuar el desarrollo

- No inventar avances ni afirmar que algo funciona sin verificarlo.
- No cambiar precios, catálogo o decisiones aprobadas sin autorización.
- No cambiar versiones de Gradle, Kotlin o SDK sin necesidad y autorización.
- No introducir secretos en el APK ni en GitHub.
- No desactivar RLS de Supabase.
- Hacer cambios pequeños y respaldarlos.
- Probar cada modificación antes de continuar.
- Actualizar estos documentos al terminar cada fase.
- El repositorio GitHub es la fuente oficial de continuidad del proyecto.

**Objetivo:** construir una aplicación sencilla, rápida, confiable y segura para los clientes, junto con una herramienta administrativa independiente para gestionar el negocio.
