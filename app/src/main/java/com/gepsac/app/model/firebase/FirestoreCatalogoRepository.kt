package com.gepsac.app.model.firebase

import com.gepsac.app.model.Catalogos
import com.gepsac.app.model.repository.CatalogoRepository
import com.gepsac.app.model.service.FirestoreService
import com.gepsac.app.model.service.intentar
import com.google.firebase.firestore.DocumentSnapshot

/**
 * Lee los catálogos `marcas` y `etapas`. Cada documento tiene `nombre` (texto) y `orden` (número).
 * Son de solo lectura: las reglas de Firestore no dejan que la app los modifique.
 */
class FirestoreCatalogoRepository(private val firestore: FirestoreService) : CatalogoRepository {

    override suspend fun cargar(): Result<Unit> = intentar {
        Catalogos.actualizarMarcas(nombresOrdenados(firestore.obtenerColeccion(Coleccion.MARCAS)))
        Catalogos.actualizarEtapas(nombresOrdenados(firestore.obtenerColeccion(Coleccion.ETAPAS)))
    }

    private fun nombresOrdenados(documentos: List<DocumentSnapshot>): List<String> =
        documentos
            .mapNotNull { doc ->
                val nombre = doc.getString("nombre")?.trim().orEmpty()
                val orden = doc.getLong("orden") ?: return@mapNotNull null
                if (nombre.isEmpty()) null else orden to nombre
            }
            .sortedBy { it.first }
            .map { it.second }
}
