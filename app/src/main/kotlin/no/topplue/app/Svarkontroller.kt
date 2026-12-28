package no.topplue.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.ANTALL_HINT
import no.topplue.oppgaver.Ekstratast
import no.topplue.oppgaver.MINUS
import no.topplue.oppgaver.Svarform

fun kanSjekke(form: Svarform, inndata: String): Boolean =
    if (form is Svarform.Rekkefolge) valgteOrd(inndata).size == form.ord.size else inndata.isNotEmpty()

@Composable
fun HintOgSjekk(antallHint: Int, kanSjekke: Boolean, onHint: () -> Unit, onSjekk: () -> Unit, maksHint: Int = ANTALL_HINT) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilledTonalButton(onHint, Modifier.weight(1f).heightIn(min = 56.dp), enabled = antallHint < maksHint) {
            Text(
                when {
                    antallHint >= maksHint -> "Ingen flere hint"
                    antallHint == 0 -> "Hint"
                    antallHint == 1 -> "Neste hint"
                    else -> "Vis løsningen"
                },
                textAlign = TextAlign.Center,
            )
        }
        Button(onSjekk, Modifier.weight(1f).heightIn(min = 56.dp), enabled = kanSjekke) { Text("Sjekk svaret", textAlign = TextAlign.Center) }
    }
}

/** Uten [ekstratast] er plassen til venstre for 0 tom. */
@Composable
fun Talltaster(ekstratast: Ekstratast?, onTast: (Char) -> Unit, onSlett: () -> Unit) {
    for (rad in listOf("123", "456", "789")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (tegn in rad) Tast({ onTast(tegn) }, Modifier.weight(1f)) { TastTekst(tegn.toString()) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ekstratast == null) {
            Spacer(Modifier.weight(1f))
        } else {
            val navn = when (ekstratast) {
                Ekstratast.KOMMA -> "Komma"
                Ekstratast.MINUS -> "Minus"
                Ekstratast.BROK -> "Brøkstrek"
            }
            Tast({ onTast(ekstratast.tegn) }, Modifier.weight(1f).medNavn(navn) { onTast(ekstratast.tegn) }) {
                if (ekstratast == Ekstratast.BROK) Broktast() else TastTekst("${ekstratast.tegn}")
            }
        }
        Tast({ onTast('0') }, Modifier.weight(1f)) { TastTekst("0") }
        Tast(onSlett, Modifier.weight(1f)) { Slettetast() }
    }
}

/** Tastene til å skrive en hel utregning. Tasten «=» gir en ny linje. */
@Composable
fun Regnetaster(onTast: (Char) -> Unit, onSlett: () -> Unit, onNyLinje: () -> Unit) {
    val luft = 8.dp
    val mellomrom = Arrangement.spacedBy(luft)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Fem like brede taster i bredden. «=» dekker to i bredden og to i høyden.
        val tast = Modifier.width((maxWidth - luft * 4) / 5)
        val siffer = @Composable { t: Char -> Tast({ onTast(t) }, tast) { TastTekst("$t") } }
        Column(verticalArrangement = mellomrom) {
            for ((sifre, tegn) in listOf("123" to "+$MINUS", "456" to "·:")) {
                Row(horizontalArrangement = mellomrom) {
                    for (t in sifre) siffer(t)
                    for (t in tegn) Tast({ onTast(t) }, tast.medNavn(tegnnavn.getValue(t)) { onTast(t) }) { TastTekst("$t") }
                }
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = mellomrom) {
                Column(verticalArrangement = mellomrom) {
                    Row(horizontalArrangement = mellomrom) { for (t in "789") siffer(t) }
                    Row(horizontalArrangement = mellomrom) {
                        Tast({ onTast('/') }, tast.medNavn("Brøkstrek") { onTast('/') }) { Broktast() }
                        siffer('0')
                        Tast(onSlett, tast) { Slettetast() }
                    }
                }
                Tast(onNyLinje, Modifier.weight(1f).fillMaxHeight().medNavn("Er lik, ny linje", onNyLinje)) {
                    TastTekst("=")
                    Text("ny linje", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private val tegnnavn = mapOf('+' to "Pluss", MINUS to "Minus", '·' to "Gange", ':' to "Dele")

/** Skjermlesere leser ofte ikke regnetegn, så tasten får et navn i ord. */
private fun Modifier.medNavn(navn: String, handling: () -> Unit) =
    clearAndSetSemantics { contentDescription = navn; role = Role.Button; onClick { handling(); true } }

@Composable
private fun Broktast() = MatteTekst("$TOM_PLASS/$TOM_PLASS", MaterialTheme.typography.titleSmall)

@Composable
private fun Slettetast() = Icon(painterResource(R.drawable.ic_slett), contentDescription = "Slett siste tegn")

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

/** Fire svar å velge mellom, i to kolonner når teksten ikke er for stor. */
@Composable
fun Alternativer(alternativer: List<String>, valgt: String, onVelg: (String) -> Unit) {
    val kolonner = if (LocalDensity.current.fontScale < 1.3f) 2 else 1
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (rad in alternativer.chunked(kolonner)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (alternativ in rad) {
                    Valgknapp(alternativ == valgt, { onVelg(alternativ) }, Modifier.weight(1f).semantics { role = Role.RadioButton }) {
                        MatteTekst(alternativ, MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center))
                    }
                }
            }
        }
    }
}

/** Ord som trykkes i rekkefølge. Et trykk til tar ordet bort igjen. */
@Composable
fun Ordvalg(ord: List<String>, valgte: List<String>, onVelg: (String) -> Unit) {
    for (o in ord) {
        val plass = valgte.indexOf(o) + 1
        val tilstand = if (plass == 0) "ikke valgt" else "nummer $plass"
        Valgknapp(plass > 0, { onVelg(o) }, Modifier.semantics { stateDescription = tilstand }) {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(o, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (plass > 0) {
                    Text(
                        "$plass",
                        Modifier.clearAndSetSemantics {},
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun Valgknapp(valgt: Boolean, onClick: () -> Unit, modifier: Modifier, innhold: @Composable () -> Unit) {
    val farger = MaterialTheme.colorScheme
    Surface(
        selected = valgt,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (valgt) farger.primaryContainer else farger.surfaceContainerHigh,
        border = if (valgt) BorderStroke(2.dp, farger.primary) else null,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        Column(
            Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { innhold() }
    }
}
