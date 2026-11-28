package network

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import models.ShowroomDto
import models.ShowroomItem
import models.SiteSettingDto

/**
 * Único origen admitido para el mapa incrustado.
 *
 * El valor acaba siendo el `src` de un iframe dentro de la página, así que decide qué
 * documento se carga dentro del sitio. La base ya lo restringe (56_showrooms.sql), y
 * esto es el segundo cierre: una respuesta de red no se da por buena porque *debería*
 * haber pasado un filtro en el servidor.
 *
 * Es la dirección que da Google Maps en «Compartir → Insertar un mapa», que no lleva
 * clave de API. La alternativa —Maps Embed API— obligaría a publicar una clave dentro
 * del bundle.
 */
private const val MAPA_EMBED_PREFIJO = "https://www.google.com/maps/embed"

/** Lo que necesita la web para decidir si anuncia los showrooms y cuáles. */
data class ShowroomsBundle(
    /** Interruptor `showrooms_visible` de `site_settings`. */
    val bannerVisible: Boolean = false,
    val showrooms: List<ShowroomItem> = emptyList(),
)

/**
 * Los showrooms y el interruptor que decide si se anuncian desde la portada.
 *
 * El RLS (script 56) deja leer sin sesión tanto las fichas activas como los ajustes del
 * sitio: la pantalla funciona para cualquier visitante, igual que la de eventos.
 */
class ShowroomsRepository(
    supabaseProvider: () -> SupabaseClient = ::createSupabase,
) {
    private val supabase: SupabaseClient by lazy(supabaseProvider)

    fun get(): Flow<NetworkResult<ShowroomsBundle>> = toResultFlow {
        if (!SupabaseConfig.isConfigured) {
            return@toResultFlow NetworkResult.Success(ShowroomsBundle())
        }

        val visible = supabase.from(SupabaseConfig.SITE_SETTINGS_TABLE)
            .select(columns = Columns.raw("clave, valor")) {
                filter { eq("clave", SupabaseConfig.SETTING_SHOWROOMS) }
            }
            .decodeList<SiteSettingDto>()
            .firstOrNull()
            ?.valor
            ?.trim()
            ?.lowercase()
            // Sin la fila, el banner no aparece: un ajuste que no está configurado debe
            // dejar el sitio como estaba, no estrenar algo por su cuenta.
            .let { it == "true" }

        val showrooms = supabase.from(SupabaseConfig.SHOWROOMS_TABLE)
            .select(
                columns = Columns.raw(
                    "id, nombre, zona, descripcion, direccion, horario, acceso, " +
                        "categorias, imagenes, mapa_embed, mapa_enlace, whatsapp"
                )
            ) {
                filter { eq("activo", true) }
                order("orden", Order.ASCENDING)
                order("nombre", Order.ASCENDING)
            }
            .decodeList<ShowroomDto>()
            .mapNotNull(::toItem)

        NetworkResult.Success(
            ShowroomsBundle(bannerVisible = visible, showrooms = showrooms)
        )
    }
}

/** Sin nombre no hay ficha que enseñar: se descarta en lugar de pintarse a medias. */
private fun toItem(dto: ShowroomDto): ShowroomItem? {
    val id = dto.id ?: return null
    val nombre = dto.nombre?.takeIf { it.isNotBlank() } ?: return null

    return ShowroomItem(
        id = id,
        nombre = nombre.trim(),
        zona = dto.zona.orEmpty().trim(),
        descripcion = dto.descripcion.orEmpty().trim(),
        direccion = dto.direccion.orEmpty().trim(),
        horario = dto.horario.orEmpty().trim(),
        acceso = dto.acceso.orEmpty().trim(),
        categorias = dto.categorias.map { it.trim() }.filter { it.isNotBlank() },
        imagenes = dto.imagenes
            .filter { it.isNotBlank() }
            .map(SupabaseConfig::publicImageUrl),
        mapaEmbed = dto.mapaEmbed
            .orEmpty()
            .trim()
            .takeIf { it.startsWith(MAPA_EMBED_PREFIJO) }
            .orEmpty(),
        // Solo https. Un `javascript:` aquí sería un enlace ejecutable dentro de la
        // página, y un http:// mandaría a la gente a una dirección sin cifrar.
        mapaEnlace = dto.mapaEnlace
            .orEmpty()
            .trim()
            .takeIf { it.startsWith("https://") }
            .orEmpty(),
        whatsapp = dto.whatsapp
            .orEmpty()
            .trim()
            .takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
            // Sin número propio atiende la tienda: es mejor que un botón que no está.
            ?: WhatsAppConfig.NUMERO,
    )
}
