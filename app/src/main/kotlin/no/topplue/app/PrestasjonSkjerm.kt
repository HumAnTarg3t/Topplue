package no.topplue.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import no.topplue.oppgaver.Fremgang
import no.topplue.oppgaver.Historikk
import no.topplue.oppgaver.Merke
import no.topplue.oppgaver.fremgang

@Composable
fun PrestasjonSkjerm(historikk: Historikk, onTilbake: () -> Unit) {
    BackHandler(onBack = onTilbake)
    val alle = remember(historikk) { historikk.fremgang() }
    Menyside {
        Sidetopp("Prestasjoner", onTilbake)
        Text("Du har fått ${alle.count { it.faatt }} av ${alle.size} merker.", style = MaterialTheme.typography.titleMedium)
        for ((gruppe, merker) in alle.groupBy { it.merke.gruppe }) {
            Text(gruppe, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Boks(MaterialTheme.colorScheme.surface) { for (merke in merker) Merkerad(merke) }
        }
        Text(
            "Merker du har fått, mister du aldri. Alt ligger bare på denne telefonen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Merkerad(fremgang: Fremgang, medStatus: Boolean = true) {
    val (merke, antall) = fremgang
    val farger = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Medalje(fremgang)
        Column(Modifier.weight(1f)) {
            Text(if (fremgang.hemmelig) "Hemmelig merke" else merke.navn, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text((if (fremgang.hemmelig) merke.ledetraad else null) ?: merke.krav, style = MaterialTheme.typography.bodyMedium, color = farger.onSurfaceVariant)
            if (medStatus) Text(
                if (fremgang.faatt) "Fått" else if (merke.maal == 1 || fremgang.hemmelig) "Ikke fått ennå" else "$antall av ${merke.maal}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (fremgang.faatt) farger.primary else farger.onSurfaceVariant,
            )
        }
    }
}

/** Ringen rundt medaljen viser hvor langt man er kommet. Er merket fått, er den hel og medaljen farget. */
@Composable
private fun Medalje(fremgang: Fremgang) {
    val farger = MaterialTheme.colorScheme
    val ring = if (fremgang.faatt) farger.secondary else farger.primary
    val spor = farger.outlineVariant
    val andel = if (fremgang.hemmelig) 0f else fremgang.antall.toFloat() / fremgang.merke.maal
    Box(
        Modifier.size(64.dp).clearAndSetSemantics {}.drawBehind {
            val strek = 4.dp.toPx()
            val stil = Stroke(strek, cap = StrokeCap.Round)
            val hjorne = Offset(strek / 2, strek / 2)
            val flate = Size(size.width - strek, size.height - strek)
            drawArc(spor, 0f, 360f, useCenter = false, topLeft = hjorne, size = flate, style = stil)
            if (andel > 0) drawArc(ring, -90f, 360 * andel, useCenter = false, topLeft = hjorne, size = flate, style = stil)
        }.padding(7.dp).clip(CircleShape).background(if (fremgang.faatt) farger.primary else farger.surfaceVariant).padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (fremgang.hemmelig) "?" else fremgang.merke.symbol,
            color = if (fremgang.faatt) farger.onPrimary else farger.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 1.1.em,
            softWrap = false,
            // Medaljen er like stor uansett tekststørrelse, så symbolet må få plass i den.
            autoSize = TextAutoSize.StepBased(minFontSize = 4.sp, maxFontSize = 20.sp),
        )
    }
}

/** Beskjeden om nye merker etter en runde. */
@Composable
fun NyeMerker(merker: List<Merke>) {
    if (merker.isEmpty()) return
    Boks(MaterialTheme.colorScheme.surface) {
        Text(
            if (merker.size == 1) "Nytt merke" else "Nye merker",
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        for (merke in merker) Merkerad(Fremgang(merke, merke.maal), medStatus = false)
    }
}
