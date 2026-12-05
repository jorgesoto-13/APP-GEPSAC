package com.gepsac.app

import android.app.Application
import com.gepsac.app.di.AppContainer
import com.gepsac.app.view.common.Tema
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GepsacApp : Application() {
    val contenedor: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        Tema.aplicar(this)   // tema claro, oscuro o automático según lo que eligió el usuario
        // Marcas y etapas desde Firestore; si falla (sin conexión) se quedan los valores por defecto.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { contenedor.catalogoRepository.cargar() }
    }
}
