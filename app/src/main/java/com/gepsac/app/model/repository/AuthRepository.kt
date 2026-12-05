package com.gepsac.app.model.repository

import com.gepsac.app.model.Usuario

/** Sesión del usuario. Los errores llegan como [ErrorApp] con el mensaje ya en español. */
interface AuthRepository {
    /** Usuario con sesión iniciada (null si no hay). */
    val usuarioActual: Usuario?

    suspend fun ingresar(email: String, pass: String): Result<Unit>

    /** Comprueba el código recibido por correo. Si es correcto, la sesión queda abierta y devuelve el usuario. */
    suspend fun verificarCodigo(codigo: String): Result<Usuario>

    suspend fun reenviarCodigo(): Result<Unit>

    suspend fun registrar(nombre: String, telefono: String, email: String, pass: String): Result<Usuario>

    /** Recupera la sesión guardada por Firebase al abrir la app. Devuelve null si no hay o no se pudo leer. */
    suspend fun restaurarSesion(): Usuario?

    /** Envía el correo para restablecer la contraseña. Por seguridad no revela si el correo está registrado. */
    suspend fun recuperarContrasena(email: String): Result<Unit>

    fun cerrarSesion()

    /** Descarta la verificación pendiente y cierra la sesión de Firebase. */
    fun cancelarVerificacion()
}
