package arias.saciga.arias_pa3

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseConfig {

    // Pegar los valores copiados en el Paso 2 (Connect → Android Kotlin)
    private const val SUPABASE_URL = "https://ayhivntdzeulldhuiibz.supabase.co"
    private const val SUPABASE_KEY = "sb_publishable_hivJZ0qJPRX1OrkNjaNAvg_ixIR8Qxa"

    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Auth)       // módulo de autenticación
        install(Postgrest)  // módulo de base de datos
    }
}
