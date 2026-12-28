package no.topplue.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import no.topplue.oppgaver.Rute
import no.topplue.oppgaver.Ruteark
import no.topplue.oppgaver.Utregning

/**
 * Rutearket eleven regner på. Arket sier ikke fra om noe er riktig eller galt.
 * Under arket står det hvordan man skriver, eller hintet eleven har bedt om.
 */
@Composable
fun Regneark(utregning: Utregning, uferdig: Boolean, onRute: (Rute) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val markert = remember { BringIntoViewRequester() }
            LaunchedEffect(utregning.markor, maxHeight) {
                // Vi venter ett bilde, så ruta har fått plassen sin først.
                withFrameNanos {}
                markert.bringIntoView()
            }
            Box(Modifier.verticalScroll(rememberScrollState())) {
                Boks(MaterialTheme.colorScheme.surface) { Ruter(utregning, utregning.ark.rader, markert, onRute) }
            }
        }
        when {
            uferdig -> Beskjed("Det er en tom rute midt i svaret.", MaterialTheme.colorScheme.error)
            utregning.antallHint > 0 -> Steghint(utregning)
            else -> Beskjed("Trykk på en rute for å skrive der.", MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Utregningen etter at svaret er sjekket, med to streker under svaret og den første feilen i rødt. */
@Composable
fun FerdigRegneark(utregning: Utregning, feil: List<Rute>) {
    Boks(MaterialTheme.colorScheme.surface) {
        Text("Utregningen din", style = MaterialTheme.typography.titleMedium)
        Ruter(utregning, rader = utregning.skrevet.keys.maxOf { it.rad } + 1, feil = feil)
        if (feil.isNotEmpty()) {
            Text("Den første feilen er merket med rødt.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Beskjed(tekst: String, farge: Color) {
    Text(
        tekst,
        style = MaterialTheme.typography.bodyMedium,
        color = farge,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Steghint(utregning: Utregning) {
    val steg = utregning.hintsteg
    Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        MatteTekst(steg?.sporsmal ?: "Alle stegene er på plass. Trykk på «Sjekk svaret».", MaterialTheme.typography.bodyLarge)
        if (steg != null && utregning.antallHint > 1) MatteTekst(steg.tips, MaterialTheme.typography.bodyLarge)
    }
}

/** Med [onRute] kan eleven velge ruter og skrive. Uten er arket ferdig, og svaret får to streker under seg. */
@Composable
private fun Ruter(
    utregning: Utregning,
    rader: Int,
    markert: BringIntoViewRequester? = null,
    onRute: ((Rute) -> Unit)? = null,
    feil: List<Rute> = emptyList(),
) {
    val ark = utregning.ark
    val strekfarge = MaterialTheme.colorScheme.onSurface
    val hoyde = with(LocalDensity.current) { MaterialTheme.typography.headlineSmall.lineHeight.toDp() } + 6.dp
    val svaret = ark.svarruter.filter { it in utregning.skrevet }
    val lesetekst = if (onRute == null) Modifier.clearAndSetSemantics { contentDescription = opplestArk(utregning) } else Modifier
    BoxWithConstraints(Modifier.fillMaxWidth().then(lesetekst)) {
        val bredde = min(maxWidth / ark.kolonner, hoyde)
        Column {
            for (rad in 0 until rader) {
                Row(
                    Modifier.drawWithContent {
                        drawContent()
                        val tykk = 2.dp.toPx()
                        fun strek(fra: Int, til: Int, y: Float) = drawLine(strekfarge, Offset(fra * bredde.toPx(), y), Offset((til + 1) * bredde.toPx(), y), tykk)
                        utregning.streker[rad]?.let { strek(it.first, it.last, size.height - tykk) }
                        if (onRute == null && rad == 0 && svaret.isNotEmpty()) {
                            for (y in listOf(size.height - 3 * tykk, size.height - tykk)) strek(svaret.first().kolonne, svaret.last().kolonne, y)
                        }
                    },
                ) {
                    for (kolonne in 0 until ark.kolonner) {
                        val rute = Rute(rad, kolonne)
                        val modifier = when {
                            onRute == null -> Modifier
                            rute in ark.faste -> Modifier.clearAndSetSemantics { if (kolonne == 0) contentDescription = opplestStykke(ark) }
                            else -> {
                                val navn = opplestRute(utregning, rute)
                                val valgt = rute == utregning.markor
                                Modifier
                                    .then(if (valgt && markert != null) Modifier.bringIntoViewRequester(markert) else Modifier)
                                    .clickable { onRute(rute) }
                                    .clearAndSetSemantics {
                                        contentDescription = navn
                                        selected = valgt
                                        role = Role.Button
                                        onClick { onRute(rute); true }
                                    }
                            }
                        }
                        Enkeltrute(
                            tegn = ark.faste[rute] ?: utregning.skrevet[rute],
                            utseende = when {
                                rute in feil -> Ruteutseende.FEIL
                                onRute != null && rute == utregning.markor -> Ruteutseende.MARKERT
                                onRute != null && utregning.antallHint > 0 && utregning.hintsteg?.uthevet.orEmpty().contains(rute) -> Ruteutseende.UTHEVET
                                onRute != null && rute !in ark.faste -> Ruteutseende.RUTENETT
                                else -> Ruteutseende.VANLIG
                            },
                            modifier.size(bredde, hoyde),
                        )
                    }
                }
            }
        }
    }
}

private enum class Ruteutseende { VANLIG, RUTENETT, MARKERT, UTHEVET, FEIL }

@Composable
private fun Enkeltrute(tegn: Char?, utseende: Ruteutseende, modifier: Modifier) {
    val farger = MaterialTheme.colorScheme
    val utforming = when (utseende) {
        Ruteutseende.VANLIG -> Modifier
        Ruteutseende.RUTENETT -> Modifier.border(Dp.Hairline, farger.outlineVariant)
        Ruteutseende.MARKERT -> Modifier.background(farger.primaryContainer).border(2.dp, farger.primary)
        Ruteutseende.UTHEVET -> Modifier.background(farger.secondaryContainer).border(Dp.Hairline, farger.outlineVariant)
        Ruteutseende.FEIL -> Modifier.background(farger.errorContainer).border(2.dp, farger.error)
    }
    Box(modifier.then(utforming), contentAlignment = Alignment.Center) {
        if (tegn != null) {
            Text(
                "$tegn",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = if (utseende == Ruteutseende.FEIL) FontWeight.SemiBold else null,
                color = when (utseende) {
                    Ruteutseende.MARKERT -> farger.onPrimaryContainer
                    Ruteutseende.UTHEVET -> farger.onSecondaryContainer
                    Ruteutseende.FEIL -> farger.onErrorContainer
                    else -> farger.onSurface
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun opplestStykke(ark: Ruteark): String =
    opplest(ark.faste.toSortedMap(compareBy { it.kolonne }).values.joinToString("") { if (it.isDigit()) "$it" else " $it " }).trim()

private fun opplestRute(utregning: Utregning, rute: Rute): String {
    val plass = utregning.ark.svarruter.indexOf(rute)
    val navn = if (plass >= 0) "Svaret, siffer ${plass + 1}" else "Rad ${rute.rad}, rute ${rute.kolonne + 1}"
    return "$navn, ${utregning.skrevet[rute] ?: "tom"}"
}

/** Det eleven har skrevet, rad for rad. */
private fun opplestArk(utregning: Utregning): String {
    val rader = utregning.skrevet.toSortedMap(compareBy({ it.rad }, { it.kolonne })).entries.groupBy({ it.key.rad }, { it.value })
    val under = rader.filterKeys { it > 0 }.values.map { it.joinToString("") }
    return "${opplestStykke(utregning.ark)} ${rader[0].orEmpty().joinToString("")}." + if (under.isEmpty()) "" else " Under står ${under.joinToString()}."
}
