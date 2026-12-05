package com.gepsac.app.model.repository

/**
 * Pago de un pedido y su revisión por el administrador.
 * El pago se guarda dentro del documento del pedido (campo `pago`), por eso la implementación
 * es la misma clase que la de pedidos: FirestorePedidoRepository.
 */
interface PagoRepository {

    /**
     * Registra un pago o reenvía uno observado.
     *
     * El pago queda pendiente de revisión.
     */
    suspend fun pagar(
        id: String,
        metodo: String,
        referencia: String,
        comprobante: String = ""
    ): Result<Unit>

    /**
     * El administrador aprueba el pago.
     *
     * El pedido pasa a Pagado.
     */
    suspend fun aprobarPago(id: String): Result<Unit>

    /**
     * El administrador observa el pago e indica
     * al cliente qué debe corregir.
     */
    suspend fun observarPago(
        id: String,
        motivo: String
    ): Result<Unit>
}
