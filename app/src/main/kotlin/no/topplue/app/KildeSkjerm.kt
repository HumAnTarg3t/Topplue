package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.EGNE_VALG
import no.topplue.oppgaver.Kilde
import no.topplue.oppgaver.kildeliste

@Composable
fun OmAppenSkjerm(onTilbake: () -> Unit) {
    BackHandler(onBack = onTilbake)
    Menyside {
        Sidetopp("Om appen", onTilbake)
        Text("Ikke stol blindt på en app, heller ikke denne. Her er kildene våre, så du kan sjekke oss.", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Lenkene åpnes i nettleseren. De som har laget kildene, har ikke vært med på å lage appen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Boks(MaterialTheme.colorScheme.surface) {
            Bokstittel("Dette har vi bestemt selv")
            for (valg in EGNE_VALG) Text(valg, style = MaterialTheme.typography.bodyLarge)
        }
        for ((navn, kilder) in kildeliste) Kildeboks(navn, kilder)
    }
}

/** Lenker til sider der brukeren kan sjekke det appen sier. */
@Composable
fun Kildeboks(tittel: String, kilder: List<Kilde>) {
    val nettleser = LocalUriHandler.current
    var manglerNettleser by rememberSaveable(kilder) { mutableStateOf(false) }
    Boks(MaterialTheme.colorScheme.surface) {
        Bokstittel(tittel)
        for (kilde in kilder) Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "åpne i nettleseren", role = Role.Button) {
                    manglerNettleser = try {
                        nettleser.openUri(kilde.adresse)
                        false
                    } catch (_: IllegalArgumentException) {
                        true
                    }
                }
                .heightIn(min = 48.dp)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(kilde.navn, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline)
            // Skjermleseren leser navnet, og trenger ikke stave seg gjennom adressen.
            Text(
                kilde.lesbarAdresse,
                Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (manglerNettleser) Beskjed("Vi fant ingen nettleser. Skriv av adressen, og åpne den et annet sted.", MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun Bokstittel(tekst: String) = Text(tekst, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
