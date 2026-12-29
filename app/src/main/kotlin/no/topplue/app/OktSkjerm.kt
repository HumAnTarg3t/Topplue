package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import no.topplue.oppgaver.Historikk
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.oktfordeling

/** Startsiden for dagens økt. Her ser eleven hva som kommer. Nivåene vises ikke før økta er ferdig, med mindre eleven vil endre dem. */
@Composable
fun OktSkjerm(
    historikk: Historikk,
    idag: LocalDate,
    medPause: Boolean,
    medTrafikk: Boolean,
    onStart: () -> Unit,
    onNivaa: (Kategori, Nivaa) -> Unit,
    onPause: (Boolean) -> Unit,
    onTrafikk: (Boolean) -> Unit,
    onTilbake: () -> Unit,
) {
    BackHandler(onBack = onTilbake)
    var endrer by rememberSaveable { mutableStateOf(false) }
    Menyside {
        Sidetopp("Dagens økt", onTilbake)
        Text(
            if (historikk.oktFerdig(idag)) "Du er ferdig for i dag. Du kan gjerne ta en økt til." else "Femten blandede oppgaver uten tidspress. Du kan få hint når du vil. Noen av svarene får du bruk for igjen senere i økta.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onStart, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Start") }
        Boks(MaterialTheme.colorScheme.surface) {
            val fordeling = oktfordeling(medTrafikk, historikk.antallOkter)
            for ((kategori, antall) in fordeling) {
                Column(Modifier.fillMaxWidth()) {
                    // Med stor skrift går antallet ned på egen linje.
                    FlowRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(kategori.navn, Modifier.padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(if (antall == 1) "1 oppgave" else "$antall oppgaver", style = MaterialTheme.typography.bodyLarge)
                    }
                    if (endrer) Nivaavalg(kategori, historikk.nivaa(kategori)) { onNivaa(kategori, it) }
                }
            }
            val neste = oktfordeling(medTrafikk, historikk.antallOkter + 1).keys - fordeling.keys
            Text("${neste.joinToString(" og ") { it.navn }} kommer i neste økt. Nivåene ser du når økta er ferdig.", style = MaterialTheme.typography.bodyMedium)
            TextButton({ endrer = !endrer }) { Text(if (endrer) "Ferdig med å endre" else "Endre nivå") }
        }
        Boks(MaterialTheme.colorScheme.surface) {
            Bryter("Øvelse som pause", "En kort øvelse midt i økta. Hvilken det blir, ser du når den kommer.", medPause, onPause)
            Bryter("Trafikkregler", "For deg som kjører eller skal ta førerkort. Tar plassen til én oppgave i matte.", medTrafikk, onTrafikk)
        }
    }
}

@Composable
private fun Bryter(tittel: String, tekst: String, paa: Boolean, onEndre: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(paa, role = Role.Switch, onValueChange = onEndre),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(tittel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        Text(tekst, style = MaterialTheme.typography.bodyMedium)
    }
    Switch(paa, onCheckedChange = null)
}

@Composable
private fun Nivaavalg(kategori: Kategori, valgt: Nivaa, onVelg: (Nivaa) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        for (nivaa in Nivaa.entries) SegmentedButton(
            selected = nivaa == valgt,
            onClick = { onVelg(nivaa) },
            shape = SegmentedButtonDefaults.itemShape(nivaa.ordinal, Nivaa.entries.size),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            modifier = Modifier.semantics { contentDescription = "${kategori.navn}, nivå ${nivaa.nummer}" },
        ) { Text("${nivaa.nummer}") }
    }
}
