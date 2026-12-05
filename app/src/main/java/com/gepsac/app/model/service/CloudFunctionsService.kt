package com.gepsac.app.model.service

import com.gepsac.app.model.repository.ErrorApp
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Servicio de funciones del servidor: pagos protegidos, cambios de estado, reglas de negocio
 * y envío del código de verificación por correo.
 * (Comentario original sobre el plan Blaze: se mantiene.)
 */
class CloudFunctionsService(private val functions: FirebaseFunctions) {

    suspend fun llamar(nombre: String, datos: Map<String, Any?> = emptyMap()): Any? =
        functions.getHttpsCallable(nombre).call(datos).esperar().data

    /** Envía por correo (Gmail vía EmailJS) el código de verificación del inicio de sesión. */
    suspend fun enviarCodigoCorreo(email: String, nombre: String, codigo: String) =
        withContext(Dispatchers.IO) {
            val cuerpo = JSONObject().apply {
                put("service_id", EMAILJS_SERVICE_ID)
                put("template_id", EMAILJS_TEMPLATE_ID)
                put("user_id", EMAILJS_PUBLIC_KEY)
                put("template_params", JSONObject().apply {
                    put("to_email", email)
                    put("nombre", nombre)
                    put("codigo", codigo)
                })
            }
            val con = URL("https://api.emailjs.com/api/v1.0/email/send").openConnection() as HttpURLConnection
            try {
                con.requestMethod = "POST"
                con.setRequestProperty("Content-Type", "application/json")
                con.connectTimeout = 10_000
                con.readTimeout = 10_000
                con.doOutput = true
                con.outputStream.use { it.write(cuerpo.toString().toByteArray()) }
                if (con.responseCode != 200) {
                    val detalle = con.errorStream?.bufferedReader()?.readText().orEmpty()
                    throw ErrorApp("EmailJS ${con.responseCode}: $detalle")
                }
            } catch (e: IOException) {
                throw ErrorApp("Sin conexión. Revisa tu internet e inténtalo de nuevo", e)
            } finally {
                con.disconnect()
            }
        }

    private companion object {
        const val EMAILJS_SERVICE_ID = "service_dovm43k"
        const val EMAILJS_TEMPLATE_ID = "template_rdfb67d"
        const val EMAILJS_PUBLIC_KEY = "K0yefHWLJ0B2Ysl9Y"
    }
}