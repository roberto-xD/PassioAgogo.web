package models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Fila de `showrooms` (56_showrooms.sql). */
@Serializable
data class ShowroomDto(
    val id: String? = null,
    val nombre: String? = null,
    val zona: String? = null,
    val descripcion: String? = null,
    val direccion: String? = null,
    val horario: String? = null,
    val acceso: String? = null,
    val categorias: List<String> = emptyList(),
    val imagenes: List<String> = emptyList(),
    @SerialName("mapa_embed") val mapaEmbed: String? = null,
    @SerialName("mapa_enlace") val mapaEnlace: String? = null,
    val whatsapp: String? = null,
)

/**
 * Un showroom listo para pintarse.
 *
 * Son **espacios de terceros**, no sedes de la tienda: ahí se vende parte del catálogo,
 * pero el local, el horario y el surtido los lleva otra gente. La ficha lo dice con sus
 * palabras y el sitio no los declara como locales propios en los datos estructurados.
 *
 * Todos los campos de texto pueden venir vacíos y la pantalla se los salta. Un showroom
 * del que solo sabemos el nombre y la colonia sigue siendo útil —dice que existe y
 * dónde—; inventarle un horario, no.
 */
data class ShowroomItem(
    val id: String,
    val nombre: String,
    /** Alcaldía o colonia: el rótulo de encima del nombre. */
    val zona: String,
    val descripcion: String,
    val direccion: String,
    val horario: String,
    /** «Abierto al público», o lo que diga la fila: puede ser con cita. */
    val acceso: String,
    /** Etiquetas de surtido: qué se encuentra ahí. */
    val categorias: List<String>,
    /** URLs ya resueltas contra el bucket. La primera es la que se muestra. */
    val imagenes: List<String>,
    /**
     * `src` del mapa incrustado, ya comprobado. Vacío = no se pinta mapa.
     *
     * Se vuelve a validar aquí aunque la base ya tenga su restricción: este valor
     * termina siendo el `src` de un iframe dentro de la página, y un dato que viaja por
     * la red no se da por bueno solo porque *debería* haber pasado un filtro antes.
     */
    val mapaEmbed: String,
    /** Destino de «Cómo llegar». Vacío = no se pinta el botón. */
    val mapaEnlace: String,
    /** Número propio del espacio, o el de la tienda si no tiene. */
    val whatsapp: String,
) {
    val foto: String get() = imagenes.firstOrNull().orEmpty()
}
