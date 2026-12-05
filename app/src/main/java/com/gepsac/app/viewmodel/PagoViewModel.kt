package com.gepsac.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gepsac.app.model.repository.PagoRepository
import com.gepsac.app.util.Evento
import kotlinx.coroutines.launch

/**
 * Pago del pedido.
 *
 * Cliente: registra el pago o reenvía uno observado.
 * Administrador: aprueba el pago o lo observa indicando el motivo.
 */
class PagoViewModel(private val repo: PagoRepository) : ViewModel() {

    private val _mensaje = MutableLiveData<Evento<String>>()
    val mensaje: LiveData<Evento<String>> = _mensaje

    fun pagar(id: String, metodo: String, referencia: String, comprobante: String) =
        ejecutar("Pago recibido con $metodo. ¡Gracias!") {
            repo.pagar(id = id, metodo = metodo, referencia = referencia, comprobante = comprobante)
        }

    fun aprobarPago(id: String) =
        ejecutar("Pago aprobado correctamente. El pedido puede pasar a preparación.") {
            repo.aprobarPago(id)
        }

    fun observarPago(id: String, motivo: String) =
        ejecutar("Pago observado. El cliente puede corregir y reenviar su comprobante.") {
            repo.observarPago(id = id, motivo = motivo)
        }

    private fun ejecutar(exito: String, accion: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            accion().fold(
                onSuccess = { _mensaje.value = Evento(exito) },
                onFailure = { _mensaje.value = Evento(it.message ?: "No se pudo completar la acción") }
            )
        }
    }
}
