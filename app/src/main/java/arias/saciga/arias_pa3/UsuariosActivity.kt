package arias.saciga.arias_pa3

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.launch

class UsuariosActivity : AppCompatActivity() {

    private lateinit var sessionText: TextView
    private lateinit var nameField: EditText
    private lateinit var correoField: EditText
    private lateinit var mensajeField: EditText
    private lateinit var saveButton: Button
    private lateinit var loadButton: Button
    private lateinit var logoutButton: Button
    private lateinit var displayText: TextView

    private val supabase = SupabaseConfig.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_usuarios)
        // Márgenes para que la barra de estado no tape los controles
        val raiz = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(raiz) { v, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        sessionText = findViewById(R.id.sessionText)
        nameField = findViewById(R.id.name)
        correoField = findViewById(R.id.correo)
        mensajeField = findViewById(R.id.mensaje)
        saveButton = findViewById(R.id.saveButton)
        loadButton = findViewById(R.id.loadButton)
        logoutButton = findViewById(R.id.logoutButton)
        displayText = findViewById(R.id.displayText)

        // (A) Verificar la sesión activa de forma segura
        val user = supabase.auth.currentUserOrNull()
        if (user != null && !user.email.isNullOrEmpty()) {
            sessionText.text = "Sesión: ${user.email}"
            correoField.setText(user.email)
        } else {
            sessionText.text = "Sesión: Usuario Activo"
        }

        // (B) Guardar datos en la tabla
        saveButton.setOnClickListener {
            val nombre = nameField.text.toString().trim()
            val correo = correoField.text.toString().trim()
            val mensaje = mensajeField.text.toString().trim()

            if (nombre.isEmpty() || correo.isEmpty() || mensaje.isEmpty()) {
                mostrar("Por favor, ingresa nombre, correo y mensaje.")
                return@setOnClickListener
            }

            // Creamos el objeto con la estructura que nos pide la rúbrica
            val nuevoUsuario = Usuario(nombre = nombre, correo = correo, mensaje = mensaje)
            guardarUsuario(nuevoUsuario)
        }

        // (C) Mostrar datos de la tabla
        loadButton.setOnClickListener { leerUsuarios() }

        // (D) Cerrar sesión
        logoutButton.setOnClickListener { cerrarSesion() }

        // Carga inicial de la lista al abrir la pantalla
        leerUsuarios()
    }

    private fun guardarUsuario(usuario: Usuario) {
        lifecycleScope.launch {
            saveButton.isEnabled = false
            try {
                supabase.from("usuarios").insert(usuario)
                mostrar("Datos guardados exitosamente")
                nameField.text.clear()
                // No limpiamos el correo por si quiere mandar otro mensaje
                mensajeField.text.clear()

                // Actualizar la lista automáticamente después de guardar
                leerUsuarios()
            } catch (e: Exception) {
                mostrar("Error al guardar: ${e.message}")
            } finally {
                saveButton.isEnabled = true
            }
        }
    }

    private fun leerUsuarios() {
        lifecycleScope.launch {
            try {
                val lista = supabase.from("usuarios")
                    .select { order("id", Order.ASCENDING) }
                    .decodeList<Usuario>()

                displayText.text = if (lista.isEmpty()) {
                    "Aún no hay registros."
                } else {
                    lista.joinToString("\n\n") { u ->
                        "Nombre: ${u.nombre}\nCorreo: ${u.correo}\nMensaje: ${u.mensaje}"
                    }
                }
            } catch (e: Exception) {
                mostrar("Error al leer datos: ${e.message}")
            }
        }
    }

    private fun cerrarSesion() {
        lifecycleScope.launch {
            try {
                supabase.auth.signOut()
            } catch (e: Exception) {
                // si falla la red, igual se sale de la pantalla
            }
            mostrar("Sesión cerrada")
            finish()   // vuelve a MainActivity
        }
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}