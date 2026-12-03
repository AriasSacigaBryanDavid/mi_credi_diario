package arias.saciga.arias_pa3

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputLayout
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

class SolicitudCreditoActivity : AppCompatActivity() {

    private lateinit var tilCliente: TextInputLayout
    private lateinit var actvCliente: MaterialAutoCompleteTextView
    private lateinit var etRubro: EditText
    private lateinit var etTiempo: EditText
    private lateinit var chipPropio: Chip
    private lateinit var chipAlquilado: Chip
    private lateinit var etVentaBuena: EditText
    private lateinit var etCantDiasBuenos: EditText
    private lateinit var etVentaMala: EditText
    private lateinit var etCantDiasMalos: EditText
    private lateinit var tvVentaPromedio: TextView
    private lateinit var etCostoMercaderia: EditText
    private lateinit var etGastosMensuales: EditText
    private lateinit var etMonto: EditText
    private lateinit var chipDiario: Chip
    private lateinit var chipSemanal: Chip
    private lateinit var cgPlazoDiario: ChipGroup
    private lateinit var cgPlazoSemanal: ChipGroup
    private lateinit var chip10Dias: Chip
    private lateinit var chip20Dias: Chip
    private lateinit var chip30Dias: Chip
    private lateinit var chip1Semana: Chip
    private lateinit var chip2Semanas: Chip
    private lateinit var chip3Semanas: Chip
    private lateinit var chip4Semanas: Chip

    // TextViews del Resumen de Saldos
    private lateinit var tvSaldoCapital: TextView
    private lateinit var tvLabelInteres: TextView
    private lateinit var tvSaldoInteres: TextView
    private lateinit var tvSaldoTotal: TextView
    private lateinit var tvLabelCuota: TextView
    private lateinit var tvCuota: TextView
    private lateinit var tvExcedente: TextView
    private lateinit var btnGuardar: Button

    private val supabase = SupabaseConfig.client

    private var listaClientes: List<Cliente> = emptyList()
    private var idClienteSeleccionado: Long? = null
    private var solicitudIdParaEditar: Long? = null

