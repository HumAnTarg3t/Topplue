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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.ANTALL_HINT
import no.topplue.oppgaver.Figur
import no.topplue.oppgaver.Oppgave
import no.topplue.oppgaver.Runde
import no.topplue.oppgaver.Svarform
import no.topplue.oppgaver.Vurdering

@Composable
fun OppgaveSkjerm(
    runde: Runde,
    inndata: String,
    onTast: (Char) -> Unit,
    onSlett: () -> Unit,
    onVelg: (String) -> Unit,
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
            Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HintOgSjekk(runde.antallHint, kanSjekke(runde.oppgave.form, inndata), onHint, onSjekk)
                when (val form = runde.oppgave.form) {
                    Svarform.Tall -> Talltaster(onTast, onSlett)
                    is Svarform.Valg -> Alternativer(form.alternativer, valgt = inndata, onVelg)
                    is Svarform.Rekkefolge -> Ordvalg(form.ord, valgteOrd(inndata), onVelg)
                }
            }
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
        Sporsmal(runde.oppgave)
        if (runde.besvart) Tilbakemelding(runde, inndata) else SvarOgHint(runde, inndata)
    }
}

@Composable
private fun Sporsmal(oppgave: Oppgave) {
    val stil = MaterialTheme.typography
    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        oppgave.instruks?.let {
            Text(it, style = stil.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (oppgave.form == Svarform.Tall) {
            val stor = if (oppgave.sporsmal.length > 12) stil.headlineLarge else stil.displayMedium
            Regnestykke(oppgave.sporsmal, stor.copy(textAlign = TextAlign.Center), Modifier.fillMaxWidth())
        } else {
            Text(
                oppgave.sporsmal,
                style = stil.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SvarOgHint(runde: Runde, inndata: String) {
    val form = runde.oppgave.form
    // I flervalg vises valget på knappene.
    if (form !is Svarform.Valg) Svarfelt(inndata, form)
    if (runde.vurdering == Vurdering.Ufullstendig) {
        Text(
            "Skriv ferdig tallet før du sjekker svaret.",
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    val losning = runde.oppgave.losning
    if (runde.antallHint >= 1) Hint(1, losning.hint1)
    if (runde.antallHint >= 2) Hint(2, losning.hint2, losning.figur)
    if (runde.antallHint >= 3) Utregning(losning, sjekk = null)
}

@Composable
private fun Svarfelt(inndata: String, form: Svarform) {
    val erTall = form == Svarform.Tall
    val hoyde = with(LocalDensity.current) { MaterialTheme.typography.displaySmall.lineHeight.toDp() } + 16.dp
    val stil = if (erTall && inndata.isNotEmpty()) MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum") else MaterialTheme.typography.titleLarge
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            contentDescription = if (inndata.isEmpty()) "Svaret ditt er tomt" else "Svaret ditt: $inndata"
        },
    ) {
        Text(
            inndata.ifEmpty { if (erTall) "Skriv svaret" else "Trykk på ordene i riktig rekkefølge" },
            style = stil,
            color = if (inndata.isEmpty()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            // Feltet er like høyt med og uten svar, så skjermen ikke hopper når eleven begynner å skrive.
            modifier = Modifier.heightIn(min = hoyde).wrapContentHeight().padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Hint(nummer: Int, tekst: String, figur: Figur? = null) {
    Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text("Hint $nummer", style = MaterialTheme.typography.labelLarge)
        Text(tekst, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { contentDescription = opplest(tekst) })
        when (figur) {
            is Figur.Maanedssirkel -> Maanedssirkel(figur.start)
            is Figur.Alfabetutsnitt -> Alfabetutsnitt(figur)
            null -> Unit
        }
    }
}

@Composable
private fun Tilbakemelding(runde: Runde, inndata: String) {
    val oppgave = runde.oppgave
    val galt = runde.vurdering as? Vurdering.Galt
    val hva = if (oppgave.form is Svarform.Rekkefolge) "rekkefølge" else "svar"
    var visUtregning by rememberSaveable(runde.indeks) { mutableStateOf(galt != null) }
    var visAndre by rememberSaveable(runde.indeks) { mutableStateOf(false) }

    Boks(
        if (galt == null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
        Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            if (galt == null) "Riktig! ${if (hva == "svar") "Svaret" else "Rekkefølgen"} er ${oppgave.svar}." else "Ikke helt. Riktig $hva er ${oppgave.svar}.",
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
        TextButton({ visUtregning = true }) { Text(if (oppgave.form == Svarform.Tall) "Vis utregningen" else "Vis løsningen") }
    }
}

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
