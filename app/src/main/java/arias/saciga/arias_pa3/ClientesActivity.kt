package arias.saciga.arias_pa3

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.widget.EditText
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
import com.google.android.material.floatingactionbutton.FloatingActionButton
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch

class ClientesActivity : AppCompatActivity() {

    private lateinit var searchEditText: EditText
    private lateinit var containerLista: LinearLayout
    private lateinit var fabAgregar: FloatingActionButton

    private val supabase = SupabaseConfig.client
    private var listaClientesCompleta: List<Cliente> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_clientes)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        toolbar.title = "Clientes"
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

        searchEditText = findViewById(R.id.et_buscar_cliente)
        containerLista = findViewById(R.id.container_lista_clientes)
        fabAgregar = findViewById(R.id.fab_agregar_cliente)

        // Botón Flotante (+): Abre la pantalla dedicada de Agregar Cliente
        fabAgregar.setOnClickListener {
            val intent = Intent(this, AgregarClienteActivity::class.java)
            startActivity(intent)
        }

        // Buscador de clientes en tiempo real
        searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filtrarLista(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Cargar lista automáticamente
        leerClientes()
    }

    override fun onResume() {
        super.onResume()
        // Refrescar la lista de clientes al regresar de la pantalla de agregar
        leerClientes()
    }

    private fun leerClientes() {
        lifecycleScope.launch {
            try {
                // Intenta primero leer de la tabla 'clientes', si falla intenta de 'usuarios'
                listaClientesCompleta = try {
                    supabase.from("clientes")
                        .select { order("id", Order.ASCENDING) }
                        .decodeList<Cliente>()
                } catch (e: Exception) {
                    supabase.from("usuarios")
                        .select { order("id", Order.ASCENDING) }
                        .decodeList<Cliente>()
                }

                renderizarTarjetas(listaClientesCompleta)
            } catch (e: Exception) {
                mostrar("Error al leer datos: ${e.message}")
            }
        }
    }

    private fun eliminarCliente(cliente: Cliente) {
        lifecycleScope.launch {
            try {
                if (cliente.id != null) {
                    try {
                        supabase.from("clientes").delete {
                            filter { eq("id", cliente.id) }
                        }
                    } catch (e: Exception) {
                        supabase.from("usuarios").delete {
                            filter { eq("id", cliente.id) }
                        }
                    }
                    mostrar("Cliente eliminado")
                    leerClientes()
                }
            } catch (e: Exception) {
                mostrar("Error al eliminar: ${e.message}")
            }
        }
    }

    private fun filtrarLista(texto: String) {
        if (texto.isEmpty()) {
            renderizarTarjetas(listaClientesCompleta)
        } else {
            val filtrada = listaClientesCompleta.filter { c ->
                c.nombres.contains(texto, ignoreCase = true) ||
                        c.dni.contains(texto, ignoreCase = true) ||
                        c.telefonos.contains(texto, ignoreCase = true) ||
                        c.direccion.contains(texto, ignoreCase = true)
            }
            renderizarTarjetas(filtrada)
        }
    }

    private fun renderizarTarjetas(lista: List<Cliente>) {
        containerLista.removeAllViews()

        if (lista.isEmpty()) {
            val tvVacio = TextView(this).apply {
                text = "Aún no hay clientes registrados."
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor("#666666"))
                setPadding(32, 32, 32, 32)
            }
            containerLista.addView(tvVacio)
            return
        }

        val inflater = LayoutInflater.from(this)

        for (cliente in lista) {
            val cardView = inflater.inflate(R.layout.item_cliente_card, containerLista, false)

            val tvAvatar = cardView.findViewById<TextView>(R.id.tv_avatar_letra)
            val tvNombre = cardView.findViewById<TextView>(R.id.tv_nombre_cliente)
            val tvDetalles = cardView.findViewById<TextView>(R.id.tv_detalles_cliente)
            val tvDni = cardView.findViewById<TextView>(R.id.tv_dni_cliente)
            val tvTelefono = cardView.findViewById<TextView>(R.id.tv_telefono_cliente)
            val btnEdit = cardView.findViewById<ImageView>(R.id.btn_edit_cliente)
            val btnDelete = cardView.findViewById<ImageView>(R.id.btn_delete_cliente)

            // Inicial del nombre
            val inicial = if (cliente.nombres.isNotEmpty()) cliente.nombres.substring(0, 1).uppercase() else "C"
            tvAvatar.text = inicial

            // Datos formateados exactamente como en tu indicación
            tvNombre.text = cliente.nombres
            tvDetalles.text = if (cliente.direccion.isNotEmpty()) "Dir: ${cliente.direccion}" else "Dirección no especificada"
            tvDni.text = cliente.dni
            tvTelefono.text = "Tel: ${cliente.telefonos}"

            // Clic en Editar (Abre la pantalla de AgregarClienteActivity con los datos cargados)
            btnEdit.setOnClickListener {
                val intent = Intent(this, AgregarClienteActivity::class.java).apply {
                    putExtra("CLIENTE_ID", cliente.id)
                    putExtra("CLIENTE_DNI", cliente.dni)
                    putExtra("CLIENTE_NOMBRES", cliente.nombres)
                    putExtra("CLIENTE_TELEFONOS", cliente.telefonos)
                    putExtra("CLIENTE_DIRECCION", cliente.direccion)
                }
                startActivity(intent)
            }

            // Clic en Eliminar
            btnDelete.setOnClickListener {
                eliminarCliente(cliente)
            }

            containerLista.addView(cardView)
        }
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}