package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Historikk
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.Resultat
import no.topplue.oppgaver.antallUlike
import no.topplue.oppgaver.fra
import no.topplue.oppgaver.telling

@Composable
fun StatistikkSkjerm(lager: Historikklager, idag: LocalDate, medTrafikk: Boolean, onTilbake: () -> Unit) {
    BackHandler(onBack = onTilbake)
    val historikk = lager.historikk
    val resultater = remember(historikk) { Kategori.entries.map { it to historikk.resultat(it) }.filter { it.second.antall > 0 } }
    val repetisjoner = remember(historikk, medTrafikk) { historikk.repetisjoner(medTrafikk) }
    val brett = historikk.hendelser.count { it is Hendelse.Sudokulost }
    val ovelser = historikk.hendelser.count { it is Hendelse.Ovelsesvar && it.gjort }

    Menyside {
        Sidetopp("Statistikk", onTilbake)
        if (resultater.isEmpty() && brett == 0 && ovelser == 0) {
            Text("Her ser du hva du har løst. Ta dagens økt eller en runde først.", style = MaterialTheme.typography.bodyLarge)
        }
        for ((kategori, resultat) in resultater) Kategoriresultat(kategori, historikk.nivaa(kategori).nummer, resultat)
        if (brett > 0 || ovelser > 0) Boks(MaterialTheme.colorScheme.surface) {
            if (brett > 0) Tall("Sudokubrett løst", brett)
            if (ovelser > 0) Tall("Øvelser gjort", ovelser)
        }
        if (repetisjoner.isNotEmpty()) {
            Text("Dette bør du øve på", Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(
                "Oppgaver du har bommet på, kommer tilbake i dagens økt til du klarer dem to ganger på rad uten hjelp.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Boks(MaterialTheme.colorScheme.surface) {
                for ((type, neste) in repetisjoner) Column(Modifier.semantics(mergeDescendants = true) {}) {
                    val naar = if (type.nivaa > historikk.nivaa(type.kategori)) "når du er på nivå ${type.nivaa.nummer}" else neste.fra(idag)
                    Text(type.navn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text("${type.kategori.navn}, kommer $naar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        GjortOgIgjen(historikk)
        TaVarePaaFremgangen(lager, idag)
    }
}

@Composable
private fun Kategoriresultat(kategori: Kategori, nivaa: Int, resultat: Resultat) {
    Boks(MaterialTheme.colorScheme.surface, Modifier.semantics(mergeDescendants = true) {}) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${kategori.navn}, nivå $nivaa", Modifier.padding(end = 12.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("${resultat.prosent}\u00A0% riktig", style = MaterialTheme.typography.titleMedium)
        }
        val farger = MaterialTheme.colorScheme
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).clearAndSetSemantics {}) {
            for ((antall, farge) in listOf(resultat.riktig to farger.tertiary, resultat.medHjelp to farger.secondary, resultat.galt to farger.error)) {
                if (antall > 0) Box(Modifier.weight(antall.toFloat()).fillMaxHeight().background(farge))
            }
        }
        Text(
            "${resultat.antall} besvart: ${resultat.riktig} riktig, ${resultat.medHjelp} riktig med hjelp og ${resultat.galt} galt",
            style = MaterialTheme.typography.bodyMedium,
            color = farger.onSurfaceVariant,
        )
    }
}

/** Hvor mange ulike oppgaver eleven har løst, og hvor mange som er igjen der det finnes et svar på det. */
@Composable
private fun GjortOgIgjen(historikk: Historikk) {
    val telling = remember(historikk) { historikk.telling() }
    val ulike = telling.sumOf { it.lost }
    var visTyper by rememberSaveable { mutableStateOf(false) }
    val dempet = MaterialTheme.colorScheme.onSurfaceVariant
    Text("Gjort og igjen", Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
    Text(
        "Du har løst ${if (ulike == 1) "1 oppgave" else "$ulike ulike oppgaver"}. Noen lister har en slutt, og der ser du hva som er igjen. " +
            "Resten lager appen selv, med nye tall eller ord. Der finnes det hundrevis eller tusenvis, så vi teller ikke ned.",
        style = MaterialTheme.typography.bodyMedium,
        color = dempet,
    )
    Boks(MaterialTheme.colorScheme.surface) {
        for ((kategori, typer) in telling.groupBy { it.type.kategori }) {
            val (faste, endelose) = typer.partition { it.igjen != null }
            val lost = faste.sumOf { it.lost }
            val igjen = faste.sumOf { it.igjen ?: 0 }
            val laget = endelose.sumOf { it.lost }
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (faste.isEmpty()) {
                    // Huskeoppgavene henter tallene fra resten av økta, så der er det ingen liste å bli ferdig med.
                    Radtekst(kategori.navn, "$laget løst", FontWeight.SemiBold)
                } else {
                    Radtekst(kategori.navn, "$lost av ${lost + igjen}", FontWeight.SemiBold)
                    LinearProgressIndicator(
                        progress = { lost / (lost + igjen).toFloat() },
                        Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                    Text(
                        (if (igjen == 0) "Tomt. Nå får du de samme om igjen." else "$igjen igjen.") +
                            if (laget == 0) "" else " I tillegg har du løst $laget av dem appen lager selv.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = dempet,
                    )
                }
            }
            if (visTyper) Column(Modifier.padding(start = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((type, antall) in typer) Radtekst(type.navn, type.antallUlike?.let { "$antall av $it" } ?: "$antall løst")
            }
        }
        TextButton({ visTyper = !visTyper }) { Text(if (visTyper) "Skjul oppgavetypene" else "Vis alle oppgavetypene") }
    }
}

/** Med stor skrift går tallet ned på egen linje. */
@Composable
private fun Radtekst(tekst: String, antall: String, tykkelse: FontWeight? = null) {
    FlowRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.SpaceBetween) {
        val stil = if (tykkelse == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
        Text(tekst, Modifier.padding(end = 12.dp), style = stil, fontWeight = tykkelse)
        Text(antall, style = stil)
    }
}

@Composable
private fun Tall(tekst: String, antall: Int) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(tekst, style = MaterialTheme.typography.bodyLarge)
        Text("$antall", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
