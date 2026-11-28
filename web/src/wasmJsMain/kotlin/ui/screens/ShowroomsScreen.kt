package ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import models.ShowroomItem
import network.WhatsAppConfig
import ui.components.ButtonSize
import ui.components.ButtonVariant
import ui.components.IconoLinea
import ui.components.MapaEmbed
import ui.components.PassionButton
import ui.components.Paragraph
import ui.components.openInNewTab
import ui.theme.BannerColors
import ui.theme.PassionColors
import ui.theme.PassionTheme
import viewmodel.ShowroomsUiState

/** Ancho a partir del cual la ficha se parte en dos columnas, foto a un lado. */
private val DosColumnas = 860.dp

/** Lo que mide la página: el banner de la portada usa el mismo tope. */
private val AnchoMaximo = 1200.dp

/**
 * Los showrooms: dónde se puede ver y comprar parte del catálogo en persona.
 *
 * **No son sucursales.** Son negocios de otra gente que tienen parte de nuestro surtido
 * en el mostrador, y la pantalla lo dice con esas palabras. No es un matiz de redacción:
 * declarar la dirección de un tercero como local propio sería falso, y en los datos
 * estructurados del sitio sería además una señal equivocada para los buscadores. Por eso
 * esta pantalla no emite marcado de `LocalBusiness` para estas direcciones.
 *
 * Cada ficha pinta solo lo que la base tiene. Un espacio del que únicamente sabemos el
 * nombre y la colonia sale igual —dice que existe y dónde—; lo que no sabemos se queda
 * fuera en lugar de salir como un hueco con un rótulo vacío al lado.
 */
@Composable
fun ShowroomsScreen(
    state: ShowroomsUiState,
    onGoToCatalog: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = AnchoMaximo)
                .fillMaxWidth()
                .padding(
                    horizontal = PassionTheme.spacing.s6,
                    vertical = PassionTheme.spacing.s8,
                ),
        ) {
            Encabezado()

            Spacer(Modifier.height(PassionTheme.spacing.s8))

            when {
                state.isLoading -> Paragraph("Cargando showrooms…")

                state.errorMessage != null -> Paragraph(
                    "No pudimos cargar los showrooms. Inténtalo de nuevo en un momento."
                )

                state.showrooms.isEmpty() -> Paragraph(
                    "Por ahora no tenemos showrooms abiertos. Mientras tanto, todo el " +
                        "catálogo está disponible en línea."
                )

                else -> Column(
                    verticalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s6),
                ) {
                    state.showrooms.forEachIndexed { indice, showroom ->
                        FichaShowroom(
                            showroom = showroom,
                            numero = indice + 1,
                            // Alternando el lado de la foto: una columna de fichas
                            // idénticas se lee como una lista y se deja de mirar.
                            fotoALaDerecha = indice % 2 == 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(PassionTheme.spacing.s8))
            CierreCatalogo(onGoToCatalog = onGoToCatalog)
        }
    }
}

