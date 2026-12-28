package no.topplue.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Linje
import no.topplue.oppgaver.Losning
import no.topplue.oppgaver.Utfall

/** Skjermlesere hopper ofte over regnetegn og piler, så vi skriver dem ut som ord. */
fun opplest(regning: String): String = regning
    .replace(" · ", " ganger ")
    .replace(" : ", " delt på ")
    .replace(" − ", " minus ")
    .replace(" + ", " pluss ")
    .replace(" = ", " er lik ")
    .replace(" → ", ", så ")
    .replace(", ?", ", og så?")
    .replace("___", "tom plass")

@Composable
fun Regnestykke(tekst: String, stil: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = tekst,
        style = stil.copy(fontFeatureSettings = "tnum", fontWeight = FontWeight.SemiBold),
        modifier = modifier.semantics { contentDescription = opplest(tekst) },
    )
}

@Composable
fun Boks(farge: Color, modifier: Modifier = Modifier, innhold: @Composable ColumnScope.() -> Unit) {
    Surface(color = farge, shape = RoundedCornerShape(16.dp), modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = innhold)
    }
}

@Composable
fun Utregning(losning: Losning, sjekk: Linje?, modifier: Modifier = Modifier) {
    Boks(MaterialTheme.colorScheme.surface, modifier) {
        Text(losning.navn, style = MaterialTheme.typography.titleMedium)
        losning.linjer.forEach { LinjeMedForklaring(it) }
        if (sjekk != null) LinjeMedForklaring(sjekk, Modifier.padding(top = 8.dp))
    }
}

@Composable
fun LinjeMedForklaring(linje: Linje, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Regnestykke(linje.regning, MaterialTheme.typography.titleLarge)
        linje.forklaring?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Én strek per oppgave, farget etter hvordan den gikk. */
@Composable
fun Fremdrift(utfall: List<Utfall>, antall: Int, modifier: Modifier = Modifier) {
    val farger = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(antall) { nr ->
            val farge = when (utfall.getOrNull(nr)) {
                Utfall.RIKTIG -> farger.tertiary
                Utfall.RIKTIG_MED_HINT -> farger.secondary
                Utfall.GALT -> farger.error
                null -> farger.outlineVariant
            }
            Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(farge))
        }
    }
}
