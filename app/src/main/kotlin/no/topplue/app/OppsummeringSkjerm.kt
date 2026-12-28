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
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Utfall
import no.topplue.oppgaver.medSvar

@Composable
fun OppsummeringSkjerm(runde: Runde, onNyRunde: () -> Unit, onHjem: () -> Unit) {
    BackHandler(onBack = onHjem)
    val antall = runde.utfall.groupingBy { it }.eachCount()
    val gale = runde.oppgaver.zip(runde.utfall).filter { it.second == Utfall.GALT }.map { it.first }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "${runde.oppgaver.size - gale.size} av ${runde.oppgaver.size} riktige",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text("${runde.kategori.navn}, nivå ${runde.nivaa.nummer}", style = MaterialTheme.typography.titleMedium)
        Fremdrift(runde.utfall, runde.oppgaver.size)
        Boks(MaterialTheme.colorScheme.surface) {
            Rad("Riktig uten hjelp", antall[Utfall.RIKTIG])
            Rad("Riktig med hjelp", antall[Utfall.RIKTIG_MED_HJELP])
            Rad("Galt", antall[Utfall.GALT])
        }
        if (gale.isNotEmpty()) {
            Text(
                "Disse kan du øve mer på",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Boks(MaterialTheme.colorScheme.surface) {
                gale.forEach { LinjeMedForklaring(it.medSvar()) }
            }
        }
        Button(onNyRunde, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Ny runde på nivå ${runde.nivaa.nummer}") }
        OutlinedButton(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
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
