package no.topplue.app

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Så mange trykk tåler lua før den faller av. */
const val TRYKK_LUA_TAALER = 10

/** Hvor lua er. Når den er av, sier figuren hva som skal til for å få den tilbake. */
enum class Lue { PAA, FALLER, AV, KOMMER_TILBAKE }

/** Logoen på forsiden. Skjermleseren hopper over den, for navnet står ved siden av. */
@Composable
fun Logo(lue: Lue, trykk: Int, onTrykk: () -> Unit, onLue: (Lue) -> Unit) {
    // 0 er på hodet, 1 er falt av, og -1 er over hodet på vei ned igjen.
    val plass = remember { Animatable(when (lue) { Lue.AV -> 1f; Lue.KOMMER_TILBAKE -> -1f; else -> 0f }) }
    LaunchedEffect(lue) {
        when (lue) {
            Lue.FALLER -> {
                plass.animateTo(1f, tween(900, easing = FastOutLinearInEasing))
                // Det tar litt tid å skjønne hva som skjedde.
                delay(2_500)
                onLue(Lue.AV)
            }
            Lue.KOMMER_TILBAKE -> {
                plass.animateTo(0f, tween(800, delayMillis = 400, easing = LinearOutSlowInEasing))
                delay(8_000)
                onLue(Lue.PAA)
            }
            else -> Unit
        }
    }
    Hode(
        48.dp, R.drawable.ic_hode, skalle = { abs(plass.value) * 5 },
        lue = {
            val v = plass.value
            // Lua løsner litt for hvert trykk.
            rotationZ = (if (trykk % 2 == 0) 1.5f else -1.5f) * trykk + 200 * v.coerceAtLeast(0f)
            translationX = 90.dp.toPx() * v.coerceAtLeast(0f)
            translationY = if (v < 0) 60.dp.toPx() * v else 340.dp.toPx() * v * v
            alpha = if (v < 0) 1 + v else ((1 - v) * 4).coerceAtMost(1f)
        },
        Modifier.pointerInput(lue) { detectTapGestures { onTrykk() } },
    )
}

/**
 * Figuren i logoen. [skalle] sier hvor tydelig det under lua er, fra 0 til 1, og [lue] flytter på lua.
 * Uten [medIsse] tegnes bare den nedre halvdelen av hodet. Da stikker ikke resten opp bak lua når den siger.
 */
@Composable
fun Hode(bredde: Dp, @DrawableRes ansikt: Int, skalle: () -> Float, lue: GraphicsLayerScope.() -> Unit, modifier: Modifier = Modifier, medIsse: Boolean = true) {
    val farge = colorResource(R.color.hode)
    Box(
        modifier.size(bredde).drawBehind { clipRect(top = if (medIsse) 0f else size.height / 2) { drawCircle(farge) } },
        contentAlignment = Alignment.Center,
    ) {
        // Tegningene er 108 brede, men bare de 72 i midten synes. Derfor er de halvannen gang så store som sirkelen.
        val storrelse = Modifier.requiredSize(bredde * 1.5f)
        Image(painterResource(R.drawable.ic_skalle), contentDescription = null, storrelse.graphicsLayer { alpha = skalle().coerceAtMost(1f) })
        Image(painterResource(ansikt), contentDescription = null, storrelse)
        Image(
            painterResource(R.drawable.ic_lue), contentDescription = null,
            storrelse.graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 0.42f)
                lue()
            },
        )
    }
}

private val HALE = 12.dp

/** Et avrundet rektangel med en spiss opp mot logoen. */
private object Snakkeboble : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) = with(density) {
        val hale = HALE.toPx()
        val midt = 24.dp.toPx()
        val boks = Path().apply { addRoundRect(RoundRect(Rect(0f, hale, size.width, size.height), CornerRadius(16.dp.toPx()))) }
        val spiss = Path().apply {
            moveTo(midt - hale, hale + 1)
            lineTo(midt, 0f)
            lineTo(midt + hale, hale + 1)
            close()
        }
        // Ligger de bare oppå hverandre i samme form, blir det en strek der de overlapper.
        Outline.Generic(Path.combine(PathOperation.Union, boks, spiss))
    }
}

@Composable
fun Lueboble(lue: Lue, onOppgave: () -> Unit) {
    if (lue != Lue.AV && lue != Lue.KOMMER_TILBAKE) return
    Surface(
        shape = Snakkeboble,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp + HALE, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (lue == Lue.KOMMER_TILBAKE) {
                Text("Takk! Nå later vi som om ingen så noe.", style = MaterialTheme.typography.bodyLarge)
            } else {
                Text("Der røk lua, ja. Den kommer ikke tilbake før du har løst en oppgave for meg. Det trekker litt, så ta den tiden du trenger.", style = MaterialTheme.typography.bodyLarge)
                Button(onOppgave, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Vis oppgaven") }
            }
        }
    }
}
