package ui.navigation

/** Pantallas de la app y su ruta (usada en el hash de la URL: #/inicio, #/catalogo, ...). */
enum class Screen(val route: String, val title: String) {
    Home("inicio", "Inicio"),
    Catalog("catalogo", "Catálogo"),
    About("nosotros", "Nosotros"),
    Video("video", "Video"),
    Podcast("podcast", "Podcast"),
    Events("eventos", "Eventos"),
    /**
     * Dónde se puede comprar en persona.
     *
     * Son espacios de terceros, no sucursales. Se llega desde el banner de la portada y
     * desde el pie; no ocupa sitio en la barra, que es justo de donde acabamos de sacar
     * cuatro entradas.
     */
    Showrooms("showrooms", "Showrooms"),
    /** Catálogo acotado a una categoría con pantalla propia: `#/seccion/<slug>`. */
    Section("seccion", "Sección"),
    Care("uso-y-cuidados", "Uso y cuidados"),
    Wheel("ruleta", "Gira y gana"),
    Cart("carrito", "Mi solicitud"),
    /**
     * El acuse al volver de pagar: `#/gracias/<id de la solicitud>`.
     *
     * Lleva el id en la ruta porque es a lo único que puede agarrarse al volver: la
     * pestaña se fue a Mercado Pago y volvió, así que lo que hubiera en memoria ya no
     * está. Ese id llega en la URL de regreso y **no se cree, se usa para buscar**: el
     * RLS ya limita a las solicitudes propias, así que uno ajeno no devuelve nada.
     */
    ThankYou("gracias", "Gracias por tu compra"),
    Contact("contacto", "Contacto"),
    Login("acceder", "Acceder"),
    Account("cuenta", "Mi cuenta"),
    Terms("terminos", "Términos y condiciones"),
    Privacy("privacidad", "Aviso de privacidad"),
    /**
     * Cancelaciones, devoluciones y garantías.
     *
     * Separada de [Terms] a propósito: se llega a ella con una duda concreta
     * —un juguete que no enciende, una talla que no es— y dentro de los
     * términos quedaría enterrada. Su página web es `/devoluciones-y-garantias/`.
     */
    Returns("devoluciones", "Devoluciones y garantías"),
    /** El título es corto porque es una entrada del menú; la pantalla se titula sola. */
    Help("ayuda", "Ayuda");

    companion object {
        fun fromRoute(route: String?): Screen =
            entries.firstOrNull { it.route == route } ?: Home
    }
}

/**
 * Destino completo: una pantalla y, si las tiene, las cosas concretas que muestra.
 *
 * El [id] existe para las pantallas de ficha —la de un evento, `#/eventos/<id>`— y para
 * las secciones del catálogo, donde es el slug de la categoría (`#/seccion/lenceria`).
 * El [subId] añade un nivel más: la ficha de un producto dentro de una sección
 * (`#/seccion/lenceria/conjunto-de-encaje`).
 *
 * Al viajar en la URL, el destino se puede compartir y el botón de atrás del navegador
 * devuelve al listado, que es lo que cualquiera espera.
 */
data class Route(val screen: Screen, val id: String? = null, val subId: String? = null) {
    val hash: String
        get() = buildString {
            append("#/").append(screen.route)
            if (!id.isNullOrBlank()) {
                append('/').append(id)
                // Sin padre no hay hijo: un subId suelto daría una URL que no se puede
                // volver a interpretar.
                if (!subId.isNullOrBlank()) append('/').append(subId)
            }
        }

    companion object {
        /** Interpreta el hash: pantalla / identificador / subidentificador. */
        fun fromPath(path: String): Route {
            val partes = path.split("/").filter { it.isNotBlank() }
            val screen = Screen.fromRoute(partes.firstOrNull())
            return Route(screen, partes.getOrNull(1), partes.getOrNull(2))
        }
    }
}
