package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.Nivaa

@Composable
fun HjemSkjerm(onVelg: (Kategori) -> Unit, onSudoku: () -> Unit, onBevegelse: () -> Unit) = Menyside {
    Text(
        "Topplue",
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
    )
    Text(
        "Hva vil du øve på?",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(top = 16.dp).semantics { heading() },
    )
    Kategori.entries.forEach { Menyknapp(it.navn, it.beskrivelse) { onVelg(it) } }
    Menyknapp("Sudoku", "Brett i tre størrelser", onSudoku)
    Menyknapp("Bevegelse", "Fem korte øvelser uten utstyr", onBevegelse)
}

@Composable
fun NivaaSkjerm(
    navn: String,
    ingress: String,
    innhold: (Nivaa) -> String,
    onStart: (Nivaa) -> Unit,
    onTilbake: () -> Unit,
    merknad: String? = null,
) {
    BackHandler(onBack = onTilbake)
    Menyside {
        // Flyttes ut så pilen, og ikke trykkflaten rundt, står på linje med teksten.
        IconButton(onTilbake, Modifier.offset(x = (-12).dp)) {
            Icon(painterResource(R.drawable.ic_tilbake), contentDescription = "Tilbake til forsiden")
        }
        Text(
            navn,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            ingress,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Nivaa.entries.forEach { Menyknapp("Nivå ${it.nummer}", innhold(it)) { onStart(it) } }
        merknad?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
fun Menyside(innhold: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = innhold,
    )
}

@Composable
private fun Menyknapp(tittel: String, tekst: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(tittel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(tekst, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
