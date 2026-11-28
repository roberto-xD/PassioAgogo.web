package ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/**
 * Iconos de línea, dibujados en el canvas.
 *
 * Son trazos sobre una rejilla de 24×24, el formato de cualquier set de iconos al uso.
 * Se dibujan a mano y no con `Icons.*` de Material porque el proyecto no trae esa
 * dependencia: añadirla por cuatro siluetas metería un paquete entero en un bundle que
 * ya carga dos ficheros `.wasm` de varios megas.
 *
 * Las circunferencias van como arcos dentro del propio path (`a`), no como primitivas
 * aparte, para que un icono sea una lista de cadenas y nada más.
 */
enum class IconoLinea(internal val paths: List<String>) {
    /** Alfiler de mapa: la dirección. */
    Ubicacion(
        listOf(
            "M20 10c0 4.993-5.539 10.193-7.399 11.799a1 1 0 0 1-1.202 0" +
                "C9.539 20.193 4 14.993 4 10a8 8 0 0 1 16 0",
            "M15 10a3 3 0 1 1-6 0 3 3 0 0 1 6 0",
        )
    ),

    /** Reloj: el horario. */
    Horario(
        listOf(
            "M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0",
            "M12 6v6l4 2",
        )
    ),

    /** Casa: cómo se entra. */
    Puerta(
        listOf(
            "M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999" +
                "A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
        )
    ),

    /** Globo de conversación: escribir por WhatsApp. */
    Mensaje(
        listOf(
            "M21 11.5a8.38 8.38 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.38 8.38 0 0 1-3.8-.9" +
                "L3 21l1.9-5.7a8.38 8.38 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6" +
                "A8.38 8.38 0 0 1 12.5 3h.5a8.48 8.48 0 0 1 8 8z",
        )
    ),

    /** Cámara: el hueco de una foto que no está. */
    Foto(
        listOf(
            "M3 9a2 2 0 0 1 2-2h2l1.5-2h7L17 7h2a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z",
            "M16 13a4 4 0 1 1-8 0 4 4 0 0 1 8 0",
        )
    ),
}

/**
 * Pinta un [IconoLinea] del color y el tamaño que diga el modificador.
 *
 * El trazo se escala con el icono: a 16 dp un grosor pensado para 24 se vería gordo, y a
 * 40 dp, anémico.
 *
 * Decorativo por omisión: lo que dice un icono aquí va escrito al lado en texto, y
 * anunciarlo dos veces a un lector de pantalla solo entorpece.
 */
@Composable
fun IconoLinea(
    icono: IconoLinea,
    color: Color,
    modifier: Modifier = Modifier,
    grosor: Float = 1.8f,
) {
    val paths = rememberPaths(icono)
    Canvas(modifier) {
        // El grosor va **sin escalar**: `scale` ya multiplica el trazo junto con todo lo
        // demás. Al escalarlo también a mano salía elevado al cuadrado, y a 40 dp eso
        // es un trazo de veinte píxeles sobre un icono de ochenta: una mancha sólida.
        val trazo = Stroke(width = grosor, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(size.minDimension / 24f, pivot = Offset.Zero) {
            paths.forEach { drawPath(it, color, style = trazo) }
        }
    }
}

/**
 * Convierte los path data una sola vez por icono.
 *
 * Analizar las cadenas en cada recomposición no se nota en uno, pero la pantalla de
 * showrooms pinta tres por ficha y el carrusel recompone al desplazarse.
 */
@Composable
private fun rememberPaths(icono: IconoLinea) =
    androidx.compose.runtime.remember(icono) {
        icono.paths.map { PathParser().parsePathString(it).toPath() }
    }
