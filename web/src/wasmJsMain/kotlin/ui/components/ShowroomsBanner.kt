package ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import models.ShowroomItem
import ui.theme.BannerColors
import ui.theme.PassionColors

/** Por debajo de este ancho los dos paneles se apilan (el diseño define 1200×320). */
private val CompactMaxWidth = 720.dp

/** Ancho de referencia del panel morado, para situar el confeti. */
private const val PANEL_REFERENCE_WIDTH = 740f

private data class Chispa(
    val x: Float,
    val y: Dp,
    val width: Dp,
    val height: Dp,
    val color: Color,
    val rotation: Float = 0f,
    val corner: Dp? = null,
)

private val Chispas = listOf(
    Chispa(24f, 24.dp, 8.dp, 8.dp, BannerColors.White),
    Chispa(660f, 30.dp, 14.dp, 14.dp, BannerColors.Yellow),
    Chispa(620f, 142.dp, 10.dp, 10.dp, PassionColors.Purple100, rotation = 20f, corner = 3.dp),
    Chispa(690f, 248.dp, 16.dp, 5.dp, BannerColors.PinkScript, rotation = 30f),
)

private fun DrawScope.drawChispas() {
    Chispas.forEach { c ->
        val w = c.width.toPx()
        val h = c.height.toPx()
        val topLeft = Offset(size.width * (c.x / PANEL_REFERENCE_WIDTH), c.y.toPx())
        val corner = c.corner?.toPx() ?: (minOf(w, h) / 2f)
        rotate(c.rotation, pivot = topLeft + Offset(w / 2f, h / 2f)) {
            drawRoundRect(c.color, topLeft, Size(w, h), CornerRadius(corner))
        }
    }
}

/**
 * Banner de acceso a los showrooms: panel morado con el mensaje a la izquierda y un mapa
 * ilustrado con los puntos a la derecha. Todo el banner es un enlace.
 *
 * Hermano del de la ruleta y del de catálogo: mismo ancho máximo, mismo radio y la misma
 * píldora. En la portada va debajo de ellos.
 *
 * **El mapa de la derecha es un dibujo, no un mapa.** No lleva calles reales ni sitúa
 * nada: es la ilustración del diseño. Los mapas de verdad están en la pantalla, uno por
 * ficha, y salen de Google Maps.
 *
 * @param showrooms los que se anuncian. Solo se usan para contarlos en el distintivo y
 *   para rotular los dos alfileres; la lista entera vive en la pantalla.
 */
