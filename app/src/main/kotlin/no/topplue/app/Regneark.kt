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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import no.topplue.oppgaver.Arkutregning
import no.topplue.oppgaver.Rute
import no.topplue.oppgaver.Utregning

/** Rutearket eleven regner på. Arket sier ikke fra om noe er riktig eller galt. */
@Composable
fun Regneark(utregning: Arkutregning, uferdig: Boolean, onRute: (Rute) -> Unit, modifier: Modifier = Modifier) {
    val hint = utregning.hintsteg?.let { listOf(it.sporsmal, it.tips) }.orEmpty()
    Arkramme(utregning, if (uferdig) "Det er en tom rute i svaret." else null, hint, utregning.markor, modifier) { markert ->
        Ruter(utregning, 0 until utregning.ark.rader, markert, onRute)
    }
}

/**
 * Arket med rulling, og med veiledningen under. Er det en [mangel] ved svaret eller har eleven bedt om et hint,
 * står det der i stedet. Når [plass] endrer seg, ruller vi til stedet eleven skriver på.
 */
@Composable
fun Arkramme(utregning: Utregning, mangel: String?, hint: List<String>, plass: Any, modifier: Modifier, innhold: @Composable (BringIntoViewRequester) -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val markert = remember { BringIntoViewRequester() }
            LaunchedEffect(plass, maxHeight) {
                // Vi venter ett bilde, så det nye stedet har fått plassen sin først.
                withFrameNanos {}
                markert.bringIntoView()
            }
            Box(Modifier.verticalScroll(rememberScrollState())) {
                Boks(MaterialTheme.colorScheme.surface) { innhold(markert) }
            }
        }
        when {
            mangel != null -> Beskjed(mangel, MaterialTheme.colorScheme.error)
            utregning.antallHint > 0 -> Steghint(hint.take(utregning.antallHint).ifEmpty { listOf("Alle stegene er på plass. Trykk på «Sjekk svaret».") })
            else -> Beskjed(utregning.ark.veiledning, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Utregningen etter at svaret er sjekket, med to streker under svaret og den første feilen i rødt. */
@Composable
fun FerdigRegneark(utregning: Arkutregning, feil: List<Rute>) {
    val ark = utregning.ark
    val brukte = utregning.skrevet.keys.map { it.rad }.toSet()
    // Tomme rader nederst og tomme rader til mente og veksling trenger ikke å vises.
    val rader = (0..(brukte + ark.faste.keys.map { it.rad }).max()).filter { it in brukte || it !in ark.smaarader }
    FerdigArk(feil.isNotEmpty()) { Ruter(utregning, rader, feil = feil) }
}

@Composable
fun FerdigArk(harFeil: Boolean, innhold: @Composable () -> Unit) {
    Boks(MaterialTheme.colorScheme.surface) {
        Text("Utregningen din", style = MaterialTheme.typography.titleMedium)
        innhold()
        if (harFeil) {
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
private fun Steghint(tekster: List<String>) {
    Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        for (tekst in tekster) MatteTekst(tekst, MaterialTheme.typography.bodyLarge)
    }
}

/** Med [onRute] kan eleven velge ruter og skrive. Uten er arket ferdig, og svaret får to streker under seg. */
@Composable
private fun Ruter(
    utregning: Arkutregning,
    rader: Iterable<Int>,
    markert: BringIntoViewRequester? = null,
    onRute: ((Rute) -> Unit)? = null,
    feil: List<Rute> = emptyList(),
) {
    val ark = utregning.ark
    val strekfarge = MaterialTheme.colorScheme.onSurface
    val (hoyde, lavHoyde) = with(LocalDensity.current) {
        (MaterialTheme.typography.headlineSmall.lineHeight.toDp() + 6.dp) to (MaterialTheme.typography.titleMedium.lineHeight.toDp() + 8.dp)
    }
    val svaret = ark.svarruter.filter { it in utregning.skrevet }
    val lesetekst = if (onRute == null) Modifier.clearAndSetSemantics { contentDescription = opplestArk(utregning) } else Modifier
    BoxWithConstraints(Modifier.fillMaxWidth().then(lesetekst), contentAlignment = Alignment.TopCenter) {
        val bredde = min(maxWidth / ark.kolonner, hoyde * 1.25f)
        Column {
            for (rad in rader) {
                Row(
                    Modifier.drawWithContent {
                        drawContent()
                        val tykk = 2.dp.toPx()
                        fun strek(fra: Int, til: Int, y: Float) = drawLine(strekfarge, Offset(fra * bredde.toPx(), y), Offset((til + 1) * bredde.toPx(), y), tykk)
                        utregning.streker[rad]?.let { strek(it.first, it.last, size.height - tykk) }
                        if (onRute == null && rad == svaret.firstOrNull()?.rad) {
                            for (y in listOf(size.height - 3 * tykk, size.height - tykk)) strek(svaret.first().kolonne, svaret.last().kolonne, y)
                        }
                    },
                ) {
                    for (kolonne in 0 until ark.kolonner) {
                        val rute = Rute(rad, kolonne)
                        val modifier = when {
                            onRute == null -> Modifier
                            rute in ark.strykbare -> {
                                val navn = ark.strykbare.getValue(rute)
                                val strok = rute in utregning.strok
                                Modifier.clickable { onRute(rute) }.clearAndSetSemantics {
                                    contentDescription = if (strok) "$navn, strøket" else navn
                                    role = Role.Button
                                    onClick(if (strok) "Angre" else "Stryk") { onRute(rute); true }
                                }
                            }
                            rute !in ark.navn -> Modifier.clearAndSetSemantics { if (rute == ark.faste.keys.first { it !in ark.strykbare }) contentDescription = "${opplest(ark.stykke)} er lik" }
                            else -> {
                                val navn = "${ark.navn.getValue(rute)}, ${utregning.skrevet[rute] ?: "tom"}"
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
                            tegn = ark.faste[rute]?.toString() ?: utregning.skrevet[rute],
                            stil = if (rad in ark.smaarader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                            strok = rute in utregning.strok,
                            utseende = when {
                                rute in feil -> Ruteutseende.FEIL
                                onRute != null && rute == utregning.markor -> Ruteutseende.MARKERT
                                onRute != null && utregning.antallHint > 0 && utregning.hintsteg?.uthevet.orEmpty().contains(rute) -> Ruteutseende.UTHEVET
                                onRute != null && rute in ark.navn -> Ruteutseende.RUTENETT
                                else -> Ruteutseende.VANLIG
                            },
                            modifier.size(bredde, if (rad in ark.smaarader) lavHoyde else hoyde),
                        )
                    }
                }
            }
        }
    }
}

private enum class Ruteutseende { VANLIG, RUTENETT, MARKERT, UTHEVET, FEIL }

@Composable
private fun Enkeltrute(tegn: String?, stil: TextStyle, strok: Boolean, utseende: Ruteutseende, modifier: Modifier) {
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
                tegn,
                style = stil,
                textDecoration = if (strok) TextDecoration.LineThrough else null,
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

/** Svaret og delsvarene eleven har skrevet. Mente og veksling er bare kladd og leses ikke opp. */
private fun opplestArk(utregning: Arkutregning): String {
    val ark = utregning.ark
    val rader = utregning.skrevet.toSortedMap(compareBy({ it.rad }, { it.kolonne })).entries.groupBy({ it.key.rad }, { it.value })
    val svarrad = ark.svarruter.first().rad
    val under = rader.filterKeys { it != svarrad && it !in ark.smaarader }.values.map { it.joinToString("") }
    return "${opplest(ark.stykke)} er lik ${rader[svarrad].orEmpty().joinToString("")}." + if (under.isEmpty()) "" else " Under står ${under.joinToString()}."
}
