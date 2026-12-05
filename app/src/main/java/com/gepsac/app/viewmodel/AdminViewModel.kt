package com.gepsac.app.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.gepsac.app.model.ESTADO_PAGADO
import com.gepsac.app.model.Producto
import com.gepsac.app.model.Usuario
import com.gepsac.app.model.repository.PedidoRepository
import com.gepsac.app.model.repository.ProductoRepository
import com.gepsac.app.model.repository.UsuarioRepository
import com.gepsac.app.util.Evento
import com.gepsac.app.util.alFallar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Fila del listado de clientes: cuántos pedidos hizo y cuánto ha pagado. */
data class ResumenCliente(val cliente: Usuario, val pedidos: Int, val totalPagado: Double)

/**
 * Panel del administrador: gestión de productos (CRUD) y listado de clientes.
 * Lo comparten las pestañas Productos y Clientes de AdminActivity.
 */
class AdminViewModel(
    private val productosRepo: ProductoRepository,
    usuarios: UsuarioRepository,
    pedidos: PedidoRepository
) : ViewModel() {

    // ==================================================
    // Productos
    // ==================================================

    private val _mensaje = MutableLiveData<Evento<String>>()
    val mensaje: LiveData<Evento<String>> = _mensaje

    /** Todos los productos, incluidos los inactivos. */
    val productos: LiveData<List<Producto>> = productosRepo.observarProductos()
        .map { l -> l.sortedWith(compareBy({ it.marca }, { it.precio })) }
        .alFallar(emptyList()) { _mensaje.value = Evento(it) }
        .asLiveData()

    fun nuevoId(): String = productosRepo.nuevoId()

    fun guardar(p: Producto) {
        viewModelScope.launch {
            productosRepo.guardar(p).fold(
                onSuccess = { _mensaje.value = Evento("Producto guardado") },
                onFailure = { _mensaje.value = Evento(it.message ?: "No se pudo guardar el producto") }
            )
        }
    }

    fun eliminar(id: String) {
        viewModelScope.launch {
            productosRepo.eliminar(id).fold(
                onSuccess = { _mensaje.value = Evento("Producto eliminado") },
                onFailure = { _mensaje.value = Evento(it.message ?: "No se pudo eliminar el producto") }
            )
        }
    }

    // ==================================================
    // Clientes
    // ==================================================

    private val _error = MutableLiveData<Evento<String>>()
    val error: LiveData<Evento<String>> = _error

    /** Se recalcula solo cuando cambian los clientes o los pedidos. De mayor a menor total pagado. */
    val resumen: LiveData<List<ResumenCliente>> =
        combine(usuarios.observarClientes(), pedidos.observarTodos()) { clientes, todos ->
            clientes.map { c ->
                val mios = todos.filter { it.clienteId == c.id }
                ResumenCliente(c, mios.size, mios.filter { it.estado >= ESTADO_PAGADO }.sumOf { it.total })
            }.sortedByDescending { it.totalPagado }
        }
            .alFallar(emptyList()) { _error.value = Evento(it) }
            .asLiveData()
}
