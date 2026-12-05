package com.gepsac.app.model

/**
 * Información del pago y su revisión administrativa.
 */
data class Pago(
    val metodo: String,
    val monto: Double,
    val referencia: String,
    val fecha: Long,
    val comprobante: String = "",
    val estadoRevision: String = PAGO_PENDIENTE,
    val observacionAdmin: String = "",
    val fechaRevision: Long = 0L
)
