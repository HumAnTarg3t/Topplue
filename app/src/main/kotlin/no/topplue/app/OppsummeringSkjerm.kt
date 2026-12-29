package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Hendelse
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Utfall
import no.topplue.oppgaver.engelskeDeler
import no.topplue.oppgaver.medSvar
import no.topplue.oppgaver.oktfordeling
import no.topplue.oppgaver.sluttkommentar

@Composable
fun OppsummeringSkjerm(
    runde: Runde,
    nyeMerker: List<Merke>,
    nyeNivaaer: List<Hendelse.NyttNivaa>,
    antallSvar: Int,
    medTrafikk: Boolean,
    onNyRunde: (Nivaa) -> Unit,
    onHjem: () -> Unit,
) {
    BackHandler(onBack = onHjem)
    val antall = runde.utfall.groupingBy { it }.eachCount()
    val gale = runde.oppgaver.zip(runde.utfall).filter { it.second == Utfall.GALT }.map { it.first }

    Column(
        Modifier.rullendeSide(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "${runde.oppgaver.size - gale.size} av ${runde.oppgaver.size} riktige",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(runde.kategori?.let { "${it.navn}, nivå ${runde.nivaa?.nummer}" } ?: "Dagens økt", style = MaterialTheme.typography.titleMedium)
        Fremdrift(runde.utfall, runde.oppgaver.size)
        Text(runde.sluttkommentar(antallSvar), style = MaterialTheme.typography.bodyLarge)
        Boks(MaterialTheme.colorScheme.surface) {
            Rad("Riktig uten hjelp", antall[Utfall.RIKTIG])
            Rad("Riktig med hjelp", antall[Utfall.RIKTIG_MED_HJELP])
            Rad("Galt", antall[Utfall.GALT])
        }
        NyeMerker(nyeMerker)
        if (nyeNivaaer.isNotEmpty()) Boks(MaterialTheme.colorScheme.primaryContainer) {
            Text("Nytt nivå neste gang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            for (ny in nyeNivaaer) Text("${ny.kategori.navn}: nivå ${ny.nivaa.nummer}", style = MaterialTheme.typography.bodyLarge)
        }
        if (gale.isNotEmpty()) {
            Text(
                "Disse kan du øve mer på",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Boks(MaterialTheme.colorScheme.surface) {
                for (oppgave in gale) {
                    oppgave.bilde?.let { Bildevisning(it, hoyde = 130.dp) }
                    CompositionLocalProvider(LocalEngelskeDeler provides oppgave::engelskeDeler) { LinjeMedForklaring(oppgave.medSvar()) }
                }
            }
            if (runde.kategori == null || runde.kategori in oktfordeling(medTrafikk)) {
                Text("Slike oppgaver kommer tilbake i dagens økt.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val neste = nyeNivaaer.firstOrNull { it.kategori == runde.kategori }?.nivaa ?: runde.nivaa
        if (neste == null) {
            Button(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
        } else {
            Button({ onNyRunde(neste) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Ny runde på nivå ${neste.nummer}") }
            OutlinedButton(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
        }
    }
}

@Composable
private fun Rad(tekst: String, antall: Int?) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(tekst, style = MaterialTheme.typography.bodyLarge)
        Text("${antall ?: 0}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}
