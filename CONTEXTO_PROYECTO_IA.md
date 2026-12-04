# AREPAS EL CÓNDOR
## CONTEXTO TÉCNICO PERMANENTE PARA INTELIGENCIAS ARTIFICIALES

Última actualización: 4 de diciembre de 2026.

# 1. INSTRUCCIONES PARA LA SIGUIENTE IA

Este documento es la memoria técnica oficial del proyecto.

Antes de continuar:
1. Leer este documento completo.
2. Leer docs/ESTADO_Y_HOJA_DE_RUTA.md.
3. Revisar el estado real de GitHub, rama main.
4. Leer los archivos actuales antes de modificarlos.
5. No repetir tareas ya completadas.
6. No cambiar decisiones aprobadas sin autorización.
7. No modificar pedidos reales ni datos de producción sin autorización.
8. Crear respaldos antes de editar.
9. Compilar y probar cada modificación.
10. Actualizar estos documentos y publicarlos en GitHub al terminar cada etapa.

La recuperación automática está completada y probada. La siguiente prioridad funcional es mejorar el proceso de pedido.

# 2. IDENTIDAD Y OBJETIVO

Nombre: Arepas El Cóndor.

Aplicación Android para que los clientes consulten productos, seleccionen cantidades y confirmen pedidos rápidamente.

Objetivo de experiencia:
- Abrir la aplicación.
- Consultar productos.
- Seleccionar cantidades.
- Confirmar pedido.
- Consultar seguimiento.

La aplicación debe ser ligera y sencilla.

La mascota de la marca es una mazorca, no un ave.

# 3. REPOSITORIO

GitHub:
https://github.com/Sanlobo3-glitch/Arepas-el-condor-

Rama principal: main.

Carpeta local:
~/ArepasElCondor

Paquete:
com.arepaselcondor.app

IMPORTANTE:
Este repositorio es independiente de Contable_Pro.
Todos los comandos Git deben ejecutarse dentro de ~/ArepasElCondor.
Nunca modificar el remoto del repositorio padre.
Nunca ejecutar git add desde la carpeta home o desde un directorio superior.

# 4. TECNOLOGÍAS Y CONFIGURACIÓN

- Android nativo.
- Kotlin.
- Jetpack Compose.
- Supabase.
- GitHub.
- Desarrollo desde Termux en teléfono Android.

Versiones conocidas:
- Java 17.
- Gradle Wrapper 8.9.
- Android Gradle Plugin 8.1.0.
- Kotlin plugin 1.9.10.
- compileSdk 34.
- minSdk 26.
- targetSdk 34.

No cambiar versiones sin una razón técnica demostrada y autorización.

Compilación:

cd ~/ArepasElCondor
bash ./gradlew --no-daemon assembleDebug

APK:
app/build/outputs/apk/debug/app-debug.apk

Copiar APK a Descargas:

cp app/build/outputs/apk/debug/app-debug.apk /storage/emulated/0/Download/ArepasElCondor.apk

# 5. CONFIGURACIÓN LOCAL DE TERMUX

AAPT2 usa una configuración local en:

~/.gradle/gradle.properties

android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2

No publicar esta ruta local ni introducirla en archivos compartidos.

No modificar configuraciones de SDK o Gradle sin necesidad.

# 6. ARCHIVOS PRINCIPALES

app/src/main/java/com/arepaselcondor/app/MainActivity.kt

app/src/main/java/com/arepaselcondor/app/CustomerOrderDialog.kt

app/src/main/java/com/arepaselcondor/app/SupabaseOrders.kt

app/src/main/java/com/arepaselcondor/app/SupabaseSession.kt

Logo:
app/src/main/res/drawable-nodpi/logo_condor.png

Leer siempre los archivos actuales antes de editarlos.

# 7. IDENTIDAD VISUAL

Colores:
- Verde: 0xFF39833C
- Amarillo: 0xFFE5D900
- Naranja: 0xFFB45309
- Crema: 0xFFFFF8ED
- Oscuro: 0xFF382316

Textos aprobados:
- ¡El sabor que reúne a la familia!
- Tradición, sabor y calidad en cada arepa.
- 100% NATURAL

Tiempo de splash conocido: 2200 ms.

No cambiar la identidad visual sin autorización.

# 8. CATÁLOGO OFICIAL (PRECIOS EN COP)

| Producto | Presentación | Precio |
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

IMPORTANTE:
- Arepa tradicional es un producto único por unidad.
- Arepa grande cuesta $3.000 por paquete de cinco, no $5.000.
- No cambiar precios ni presentaciones sin autorización.

# 9. CARRITO Y PRODUCTOS

Modelo conocido:

CondorProduct(category,name,presentation,price,saleUnit,arepasPerSale).

Categorías:
- Arepas.
- Otras presentaciones.
- Productos por libra.

