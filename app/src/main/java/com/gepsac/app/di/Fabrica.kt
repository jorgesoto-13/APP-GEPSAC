package com.gepsac.app.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gepsac.app.GepsacApp
import com.gepsac.app.viewmodel.AdminViewModel
import com.gepsac.app.viewmodel.NuevoPedidoViewModel
import com.gepsac.app.viewmodel.AuthViewModel
import com.gepsac.app.viewmodel.CarritoViewModel
import com.gepsac.app.viewmodel.CatalogoViewModel
import com.gepsac.app.viewmodel.PagoViewModel
import com.gepsac.app.viewmodel.PedidoViewModel
import com.gepsac.app.viewmodel.SeguimientoViewModel
import com.gepsac.app.viewmodel.VentasViewModel

/**
 * Cómo se construye cada ViewModel con sus repositorios. Uso en una pantalla:
 *     private val vm: PedidoViewModel by activityViewModels { Fabrica.pedidos }
 */
object Fabrica {
    val auth: ViewModelProvider.Factory = viewModelFactory {
        initializer { AuthViewModel(contenedor().authRepository) }
    }
    val catalogo: ViewModelProvider.Factory = viewModelFactory {
        initializer { CatalogoViewModel(contenedor().productoRepository) }
    }
    val carrito: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            CarritoViewModel(c.pedidoRepository, c.authRepository, c.usuarioRepository, c.carritoRepository)
        }
    }
    val pedidos: ViewModelProvider.Factory = viewModelFactory {
        initializer { PedidoViewModel(contenedor().pedidoRepository, contenedor().authRepository) }
    }
    val seguimiento: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            SeguimientoViewModel(c.pedidoRepository, c.authRepository, c.productoRepository, c.carritoRepository)
        }
    }
    val pago: ViewModelProvider.Factory = viewModelFactory {
        initializer { PagoViewModel(contenedor().pagoRepository) }
    }
    val ventas: ViewModelProvider.Factory = viewModelFactory {
        initializer { VentasViewModel(contenedor().pedidoRepository) }
    }
    val admin: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            AdminViewModel(c.productoRepository, c.usuarioRepository, c.pedidoRepository)
        }
    }
    val nuevoPedido: ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val c = contenedor()
            NuevoPedidoViewModel(c.usuarioRepository, c.productoRepository, c.pedidoRepository, c.authRepository)
        }
    }
}

private fun CreationExtras.contenedor(): AppContainer = (this[APPLICATION_KEY] as GepsacApp).contenedor
