package com.gepsac.app.model.firebase

import com.gepsac.app.model.Rol
import com.gepsac.app.model.Usuario
import com.gepsac.app.model.repository.AuthRepository
import com.gepsac.app.model.repository.ErrorApp
import com.gepsac.app.model.service.AuthService
import com.gepsac.app.model.service.CloudFunctionsService
import com.gepsac.app.model.service.FirestoreService
import com.gepsac.app.model.service.intentar
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FieldValue
import java.security.SecureRandom

/** Sesión con Firebase Auth + perfil en `usuarios/{uid}` + verificación por código enviado al correo. */
class FirebaseAuthRepository(
    private val auth: AuthService,
    private val firestore: FirestoreService,
    private val funciones: CloudFunctionsService
) : AuthRepository {

    @Volatile
    private var usuario: Usuario? = null
    override val usuarioActual: Usuario? get() = usuario

    // Verificación pendiente (solo en memoria)
    private var pendiente: Usuario? = null
    private var codigo: String? = null
    private var venceEn = 0L
    private var intentos = 0
    private var ultimoEnvio = 0L

    override suspend fun ingresar(email: String, pass: String): Result<Unit> = intentar {
        val perfil = leerPerfil(auth.iniciarSesion(email, pass).uid)
        pendiente = perfil
        try {
            enviarCodigo(perfil)
        } catch (e: Exception) {
            cancelarVerificacion()   // si no se pudo enviar el correo, no se deja la sesión abierta
            throw e
        }
    }

    override suspend fun verificarCodigo(codigo: String): Result<Usuario> = intentar {
        val perfil = pendiente ?: throw ErrorApp("La verificación expiró. Inicia sesión de nuevo.")
        val esperado = this.codigo
        if (esperado == null || System.currentTimeMillis() > venceEn) {
            throw ErrorApp("El código venció. Pide uno nuevo.")
        }
        if (codigo.trim() != esperado) {
            intentos++
            if (intentos >= MAX_INTENTOS) {
                cancelarVerificacion()
                throw ErrorApp("Demasiados intentos. Inicia sesión de nuevo.")
            }
            throw ErrorApp("Código incorrecto. Te quedan ${MAX_INTENTOS - intentos} intentos")
        }
        usuario = perfil          // recién aquí se permite entrar al panel
        pendiente = null
        this.codigo = null
        perfil
    }

    override suspend fun reenviarCodigo(): Result<Unit> = intentar {
        val perfil = pendiente ?: throw ErrorApp("La verificación expiró. Inicia sesión de nuevo.")
        val espera = ESPERA_REENVIO_MS - (System.currentTimeMillis() - ultimoEnvio)
        if (espera > 0) throw ErrorApp("Espera ${espera / 1000 + 1} s para pedir otro código")
        enviarCodigo(perfil)
    }

    override fun cancelarVerificacion() {
        pendiente = null
        codigo = null
        auth.cerrarSesion()
    }

    private suspend fun enviarCodigo(perfil: Usuario) {
        val nuevo = "%06d".format(SecureRandom().nextInt(1_000_000))
        funciones.enviarCodigoCorreo(perfil.email, perfil.nombre, nuevo)
        codigo = nuevo
        venceEn = System.currentTimeMillis() + VIGENCIA_MS
        intentos = 0
        ultimoEnvio = System.currentTimeMillis()
    }

    override suspend fun registrar(nombre: String, telefono: String, email: String, pass: String): Result<Usuario> =
        intentar {
            val correo = email.trim().lowercase()
            val cuenta = auth.crearCuenta(correo, pass)

            val nuevo = Usuario(
                id = cuenta.uid,
                nombre = nombre.trim(),
                email = cuenta.email ?: correo,
                telefono = telefono.replace(" ", ""),
                rol = Rol.CLIENTE
            )
            val perfil = mapOf(
                "nombre" to nuevo.nombre,
                "email" to nuevo.email,
                "telefono" to nuevo.telefono,
                "rol" to nuevo.rol.clave,
                "creadoEn" to FieldValue.serverTimestamp()
            )
            try {
                firestore.guardar(Coleccion.USUARIOS, cuenta.uid, perfil)
            } catch (e: Exception) {
                runCatching { auth.eliminarCuentaActual() }
                auth.cerrarSesion()
                throw e
            }
            auth.cerrarSesion()
            usuario = null

            nuevo
        }

    override suspend fun restaurarSesion(): Usuario? {
        usuario?.let { return it }
        // Hay sesión de Firebase pero el código no se verificó en esta ejecución: se cierra.
        if (auth.uidActual != null) cancelarVerificacion()
        return null
    }

    override suspend fun recuperarContrasena(email: String): Result<Unit> = intentar {
        try {
            auth.enviarRecuperacion(email.trim().lowercase())
        } catch (e: FirebaseAuthInvalidUserException) {
            // No se avisa si el correo no existe.
        }
    }

    override fun cerrarSesion() {
        auth.cerrarSesion()
        usuario = null
        pendiente = null
        codigo = null
    }

    /** Lee el perfil de la tienda. NO publica el usuario: eso solo pasa tras verificar el código. */
    private suspend fun leerPerfil(uid: String): Usuario {
        val perfil = firestore.obtener(Coleccion.USUARIOS, uid).aUsuario()
        if (perfil == null) {
            auth.cerrarSesion()
            throw ErrorApp("Tu cuenta no tiene perfil en la tienda. Contacta al administrador.")
        }
        return perfil
    }

    private companion object {
        const val VIGENCIA_MS = 60_000L
        const val MAX_INTENTOS = 5
        const val ESPERA_REENVIO_MS = 30_000L
    }
}
