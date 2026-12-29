package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import no.topplue.oppgaver.Kategori
import no.topplue.oppgaver.Kildegruppe
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Nivaa

@Composable
fun HjemSkjerm(
    /** Snittet av nivåene, som «1,4». */
    snittnivaa: String,
    oktFerdig: Boolean,
    onOkt: () -> Unit,
    onVelg: (Kategori) -> Unit,
    onSudoku: () -> Unit,
    onBevegelse: () -> Unit,
    onStatistikk: () -> Unit,
    onPrestasjoner: () -> Unit,
    onOmAppen: () -> Unit,
    nyeMerker: List<Merke>,
    onNysgjerrig: () -> Unit,
    lagringFeilet: Boolean,
    versjon: Versjonssjekk,
    lue: Lue,
    onLue: (Lue) -> Unit,
    onLueoppgave: () -> Unit,
) = Menyside {
    var trykk by remember { mutableIntStateOf(0) }
    FlowRow(
        // Lua faller foran det som står under. Med stor skrift går nivået ned på egen linje.
        Modifier.fillMaxWidth().zIndex(1f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(
                lue, trykk,
                onTrykk = {
                    if (trykk < TRYKK_LUA_TAALER && lue == Lue.PAA && ++trykk == TRYKK_LUA_TAALER) {
                        onLue(Lue.FALLER)
                        onNysgjerrig()
                    }
                },
                onLue,
            )
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )
        }
        Snittnivaa(snittnivaa)
    }
    Lueboble(lue, onLueoppgave)
    if (trykk >= TRYKK_LUA_TAALER || lue == Lue.KOMMER_TILBAKE) NyeMerker(nyeMerker)
    if (lagringFeilet) IkkeLagret()
    versjon.nyVersjon?.let { NyVersjon(it, versjon.installert) }
    Menyknapp("Dagens økt", if (oktFerdig) "Ferdig for i dag. Du kan gjerne ta en til." else "Femten blandede oppgaver på ditt nivå", onOkt, framhevet = true)
    Text(
        "Hva vil du øve på?",
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.padding(top = 16.dp).semantics { heading() },
    )
    Kategori.entries.filterNot { it.bareIOkta }.forEach { Menyknapp(it.navn, it.beskrivelse, { onVelg(it) }) }
    Menyknapp("Sudoku", "Brett i tre størrelser", onSudoku)
    Menyknapp("Bevegelse", "Fem korte øvelser uten utstyr", onBevegelse)
    Menyknapp("Statistikk", "Hva du har løst, og hva du bør øve på", onStatistikk)
    Menyknapp("Prestasjoner", "Merker du har fått, og merker du kan få", onPrestasjoner)
    Menyknapp("Om appen", "Kildene våre, så du kan sjekke oss", onOmAppen)
}

@Composable
private fun Snittnivaa(snitt: String) = Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.primaryContainer,
    modifier = Modifier.clearAndSetSemantics { contentDescription = "Du er på nivå $snitt i snitt" },
) {
    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Nivå $snitt", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("i snitt", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun NivaaSkjerm(
    navn: String,
    ingress: String,
    innhold: (Nivaa) -> String,
    onStart: (Nivaa) -> Unit,
    onTilbake: () -> Unit,
    merknad: String? = null,
    /** Nivået appen foreslår, når den vet nok. */
    forslag: Nivaa? = null,
    lesMer: Kildegruppe? = null,
) {
    BackHandler(onBack = onTilbake)
    Menyside {
        Sidetopp(navn, onTilbake)
        Text(
            ingress,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Nivaa.entries.forEach { Menyknapp("Nivå ${it.nummer}", innhold(it) + if (it == forslag) ".\nPasser for deg nå" else "", { onStart(it) }) }
        merknad?.let { Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp)) }
        lesMer?.let { Kildeboks(it.navn, it.kilder) }
    }
}

/** Tilbakeknapp og overskrift. */
@Composable
fun Sidetopp(navn: String, onTilbake: () -> Unit) {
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
}

@Composable
fun Menyside(innhold: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.rullendeSide(), verticalArrangement = Arrangement.spacedBy(12.dp), content = innhold)
}

/** Innholdet ruller under knappene nederst på telefonen, men ikke oppå klokka og batteriet. */
@Composable
fun Modifier.rullendeSide(): Modifier = fillMaxSize()
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    .verticalScroll(rememberScrollState())
    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
    .padding(24.dp)

@Composable
private fun Menyknapp(tittel: String, tekst: String, onClick: () -> Unit, framhevet: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (framhevet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).semantics { role = Role.Button },
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(tittel, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(tekst, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
