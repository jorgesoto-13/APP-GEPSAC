package com.gepsac.app.model

val MARCAS: List<String> get() = Catalogos.marcas   // colección `marcas` de Firestore

data class Producto(
    val id: String,
    val nombre: String,
    val marca: String,
    val presentacion: String,
    val precio: Double,
    val activo: Boolean = true,
    /** Foto reducida en Base64 (JPEG). Vacío = sin imagen. Se guarda en el propio documento de Firestore. */
    val imagen: String = ""
) {
    val nombreCompleto: String get() = (nombre + " " + presentacion).trim()
}
