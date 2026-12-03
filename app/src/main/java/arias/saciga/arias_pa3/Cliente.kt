package arias.saciga.arias_pa3

import kotlinx.serialization.Serializable

@Serializable
data class Cliente(
    val id: Long? = null,
    val dni: String,
    val nombres: String,
    val telefonos: String,
    val direccion: String
)

@Serializable
data class ClienteUpdate(
    val dni: String,
    val nombres: String,
    val telefonos: String,
    val direccion: String
)