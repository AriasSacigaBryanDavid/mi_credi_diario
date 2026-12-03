package arias.saciga.arias_pa3

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.util.Patterns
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

class MainActivity : AppCompatActivity() {

    private lateinit var emailField: EditText
    private lateinit var passwordField: EditText
    private lateinit var registerButton: Button
    private lateinit var loginButton: Button

    // Cliente único de Supabase (definido en SupabaseConfig.kt)
    private val supabase = SupabaseConfig.client

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        // Márgenes para que la barra de estado no tape los controles
        val raiz = findViewById<View>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(raiz) { v, insets ->
            val barras = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(barras.left, barras.top, barras.right, barras.bottom)
            insets
        }

        emailField = findViewById(R.id.email)
        passwordField = findViewById(R.id.password)
        registerButton = findViewById(R.id.register)
        loginButton = findViewById(R.id.login)

        registerButton.setOnClickListener {
            // Abrir la pantalla de RegistroActivity
            val intent = Intent(this, RegistroActivity::class.java)
            startActivity(intent)
        }

        loginButton.setOnClickListener {
            if (datosValidos()) iniciarSesion(leerEmail(), leerPassword())
        }
    }

    // Funciones de una sola expresión
    private fun leerEmail() = emailField.text.toString().trim()
    private fun leerPassword() = passwordField.text.toString().trim()

    private fun datosValidos(): Boolean {
        if (!Patterns.EMAIL_ADDRESS.matcher(leerEmail()).matches()) {
            mostrar("Ingresa un correo válido")
            return false
        }
        if (leerPassword().length < 6) {
            mostrar("La contraseña debe tener al menos 6 caracteres")
            return false
        }
        return true
    }

    // Se movió la lógica de registro a RegistroActivity

    // (2) Inicio de sesión y paso a la pantalla de datos
    private fun iniciarSesion(email: String, password: String) {
        lifecycleScope.launch {
            habilitarBotones(false)
            try {
                supabase.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }
                val user = supabase.auth.currentUserOrNull()
                mostrar("Bienvenido ${user?.email}")
                passwordField.text.clear()

                // Abrir la pantalla principal (Dashboard) en vez del registro de datos
                val intent = Intent(this@MainActivity, DashboardActivity::class.java)
                startActivity(intent)
                finish() // Cierra la pantalla de login para que no regrese aquí al presionar Atrás
            } catch (e: Exception) {
                mostrar("Inicio de sesión fallido: ${e.message}")
            } finally {
                habilitarBotones(true)
            }
        }
    }

    private fun habilitarBotones(activo: Boolean) {
        loginButton.isEnabled = activo
        registerButton.isEnabled = activo
    }

    private fun mostrar(mensaje: String) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
    }
}
