package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.ANTALL_HINT
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Vurdering
import no.topplue.oppgaver.norsk

@Composable
fun OppgaveSkjerm(
    runde: Runde,
    inndata: String,
    onTast: (Char) -> Unit,
    onSlett: () -> Unit,
    onHint: () -> Unit,
    onSjekk: () -> Unit,
    onNeste: () -> Unit,
    onAvslutt: () -> Unit,
) {
    var visAvslutt by rememberSaveable { mutableStateOf(false) }
    BackHandler { visAvslutt = true }
    if (visAvslutt) AvsluttDialog(onAvslutt = onAvslutt, onFortsett = { visAvslutt = false })

    val kontroller = @Composable { modifier: Modifier ->
        if (runde.besvart) {
            Button(onNeste, modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (runde.utfall.size == runde.oppgaver.size) "Se resultatet" else "Neste oppgave")
            }
        } else {
            Svarkontroller(runde.antallHint, inndata, onTast, onSlett, onHint, onSjekk, modifier)
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { visAvslutt = true }) {
                Icon(painterResource(R.drawable.ic_lukk), contentDescription = "Avslutt runden")
            }
            Text("Oppgave ${runde.indeks + 1} av ${runde.oppgaver.size}", style = MaterialTheme.typography.titleMedium)
        }
        Fremdrift(runde.utfall, runde.oppgaver.size, Modifier.padding(vertical = 8.dp))
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Innhold(runde, inndata, Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { kontroller(Modifier) }
                }
            } else {
                Column {
                    Innhold(runde, inndata, Modifier.weight(1f).fillMaxWidth())
                    kontroller(Modifier.padding(top = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun Innhold(runde: Runde, inndata: String, modifier: Modifier) {
    val rulling = rememberScrollState()
    LaunchedEffect(runde.indeks, runde.besvart) { rulling.scrollTo(0) }
    LaunchedEffect(runde.antallHint, rulling.maxValue) {
        if (runde.antallHint in 1 until ANTALL_HINT && !runde.besvart) rulling.animateScrollTo(rulling.maxValue)
    }
    Column(modifier.verticalScroll(rulling), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Regnestykke(
            runde.oppgave.sporsmal,
            MaterialTheme.typography.displayMedium.copy(textAlign = TextAlign.Center),
            Modifier.fillMaxWidth().padding(top = 16.dp),
        )
        if (runde.besvart) Tilbakemelding(runde, inndata) else SvarOgHint(runde, inndata)
    }
}

@Composable
private fun SvarOgHint(runde: Runde, inndata: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = if (inndata.isEmpty()) "Svaret ditt er tomt" else "Svaret ditt: $inndata"
        },
    ) {
        Text(
            inndata.ifEmpty { "Skriv svaret" },
            style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
            color = if (inndata.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    }
    if (runde.vurdering == Vurdering.IkkeEtTall) {
        Text(
            "Skriv ferdig tallet før du sjekker svaret.",
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    val losning = runde.oppgave.losning
    if (runde.antallHint >= 1) Hint(1, losning.hint1)
    if (runde.antallHint >= 2) Hint(2, losning.hint2)
    if (runde.antallHint >= 3) Utregning(losning, sjekk = null)
}

@Composable
private fun Hint(nummer: Int, tekst: String) {
    Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text("Hint $nummer", style = MaterialTheme.typography.labelLarge)
        Text(tekst, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Tilbakemelding(runde: Runde, inndata: String) {
    val oppgave = runde.oppgave
    val galt = runde.vurdering as? Vurdering.Galt
    var visUtregning by rememberSaveable(runde.indeks) { mutableStateOf(galt != null) }
    var visAndre by rememberSaveable(runde.indeks) { mutableStateOf(false) }

    Boks(
        if (galt == null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            if (galt == null) "Riktig! Svaret er ${oppgave.svar.norsk()}." else "Ikke helt. Riktig svar er ${oppgave.svar.norsk()}.",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        if (galt != null) {
            Text("Du svarte $inndata.", style = MaterialTheme.typography.bodyLarge)
            galt.forklaring?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
    }
    if (visUtregning) {
        Utregning(oppgave.losning, oppgave.sjekk)
        if (visAndre) {
            oppgave.andreMaater.forEach { Utregning(it, sjekk = null) }
        } else if (oppgave.andreMaater.isNotEmpty()) {
            TextButton({ visAndre = true }) { Text("Vis en annen måte") }
        }
    } else {
        TextButton({ visUtregning = true }) { Text("Vis utregningen") }
    }
}

@Composable
private fun Svarkontroller(
    antallHint: Int,
    inndata: String,
    onTast: (Char) -> Unit,
    onSlett: () -> Unit,
    onHint: () -> Unit,
    onSjekk: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onHint, Modifier.weight(1f).heightIn(min = 56.dp), enabled = antallHint < ANTALL_HINT) {
                Text(
                    when (antallHint) {
                        0 -> "Hint"
                        1 -> "Neste hint"
                        2 -> "Vis løsningen"
                        else -> "Ingen flere hint"
                    },
                    textAlign = TextAlign.Center,
                )
            }
            Button(onSjekk, Modifier.weight(1f).heightIn(min = 56.dp), enabled = inndata.isNotEmpty()) { Text("Sjekk svaret") }
        }
        for (rad in listOf("123", "456", "789")) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (tegn in rad) Tast({ onTast(tegn) }, Modifier.weight(1f)) { TastTekst(tegn.toString()) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tast({ onTast(',') }, Modifier.weight(1f).semantics { contentDescription = "Komma" }) { TastTekst(",") }
            Tast({ onTast('0') }, Modifier.weight(1f)) { TastTekst("0") }
            Tast(onSlett, Modifier.weight(1f)) { Icon(painterResource(R.drawable.ic_slett), contentDescription = "Slett siste tegn") }
        }
    }
}

@Composable
private fun Tast(onClick: () -> Unit, modifier: Modifier, innhold: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { innhold() }
    }
}

@Composable
private fun TastTekst(tekst: String) = Text(tekst, style = MaterialTheme.typography.headlineSmall)

@Composable
private fun AvsluttDialog(onAvslutt: () -> Unit, onFortsett: () -> Unit) {
    AlertDialog(
        onDismissRequest = onFortsett,
        title = { Text("Avslutte runden?") },
        text = { Text("Svarene i denne runden blir ikke lagret.") },
        confirmButton = { TextButton(onAvslutt) { Text("Avslutt") } },
        dismissButton = { TextButton(onFortsett) { Text("Fortsett") } },
    )
}
