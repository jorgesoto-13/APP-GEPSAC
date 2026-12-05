package com.gepsac.app.model

/**
 * Línea de un pedido.
 *
 * Se conserva el nombre y precio del producto
 * al momento de realizar la compra.
 */
data class DetallePedido(
    val productoId: String,
    val nombre: String,
    val precio: Double,
    val cantidad: Int,
    val imagen: String = ""
)