@Composable
private fun Encabezado() {
    Text(
        text = "SHOWROOMS",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.14.em,
        color = BannerColors.Fondo,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(BannerColors.Yellow)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
    Spacer(Modifier.height(PassionTheme.spacing.s4))
    Text(
        text = "Visítanos en persona",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = PassionTheme.semantics.onBackgroundStrong,
    )
    Spacer(Modifier.height(PassionTheme.spacing.s3))
    Text(
        // Dicho como es: son espacios de terceros. Lo que ofrecemos nosotros es que
        // parte del catálogo se pueda ver y comprar ahí sin esperar un envío.
        text = "Algunos de nuestros productos se venden en estos espacios abiertos al " +
            "público, que llevan sus propios dueños. Puedes verlos y comprarlos ahí " +
            "mismo. Encuentra el que te quede más cerca.",
        style = MaterialTheme.typography.bodyLarge,
        color = PassionTheme.semantics.onBackgroundMuted,
        modifier = Modifier.widthIn(max = 680.dp),
    )
}

@Composable
private fun FichaShowroom(showroom: ShowroomItem, numero: Int, fotoALaDerecha: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(PassionColors.SurfaceCard)
            .padding(PassionTheme.spacing.s5),
    ) {
        BoxWithConstraints {
            if (maxWidth >= DosColumnas) {
                Row(horizontalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s6)) {
                    // El orden de los dos bloques es lo único que cambia al alternar; el
                    // contenido de cada uno es el mismo.
                    if (fotoALaDerecha) {
                        Datos(showroom, numero, Modifier.weight(1f))
                        Foto(showroom, Modifier.weight(1f))
                    } else {
                        Foto(showroom, Modifier.weight(1f))
                        Datos(showroom, numero, Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s5)) {
                    // Apilado la foto va siempre arriba: alternar sin dos columnas no
                    // alterna nada, solo deja la foto a veces huérfana al final.
                    Foto(showroom, Modifier.fillMaxWidth())
                    Datos(showroom, numero, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Foto(showroom: ShowroomItem, modifier: Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(4f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .background(PassionTheme.semantics.imagePlaceholder),
        contentAlignment = Alignment.Center,
    ) {
        if (showroom.foto.isNotBlank()) {
            AsyncImage(
                model = showroom.foto,
                contentDescription = "Interior de ${showroom.nombre}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Sin foto queda el hueco con su icono, y no un rectángulo liso: así se ve
            // que falta una imagen y no que la ficha está rota.
            IconoLinea(
                icono = IconoLinea.Foto,
                color = PassionTheme.semantics.onImagePlaceholder,
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Datos(showroom: ShowroomItem, numero: Int, modifier: Modifier) {
    Column(modifier = modifier) {
        val rotulo = buildString {
            append("SHOWROOM ").append(numero)
            if (showroom.zona.isNotBlank()) append(" · ").append(showroom.zona.uppercase())
        }
        Text(
            text = rotulo,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.12.em,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(Modifier.height(PassionTheme.spacing.s2))
        Text(
            text = showroom.nombre,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = PassionTheme.semantics.onBackgroundStrong,
        )

        if (showroom.descripcion.isNotBlank()) {
            Spacer(Modifier.height(PassionTheme.spacing.s3))
            Text(
                text = showroom.descripcion,
                style = MaterialTheme.typography.bodyMedium,
                color = PassionTheme.semantics.onBackgroundMuted,
            )
        }

        Spacer(Modifier.height(PassionTheme.spacing.s4))
        DatoConIcono(IconoLinea.Ubicacion, showroom.direccion)
        DatoConIcono(IconoLinea.Horario, showroom.horario)
        DatoConIcono(IconoLinea.Puerta, showroom.acceso)

        if (showroom.categorias.isNotEmpty()) {
            Spacer(Modifier.height(PassionTheme.spacing.s4))
            Text(
                text = "Qué encontrarás aquí",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = PassionTheme.semantics.onBackgroundStrong,
            )
            Spacer(Modifier.height(PassionTheme.spacing.s2))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s2),
                verticalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s2),
            ) {
                showroom.categorias.forEach { Etiqueta(it) }
            }
        }

        if (showroom.mapaEmbed.isNotBlank()) {
            Spacer(Modifier.height(PassionTheme.spacing.s4))
            MapaEmbed(
                src = showroom.mapaEmbed,
                titulo = "Mapa de ${showroom.nombre}",
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
        }

        Spacer(Modifier.height(PassionTheme.spacing.s4))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s3),
            verticalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s2),
        ) {
            if (showroom.mapaEnlace.isNotBlank()) {
                PassionButton(
                    texto = "Cómo llegar",
                    onClick = { openInNewTab(showroom.mapaEnlace) },
                    variante = ButtonVariant.Primario,
                    tamano = ButtonSize.Md,
                )
            }
            PassionButton(
                texto = "Escríbenos por WhatsApp",
                onClick = {
                    openInNewTab(
                        WhatsAppConfig.enlaceParaShowroom(
                            nombre = showroom.nombre,
                            numero = showroom.whatsapp,
                        )
                    )
                },
                variante = ButtonVariant.Secundario,
                tamano = ButtonSize.Md,
            )
        }
    }
}

/** Una línea de dato con su icono. En blanco no se pinta: ni el icono ni el hueco. */
@Composable
private fun DatoConIcono(icono: IconoLinea, texto: String) {
    if (texto.isBlank()) return
    Row(
        modifier = Modifier.padding(bottom = PassionTheme.spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        IconoLinea(
            icono = icono,
            color = MaterialTheme.colorScheme.primary,
            // Un pelo por debajo de la línea de texto, que es donde el ojo lo espera.
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = PassionTheme.semantics.onBackgroundMuted,
        )
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(PassionColors.Purple50)
            .padding(horizontal = PassionTheme.spacing.s3, vertical = PassionTheme.spacing.s2),
    )
}

/**
 * El cierre: para quien no le queda cerca ninguno.
 *
 * Es la salida honesta de una pantalla que puede acabar en «ninguno está en mi ciudad».
 * Sin esto, el camino se corta ahí.
 */
@Composable
private fun CierreCatalogo(onGoToCatalog: () -> Unit) {
    BoxWithConstraints {
        val estrecho = maxWidth < 600.dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(PassionColors.Purple600)
                .padding(
                    horizontal = if (estrecho) PassionTheme.spacing.s6 else PassionTheme.spacing.s10,
                    vertical = PassionTheme.spacing.s8,
                ),
        ) {
            if (estrecho) {
                Column(verticalArrangement = Arrangement.spacedBy(PassionTheme.spacing.s4)) {
                    TextoCierre()
                    BotonCierre(onGoToCatalog)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { TextoCierre() }
                    Spacer(Modifier.width(PassionTheme.spacing.s6))
                    BotonCierre(onGoToCatalog)
                }
            }
        }
    }
}

@Composable
private fun TextoCierre() {
    Text(
        text = "¿No te queda cerca?",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = BannerColors.White,
    )
    Spacer(Modifier.height(PassionTheme.spacing.s1))
    Text(
        text = "Todo el catálogo está disponible en línea.",
        style = MaterialTheme.typography.bodyMedium,
        color = PassionColors.Purple100,
    )
}

@Composable
private fun BotonCierre(onGoToCatalog: () -> Unit) {
    PassionButton(
        texto = "Ver catálogo",
        onClick = onGoToCatalog,
        variante = ButtonVariant.Acento,
        tamano = ButtonSize.Lg,
    )
}
