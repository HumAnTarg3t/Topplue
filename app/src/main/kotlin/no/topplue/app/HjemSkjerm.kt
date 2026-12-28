package no.topplue.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Nivaa

private val innhold = mapOf(
    Nivaa.EN to "Pluss og minus til 100, og gangetabellen",
    Nivaa.TO to "Tresifrede tall, større gangestykker og deling",
    Nivaa.TRE to "Desimaltall, tall nær 100 og deler av tall",
)

@Composable
fun HjemSkjerm(onStart: (Nivaa) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Topplue",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            "Hoderegning",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp).semantics { heading() },
        )
        Text(
            "Ti oppgaver uten tidspress. Du kan få hint når du vil.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Nivaa.entries.forEach { nivaa -> NivaaKnapp(nivaa) { onStart(nivaa) } }
    }
}

@Composable
private fun NivaaKnapp(nivaa: Nivaa, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("Nivå ${nivaa.nummer}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(innhold.getValue(nivaa), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
