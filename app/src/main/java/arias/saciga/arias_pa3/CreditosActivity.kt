package arias.saciga.arias_pa3

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
import java.util.Locale

class CreditosActivity : AppCompatActivity() {

    private lateinit var containerLista: LinearLayout
    private val supabase = SupabaseConfig.client

    private var listaSolicitudes: List<SolicitudCredito> = emptyList()
    private var listaClientes: List<Cliente> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_creditos)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = "Créditos"
        toolbar.setTitleTextColor(android.graphics.Color.WHITE)
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        toolbar.setNavigationOnClickListener {
            finish() // Regresar al Dashboard
        }

        // Ajuste transparente de barra de estado
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { _, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val tv = TypedValue()
            val actionBarHeight = if (theme.resolveAttribute(android.R.attr.actionBarSize, tv, true)) {
                TypedValue.complexToDimensionPixelSize(tv.data, resources.displayMetrics)
            } else {
                (56 * resources.displayMetrics.density).toInt()
            }
            toolbar.setPadding(0, barras.top, 0, 0)
            toolbar.layoutParams.height = barras.top + actionBarHeight
            insets
        }

        containerLista = findViewById(R.id.container_lista_creditos)

        cargarDatos()
    }

    override fun onResume() {
        super.onResume()
        cargarDatos()
    }

    private fun cargarDatos() {
        lifecycleScope.launch {
            try {
                // Cargar la lista de clientes para obtener sus nombres por id
                try {
                    listaClientes = supabase.from("clientes")
                        .select()
                        .decodeList<Cliente>()
                } catch (e: Exception) {
                    listaClientes = emptyList()
                }

                // Cargar solicitudes de crédito
                listaSolicitudes = supabase.from("solicitudes_credito")
                    .select { order("id", Order.ASCENDING) }
                    .decodeList<SolicitudCredito>()

                renderizarCreditos()
            } catch (e: Exception) {
                mostrar("Error al cargar créditos: ${e.message}")
            }
        }
    }

    private fun renderizarCreditos() {
        containerLista.removeAllViews()

        if (listaSolicitudes.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "Aún no hay solicitudes de crédito registradas."
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor("#616161"))
                setPadding(32, 32, 32, 32)
            }
            containerLista.addView(tvVacio)
            return
        }

        val inflater = LayoutInflater.from(this)

        for (solicitud in listaSolicitudes) {
            val cardView = inflater.inflate(R.layout.item_credito_card, containerLista, false)

            val tvInicial = cardView.findViewById<TextView>(R.id.tvInicialCliente)
            val tvNombre = cardView.findViewById<TextView>(R.id.tvNombreClienteCredito)
            val tvDetalle = cardView.findViewById<TextView>(R.id.tvDetalleNegocioCredito)
            val tvMonto = cardView.findViewById<TextView>(R.id.tvMontoPropuestoItem)
            val tvCuota = cardView.findViewById<TextView>(R.id.tvCuotaItem)
            val btnEditar = cardView.findViewById<ImageButton>(R.id.btnEditarCredito)
            val btnEliminar = cardView.findViewById<ImageButton>(R.id.btnEliminarCredito)

            // Buscar el nombre del cliente por id_cliente
            val cliente = listaClientes.find { it.id == solicitud.id_cliente }
            val nombreCliente = cliente?.nombres ?: "Cliente #${solicitud.id_cliente}"
            val inicial = if (nombreCliente.isNotEmpty()) nombreCliente.substring(0, 1).uppercase() else "C"

            tvInicial.text = inicial
            tvNombre.text = nombreCliente
            tvDetalle.text = "${solicitud.rubro_negocio} • ${solicitud.modalidad} (${solicitud.plazo_dias} ${if (solicitud.modalidad.lowercase() == "semanal") "sem" else "días"})"

            tvMonto.text = String.format(Locale.US, "S/ %.2f", solicitud.monto)
            tvCuota.text = String.format(Locale.US, "Cuota: S/ %.2f", solicitud.cuota)

            // Clic en TODA la tarjeta -> Abre el modal deslizable con la información completa
            cardView.setOnClickListener {
                mostrarModalDetalle(solicitud, cliente)
            }

            // Clic en Editar -> Abre SolicitudCreditoActivity con todos los datos precargados
            btnEditar.setOnClickListener {
                val intent = Intent(this, SolicitudCreditoActivity::class.java).apply {
                    putExtra("SOLICITUD_ID", solicitud.id)
                    putExtra("ID_CLIENTE", solicitud.id_cliente)
                    putExtra("RUBRO_NEGOCIO", solicitud.rubro_negocio)
                    putExtra("TIEMPO_NEGOCIO", solicitud.tiempo_negocio)
                    putExtra("TIPO_LOCAL", solicitud.tipo_local)
                    putExtra("MONTO", solicitud.monto)
                    putExtra("MODALIDAD", solicitud.modalidad)
                    putExtra("PLAZO_DIAS", solicitud.plazo_dias)
                    putExtra("VENTA_BUENA", solicitud.venta_buena)
                    putExtra("CANT_DIAS_BUENOS", solicitud.cant_dias_buenos)
                    putExtra("VENTA_MALA", solicitud.venta_mala)
                    putExtra("CANT_DIAS_MALOS", solicitud.cant_dias_malos)
                    putExtra("COSTO_MERCADERIA", solicitud.costo_mercaderia_diario)
                    putExtra("GASTOS_MENSUALES", solicitud.gastos_mensuales)
                }
                startActivity(intent)
            }

            // Clic en Eliminar
            btnEliminar.setOnClickListener {
                eliminarSolicitud(solicitud)
            }

            containerLista.addView(cardView)
        }
    }

    private fun mostrarModalDetalle(solicitud: SolicitudCredito, cliente: Cliente?) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_detalle_credito, null)

        val btnCerrar = view.findViewById<ImageView>(R.id.btnCerrarModal)
        val btnEntendido = view.findViewById<View>(R.id.btnEntendidoModal)

        val modalNombre = view.findViewById<TextView>(R.id.modalNombreCliente)
        val modalDni = view.findViewById<TextView>(R.id.modalDniCliente)
        val modalTelefono = view.findViewById<TextView>(R.id.modalTelefonoCliente)
        val modalDireccion = view.findViewById<TextView>(R.id.modalDireccionCliente)

        val modalRubroTiempo = view.findViewById<TextView>(R.id.modalRubroTiempo)
        val modalTipoLocal = view.findViewById<TextView>(R.id.modalTipoLocal)
        val modalVentasBuenas = view.findViewById<TextView>(R.id.modalVentasBuenas)
        val modalVentasMalas = view.findViewById<TextView>(R.id.modalVentasMalas)
        val modalCostosGastos = view.findViewById<TextView>(R.id.modalCostosGastos)

        val modalMontoCapital = view.findViewById<TextView>(R.id.modalMontoCapital)
        val modalInteresTotal = view.findViewById<TextView>(R.id.modalInteresTotal)
        val modalModalidadPlazo = view.findViewById<TextView>(R.id.modalModalidadPlazo)
        val modalCuota = view.findViewById<TextView>(R.id.modalCuota)
        val modalExcedente = view.findViewById<TextView>(R.id.modalExcedente)

        // Rellenar datos del Cliente
        val nombre = cliente?.nombres ?: "Cliente #${solicitud.id_cliente}"
        modalNombre.text = "Nombre: $nombre"
        modalDni.text = "DNI: ${cliente?.dni ?: "No especificado"}"
        modalTelefono.text = "Teléfono: ${cliente?.telefonos ?: "No especificado"}"
        modalDireccion.text = "Dirección: ${cliente?.direccion ?: "No especificada"}"

        // Rellenar datos de la Evaluación del Negocio
        modalRubroTiempo.text = "Rubro: ${solicitud.rubro_negocio} | Tiempo: ${solicitud.tiempo_negocio}"
        modalTipoLocal.text = "Tipo de Local: ${solicitud.tipo_local}"
        modalVentasBuenas.text = "Venta Buena: S/ ${String.format(Locale.US, "%.2f", solicitud.venta_buena)} (${solicitud.cant_dias_buenos} días)"
        modalVentasMalas.text = "Venta Mala: S/ ${String.format(Locale.US, "%.2f", solicitud.venta_mala)} (${solicitud.cant_dias_malos} días)"
        modalCostosGastos.text = "Costo Mercadería: S/ ${String.format(Locale.US, "%.2f", solicitud.costo_mercaderia_diario)}/día | Gastos Mes: S/ ${String.format(Locale.US, "%.2f", solicitud.gastos_mensuales)}"

        // Rellenar datos de las Condiciones del Crédito
        modalMontoCapital.text = "Monto Solicitado: S/ ${String.format(Locale.US, "%.2f", solicitud.monto)}"
        val pctInt = solicitud.porcentaje_interes.toInt()
        modalInteresTotal.text = "Interés ($pctInt%): S/ ${String.format(Locale.US, "%.2f", solicitud.monto_interes)} | Total: S/ ${String.format(Locale.US, "%.2f", solicitud.monto_total)}"
        val unidad = if (solicitud.modalidad.lowercase() == "semanal") "semanas" else "días"
        modalModalidadPlazo.text = "Modalidad: ${solicitud.modalidad} | Plazo: ${solicitud.plazo_dias} $unidad"
        modalCuota.text = "Cuota a Pagar: S/ ${String.format(Locale.US, "%.2f", solicitud.cuota)}"
        modalExcedente.text = "80% Excedente Disponible: S/ ${String.format(Locale.US, "%.2f", solicitud.excedente)}"

        btnCerrar.setOnClickListener { dialog.dismiss() }
        btnEntendido.setOnClickListener { dialog.dismiss() }

        dialog.setContentView(view)
        dialog.show()
    }

    private fun eliminarSolicitud(solicitud: SolicitudCredito) {
        lifecycleScope.launch {
            try {
                if (solicitud.id != null) {
                    supabase.from("solicitudes_credito").delete {
                        filter { eq("id", solicitud.id) }
                    }
                    mostrar("Solicitud eliminada")
                    cargarDatos()
                }
            } catch (e: Exception) {
                mostrar("Error al eliminar: ${e.message}")
            }
        }
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}