package ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Único origen admitido, repetido aquí a propósito.
 *
 * El repositorio ya filtra, pero este componente es quien escribe el `src` en el DOM, y
 * el sitio donde se decide cargar un documento ajeno dentro de la página es el sitio
 * donde tiene que estar la comprobación. Si mañana alguien llama a `MapaEmbed` con un
 * valor que vino por otro camino, la puerta sigue cerrada.
 */
private const val PREFIJO_ADMITIDO = "https://www.google.com/maps/embed"

/**
 * Mapa de Google incrustado.
 *
 * Reutiliza [HtmlElementView], el mismo puente que superpone el video y el reproductor
 * de Spotify sobre el canvas: un mapa es un `<iframe>` y no puede vivir dentro del árbol
 * de composición, porque Compose para web dibuja todo en un `<canvas>`.
 *
 * La URL es la que da Google Maps en «Compartir → Insertar un mapa», y se guarda tal
 * cual en `showrooms.mapa_embed`. **No lleva clave de API**: la Maps Embed API sí la
 * pide, y eso significaría publicar una clave dentro del bundle, que es público.
 *
 * Con una URL que no sea de ese origen no se pinta nada. El hueco no se reserva: quien
 * llama decide qué poner en su lugar, y la pantalla de showrooms simplemente se lo salta.
 *
 * @param titulo descripción para quien navega con lector de pantalla; un iframe sin
 *   `title` se anuncia como «marco», que no dice de qué lugar es el mapa.
 */
@Composable
fun MapaEmbed(
    src: String,
    titulo: String,
    modifier: Modifier = Modifier,
) {
    if (!src.startsWith(PREFIJO_ADMITIDO)) return

    HtmlElementView(
        factory = {
            createHtmlElement("iframe").apply {
                setAttribute("loading", "lazy")
                setAttribute("frameborder", "0")
                // Un mapa no necesita cámara, micrófono ni pantalla completa; el
                // navegador deniega por omisión lo que no se pide, pero dejarlo escrito
                // evita que un copiar y pegar futuro lo abra sin darse cuenta.
                setAttribute("allow", "")
                setAttribute("referrerpolicy", "no-referrer-when-downgrade")
                style.setProperty("border", "0")
                style.setProperty("border-radius", "12px")
            }
        },
        modifier = modifier,
        onUpdate = { element ->
            if (element.getAttribute("title") != titulo) {
                element.setAttribute("title", titulo)
            }
            if (element.getAttribute("src") != src) {
                element.setAttribute("src", src)
            }
        },
    )
}
