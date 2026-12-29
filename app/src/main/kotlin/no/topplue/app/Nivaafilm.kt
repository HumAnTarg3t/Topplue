package no.topplue.app

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.EaseOutBounce
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import no.topplue.oppgaver.Nivaaendring
import no.topplue.oppgaver.nivaakommentar
import no.topplue.oppgaver.overskrift

private typealias Tid = Animatable<Float, AnimationVector1D>

private const val JUBEL_SEKUNDER = 2.8f
private const val SUKK_SEKUNDER = 4f

/** Figuren jubler når eleven går opp et nivå, og sukker ved nedtur. Begge er sekunder fra start, og blir stående på slutten. */
class Nivaafilm(val jubel: Tid, val sukk: Tid)

/** Spilles én gang. Har telefonen slått av animasjoner, vises slutten med en gang. */
@Composable
fun rememberNivaafilm(opp: Boolean, ned: Boolean): Nivaafilm {
    var vist by rememberSaveable { mutableStateOf(false) }
    val film = remember { Nivaafilm(Animatable(if (vist || !opp) JUBEL_SEKUNDER else 0f), Animatable(if (vist || !ned) SUKK_SEKUNDER else 0f)) }
    LaunchedEffect(film) {
        // Er det både opp og ned, kommer det triste sist, så det ikke drukner i konfetti.
        film.jubel.spill(JUBEL_SEKUNDER)
        film.sukk.spill(SUKK_SEKUNDER)
        vist = true
    }
    return film
}

private suspend fun Tid.spill(sekunder: Float) {
    if (value < sekunder) animateTo(sekunder, tween((sekunder * 1000).toInt(), delayMillis = 300, easing = LinearEasing))
}

/** Hvor langt vi er mellom [fra] og [til], fra 0 til 1. */
private fun Tid.del(fra: Float, til: Float) = ((value - fra) / (til - fra)).coerceIn(0f, 1f)

/** Et hopp: 0 på bakken og 1 på toppen. */
private fun bue(del: Float) = 4 * del * (1 - del)

@Composable
fun Jubel(opp: List<Nivaaendring>, antallSvar: Int, tid: Tid) = Nivaaboks(
    opp, antallSvar, MaterialTheme.colorScheme.tertiaryContainer, R.drawable.ic_hode,
    skalle = { bue(tid.del(0f, 1.3f)) * 6 },
    lue = {
        // Lua kastes opp, snurrer én gang og lander på hodet igjen.
        translationY = -90.dp.toPx() * bue(tid.del(0f, 1.3f))
        rotationZ = 360 * tid.del(0f, 1.3f)
    },
    figur = { translationY = -10.dp.toPx() * (bue(tid.del(0f, 0.45f)) + bue(tid.del(0.45f, 0.9f)) + bue(tid.del(1.3f, 1.7f)) + bue(tid.del(1.7f, 2f)) / 2) },
)

@Composable
fun Sukk(ned: List<Nivaaendring>, antallSvar: Int, tid: Tid) {
    val farge = MaterialTheme.colorScheme.secondary
    Nivaaboks(
        ned, antallSvar, MaterialTheme.colorScheme.surfaceVariant, R.drawable.ic_hode_trist,
        skalle = { 0f },
        // Lua siger ned mot øynene.
        lue = {
            translationY = 7.dp.toPx() * EaseOutBounce.transform(tid.del(0f, 0.9f))
            rotationZ = -5 * tid.del(0f, 0.5f)
        },
        figur = {
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleY = 1 - 0.07f * bue(tid.del(3.1f, 4f))
        },
        medIsse = false,
        // All konfettien vi hadde igjen: én bit.
        foran = Modifier.drawWithContent {
            drawContent()
            val fall = tid.del(0.9f, 3.1f)
            if (fall > 0) {
                val sving = sin(fall * 5 * PI.toFloat()) * (1 - fall)
                konfettibit(Offset(size.width * 0.56f + 22.dp.toPx() * sving, -70.dp.toPx() * (1 - fall) - 3.dp.toPx()), farge, 14 + 50 * sving, 1f)
            }
        },
    )
}

/** Uten avrundet utklipp, så lua og konfettien kan gå utenfor boksen. */
@Composable
private fun Nivaaboks(
    endringer: List<Nivaaendring>,
    antallSvar: Int,
    farge: Color,
    @DrawableRes ansikt: Int,
    skalle: () -> Float,
    lue: GraphicsLayerScope.() -> Unit,
    figur: GraphicsLayerScope.() -> Unit,
    medIsse: Boolean = true,
    foran: Modifier = Modifier,
) = Row(
    Modifier.fillMaxWidth().background(farge, RoundedCornerShape(16.dp)).padding(start = 20.dp, top = 24.dp, end = 16.dp, bottom = 16.dp).semantics(mergeDescendants = true) {},
    horizontalArrangement = Arrangement.spacedBy(20.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Hode(64.dp, ansikt, skalle, lue, foran.graphicsLayer(figur), medIsse)
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(endringer.overskrift(), color = contentColorFor(farge), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(nivaakommentar(endringer.first().opp, antallSvar), color = contentColorFor(farge), style = MaterialTheme.typography.bodyLarge)
    }
}

/** [x] er plassen på tvers av skjermen, fra 0 til 1. Tidene er i sekunder. */
private class Bit(val x: Float, val start: Float, val fall: Float, val sving: Float, val snurr: Float, val farge: Int)

private val BITER = Random(17).run { List(70) { Bit(nextFloat(), nextFloat() * 1.1f, 1.3f + nextFloat() * 0.4f, nextFloat() * 2 - 1, 200 + nextFloat() * 500, it % 4) } }

/** Konfetti foran hele siden så lenge [tid] går. */
@Composable
fun Modifier.konfetti(tid: Tid): Modifier {
    val farger = with(MaterialTheme.colorScheme) { listOf(primary, secondary, tertiary, Color(0xFFC2362B)) }
    return drawWithContent {
        drawContent()
        if (tid.value <= 0f || tid.value >= JUBEL_SEKUNDER) return@drawWithContent
        for (bit in BITER) {
            val fall = tid.del(bit.start, bit.start + bit.fall)
            if (fall == 0f || fall == 1f) continue
            val x = size.width * bit.x + 30.dp.toPx() * sin(fall * 2 * PI.toFloat()) * bit.sving
            konfettibit(Offset(x, (size.height + 40.dp.toPx()) * fall - 20.dp.toPx()), farger[bit.farge], bit.snurr * fall, cos(bit.snurr / 40 * fall))
        }
    }
}

/** En papirbit på 7 ganger 12 dp. [vend] fra 1 til -1 ser ut som om den vender seg i lufta. */
private fun DrawScope.konfettibit(midt: Offset, farge: Color, vinkel: Float, vend: Float) = withTransform({
    rotate(vinkel, midt)
    scale(vend, 1f, midt)
}) {
    val bit = Size(7.dp.toPx(), 12.dp.toPx())
    drawRect(farge, Offset(midt.x - bit.width / 2, midt.y - bit.height / 2), bit)
}