El carrito contempla:
- Cantidades.
- Incrementos rápidos +10, +20, +50 y +100.
- Campo para cantidad manual.
- Totales en pesos colombianos.
- Conteo de paquetes, unidades y libras.

Se contemplan pedidos grandes, incluso cercanos a 900 unidades.

No modificar los cálculos sin revisar el código y probar los resultados.

# 10. ACCESO DEL CLIENTE: DECISIONES APROBADAS

Se aprobaron dos modalidades.

CLIENTE NUEVO:
- Compra rápida.
- Sin registro obligatorio.
- Sin PIN obligatorio.
- Puede realizar un pedido directamente.

CLIENTE HABITUAL:
- Recuperación automática de sus datos.
- Puede activar un PIN opcional de cuatro dígitos.
- El PIN no es obligatorio para todos.
- La compra nunca debe depender de recordar un PIN.

OBJETIVO:
Un cliente habitual debe poder abrir la app, seleccionar productos y confirmar en aproximadamente tres segundos, sin volver a escribir sus datos.

# 11. DISEÑO DEL PIN OPCIONAL

- PIN local de cuatro dígitos.
- Protección mediante Android Keystore.
- El administrador no debe conocer ni establecer el PIN.
- Si el cliente lo pierde, contacta soporte desde su WhatsApp registrado.
- El administrador verifica que controla el número y autoriza el reinicio.
- El cliente crea personalmente su nuevo PIN.
- No se requiere SMS.

ADVERTENCIA TÉCNICA:
Un PIN guardado solamente en el dispositivo no restaura por sí solo una sesión de Supabase en otro teléfono ni después de reinstalar la app.

Antes de implementar recuperación entre dispositivos, diseñar un procedimiento seguro de vinculación.
No afirmar que el PIN local restaura una sesión perdida.

# 12. SEGUIMIENTO DE PEDIDOS

El usuario aprobó incorporar seguimiento en la aplicación del cliente.

Estados propuestos:
1. Pedido recibido.
2. En preparación.
3. Listo para entregar.
4. En camino.
5. Entregado.

Cada cliente solo debe consultar sus propios pedidos.

La consulta debe respetar las políticas RLS de Supabase.

# 13. APLICACIÓN ADMINISTRATIVA FUTURA

Se desarrollará una aplicación independiente para el propietario.

Funciones previstas:
- Recibir pedidos.
- Consultar datos del cliente.
- Ver detalle y cantidades.
- Buscar y filtrar pedidos.
- Cambiar estados.
- Asignar rutas numeradas del 1 al 5.
- Consultar historial.
- Generar reportes.
- Exportar información a Excel.
- Preparar información para impresión.

La aplicación administrativa tendrá permisos separados de la aplicación del cliente.

# 14. AUTOMATIZACIONES FUTURAS

Se consideran:
- Aviso al propietario cuando llega un pedido.
- Confirmación al cliente.
- Compartir pedido por WhatsApp.
- Avisos de cambios de estado.
- Reportes diarios.
- Reportes por ruta.

No implementar estas funciones antes de completar las etapas prioritarias.

# 15. SUPABASE Y SEGURIDAD

Proyecto Supabase:
- Project ID: bznceibkjlkwuhwedckm
- URL: https://bznceibkjlkwuhwedckm.supabase.co
- Región: us-west-2

La aplicación utiliza autenticación anónima y una sesión protegida localmente.

Identificadores conocidos:
- condor_secure_session
- condor_session_key

Archivos principales:
- SupabaseSession.kt
- SupabaseOrders.kt

RPC conocida:
create_customer_order

Se indicó que utiliza SECURITY INVOKER y realiza las operaciones del pedido de forma transaccional.

REGLAS DE SEGURIDAD:
- Mantener RLS activado.
- Los clientes solo pueden consultar sus propios datos y pedidos.
- Los permisos administrativos deben estar separados.
- Nunca incluir service_role ni sb_secret en la aplicación Android.
- No publicar secretos en GitHub.
- No imprimir tokens ni credenciales en logs.
- No desactivar RLS para solucionar errores.
- No modificar la base de datos sin revisar primero el esquema y las políticas.
- No crear pedidos de prueba en producción sin autorización.

# 16. ESTADO DE LOS PEDIDOS

Se confirmó que la aplicación inserta pedidos reales en Supabase.

Pedido N.º 1:
- Existe en producción.
- No modificarlo ni eliminarlo sin autorización.
- Una cantidad de 70 registrada correspondía a paquetes, no necesariamente a 70 arepas individuales. No corregir cantidades sin confirmar su significado.

Pedido N.º 2:
- Verificado directamente en Supabase mediante consulta de solo lectura.
- Estado: pending.
- Fecha: 3 de diciembre de 2026, 03:36:12 UTC (2 de diciembre, 10:36 p. m. hora Colombia).
- Producto: Arepa tradicional.
- Cantidad: 40 unidades.
- Precio unitario: $150 COP.
- Total: $6.000 COP.
- Una línea de producto.
- La aplicación mostró correctamente el número de pedido N.º 2 al cliente.