    private var porcentajeInteresActual = 4.0
    private var montoInteresCalculado = 0.0
    private var montoTotalCalculado = 0.0
    private var cuotaCalculada = 0.0
    private var excedenteCalculado = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_solicitud_credito)

        if (supabase.auth.currentUserOrNull() == null) {
            mostrar("No hay sesión activa.")
            finish()
            return
        }

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setTitleTextColor(Color.WHITE)
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        toolbar.setNavigationOnClickListener { finish() }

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

        // Enlace de vistas
        tilCliente = findViewById(R.id.tilCliente)
        actvCliente = findViewById(R.id.actvCliente)
        etRubro = findViewById(R.id.etRubroNegocio)
        etTiempo = findViewById(R.id.etTiempoNegocio)
        chipPropio = findViewById(R.id.chipPropio)
        chipAlquilado = findViewById(R.id.chipAlquilado)
        etVentaBuena = findViewById(R.id.etVentaBuena)
        etCantDiasBuenos = findViewById(R.id.etCantDiasBuenos)
        etVentaMala = findViewById(R.id.etVentaMala)
        etCantDiasMalos = findViewById(R.id.etCantDiasMalos)
        tvVentaPromedio = findViewById(R.id.tvVentaPromedio)
        etCostoMercaderia = findViewById(R.id.etCostoMercaderia)
        etGastosMensuales = findViewById(R.id.etGastosMensuales)
        etMonto = findViewById(R.id.etMonto)

        chipDiario = findViewById(R.id.chipDiario)
        chipSemanal = findViewById(R.id.chipSemanal)
        cgPlazoDiario = findViewById(R.id.cgPlazoDiario)
        cgPlazoSemanal = findViewById(R.id.cgPlazoSemanal)

        chip10Dias = findViewById(R.id.chip10Dias)
        chip20Dias = findViewById(R.id.chip20Dias)
        chip30Dias = findViewById(R.id.chip30Dias)

        chip1Semana = findViewById(R.id.chip1Semana)
        chip2Semanas = findViewById(R.id.chip2Semanas)
        chip3Semanas = findViewById(R.id.chip3Semanas)
        chip4Semanas = findViewById(R.id.chip4Semanas)

        tvSaldoCapital = findViewById(R.id.tvSaldoCapital)
        tvLabelInteres = findViewById(R.id.tvLabelInteres)
        tvSaldoInteres = findViewById(R.id.tvSaldoInteres)
        tvSaldoTotal = findViewById(R.id.tvSaldoTotal)
        tvLabelCuota = findViewById(R.id.tvLabelCuota)
        tvCuota = findViewById(R.id.tvCuotaCalculada)
        tvExcedente = findViewById(R.id.tvExcedenteCalculado)
        btnGuardar = findViewById(R.id.btnGuardarSolicitud)

        // Verificar si es edición o nueva solicitud
        if (intent.hasExtra("SOLICITUD_ID")) {
            val idSol = intent.getLongExtra("SOLICITUD_ID", -1L)
            if (idSol > 0) {
                solicitudIdParaEditar = idSol
                toolbar.title = "Actualizar Solicitud"
                btnGuardar.text = "Actualizar Solicitud"

                etRubro.setText(intent.getStringExtra("RUBRO_NEGOCIO") ?: "")
                etTiempo.setText(intent.getStringExtra("TIEMPO_NEGOCIO") ?: "")

                val local = intent.getStringExtra("TIPO_LOCAL") ?: "Propio"
                if (local.equals("Alquilado", ignoreCase = true)) {
                    chipAlquilado.isChecked = true
                    chipPropio.isChecked = false
                } else {
                    chipPropio.isChecked = true
                    chipAlquilado.isChecked = false
                }

                val vB = intent.getDoubleExtra("VENTA_BUENA", 0.0)
                val cDB = intent.getIntExtra("CANT_DIAS_BUENOS", 0)
                val vM = intent.getDoubleExtra("VENTA_MALA", 0.0)
                val cDM = intent.getIntExtra("CANT_DIAS_MALOS", 0)
                val cM = intent.getDoubleExtra("COSTO_MERCADERIA", 0.0)
                val gM = intent.getDoubleExtra("GASTOS_MENSUALES", 0.0)
                val monto = intent.getDoubleExtra("MONTO", 0.0)

                if (vB > 0) etVentaBuena.setText(vB.toString())
                if (cDB > 0) etCantDiasBuenos.setText(cDB.toString())
                if (vM >= 0) etVentaMala.setText(vM.toString())
                if (cDM >= 0) etCantDiasMalos.setText(cDM.toString())
                if (cM >= 0) etCostoMercaderia.setText(cM.toString())
                if (gM >= 0) etGastosMensuales.setText(gM.toString())
                if (monto > 0) etMonto.setText(monto.toString())

                val modalidad = intent.getStringExtra("MODALIDAD") ?: "Diario"
                val plazo = intent.getIntExtra("PLAZO_DIAS", 10)

                if (modalidad.equals("Semanal", ignoreCase = true)) {
                    chipSemanal.isChecked = true
                    chipDiario.isChecked = false
                    cgPlazoDiario.visibility = View.GONE
                    cgPlazoSemanal.visibility = View.VISIBLE
                    seleccionarPlazoSemanal(plazo)
                } else {
                    chipDiario.isChecked = true
                    chipSemanal.isChecked = false
                    cgPlazoDiario.visibility = View.VISIBLE
                    cgPlazoSemanal.visibility = View.GONE
                    seleccionarPlazoDiario(plazo)
                }
            }
        } else {
            toolbar.title = "Solicitud de Crédito"
            btnGuardar.text = "Registrar Solicitud"
        }

        // Cargar clientes desde Supabase en el desplegable
        cargarClientesEnSelector()

        // Capturar cliente seleccionado
        actvCliente.setOnItemClickListener { _, _, position, _ ->
            if (position in listaClientes.indices) {
                idClienteSeleccionado = listaClientes[position].id
                tilCliente.error = null
            }
        }

        // Eventos directos de Local
        chipPropio.setOnClickListener {
            chipPropio.isChecked = true
            chipAlquilado.isChecked = false
        }
        chipAlquilado.setOnClickListener {
            chipAlquilado.isChecked = true
            chipPropio.isChecked = false
        }

        // Eventos directos de Modalidad
        chipDiario.setOnClickListener {
            chipDiario.isChecked = true
            chipSemanal.isChecked = false
            cgPlazoDiario.visibility = View.VISIBLE
            cgPlazoSemanal.visibility = View.GONE
            recalcular()
        }

        chipSemanal.setOnClickListener {
            chipSemanal.isChecked = true
            chipDiario.isChecked = false
            cgPlazoDiario.visibility = View.GONE
            cgPlazoSemanal.visibility = View.VISIBLE
            recalcular()
        }

        // Eventos directos de Plazo Diario
        chip10Dias.setOnClickListener { seleccionarPlazoDiario(10) }
        chip20Dias.setOnClickListener { seleccionarPlazoDiario(20) }
        chip30Dias.setOnClickListener { seleccionarPlazoDiario(30) }

        // Eventos directos de Plazo Semanal
        chip1Semana.setOnClickListener { seleccionarPlazoSemanal(1) }
        chip2Semanas.setOnClickListener { seleccionarPlazoSemanal(2) }
        chip3Semanas.setOnClickListener { seleccionarPlazoSemanal(3) }
        chip4Semanas.setOnClickListener { seleccionarPlazoSemanal(4) }

        // Escuchar cambios en textos para recalcular al instante
        etMonto.addTextChangedListener { recalcular() }
        etVentaBuena.addTextChangedListener { recalcular() }
        etCantDiasBuenos.addTextChangedListener { recalcular() }
        etVentaMala.addTextChangedListener { recalcular() }
        etCantDiasMalos.addTextChangedListener { recalcular() }
        etCostoMercaderia.addTextChangedListener { recalcular() }
        etGastosMensuales.addTextChangedListener { recalcular() }

        btnGuardar.setOnClickListener {
            val solicitud = validarYConstruir() ?: return@setOnClickListener
            if (solicitudIdParaEditar != null) {
                actualizarSolicitud(solicitud)
            } else {
                guardarSolicitud(solicitud)
            }
        }
    }

    private fun cargarClientesEnSelector() {
        lifecycleScope.launch {
            try {
                listaClientes = supabase.from("clientes")
                    .select { order("nombres", Order.ASCENDING) }
                    .decodeList<Cliente>()

                if (listaClientes.isEmpty()) {
                    actvCliente.setText("No hay clientes registrados", false)
                    return@launch
                }

                val opciones = listaClientes.map { c ->
                    "${c.nombres} - ${c.dni}"
                }

                val adapter = ArrayAdapter(
                    this@SolicitudCreditoActivity,
                    android.R.layout.simple_dropdown_item_1line,
                    opciones
                )
                actvCliente.setAdapter(adapter)

                val idRecibido = intent.getLongExtra("ID_CLIENTE", -1L)
                if (idRecibido > 0) {
                    val index = listaClientes.indexOfFirst { it.id == idRecibido }
                    if (index != -1) {
                        idClienteSeleccionado = idRecibido
                        actvCliente.setText(opciones[index], false)
                    }
                }
            } catch (e: Exception) {
                mostrar("Error al cargar clientes: ${e.message}")
            }
        }
    }

    private fun seleccionarPlazoDiario(dias: Int) {
        chip10Dias.isChecked = (dias == 10)
        chip20Dias.isChecked = (dias == 20)
        chip30Dias.isChecked = (dias == 30)
        recalcular()
    }

    private fun seleccionarPlazoSemanal(semanas: Int) {
        chip1Semana.isChecked = (semanas == 1)
        chip2Semanas.isChecked = (semanas == 2)
        chip3Semanas.isChecked = (semanas == 3)
        chip4Semanas.isChecked = (semanas == 4)
        recalcular()
    }

    private fun obtenerModalidad(): String {
        return if (chipSemanal.isChecked) "Semanal" else "Diario"
    }

    private fun obtenerCantidadCuotas(): Int {
        return if (chipSemanal.isChecked) {
            when {
                chip2Semanas.isChecked -> 2
                chip3Semanas.isChecked -> 3
                chip4Semanas.isChecked -> 4
                else -> 1
            }
        } else {
            when {
                chip20Dias.isChecked -> 20
                chip30Dias.isChecked -> 30
                else -> 10
            }
        }
    }

    private fun obtenerPorcentajeInteres(): Double {
        return if (chipSemanal.isChecked) {
            when {
                chip2Semanas.isChecked -> 6.0
                chip3Semanas.isChecked -> 9.0
                chip4Semanas.isChecked -> 12.0
                else -> 3.0
            }
        } else {
            when {
                chip20Dias.isChecked -> 6.0
                chip30Dias.isChecked -> 8.0
                else -> 4.0
            }
        }
    }

    private fun obtenerTipoLocal(): String {
        return if (chipAlquilado.isChecked) "Alquilado" else "Propio"
    }

    private fun formatearMoneda(valor: Double): String {
        return String.format(Locale.US, "S/ %.2f", valor)
    }

    private fun recalcular() {
        val monto = etMonto.text.toString().toDoubleOrNull() ?: 0.0
        val vBuena = etVentaBuena.text.toString().toDoubleOrNull() ?: 0.0
        val diasBuenos = etCantDiasBuenos.text.toString().toIntOrNull() ?: 0
        val vMala = etVentaMala.text.toString().toDoubleOrNull() ?: 0.0
        val diasMalos = etCantDiasMalos.text.toString().toIntOrNull() ?: 0
        val costoMercDiario = etCostoMercaderia.text.toString().toDoubleOrNull() ?: 0.0
        val gastosMes = etGastosMensuales.text.toString().toDoubleOrNull() ?: 0.0

        val numCuotas = obtenerCantidadCuotas()
        val esSemanal = chipSemanal.isChecked
        porcentajeInteresActual = obtenerPorcentajeInteres()

        val totalDias = diasBuenos + diasMalos
        val ventaPromedioDiaria = if (totalDias > 0) {
            ((vBuena * diasBuenos) + (vMala * diasMalos)) / totalDias
        } else {
            0.0
        }
        tvVentaPromedio.text = "Venta promedio diaria: ${formatearMoneda(ventaPromedioDiaria)}"

        val interesBruto = monto * (porcentajeInteresActual / 100.0)
        montoInteresCalculado = (interesBruto * 100).roundToInt() / 100.0
        montoTotalCalculado = ((monto + montoInteresCalculado) * 100).roundToInt() / 100.0

        val cuotaBruta = if (montoTotalCalculado > 0 && numCuotas > 0) {
            montoTotalCalculado / numCuotas
        } else {
            0.0
        }
        cuotaCalculada = (cuotaBruta * 100).roundToInt() / 100.0

        val pctTexto = porcentajeInteresActual.toInt()
        tvSaldoCapital.text = formatearMoneda(monto)
        tvLabelInteres.text = "Saldo Interés ($pctTexto%)"
        tvSaldoInteres.text = formatearMoneda(montoInteresCalculado)
        tvSaldoTotal.text = formatearMoneda(montoTotalCalculado)

        val tipoCuotaTexto = if (esSemanal) "Cuota Semanal" else "Cuota Diaria"
        tvLabelCuota.text = "$tipoCuotaTexto ($numCuotas)"
        tvCuota.text = formatearMoneda(cuotaCalculada)

        val utilidadBrutaDiaria = (ventaPromedioDiaria - costoMercDiario).coerceAtLeast(0.0)
        val otrosCostosDiarios = gastosMes / 30.0
        val excedenteNetoDiario = (utilidadBrutaDiaria - otrosCostosDiarios).coerceAtLeast(0.0)

        val excedentePeriodo = if (esSemanal) excedenteNetoDiario * 7.0 else excedenteNetoDiario
        val exc80 = excedentePeriodo * 0.80
        excedenteCalculado = (exc80 * 100).roundToInt() / 100.0

        tvExcedente.text = "80% Excedente disponible: ${formatearMoneda(excedenteCalculado)}"

        if (cuotaCalculada > excedenteCalculado && excedenteCalculado > 0) {
            tvExcedente.setTextColor(Color.parseColor("#B71C1C"))
        } else {
            tvExcedente.setTextColor(Color.parseColor("#1B5E20"))
        }
    }

    private fun validarYConstruir(): SolicitudCredito? {
        val idCliente = idClienteSeleccionado
        val rubro = etRubro.text.toString().trim()
        val tiempo = etTiempo.text.toString().trim()
        val vBuena = etVentaBuena.text.toString().trim().toDoubleOrNull()
        val diasBuenos = etCantDiasBuenos.text.toString().trim().toIntOrNull()
        val vMala = etVentaMala.text.toString().trim().toDoubleOrNull()
        val diasMalos = etCantDiasMalos.text.toString().trim().toIntOrNull()
        val costoMercDiario = etCostoMercaderia.text.toString().trim().toDoubleOrNull() ?: 0.0
        val gastosMes = etGastosMensuales.text.toString().trim().toDoubleOrNull() ?: 0.0
        val monto = etMonto.text.toString().trim().toDoubleOrNull()

        if (idCliente == null || idCliente <= 0) {
            tilCliente.error = "Selecciona un cliente de la lista"
            actvCliente.requestFocus()
            return null
        }
        if (rubro.isEmpty()) {
            etRubro.error = "Ingresa el rubro"
            etRubro.requestFocus()
            return null
        }
        if (tiempo.isEmpty()) {
            etTiempo.error = "Ingresa el tiempo de negocio"
            etTiempo.requestFocus()
            return null
        }
        if (vBuena == null || vBuena <= 0) {
            etVentaBuena.error = "Ingresa venta"
            etVentaBuena.requestFocus()
            return null
        }
        if (diasBuenos == null || diasBuenos <= 0) {
            etCantDiasBuenos.error = "Días"
            etCantDiasBuenos.requestFocus()
            return null
        }
        if (vMala == null || vMala < 0) {
            etVentaMala.error = "Ingresa venta"
            etVentaMala.requestFocus()
            return null
        }
        if (diasMalos == null || diasMalos < 0) {
            etCantDiasMalos.error = "Días"
            etCantDiasMalos.requestFocus()
            return null
        }
        if (monto == null || monto <= 0) {
            etMonto.error = "Ingresa el monto"
            etMonto.requestFocus()
            return null
        }

        recalcular()

        return SolicitudCredito(
            id = solicitudIdParaEditar,
            id_cliente = idCliente,
            rubro_negocio = rubro,
            tiempo_negocio = tiempo,
            tipo_local = obtenerTipoLocal(),
            monto = monto,
            porcentaje_interes = porcentajeInteresActual,
            monto_interes = montoInteresCalculado,
            monto_total = montoTotalCalculado,
            modalidad = obtenerModalidad(),
            plazo_dias = obtenerCantidadCuotas(),
            cuota = cuotaCalculada,
            venta_buena = vBuena,
            cant_dias_buenos = diasBuenos,
            venta_mala = vMala,
            cant_dias_malos = diasMalos,
            costo_mercaderia_diario = costoMercDiario,
            gastos_mensuales = gastosMes,
            excedente = excedenteCalculado
        )
    }

    private fun guardarSolicitud(solicitud: SolicitudCredito) {
        lifecycleScope.launch {
            btnGuardar.isEnabled = false
            btnGuardar.text = "Guardando..."
            try {
                supabase.from("solicitudes_credito").insert(solicitud)
                mostrar("Solicitud registrada correctamente")
                val intent = Intent(this@SolicitudCreditoActivity, CreditosActivity::class.java)
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                mostrar("Error al guardar: ${e.message}")
            } finally {
                btnGuardar.isEnabled = true
                btnGuardar.text = "Registrar Solicitud"
            }
        }
    }

    private fun actualizarSolicitud(solicitud: SolicitudCredito) {
        lifecycleScope.launch {
            btnGuardar.isEnabled = false
            btnGuardar.text = "Actualizando..."
            try {
                val idEdit = solicitudIdParaEditar ?: return@launch
                val dtoActualizar = SolicitudCreditoUpdate(
                    id_cliente = solicitud.id_cliente,
                    rubro_negocio = solicitud.rubro_negocio,
                    tiempo_negocio = solicitud.tiempo_negocio,
                    tipo_local = solicitud.tipo_local,
                    monto = solicitud.monto,
                    porcentaje_interes = solicitud.porcentaje_interes,
                    monto_interes = solicitud.monto_interes,
                    monto_total = solicitud.monto_total,
                    modalidad = solicitud.modalidad,
                    plazo_dias = solicitud.plazo_dias,
                    cuota = solicitud.cuota,
                    venta_buena = solicitud.venta_buena,
                    cant_dias_buenos = solicitud.cant_dias_buenos,
                    venta_mala = solicitud.venta_mala,
                    cant_dias_malos = solicitud.cant_dias_malos,
                    costo_mercaderia_diario = solicitud.costo_mercaderia_diario,
                    gastos_mensuales = solicitud.gastos_mensuales,
                    excedente = solicitud.excedente
                )
                supabase.from("solicitudes_credito").update(dtoActualizar) {
                    filter {
                        eq("id", idEdit)
                    }
                }
                mostrar("Solicitud actualizada correctamente")
                val intent = Intent(this@SolicitudCreditoActivity, CreditosActivity::class.java)
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                mostrar("Error al actualizar: ${e.message}")
            } finally {
                btnGuardar.isEnabled = true
                btnGuardar.text = "Actualizar Solicitud"
            }
        }
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}