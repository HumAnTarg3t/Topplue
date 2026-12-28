package no.topplue.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import no.topplue.oppgaver.Figur
import no.topplue.oppgaver.MAANEDER

@Composable
private fun Merkelapp(tekst: String, uthevet: Boolean, modifier: Modifier = Modifier) {
    val farger = MaterialTheme.colorScheme
    Text(
        tekst,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (uthevet) FontWeight.Bold else FontWeight.Normal,
        color = if (uthevet) farger.onSecondary else farger.onSecondaryContainer,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (uthevet) farger.secondary else Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Månedene med klokka i en sirkel, med januar øverst til høyre og desember rett ved siden av.
 * Sirkelen strekkes i høyden når teksten er stor, slik at navnene aldri dekker hverandre.
 */
@Composable
fun Maanedssirkel(start: Int, modifier: Modifier = Modifier) {
    Layout(
        content = {
            MAANEDER.forEachIndexed { nr, navn -> Merkelapp(navn, uthevet = nr == start) }
            Text("↻", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
        },
        modifier = modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Månedene i en sirkel. Etter desember kommer januar igjen. ${MAANEDER[start]} er uthevet."
        },
    ) { deler, grenser ->
        val alle = deler.map { it.measure(Constraints()) }
        val navn = alle.take(MAANEDER.size)
        val bredest = navn.maxOf { it.width }
        val hoyest = navn.maxOf { it.height }
        val bredde = grenser.maxWidth.coerceAtMost(max(320.dp.roundToPx(), 3 * bredest))
        val radiusX = (bredde - bredest) / 2.0
        // De to øverste radene ligger tettest. Avstanden mellom dem er 0,259 av radien.
        val radiusY = max(100.dp.toPx().toDouble(), hoyest / 0.259)
        val hoyde = (2 * 0.966 * radiusY + hoyest).roundToInt()
        layout(grenser.maxWidth, hoyde) {
            val midtX = grenser.maxWidth / 2.0
            navn.forEachIndexed { nr, del ->
                val vinkel = (30 * nr + 15) * PI / 180
                val ut = max(radiusX * abs(sin(vinkel)), bredest / 2.0 + 2.dp.toPx())
                val x = midtX + sign(sin(vinkel)) * ut
                val y = hoyde / 2.0 - radiusY * cos(vinkel)
                del.place((x - del.width / 2.0).roundToInt(), (y - del.height / 2.0).roundToInt())
            }
            alle.last().let { it.place((midtX - it.width / 2.0).roundToInt(), (hoyde - it.height) / 2) }
        }
    }
}

/** Skriftlig oppstilling. Alle tegn er like brede, så sifrene står under hverandre. */
@Composable
fun Oppstilling(rader: List<String>, modifier: Modifier = Modifier) {
    val stil = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace)
    val tegnbredde = with(LocalDensity.current) { (rememberTextMeasurer().measure("0".repeat(20), stil).size.width / 20f).toDp() }
    Column(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)
            .clearAndSetSemantics { contentDescription = "Skriftlig oppstilling. Stegene er forklart under." },
    ) {
        for (rad in rader) {
            val strek = rad.trimStart()
            if (strek.isNotEmpty() && strek.all { it == '-' }) {
                Box(
                    Modifier.padding(start = tegnbredde * (rad.length - strek.length), top = 2.dp, bottom = 2.dp)
                        .size(tegnbredde * strek.length, 2.dp).background(MaterialTheme.colorScheme.onSurface),
                )
            } else {
                Text(rad, style = stil, softWrap = false, maxLines = 1)
            }
        }
    }
}

@Composable
fun Alfabetutsnitt(figur: Figur.Alfabetutsnitt, modifier: Modifier = Modifier) {
    FlowRow(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = "Utsnitt av alfabetet: ${figur.bokstaver.toList().joinToString()}. ${figur.start} er uthevet."
        },
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (bokstav in figur.bokstaver) Merkelapp(bokstav.toString(), bokstav == figur.start, Modifier.widthIn(min = 32.dp))
    }
}
