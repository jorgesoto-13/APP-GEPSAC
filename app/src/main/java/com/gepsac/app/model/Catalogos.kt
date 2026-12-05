package com.gepsac.app.model

/**
 * Catálogos de la app: las marcas y las etapas del pedido.
 *
 * Se leen de las colecciones `marcas` y `etapas` de Firestore al abrir la app (ver CatalogoRepository).
 * Mientras no llegan, o si no hay conexión, se usan estos mismos valores por defecto, así la app nunca se queda vacía.
 */
object Catalogos {
    val MARCAS_POR_DEFECTO = listOf("Caffe", "Kaphiy")

    val ETAPAS_POR_DEFECTO = listOf(
        "Registrado",
        "Pagado",
        "En preparación",
        "Despachado",
        "Entregado"
    )

    @Volatile
    var marcas: List<String> = MARCAS_POR_DEFECTO
        private set

    @Volatile
    var etapas: List<String> = ETAPAS_POR_DEFECTO
        private set

    /** Reemplaza las marcas por las leídas de Firestore (se ignora una lista vacía). */
    fun actualizarMarcas(nuevas: List<String>) {
        if (nuevas.isNotEmpty()) marcas = nuevas
    }

    /**
     * Reemplaza los nombres de las etapas por los leídos de Firestore.
     * El número de etapas no puede cambiar: el campo `estado` del pedido es su posición (0 a 4).
     */
    fun actualizarEtapas(nuevas: List<String>) {
        if (nuevas.size == ETAPAS_POR_DEFECTO.size) etapas = nuevas
    }
}
