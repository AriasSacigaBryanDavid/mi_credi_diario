package arias.saciga.arias_pa3

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.google.android.material.card.MaterialCardView
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale

class DashboardActivity : AppCompatActivity() {

    private val supabase = SupabaseConfig.client
    private lateinit var drawerLayout: DrawerLayout

    private lateinit var tvMontoTotal: TextView
    private lateinit var tvCapital: TextView
    private lateinit var tvInteres: TextView

    private lateinit var tvCountClientes: TextView
    private lateinit var tvCountCreditos: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        drawerLayout = findViewById(R.id.drawer_layout)
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        val sidebarHeader = findViewById<LinearLayout>(R.id.sidebar_header)

        // Configuración de la Toolbar (Título 'Inicio' y las 3 Rayitas Blancas)
        toolbar.title = "Inicio"
        toolbar.setTitleTextColor(android.graphics.Color.WHITE)
        toolbar.setNavigationIcon(R.drawable.ic_menu_hamburger)

        toolbar.setNavigationOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }

        // Ajustar el relleno superior (Padding Top) para la barra de estado de Android
        ViewCompat.setOnApplyWindowInsetsListener(drawerLayout) { _, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            val tv = TypedValue()
            val actionBarHeight = if (theme.resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
                TypedValue.complexToDimensionPixelSize(tv.data, resources.displayMetrics)
            } else {
                (56 * resources.displayMetrics.density).toInt()
            }

            toolbar.setPadding(0, barras.top, 0, 0)
            toolbar.layoutParams.height = barras.top + actionBarHeight

            sidebarHeader.setPadding(
                sidebarHeader.paddingLeft,
                barras.top + (24 * resources.displayMetrics.density).toInt(),
                sidebarHeader.paddingRight,
                sidebarHeader.paddingBottom
            )

            insets
        }

        tvMontoTotal = findViewById(R.id.tvReporteMontoTotal)
        tvCapital = findViewById(R.id.tvReporteCapital)
        tvInteres = findViewById(R.id.tvReporteInteres)

        tvCountClientes = findViewById(R.id.tvCountClientes)
        tvCountCreditos = findViewById(R.id.tvCountCreditos)

        // Cargar saludo personalizado si hay usuario autenticado
        val tvSaludoUsuario = findViewById<TextView>(R.id.tv_saludo_usuario)
        val tvAvatarInicial = findViewById<TextView?>(R.id.tv_avatar_inicial)
        val user = supabase.auth.currentUserOrNull()
        if (user != null) {
            val nombre = user.userMetadata?.get("full_name")?.jsonPrimitive?.content
            if (!nombre.isNullOrEmpty()) {
                tvSaludoUsuario.text = "¡Hola, $nombre!"
                val inicial = nombre.trim().substring(0, 1).uppercase()
                tvAvatarInicial?.text = inicial
            }
        }

        // Referencias a las tarjetas principales
        val cardClientes = findViewById<MaterialCardView>(R.id.card_clientes)
        val cardCobranza = findViewById<MaterialCardView>(R.id.card_cobranza)
        val cardReportes = findViewById<MaterialCardView>(R.id.card_reportes)

        val navInicio = findViewById<LinearLayout>(R.id.nav_inicio)
        val navClientes = findViewById<LinearLayout>(R.id.nav_clientes)
        val navCobranza = findViewById<LinearLayout>(R.id.nav_cobranza)
        val navResultado = findViewById<LinearLayout>(R.id.nav_resultado)
        val navCerrarSesion = findViewById<LinearLayout>(R.id.nav_cerrar_sesion)

        // Clics en la pantalla principal
        cardClientes.setOnClickListener {
            val intent = Intent(this, ClientesActivity::class.java)
            startActivity(intent)
        }

        cardCobranza.setOnClickListener {
            val intent = Intent(this, SolicitudCreditoActivity::class.java)
            startActivity(intent)
        }

        cardReportes.setOnClickListener {
            val intent = Intent(this, CreditosActivity::class.java)
            startActivity(intent)
        }

        // Clics en el menú lateral (Sidebar)
        navInicio.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
        }

        navClientes.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val intent = Intent(this, ClientesActivity::class.java)
            startActivity(intent)
        }

        navCobranza.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val intent = Intent(this, SolicitudCreditoActivity::class.java)
            startActivity(intent)
        }

        navResultado.setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START)
            val intent = Intent(this, CreditosActivity::class.java)
            startActivity(intent)
        }

        navCerrarSesion.setOnClickListener {
            cerrarSesion()
        }

        cargarResumenFinanciero()
    }

    override fun onResume() {
        super.onResume()
        cargarResumenFinanciero()
    }

    private fun cargarResumenFinanciero() {
        lifecycleScope.launch {
            // 1. Cargar cantidad de clientes
            try {
                val clientes = supabase.from("clientes")
                    .select()
                    .decodeList<Cliente>()
                tvCountClientes.text = clientes.size.toString()
            } catch (e: Exception) {
                tvCountClientes.text = "0"
            }

            // 2. Cargar solicitudes de crédito y sumatorias financieras
            try {
                val solicitudes = supabase.from("solicitudes_credito")
                    .select()
                    .decodeList<SolicitudCredito>()

                tvCountCreditos.text = solicitudes.size.toString()

                val totalMonto = solicitudes.sumOf { it.monto_total }
                val totalCapital = solicitudes.sumOf { it.monto }
                val totalInteres = solicitudes.sumOf { it.monto_interes }

                tvMontoTotal.text = String.format(Locale.US, "S/ %.2f", totalMonto)
                tvCapital.text = String.format(Locale.US, "S/ %.2f", totalCapital)
                tvInteres.text = String.format(Locale.US, "S/ %.2f", totalInteres)
            } catch (e: Exception) {
                tvCountCreditos.text = "0"
            }
        }
    }

    private fun cerrarSesion() {
        lifecycleScope.launch {
            try {
                supabase.auth.signOut()
            } catch (e: Exception) {
                // si falla la red igual sale
            }
            val intent = Intent(this@DashboardActivity, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}