@Composable
fun ShowroomsBanner(
    showrooms: List<ShowroomItem>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val ctaScale by animateFloatAsState(if (hovered) 1.04f else 1f, tween(120), label = "ctaScale")

    val forma = RoundedCornerShape(24.dp)

    // El tope va dentro, no sobre el `modifier` que llega: la portada pasa
    // `fillMaxWidth`, que fija el ancho como mínimo, y entonces un `widthIn` detrás ya
    // no puede recortar nada. Mismo caso que en [CatalogBanner].
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 1200.dp)
                .fillMaxWidth()
                .clip(forma)
                // El panel del mapa es casi blanco y el fondo de la portada también:
                // sin esta línea el banner se deshace por la derecha.
                .border(1.dp, PassionColors.Purple100, forma)
                .hoverable(interaction)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = "Ver dónde visitarnos en persona"
                },
        ) {
            if (maxWidth >= CompactMaxWidth) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    PanelMensaje(
                        showrooms = showrooms,
                        compact = false,
                        ctaScale = ctaScale,
                        modifier = Modifier.weight(740f),
                    )
                    MapaIlustrado(
                        showrooms = showrooms,
                        compact = false,
                        modifier = Modifier.weight(460f).fillMaxHeight(),
                    )
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    PanelMensaje(
                        showrooms = showrooms,
                        compact = true,
                        ctaScale = ctaScale,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MapaIlustrado(
                        showrooms = showrooms,
                        compact = true,
                        modifier = Modifier.fillMaxWidth().height(150.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelMensaje(
    showrooms: List<ShowroomItem>,
    compact: Boolean,
    ctaScale: Float,
    modifier: Modifier,
) {
    // Del tema ya montado: declararla otra vez con `Font(...)` dispararía una segunda
    // descarga de la misma tipografía.
    val poppins = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.Default
    val titleSize = if (compact) 30.sp else 40.sp

    Column(
        modifier = modifier
            .heightIn(min = if (compact) 0.dp else 320.dp)
            .background(PassionColors.Purple600)
            .drawBehind { drawChispas() }
            .padding(
                horizontal = if (compact) 24.dp else 56.dp,
                vertical = if (compact) 36.dp else 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        Distintivo(cuantos = showrooms.size, fontFamily = poppins, compact = compact)

        BasicText(
            text = "Visítanos en persona",
            style = TextStyle(
                fontFamily = poppins,
                fontWeight = FontWeight.Bold,
                fontSize = titleSize,
                lineHeight = titleSize * 1.15f,
                color = BannerColors.White,
            ),
            modifier = Modifier.widthIn(max = 600.dp),
        )
        BasicText(
            // «Nuestros showrooms» sería inexacto: son espacios de terceros donde se
            // vende parte del catálogo, no sucursales. Ver [models.ShowroomItem].
            text = "Ve y compra parte del catálogo en estos espacios abiertos al público.",
            style = TextStyle(
                fontFamily = poppins,
                fontSize = 17.sp,
                lineHeight = 26.35.sp,
                color = PassionColors.Purple100,
            ),
            modifier = Modifier.widthIn(max = 540.dp),
        )
        PillCta(
            text = "Ver showrooms",
            fontFamily = poppins,
            fontSize = 17.sp,
            background = BannerColors.Pink,
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            glow = 6.dp,
            conFlecha = true,
            modifier = Modifier
                .padding(top = 8.dp)
                .graphicsLayer {
                    scaleX = ctaScale
                    scaleY = ctaScale
                },
        )
    }
}

@Composable
private fun Distintivo(cuantos: Int, fontFamily: FontFamily, compact: Boolean) {
    // El número sale de las fichas publicadas, no de una constante: el día que abra o
    // cierre un espacio, el banner se entera solo.
    val cuenta = when {
        cuantos <= 0 -> "SHOWROOMS"
        cuantos == 1 -> "1 SHOWROOM"
        else -> "$cuantos SHOWROOMS"
    }
    BasicText(
        text = "NUEVO · $cuenta",
        style = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 11.sp else 13.sp,
            letterSpacing = 0.14.em,
            color = BannerColors.Fondo,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(BannerColors.Yellow)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

// ============================================================
// El mapa ilustrado
// ============================================================

/**
 * Una calle del dibujo.
 *
 * Se define por su inclinación y por cuánto se separa del centro, no por un punto de
 * partida: así cada calle cruza el panel entero sea cual sea su tamaño. La primera
 * versión las situaba por una esquina con un largo fijo, y a poco que el panel cambiara
 * de proporción se quedaban cortas por un lado y se salían por el otro.
 *
 * @param desvio separación perpendicular al centro, en fracción del lado menor.
 */
private data class Calle(val angulo: Float, val desvio: Float, val grosor: Dp)

private val Calles = listOf(
    Calle(angulo = -8f, desvio = -0.34f, grosor = 18.dp),
    Calle(angulo = 6f, desvio = 0.30f, grosor = 14.dp),
    Calle(angulo = 96f, desvio = -0.26f, grosor = 16.dp),
    Calle(angulo = 84f, desvio = 0.30f, grosor = 12.dp),
)

/** Una manzana: los bloques grises entre calles. */
private data class Manzana(
    val fx: Float,
    val fy: Float,
    val fw: Float,
    val fh: Float,
    val redondo: Boolean = false,
)

private val Manzanas = listOf(
    Manzana(0.08f, 0.46f, 0.18f, 0.26f, redondo = true),
    Manzana(0.40f, 0.44f, 0.26f, 0.14f),
)

/**
 * El dibujo de mapa del banner.
 *
 * Decorativo: no es un mapa y no sitúa nada. Por eso no lleva descripción —no hay nada
 * que leerle a nadie— y los rótulos van como texto de Compose y no pintados a mano, que
 * es lo que permite que digan el nombre real del espacio.
 */
@Composable
private fun MapaIlustrado(
    showrooms: List<ShowroomItem>,
    compact: Boolean,
    modifier: Modifier,
) {
    val poppins = MaterialTheme.typography.bodyMedium.fontFamily ?: FontFamily.Default
    val escala = if (compact) 0.8f else 1f

    Box(
        modifier = modifier
            // Recorte propio: un `Canvas` no se limita a su caja, y sin esto las calles
            // se pintaban sobre el panel morado de al lado.
            .clip(RectangleShape)
            .background(PassionColors.Purple100),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            Manzanas.forEach { m ->
                val topLeft = Offset(size.width * m.fx, size.height * m.fy)
                val tamano = Size(size.width * m.fw, size.height * m.fh)
                drawRoundRect(
                    color = PassionColors.Purple200,
                    topLeft = topLeft,
                    size = tamano,
                    cornerRadius = CornerRadius(
                        if (m.redondo) minOf(tamano.width, tamano.height) / 2f else 10.dp.toPx()
                    ),
                )
            }
            Calles.forEach { c ->
                val grosor = c.grosor.toPx() * escala
                // El giro es alrededor del centro del panel, y la banda se dibuja tres
                // veces más ancha que él: así cruza de lado a lado con cualquier
                // inclinación, sin cuentas de trigonometría.
                rotate(c.angulo) {
                    val eje = size.height / 2f + size.minDimension * c.desvio
                    drawRoundRect(
                        color = BannerColors.White,
                        topLeft = Offset(-size.width, eje - grosor / 2f),
                        size = Size(size.width * 3f, grosor),
                        cornerRadius = CornerRadius(grosor / 2f),
                    )
                }
            }
        }

        // Dos alfileres como máximo: con tres el dibujo se convierte en un plano, y para
        // eso está la pantalla. El rótulo es el nombre real cuando es corto.
        //
        // Se colocan con `BiasAlignment` y no midiendo el panel con un
        // `BoxWithConstraints`. No es una preferencia: el banner ancho mete los dos
        // paneles en un `Row(height(IntrinsicSize.Min))`, y un `BoxWithConstraints` es
        // un layout por subcomposición, que **no admite medidas intrínsecas**. Con uno
        // aquí dentro, el banner entero desaparecía de la portada sin decir nada.
        Posiciones.forEachIndexed { indice, (bx, by) ->
            // Se pintan los dos aunque solo haya un showroom: el dibujo pierde el
            // equilibrio con un alfiler suelto. El segundo se queda sin rótulo, que es
            // menos raro que inventarle uno.
            // El nombre del sitio, que es lo que lo identifica. La zona solo si no
            // hubiera nombre, que no debería pasar: la columna no admite nulos.
            val item = showrooms.getOrNull(indice)
            val rotulo = item?.nombre?.ifBlank { item.zona }.orEmpty()
            Alfiler(
                rotulo = rotulo,
                color = if (indice == 0) BannerColors.Pink else PassionColors.Purple600,
                fontFamily = poppins,
                escala = escala,
                modifier = Modifier.align(BiasAlignment(bx, by)),
            )
        }
    }
}

/**
 * Dónde cae cada alfiler, en sesgo de [BiasAlignment]: −1 es el borde inicial y +1 el
 * final, así que 0 es el centro.
 */
private val Posiciones = listOf(-0.45f to -0.55f, 0.30f to 0.15f)

@Composable
private fun Alfiler(
    rotulo: String,
    color: Color,
    fontFamily: FontFamily,
    escala: Float,
    modifier: Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(width = 34.dp * escala, height = 44.dp * escala)) {
            val r = size.width / 2f
            val centro = Offset(r, r)
            // Gota: el círculo de arriba y la punta que baja hasta el suelo.
            val punta = Path().apply {
                moveTo(centro.x, size.height)
                lineTo(centro.x - r * 0.62f, r * 1.25f)
                lineTo(centro.x + r * 0.62f, r * 1.25f)
                close()
            }
            drawPath(punta, color)
            drawCircle(color, radius = r, center = centro)
            // El agujero blanco del centro, con el trazo y no con otro círculo encima:
            // así no tapa nada si el alfiler cae sobre una calle.
            drawCircle(
                color = BannerColors.White,
                radius = r * 0.36f,
                center = centro,
                style = Stroke(width = r * 0.26f),
            )
        }

        if (rotulo.isNotBlank()) {
            BasicText(
                text = rotulo,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp * escala,
                    color = PassionColors.Purple700,
                ),
                modifier = Modifier
                    .offset(y = (-4).dp)
                    // Tope de ancho en lugar de un corte por número de caracteres: un
                    // nombre largo se recorta con puntos suspensivos y sigue diciendo
                    // de qué sitio hablamos. Contando letras, lo que pasaba es que
                    // desaparecía entero y en su lugar salía «Showroom 1».
                    .widthIn(max = 160.dp * escala)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(BannerColors.White)
                    .padding(horizontal = 10.dp * escala, vertical = 5.dp * escala),
            )
        }
    }
}
