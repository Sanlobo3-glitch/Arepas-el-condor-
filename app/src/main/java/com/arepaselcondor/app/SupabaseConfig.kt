package com.arepaselcondor.app

/**
 * Configuración única de Supabase para toda la app.
 *
 * Antes la URL y la clave publicable estaban copiadas en cinco archivos.
 * Si el proyecto Supabase cambia, se edita solo este archivo.
 *
 * La clave publicable (sb_publishable_...) es segura en el cliente:
 * la protección real la dan las políticas RLS del backend.
 * Nunca poner aquí service_role ni sb_secret.
 */
object SupabaseConfig {
    const val BASE_URL = "https://bznceibkjlkwuhwedckm.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_01Qeo8Qwqge7WLf-h1czpA_1yHqm9jo"
}
