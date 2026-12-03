package arias.saciga.arias_pa3

import kotlinx.serialization.Serializable

@Serializable
data class SolicitudCredito(
    val id: Long? = null,
    val id_cliente: Long,
    val rubro_negocio: String,
    val tiempo_negocio: String,
    val tipo_local: String,
    val monto: Double,
    val porcentaje_interes: Double,
    val monto_interes: Double,
    val monto_total: Double,
    val modalidad: String,
    val plazo_dias: Int,
    val cuota: Double,
    val venta_buena: Double,
    val cant_dias_buenos: Int,
    val venta_mala: Double,
    val cant_dias_malos: Int,
    val costo_mercaderia_diario: Double,
    val gastos_mensuales: Double,
    val excedente: Double
)

@Serializable
data class SolicitudCreditoUpdate(
    val id_cliente: Long,
    val rubro_negocio: String,
    val tiempo_negocio: String,
    val tipo_local: String,
    val monto: Double,
    val porcentaje_interes: Double,
    val monto_interes: Double,
    val monto_total: Double,
    val modalidad: String,
    val plazo_dias: Int,
    val cuota: Double,
    val venta_buena: Double,
    val cant_dias_buenos: Int,
    val venta_mala: Double,
    val cant_dias_malos: Int,
    val costo_mercaderia_diario: Double,
    val gastos_mensuales: Double,
    val excedente: Double
)