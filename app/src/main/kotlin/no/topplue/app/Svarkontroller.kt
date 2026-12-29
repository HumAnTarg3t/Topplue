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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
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
import no.topplue.oppgaver.Bilde
import no.topplue.oppgaver.Ekstratast
import no.topplue.oppgaver.Linjetaster
import no.topplue.oppgaver.MINUS
import no.topplue.oppgaver.Svarform

fun kanSjekke(form: Svarform, inndata: String): Boolean =
    if (form is Svarform.Rekkefolge) valgteOrd(inndata).size == form.ord.size else inndata.isNotEmpty()

@Composable
fun HintOgSjekk(antallHint: Int, kanSjekke: Boolean, onHint: () -> Unit, onSjekk: () -> Unit, maksHint: Int = ANTALL_HINT, sisteHint: String = "Vis løsningen") {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Hintknapp(antallHint, maksHint, sisteHint, onHint, Modifier.weight(1f))
        Button(onSjekk, Modifier.weight(1f).heightIn(min = knapphoyde), enabled = kanSjekke) { Text("Sjekk svaret", textAlign = TextAlign.Center) }
    }
}

@Composable
fun Hintknapp(antallHint: Int, maksHint: Int, sisteHint: String, onHint: () -> Unit, modifier: Modifier) {
    FilledTonalButton(onHint, modifier.heightIn(min = knapphoyde), enabled = antallHint < maksHint) {
        Text(
            when {
                antallHint >= maksHint -> "Ingen flere hint"
                antallHint == 0 -> "Hint"
                antallHint == 1 -> "Neste hint"
                else -> sisteHint
            },
            textAlign = TextAlign.Center,
        )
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

/** De engelske bokstavene. Vi bruker ikke telefonens eget tastatur, for det retter og foreslår ord. */
@Composable
fun Bokstavtaster(onTast: (Char) -> Unit, onSlett: () -> Unit) {
    for (rad in listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // Hver bokstav er like bred i alle radene, så radene med færre bokstaver får luft på sidene.
            if (rad.length == 9) Spacer(Modifier.weight(0.5f))
            for (tegn in rad) {
                Tast({ onTast(tegn) }, Modifier.weight(1f)) {
                    Text("$tegn", style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.titleLarge.fontSize))
                }
            }
            if (rad.length == 9) Spacer(Modifier.weight(0.5f))
            if (rad.length == 7) Tast(onSlett, Modifier.weight(3f)) { Slettetast() }
        }
    }
}

/**
 * Tastene til å skrive en hel utregning. På brøkark gir «=» en ny linje.
 * I likninger står likhetstegnet inni linja, så der er «ny linje» en egen tast.
 */
@Composable
fun Regnetaster(taster: Linjetaster, onTast: (Char) -> Unit, onSlett: () -> Unit, onNyLinje: () -> Unit) {
    val luft = 8.dp
    val mellomrom = Arrangement.spacedBy(luft)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Fem like brede taster i bredden.
        val bredde = (maxWidth - luft * 4) / 5
        val enkel = Modifier.width(bredde)
        val dobbel = Modifier.width(bredde * 2 + luft)
        val siffer = @Composable { t: Char -> Tast({ onTast(t) }, enkel) { TastTekst("$t") } }
        val tegn = @Composable { t: Char, bred: Modifier -> Tast({ onTast(t) }, bred.medNavn(tegnnavn.getValue(t)) { onTast(t) }) { TastTekst("$t") } }
        val nederst = @Composable {
            Tast({ onTast('/') }, enkel.medNavn("Brøkstrek") { onTast('/') }) { Broktast() }
            siffer('0')
            Tast(onSlett, enkel) { Slettetast() }
        }
        Column(verticalArrangement = mellomrom) {
            for ((sifre, regnetegn) in listOf("123" to "+$MINUS", "456" to "·:")) {
                Row(horizontalArrangement = mellomrom) {
                    for (t in sifre) siffer(t)
                    for (t in regnetegn) tegn(t, enkel)
                }
            }
            if (taster == Linjetaster.BROK) {
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = mellomrom) {
                    Column(verticalArrangement = mellomrom) {
                        Row(horizontalArrangement = mellomrom) { for (t in "789") siffer(t) }
                        Row(horizontalArrangement = mellomrom) { nederst() }
                    }
                    Tast(onNyLinje, dobbel.fillMaxHeight().medNavn("Er lik, ny linje", onNyLinje)) {
                        TastTekst("=")
                        NyLinje()
                    }
                }
            } else {
                Row(horizontalArrangement = mellomrom) {
                    for (t in "789") siffer(t)
                    when (taster) {
                        Linjetaster.ULIKHET -> for (t in "<>") tegn(t, enkel)
                        Linjetaster.GAMMEL_PRIS -> for (t in ",=") tegn(t, enkel)
                        else -> tegn('=', dobbel)
                    }
                }
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = mellomrom) {
                    nederst()
                    tegn('x', enkel)
                    Tast(onNyLinje, enkel.fillMaxHeight().medNavn("Ny linje", onNyLinje)) { NyLinje() }
                }
            }
        }
    }
}

