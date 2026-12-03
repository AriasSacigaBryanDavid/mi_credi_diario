package arias.saciga.arias_pa3

import kotlinx.serialization.Serializable

@Serializable
data class Usuario(
    val id: Long? = null,
    val nombre: String,
    val correo: String,
    val mensaje: String
)