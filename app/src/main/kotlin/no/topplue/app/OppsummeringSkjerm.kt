package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Nivaa
import no.topplue.oppgaver.Nivaaendring
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Utfall
import no.topplue.oppgaver.engelskeDeler
import no.topplue.oppgaver.medSvar
import no.topplue.oppgaver.oktkategorier
import no.topplue.oppgaver.sluttkommentar

@Composable
fun OppsummeringSkjerm(
    runde: Runde,
    nyeMerker: List<Merke>,
    nivaaendringer: List<Nivaaendring>,
    antallSvar: Int,
    medTrafikk: Boolean,
    lagringFeilet: Boolean,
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
        if (lagringFeilet) IkkeLagret()
        // Eleven ser ikke nivåene før økta, så her står alle. I en vanlig runde er nivået valgt og kjent, og da holder det å si fra når det endres.
        val nivaaer = nivaaendringer.filter { runde.kategori == null || it.foer != it.naa }
        if (nivaaer.isNotEmpty()) Nivaaene(nivaaer, etterOkta = runde.kategori == null)
        NyeMerker(nyeMerker)
        if (gale.isNotEmpty()) {
            Text(
                "Disse kan du øve mer på",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Boks(MaterialTheme.colorScheme.surface) {
                for (oppgave in gale) {
                    (oppgave.bilde ?: oppgave.valgbilder[oppgave.svar])?.let { Bildevisning(it, hoyde = 130.dp) }
                    CompositionLocalProvider(LocalEngelskeDeler provides oppgave::engelskeDeler) { LinjeMedForklaring(oppgave.medSvar()) }
                }
            }
            if (runde.kategori == null || runde.kategori in oktkategorier(medTrafikk)) {
                Text("Slike oppgaver kommer tilbake i dagens økt.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val neste = nivaaendringer.firstOrNull { it.kategori == runde.kategori }?.naa ?: runde.nivaa
        if (neste == null) {
            Button(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
        } else {
            Button({ onNyRunde(neste) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Ny runde på nivå ${neste.nummer}") }
            OutlinedButton(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
        }
    }
}

/** Om eleven gikk opp, gikk ned eller står på samme nivå. */
@Composable
private fun Nivaaene(nivaaer: List<Nivaaendring>, etterOkta: Boolean) = Boks(MaterialTheme.colorScheme.primaryContainer) {
    val opp = nivaaer.count { it.naa > it.foer }
    Text(
        when {
            !etterOkta -> "Nytt nivå neste gang"
            opp == 0 -> "Nivåene dine"
            opp == 1 -> "Du gikk opp i én kategori"
            else -> "Du gikk opp i $opp kategorier"
        },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.semantics { heading() },
    )
    for ((kategori, foer, naa) in nivaaer) {
        // Med stor skrift går nivået ned på egen linje.
        FlowRow(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(kategori.navn, Modifier.padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
            Text(
                when {
                    naa > foer -> "Opp til nivå ${naa.nummer}"
                    naa < foer -> "Ned til nivå ${naa.nummer}"
                    else -> "Fortsatt nivå ${naa.nummer}"
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (naa == foer) FontWeight.Normal else FontWeight.Bold,
            )
        }
    }
    if (etterOkta) Text("Du går opp når fire av de fem siste svarene i en kategori er riktige uten hjelp.", style = MaterialTheme.typography.bodyMedium)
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
