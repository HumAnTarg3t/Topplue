package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import kotlin.math.hypot
import no.topplue.oppgaver.Bevegelsesrunde
import no.topplue.oppgaver.HODERADIUS
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.Ovelse
import no.topplue.oppgaver.Punkt
import no.topplue.oppgaver.Stilling
import no.topplue.oppgaver.Tegning
import no.topplue.oppgaver.kilder

@Composable
fun BevegelseSkjerm(ovelse: Ovelse, tittel: String, stoppregel: String, onSvar: (gjort: Boolean) -> Unit, onAvslutt: () -> Unit) {
    BackHandler(onBack = onAvslutt)
    HoldSkjermenPaa()
    val rulling = rememberScrollState()
    LaunchedEffect(ovelse) { rulling.scrollTo(0) }

    val knapper = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Beskjed(stoppregel, MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ onSvar(false) }, Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Hopp over", textAlign = TextAlign.Center) }
                Button({ onSvar(true) }, Modifier.weight(1f).heightIn(min = 56.dp)) { Text("Ferdig", textAlign = TextAlign.Center) }
            }
        }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onAvslutt) { Icon(painterResource(R.drawable.ic_lukk), contentDescription = "Avslutt") }
            Text(tittel, style = MaterialTheme.typography.titleMedium)
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Overskrift(ovelse)
                        Ovelsestegning(ovelse.tegning)
                    }
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f).verticalScroll(rulling)) { Forklaring(ovelse) }
                        knapper()
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rulling), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Overskrift(ovelse)
                        Ovelsestegning(ovelse.tegning)
                        Forklaring(ovelse)
                    }
                    knapper()
                }
            }
        }
    }
}

/** Man rører ikke telefonen mens man gjør en øvelse, så skjermen må ikke slå seg av. */
@Composable
private fun HoldSkjermenPaa() {
    val visning = LocalView.current
    DisposableEffect(visning) {
        visning.keepScreenOn = true
        onDispose { visning.keepScreenOn = false }
    }
}

