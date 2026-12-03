package arias.saciga.arias_pa3

import android.os.Bundle
import android.util.TypedValue
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class AgregarClienteActivity : AppCompatActivity() {

    private lateinit var etDni: EditText
    private lateinit var etNombres: EditText
    private lateinit var etTelefonos: EditText
    private lateinit var etDireccion: EditText
    private lateinit var btnGuardar: Button

    private val supabase = SupabaseConfig.client
    private var clienteIdParaEditar: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_agregar_cliente)

        // Verificar que exista una sesión activa (requerido por RLS 'to authenticated')
        if (supabase.auth.currentUserOrNull() == null) {
            mostrar("No hay sesión activa. Inicia sesión nuevamente.")
            finish()
            return
        }

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.setTitleTextColor(android.graphics.Color.WHITE)
        toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        toolbar.setNavigationOnClickListener {
            finish() // Regresar a ClientesActivity
        }

        // Ajuste para barra de estado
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

        etDni = findViewById(R.id.etDniCliente)
        etNombres = findViewById(R.id.etNombresCliente)
        etTelefonos = findViewById(R.id.etTelefonosCliente)
        etDireccion = findViewById(R.id.etDireccionCliente)
        btnGuardar = findViewById(R.id.btnGuardarCliente)

        // Verificar si recibimos datos para EDITAR un cliente existente
        if (intent.hasExtra("CLIENTE_ID")) {
            val idExtra = intent.getLongExtra("CLIENTE_ID", -1L)
            if (idExtra != -1L) {
                clienteIdParaEditar = idExtra
                toolbar.title = "Actualizar Cliente"
                btnGuardar.text = "Actualizar"

                etDni.setText(intent.getStringExtra("CLIENTE_DNI") ?: "")
                etNombres.setText(intent.getStringExtra("CLIENTE_NOMBRES") ?: "")
                etTelefonos.setText(intent.getStringExtra("CLIENTE_TELEFONOS") ?: "")
                etDireccion.setText(intent.getStringExtra("CLIENTE_DIRECCION") ?: "")
            }
        } else {
            toolbar.title = "Agregar Cliente"
            btnGuardar.text = "Guardar"
        }

        // Clic en Guardar / Actualizar
        btnGuardar.setOnClickListener {
            val cliente = leerYValidarFormulario() ?: return@setOnClickListener
            if (clienteIdParaEditar != null) {
                actualizarCliente(cliente)
            } else {
                guardarCliente(cliente)
            }
        }
    }

    private fun leerYValidarFormulario(): Cliente? {
        val dni = etDni.text.toString().trim()
        val nombres = etNombres.text.toString().trim()
        val telefonos = etTelefonos.text.toString().trim()
        val direccion = etDireccion.text.toString().trim()

        if (dni.length != 8 || !dni.all { it.isDigit() }) {
            etDni.error = "El DNI debe tener 8 dígitos numéricos"
            etDni.requestFocus()
            return null
        }

        if (nombres.isEmpty()) {
            etNombres.error = "Ingresa los nombres y apellidos"
            etNombres.requestFocus()
            return null
        }

        if (telefonos.length != 9 || !telefonos.all { it.isDigit() }) {
            etTelefonos.error = "El celular debe tener exactamente 9 dígitos numéricos"
            etTelefonos.requestFocus()
            return null
        }

        if (direccion.isEmpty()) {
            etDireccion.error = "Ingresa la dirección"
            etDireccion.requestFocus()
            return null
        }

        return Cliente(
            id = clienteIdParaEditar,
            dni = dni,
            nombres = nombres,
            telefonos = telefonos,
            direccion = direccion
        )
    }

    private fun guardarCliente(cliente: Cliente) {
        lifecycleScope.launch {
            btnGuardar.isEnabled = false
            btnGuardar.text = "Guardando..."
            try {
                supabase.from("clientes").insert(cliente)
                mostrar("Cliente registrado exitosamente")
                finish()
            } catch (e: Exception) {
                mostrar("Error al guardar: ${e.message}")
            } finally {
                btnGuardar.isEnabled = true
                btnGuardar.text = "Guardar"
            }
        }
    }

    private fun actualizarCliente(cliente: Cliente) {
        lifecycleScope.launch {
            btnGuardar.isEnabled = false
            btnGuardar.text = "Actualizando..."
            try {
                val idActualizar = clienteIdParaEditar ?: return@launch
                // Creamos el objeto de actualización sin incluir la columna 'id' para evitar el error de Postgres
                val dtoActualizar = ClienteUpdate(
                    dni = cliente.dni,
                    nombres = cliente.nombres,
                    telefonos = cliente.telefonos,
                    direccion = cliente.direccion
                )
                supabase.from("clientes").update(dtoActualizar) {
                    filter {
                        eq("id", idActualizar)
                    }
                }
                mostrar("Cliente actualizado exitosamente")
                finish()
            } catch (e: Exception) {
                mostrar("Error al actualizar: ${e.message}")
            } finally {
                btnGuardar.isEnabled = true
                btnGuardar.text = "Actualizar"
            }
        }
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}