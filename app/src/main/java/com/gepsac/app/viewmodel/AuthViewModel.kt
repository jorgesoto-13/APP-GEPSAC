package com.gepsac.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gepsac.app.model.Usuario
import com.gepsac.app.model.repository.AuthRepository
import com.gepsac.app.util.Evento
import kotlinx.coroutines.launch

sealed interface AuthEstado {
    data object Inactivo : AuthEstado
    data object Cargando : AuthEstado
    data class Listo(val usuario: Usuario) : AuthEstado
    data class Fallo(val mensaje: String) : AuthEstado

    data class CodigoEnviado(val email: String) : AuthEstado
}

class AuthViewModel(private val repo: AuthRepository) : ViewModel() {
    private val _estado = MutableLiveData<AuthEstado>(AuthEstado.Inactivo)
    val estado: LiveData<AuthEstado> = _estado
    private var correoPendiente = ""
    private val _avisoCodigo = MutableLiveData<Evento<String>>()
    val avisoCodigo: LiveData<Evento<String>> = _avisoCodigo

    val usuario: Usuario? get() = repo.usuarioActual

    /** Al abrir la app: si Firebase ya tiene una sesión guardada, entra directo al panel. */
    fun restaurarSesion() {
        if (_estado.value != AuthEstado.Inactivo) return
        _estado.value = AuthEstado.Cargando
        viewModelScope.launch {
            val u = repo.restaurarSesion()
            _estado.value = if (u != null) AuthEstado.Listo(u) else AuthEstado.Inactivo
        }
    }

    fun ingresar(email: String, pass: String) {
        _estado.value = AuthEstado.Cargando
        viewModelScope.launch {
            repo.ingresar(email, pass).fold(
                onSuccess = {
                    correoPendiente = email.trim().lowercase()
                    _estado.value = AuthEstado.CodigoEnviado(correoPendiente)
                },
                onFailure = {
                    _estado.value = AuthEstado.Fallo(it.message ?: "No se pudo ingresar")
                }
            )
        }
    }

    /** Paso 2: comprueba el código; si es correcto, abre el panel. */
    fun verificarCodigo(codigo: String) {
        _estado.value = AuthEstado.Cargando
        viewModelScope.launch {
            repo.verificarCodigo(codigo).fold(
                onSuccess = { _estado.value = AuthEstado.Listo(it) },
                onFailure = {
                    _estado.value = AuthEstado.CodigoEnviado(correoPendiente)   // sigue en la pantalla del código
                    _avisoCodigo.value = Evento(it.message ?: "No se pudo verificar el código")
                }
            )
        }
    }

    fun reenviarCodigo() {
        viewModelScope.launch {
            repo.reenviarCodigo().fold(
                onSuccess = { _avisoCodigo.value = Evento("Te enviamos un nuevo código") },
                onFailure = { _avisoCodigo.value = Evento(it.message ?: "No se pudo reenviar el código") }
            )
        }
    }

    fun cancelarVerificacion() {
        repo.cancelarVerificacion()
        _estado.value = AuthEstado.Inactivo
    }

    fun registrar(nombre: String, tel: String, email: String, pass: String) {
        _estado.value = AuthEstado.Cargando
        viewModelScope.launch {
            repo.registrar(nombre.trim(), tel.trim(), email, pass).fold(
                onSuccess = { _estado.value = AuthEstado.Listo(it) },
                onFailure = { _estado.value = AuthEstado.Fallo(it.message ?: "No se pudo crear la cuenta") }
            )
        }
    }

    private val _recuperacion = MutableLiveData<Evento<String>>()

    /** Resultado de «Olvidé mi contraseña»: mensaje listo para mostrar al usuario. */
    val recuperacion: LiveData<Evento<String>> = _recuperacion

    fun recuperarContrasena(email: String) {
        viewModelScope.launch {
            repo.recuperarContrasena(email).fold(
                onSuccess = {
                    _recuperacion.value =
                        Evento("Si el correo está registrado, te enviamos un enlace para cambiar tu contraseña. Revisa también el spam.")
                },
                onFailure = { _recuperacion.value = Evento(it.message ?: "No se pudo enviar el correo") }
            )
        }
    }

    fun cerrarSesion() = repo.cerrarSesion()
}
