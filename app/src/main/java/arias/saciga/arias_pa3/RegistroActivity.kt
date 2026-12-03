package arias.saciga.arias_pa3

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.launch

class RegistroActivity : AppCompatActivity() {

    private lateinit var nombreField: EditText
    private lateinit var emailField: EditText
    private lateinit var passwordField: EditText
    private lateinit var btnRegistrar: Button

    private val supabase = SupabaseConfig.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_registro)

        val raiz = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(raiz) { v, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        nombreField = findViewById(R.id.nombre_registro)
        emailField = findViewById(R.id.email_registro)
        passwordField = findViewById(R.id.password_registro)
        btnRegistrar = findViewById(R.id.btn_registrar_supabase)

        btnRegistrar.setOnClickListener {
            val nombre = nombreField.text.toString().trim()
            val email = emailField.text.toString().trim()
            val password = passwordField.text.toString().trim()

            if (datosValidos(nombre, email, password)) {
                registrarEnSupabase(nombre, email, password)
            }
        }
    }

    private fun datosValidos(nombre: String, email: String, pass: String): Boolean {
        if (nombre.isEmpty()) {
            mostrarMensaje("Por favor ingresa tu nombre")
            return false
        }
        // Validamos que no esté vacío y que el formato básico sea correcto
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mostrarMensaje("Ingresa un correo válido (ej: nombre@correo.com)")
            return false
        }
        if (pass.length < 6) {
            mostrarMensaje("La contraseña debe tener al menos 6 caracteres")
            return false
        }
        return true
    }

    private fun registrarEnSupabase(nombre: String, email: String, pass: String) {
        lifecycleScope.launch {
            btnRegistrar.isEnabled = false
            try {
                supabase.auth.signUpWith(Email) {
                    this.email = email
                    this.password = pass
                    // Guardamos el nombre usando la clave 'full_name' que Supabase usa para el 'Display Name'
                    this.data = kotlinx.serialization.json.buildJsonObject {
                        put("full_name", kotlinx.serialization.json.JsonPrimitive(nombre))
                    }
                }
                mostrarMensaje("Registro exitoso. Ya puedes iniciar sesión.")
                finish() // Cierra la pantalla y vuelve al inicio de sesión
            } catch (e: Exception) {
                mostrarMensaje("Error al registrar: ${e.localizedMessage}")
            } finally {
                btnRegistrar.isEnabled = true
            }
        }
    }

    private fun mostrarMensaje(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}