@Composable
private fun Overskrift(ovelse: Ovelse) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            ovelse.navn,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
        )
        Text(ovelse.mengde, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Forklaring(ovelse: Ovelse) {
    var visLettere by rememberSaveable(ovelse.navn) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ovelse.steg.forEachIndexed { nr, steg ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${nr + 1}.", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(steg, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Text(ovelse.husk, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        if (visLettere) {
            Boks(MaterialTheme.colorScheme.secondaryContainer, Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text("En lettere måte", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(ovelse.lettere, style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            FilledTonalButton(
                { visLettere = true },
                Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.filledTonalButtonColors(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer),
            ) { Text("Vis en lettere måte") }
        }
        Kildeboks("Les mer om øvelsen", ovelse.type.kilder)
    }
}

@Composable
fun BevegelseFerdig(runde: Bevegelsesrunde, nyeMerker: List<Merke>, onNyRunde: () -> Unit, onHjem: () -> Unit) {
    BackHandler(onBack = onHjem)
    val gjorte = runde.gjorte
    Menyside {
        Text(
            if (gjorte.isEmpty()) "Ferdig" else "Bra jobbet!",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            when (gjorte.size) {
                0 -> "Du hoppet over øvelsene denne gangen. Det er helt greit."
                1 -> "Du gjorde én øvelse."
                runde.ovelser.size -> "Du gjorde alle de fem øvelsene."
                else -> "Du gjorde ${listOf("to", "tre", "fire")[gjorte.size - 2]} øvelser."
            },
            style = MaterialTheme.typography.titleMedium,
        )
        if (gjorte.isNotEmpty()) Boks(MaterialTheme.colorScheme.surface) {
            for (ovelse in gjorte) Column(Modifier.semantics(mergeDescendants = true) {}) {
                Text(ovelse.navn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(ovelse.mengde, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        NyeMerker(nyeMerker)
        Button(onNyRunde, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("En runde til på nivå ${runde.nivaa.nummer}", textAlign = TextAlign.Center) }
        OutlinedButton(onHjem, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Til forsiden") }
    }
}

// Tegningen

private const val STREK = 5.0
private const val LUFT = 4.0
private val STOERSTE_HOYDE = 170.dp

/** Steg 1 og 2 ved siden av hverandre, i samme målestokk. Skjermleseren får stegene som tekst i stedet. */
@Composable
fun Ovelsestegning(tegning: Tegning, modifier: Modifier = Modifier) {
    val stillinger = listOf(tegning.start, tegning.slutt)
    val punkter = stillinger.flatMap { it.punkter } + tegning.pil.toList()
    val venstre = punkter.minOf { it.x } - LUFT
    val hoyre = maxOf(punkter.maxOf { it.x }, stillinger.maxOf { it.hode.x } + HODERADIUS, tegning.vegg ?: 0.0) + LUFT
    val topp = maxOf(punkter.maxOf { it.y }, stillinger.maxOf { it.hode.y } + HODERADIUS) + LUFT
    val hoyde = topp + LUFT

    Boks(MaterialTheme.colorScheme.surface, modifier.clearAndSetSemantics {}) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val mellomrom = 12.dp
            val malestokk = min((maxWidth - mellomrom) / 2 / (hoyre - venstre).toFloat(), STOERSTE_HOYDE / hoyde.toFloat())
            Row(horizontalArrangement = Arrangement.spacedBy(mellomrom)) {
                stillinger.forEachIndexed { nr, stilling ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        val farger = MaterialTheme.colorScheme
                        val person = farger.primary
                        val bakerst = lerp(farger.primary, farger.surface, 0.55f)
                        val bakgrunn = farger.surface
                        val omgivelser = farger.outline
                        val pil = farger.secondary
                        Canvas(Modifier.fillMaxWidth().height(malestokk * hoyde.toFloat())) {
                            val enhet = malestokk.toPx()
                            val midt = (venstre + hoyre).toFloat() / 2
                            val blyant = Blyant(this, enhet) { p -> Offset(size.width / 2 + (p.x.toFloat() - midt) * enhet, ((topp - p.y) * enhet).toFloat()) }
                            blyant.strek(omgivelser, 1.2, Punkt(venstre, -0.6), Punkt(hoyre, -0.6))
                            tegning.vegg?.let { blyant.strek(omgivelser, 2.5, Punkt(it + 3.5, -0.6), Punkt(it + 3.5, topp)) }
                            blyant.person(stilling, person, bakerst, bakgrunn)
                            if (nr == 1) blyant.pil(tegning.pil.first, tegning.pil.second, pil)
                        }
                        Text("${nr + 1}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = farger.primary)
                    }
                }
            }
        }
    }
}

/** Tegner med målene i tegningen, der gulvet er på 0. */
private class Blyant(private val flate: DrawScope, private val enhet: Float, private val plass: (Punkt) -> Offset) {
    fun strek(farge: Color, bredde: Double, vararg punkter: Punkt) {
        val sti = Path().apply {
            punkter.map(plass).forEachIndexed { nr, p -> if (nr == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
        }
        flate.drawPath(sti, farge, style = Stroke((bredde * enhet).toFloat(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun person(s: Stilling, farge: Color, bakerst: Color, bakgrunn: Color) {
        s.bein.zip(s.taer).forEachIndexed { nr, (bein, taa) ->
            val beinfarge = if (nr < s.bein.lastIndex) bakerst else farge
            strek(beinfarge, STREK, bein.feste, bein.ledd, bein.ende)
            strek(beinfarge, STREK - 1, bein.ende, taa)
        }
        strek(farge, STREK + 3, s.hofte, s.skulder)
        // En tynn kant gjør at armen synes foran kroppen.
        strek(bakgrunn, STREK + 1.5, s.arm.feste, s.arm.ledd, s.arm.ende)
        strek(farge, STREK - 0.5, s.arm.feste, s.arm.ledd, s.arm.ende)
        flate.drawCircle(farge, (HODERADIUS * enhet).toFloat(), plass(s.hode))
        oye(s, bakgrunn)
    }

    private fun oye(s: Stilling, farge: Color) {
        val midt = s.hode + s.ansikt * (HODERADIUS * 0.5)
        if (s.lukkedeOyne) {
            strek(farge, 1.3, midt - s.ansikt * 2.0, midt + s.ansikt * 2.0)
        } else {
            flate.drawCircle(farge, 1.5f * enhet, plass(midt))
        }
    }

    fun pil(fra: Punkt, til: Punkt, farge: Color) {
        val retning = (til - fra).let { it * (1 / hypot(it.x, it.y)) }
        val side = Punkt(-retning.y, retning.x)
        strek(farge, 2.5, fra, til)
        strek(farge, 2.5, til - retning * 6.0 + side * 5.0, til, til - retning * 6.0 - side * 5.0)
    }
}
