package com.gepsac.app.model.repository

interface CatalogoRepository {
    /** Lee las colecciones `marcas` y `etapas` y las deja disponibles en [com.gepsac.app.model.Catalogos]. */
    suspend fun cargar(): Result<Unit>
}
