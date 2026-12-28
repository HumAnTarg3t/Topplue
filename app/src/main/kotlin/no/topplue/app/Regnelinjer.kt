package no.topplue.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Linjeark
import no.topplue.oppgaver.Linjetaster
import no.topplue.oppgaver.Linjeutregning
import no.topplue.oppgaver.Rute

/** Arket der eleven skriver utregningen linje for linje. Arket sier ikke fra om noe er riktig eller galt. */
@Composable
fun Regnelinjer(utregning: Linjeutregning, instruks: String?, uferdig: Boolean, onLinje: (Int) -> Unit, modifier: Modifier = Modifier) {
    val ark = utregning.ark
    Arkramme(utregning, if (uferdig) utregning.mangel else null, utregning.hinttekster, utregning.valgt to utregning.linjer.size, modifier) { markert ->
        instruks?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        Stykke(ark)
        for ((nr, linje) in utregning.linjer.withIndex()) {
            val valgt = nr == utregning.valgt
            val farger = MaterialTheme.colorScheme
            val form = RoundedCornerShape(8.dp)
            Regnelinje(
                ark,
                linje,
                farge = if (valgt) farger.onPrimaryContainer else farger.onSurface,
                Modifier
                    .then(if (valgt) Modifier.bringIntoViewRequester(markert) else Modifier)
                    .fillMaxWidth()
                    .clip(form)
                    .then(if (valgt) Modifier.background(farger.primaryContainer).border(2.dp, farger.primary, form) else Modifier.border(1.dp, farger.outlineVariant, form))
                    .clickable { onLinje(nr) }
                    .clearAndSetSemantics {
                        contentDescription = "Linje ${nr + 1}, ${if (linje.isEmpty()) "tom" else (if (ark.medLikhetstegn) "er lik " else "") + opplest(ark.vis(linje, TOM_PLASS))}"
                        selected = valgt
                        role = Role.Button
                        onClick { onLinje(nr); true }
                    },
            )
        }
    }
}

/** Utregningen etter at svaret er sjekket, med to streker under svaret og den første gale linja i rødt. */
@Composable
fun FerdigeRegnelinjer(utregning: Linjeutregning, feil: List<Rute>) {
    val farger = MaterialTheme.colorScheme
    val brukte = utregning.linjer.withIndex().filter { it.value.isNotEmpty() }
    FerdigArk(feil.isNotEmpty()) {
        Stykke(utregning.ark)
        for ((nr, linje) in brukte) {
            val gal = feil.any { it.rad == nr }
            val form = RoundedCornerShape(8.dp)
            Regnelinje(
                utregning.ark,
                linje,
                farge = if (gal) farger.onErrorContainer else farger.onSurface,
                if (gal) Modifier.background(farger.errorContainer, form).border(2.dp, farger.error, form) else Modifier,
                toStreker = nr == brukte.last().index,
            )
        }
    }
}

/** På brøkark står likhetstegnene under hverandre. En likning har likhetstegnet inni linja. */
private val Linjeark.medLikhetstegn get() = taster == Linjetaster.BROK

/** Likninger har lengre linjer enn brøk, og får mindre skrift så de får plass i bredden. */
private val Linjeark.stil: TextStyle
    @Composable get() = if (taster == Linjetaster.BROK) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge

@Composable
private fun Stykke(ark: Linjeark) {
    val erTekst = ark.stykke.endsWith('?')
    MatteTekst(
        ark.stykke,
        if (erTekst) MaterialTheme.typography.titleMedium else ark.stil,
        if (erTekst) Modifier else Modifier.padding(horizontal = 12.dp),
    )
}

@Composable
private fun Regnelinje(ark: Linjeark, linje: String, farge: Color, modifier: Modifier, toStreker: Boolean = false) {
    val stil = ark.stil
    // På brøkark har linja plass til en brøk fra starten, så arket ikke hopper når eleven skriver brøkstreken.
    val hoyde = if (ark.taster == Linjetaster.BROK) with(LocalDensity.current) { stil.lineHeight.toDp() } * 2 else 48.dp
    Row(modifier.heightIn(min = hoyde).padding(horizontal = 12.dp, vertical = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (ark.medLikhetstegn) Text("=", if (toStreker) Modifier.padding(bottom = 8.dp) else Modifier, style = stil, color = farge)
        Column(
            if (!toStreker) Modifier else Modifier.drawWithContent {
                drawContent()
                val tykk = 2.dp.toPx()
                for (y in listOf(size.height - 3 * tykk, size.height)) drawLine(farge, Offset(0f, y), Offset(size.width, y), tykk)
            }.padding(bottom = 8.dp),
        ) {
            if (linje.isNotEmpty()) MatteTekst(ark.vis(linje, TOM_PLASS), stil, farge = farge)
        }
    }
}