@Composable
private fun NyLinje() = Text("ny linje", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)

private val tegnnavn = mapOf(
    '+' to "Pluss", MINUS to "Minus", '·' to "Gange", ':' to "Dele",
    '=' to "Er lik", '<' to "Er mindre enn", '>' to "Er større enn", ',' to "Komma", 'x' to "x",
)

/** Skjermlesere leser ofte ikke regnetegn, så tasten får et navn i ord. */
private fun Modifier.medNavn(navn: String, handling: () -> Unit) =
    clearAndSetSemantics { contentDescription = navn; role = Role.Button; onClick { handling(); true } }

@Composable
private fun Broktast() = MatteTekst("$TOM_PLASS/$TOM_PLASS", MaterialTheme.typography.titleSmall)

@Composable
fun Slettetast(navn: String = "Slett siste tegn") = Icon(painterResource(R.drawable.ic_slett), contentDescription = navn)

/** Når telefonen ligger, er knappene og tastene så lave som de kan være, så alle radene får plass. */
val LocalLaveTaster = compositionLocalOf { false }

/** Mindre enn dette er vanskelig å treffe. */
val LAV_TAST = 48.dp

private val knapphoyde @Composable get() = if (LocalLaveTaster.current) LAV_TAST else 56.dp

@Composable
fun Tast(onClick: () -> Unit, modifier: Modifier, innhold: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.heightIn(min = if (LocalLaveTaster.current) LAV_TAST else 52.dp).semantics { role = Role.Button },
    ) {
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { innhold() }
    }
}

@Composable
fun TastTekst(tekst: String) = Text(tekst, style = MaterialTheme.typography.headlineSmall)

/** Lengre svar enn dette får ikke plass på én linje når knappene står i to kolonner. */
private const val MAKS_I_KOLONNE = 12

/** Er noen av svarene lengre enn dette, er de forklaringer og ikke ord. Da bruker vi mindre skrift. */
private const val MAKS_STOR_SKRIFT = 24

/** To til fire svar å velge mellom, i to kolonner når teksten ikke er for stor. Har svarene [bilder], vises de i stedet for teksten. */
@Composable
fun Alternativer(alternativer: List<String>, valgt: String, onVelg: (String) -> Unit, bilder: Map<String, Bilde> = emptyMap()) {
    val kolonner = if (bilder.isNotEmpty() || LocalDensity.current.fontScale < 1.3f && alternativer.all { it.length <= MAKS_I_KOLONNE }) 2 else 1
    val stil = if (alternativer.any { it.length > MAKS_STOR_SKRIFT }) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (rad in alternativer.chunked(kolonner)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (alternativ in rad) {
                    Valgknapp(alternativ == valgt, { onVelg(alternativ) }, Modifier.weight(1f).semantics { role = Role.RadioButton }) {
                        val bilde = bilder[alternativ]
                        if (bilde != null) Bildevisning(bilde.copy(beskrivelse = alternativ), hoyde = 116.dp) else MatteTekst(alternativ, stil.copy(textAlign = TextAlign.Center), Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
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
        Valgknapp(plass > 0, { onVelg(o) }, Modifier.semantics { stateDescription = tilstand; role = Role.Button }) {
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
