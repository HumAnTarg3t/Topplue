package no.topplue.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import no.topplue.oppgaver.Oppgave
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Tips
import no.topplue.oppgaver.eksempel

/** Forklarer hva oppgaven handler om, og løser en som ligner. Ligger over oppgaven, så eleven kommer tilbake til det som er skrevet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TipsArk(tips: Tips, oppgave: Oppgave, onLukk: () -> Unit) {
    val ark = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val bakgrunn = rememberCoroutineScope()
    var nr by rememberSaveable { mutableIntStateOf(0) }
    val eksempel = remember(oppgave, nr) { oppgave.eksempel(nr) }
    // Samme bakgrunn som resten av appen, så boksene ser like ut her.
    ModalBottomSheet(onLukk, sheetState = ark, containerColor = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tips.tittel, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            tips.forklaring.forEach { MatteTekst(it, MaterialTheme.typography.bodyLarge) }
            // Med stor skrift går knappen ned på egen linje.
            FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                Text("Et eksempel", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton({ nr++ }) { Text("Nytt eksempel") }
            }
            Eksempel(eksempel)
            Button({ bakgrunn.launch { ark.hide() }.invokeOnCompletion { onLukk() } }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Tilbake til oppgaven") }
        }
    }
}

@Composable
private fun Eksempel(oppgave: Oppgave) {
    val stil = MaterialTheme.typography
    oppgave.instruks?.let { MatteTekst(it, stil.titleMedium) }
    Regnestykke(oppgave.sporsmal, stil.titleLarge)
    oppgave.bilde?.let { Bildevisning(it) }
    val valg = (oppgave.form as? Svarform.Valg)?.alternativer.orEmpty()
    if (valg.isNotEmpty() && oppgave.valgbilder.isEmpty()) {
        MatteTekst(valg.joinToString("\n") { "• $it" }, stil.bodyLarge)
    }
    Utregning(oppgave.losning, oppgave.sjekk)
    Boks(MaterialTheme.colorScheme.tertiaryContainer) {
        MatteTekst("Svar: ${oppgave.vis(oppgave.svar)}", stil.titleMedium.copy(fontWeight = FontWeight.SemiBold))
        oppgave.valgbilder[oppgave.svar]?.let { Bildevisning(it, hoyde = 130.dp) }
    }
}
