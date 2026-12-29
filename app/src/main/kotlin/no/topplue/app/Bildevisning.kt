package no.topplue.app

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import no.topplue.oppgaver.Bilde
import no.topplue.oppgaver.Farge
import no.topplue.oppgaver.Justering
import no.topplue.oppgaver.Lag

/** Skiltet eller krysset spørsmålet handler om. [hoyde] er høyden på en tegning som er 200 høy. Skilt er 100 og blir litt lavere. */
@Composable
fun Bildevisning(bilde: Bilde, modifier: Modifier = Modifier, hoyde: Dp = 220.dp) {
    val tegning = bilde.tegning
    val stier = remember(tegning) { tegning.lag.stier() }
    // Et skilt trenger mindre plass enn et kryss. Med underskilt må det være litt høyere.
    val dekning = if (tegning.bredde > 100) 1f else (tegning.hoyde / 100f * 0.62f).toFloat().coerceAtMost(1f)
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.height(hoyde * dekning).aspectRatio((tegning.bredde / tegning.hoyde).toFloat(), matchHeightConstraintsFirst = true)
                .semantics { contentDescription = bilde.beskrivelse; role = Role.Image },
        ) {
            scale(size.height / tegning.hoyde.toFloat(), pivot = Offset.Zero) { tegn(tegning.lag, stier) }
        }
    }
}

/** Stiene lest fra teksten én gang, og ikke hver gang tegningen males. */
private fun List<Lag>.stier(): Map<String, Path> = buildMap {
    fun les(lag: List<Lag>) {
        for (del in lag) when (del) {
            is Lag.Flate -> put(del.sti, PathParser().parsePathString(del.sti).toPath())
            is Lag.Strek -> put(del.sti, PathParser().parsePathString(del.sti).toPath())
            is Lag.Gruppe -> les(del.lag)
            is Lag.Skrift -> Unit
        }
    }
    les(this@stier)
}

private val Farge.farge: Color get() = Color(0xFF000000.toInt() or rgb)

private fun DrawScope.tegn(lag: List<Lag>, stier: Map<String, Path>) {
    for (del in lag) when (del) {
        is Lag.Flate -> drawPath(stier.getValue(del.sti), del.farge.farge)
        is Lag.Strek -> drawPath(
            stier.getValue(del.sti), del.farge.farge,
            style = Stroke(del.bredde.toFloat(), cap = if (del.rund) StrokeCap.Round else StrokeCap.Butt, join = if (del.rund) StrokeJoin.Round else StrokeJoin.Miter),
        )
        is Lag.Skrift -> skriv(del)
        is Lag.Gruppe -> withTransform({
            translate(del.x.toFloat(), del.y.toFloat())
            rotate(del.grader.toFloat(), pivot = Offset.Zero)
            scale(del.skala.toFloat(), del.skala.toFloat(), pivot = Offset.Zero)
        }) { tegn(del.lag, stier) }
    }
}

/** Teksten er en del av tegningen, så den følger ikke skriftstørrelsen på telefonen. */
private fun DrawScope.skriv(del: Lag.Skrift) {
    // Stor størrelse og nedskalering gir jevnere bokstaver enn å skrive med skrift på noen få piksler.
    val penn = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000000.toInt() or del.farge.rgb
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = when (del.justering) { Justering.VENSTRE -> Paint.Align.LEFT; Justering.MIDT -> Paint.Align.CENTER; Justering.HOYRE -> Paint.Align.RIGHT }
        textSize = PROVESTORRELSE
    }
    val skala = del.hoyde.toFloat() / (STOR_BOKSTAV * PROVESTORRELSE)
    val bredde = penn.measureText(del.tekst) * skala
    withTransform({
        translate(del.x.toFloat(), del.y.toFloat())
        scale(skala * (del.maksBredde.toFloat() / bredde).coerceAtMost(1f), skala, pivot = Offset.Zero)
    }) { drawContext.canvas.nativeCanvas.drawText(del.tekst, 0f, 0f, penn) }
}

private const val PROVESTORRELSE = 100f

/** Høyden på en stor bokstav i Roboto når skriftstørrelsen er 1. */
private const val STOR_BOKSTAV = 0.711f