No modificar ni eliminar pedidos reales sin autorización.
No crear pedidos de prueba en producción.

# 17. RECUPERACIÓN AUTOMÁTICA DE DATOS

ESTADO: IMPLEMENTADA, COMPILADA Y PROBADA EN EL TELÉFONO.

SupabaseOrders.kt contiene la función:
loadCustomerData(session)

Consulta:
- customer_profiles: full_name y phone.
- orders: delivery_address, neighborhood y delivery_notes del pedido más reciente.

CustomerOrderDialog.kt ya integra la recuperación al abrirse:
- Usa LaunchedEffect(Unit) para iniciar la recuperación.
- Obtiene la sesión mediante SupabaseSession.getOrCreate(context).
- Llama SupabaseOrders.loadCustomerData(session).
- Recupera nombre, WhatsApp, dirección, barrio y notas.
- Solo rellena campos que estén vacíos; no sobrescribe lo que el cliente ya escribió.
- Muestra indicador y texto mientras recupera los datos.
- Muestra el error si falla y permite reintentar.
- Permite completar manualmente los datos.
- La recuperación no crea pedidos.

SupabaseSession.kt conserva la sesión cifrada mediante Android Keystore.

PRUEBA REAL:
- El propietario instaló y probó la aplicación en el teléfono.
- La recuperación automática mostró correctamente los datos guardados.
- La aplicación mostró el pedido N.º 2.
- El pedido N.º 2 y su detalle fueron verificados en Supabase.
- Compilación satisfactoria: bash ./gradlew --no-daemon assembleDebug.
- Resultado: BUILD SUCCESSFUL.

La recuperación depende de que el dispositivo conserve la sesión anónima correspondiente. No asumir que se recuperará automáticamente después de borrar los datos de la aplicación, reinstalarla o cambiar de teléfono.

Pendiente de publicación en GitHub hasta confirmar el commit y el push de esta versión.

# 18. GITHUB Y PUBLICACIÓN

Repositorio:
Sanlobo3-glitch/Arepas-el-condor-

Rama principal:
main

Todos los comandos Git deben ejecutarse desde:

cd ~/ArepasElCondor

Procedimiento habitual:

git status
git add -A
git status --short
git diff --cached --stat
git commit -m "Descripción del cambio"
git push
git status

Antes de confirmar:
- Revisar los archivos preparados.
- No subir APK.
- No subir respaldos.
- No subir claves ni secretos.
- No subir configuraciones privadas.

El .gitignore ya excluye archivos de compilación, APK, respaldos y configuraciones locales.

# 19. FORMA DE TRABAJO CON EL PROPIETARIO

El propietario desarrolla desde Termux en un teléfono Android.

Por tanto:
- Dar comandos cortos y fáciles de copiar.
- Evitar instrucciones que requieran computadora o ADB.
- No enviar demasiados cambios simultáneos.
- Explicar qué hace cada comando.
- Esperar resultados de compilación y comandos importantes.
- No afirmar que un cambio se ejecutó si no se ha comprobado.
- No afirmar que un pedido llegó a Supabase sin verificarlo.
- Crear respaldos antes de modificar archivos importantes.
- Compilar y probar antes de avanzar.

El propietario quiere controlar los cambios y mantener GitHub actualizado.

# 20. PRIORIDAD ACTUAL

La recuperación automática de datos está implementada y probada.

PRIMER PASO:
Publicar en GitHub el cambio de CustomerOrderDialog.kt y actualizar esta documentación y docs/ESTADO_Y_HOJA_DE_RUTA.md. Verificar que HEAD coincida con origin/main.

SIGUIENTE ETAPA FUNCIONAL:
Mejorar el proceso de pedido:
1. Evitar que reaparezca un formulario vacío después de confirmar.
2. Mantener visible el resultado y el número del pedido.
3. Limpiar el carrito únicamente después de confirmar correctamente el pedido.
4. Revisar el comportamiento de cierre y reapertura del formulario.

Después continuar con seguridad del envío y el historial/seguimiento de pedidos.

No empezar la aplicación administrativa ni el PIN antes de completar las etapas prioritarias.

Antes de modificar Supabase, revisar esquema, funciones y RLS. No desactivar políticas ni modificar pedidos reales sin autorización.

# 21. PRINCIPIO FUNDAMENTAL

GitHub es la memoria técnica oficial del proyecto.

Cada nueva sesión de IA debe leer estos documentos y revisar el código actual antes de continuar.

Al finalizar cada etapa debe registrar:
- Qué se modificó.
- Qué se probó.
- Resultado de compilación.
- Errores pendientes.
- Siguiente tarea exacta.

No depender de la memoria de conversaciones anteriores.
