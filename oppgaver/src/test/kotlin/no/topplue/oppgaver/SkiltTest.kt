package no.topplue.oppgaver

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tegningen som SVG, så den kan sammenlignes med skiltforskriften i en nettleser. */
fun Vektortegning.svg(): String = """<svg viewBox="0 0 $bredde $hoyde" style="height:${hoyde * 1.2}px">${lag.joinToString("") { it.svg() }}</svg>"""

private fun Farge.hex() = "#%06X".format(rgb)

private fun Lag.svg(): String = when (this) {
    is Lag.Flate -> """<path d="$sti" fill="${farge.hex()}"/>"""
    is Lag.Strek -> """<path d="$sti" fill="none" stroke="${farge.hex()}" stroke-width="$bredde" stroke-linecap="${if (rund) "round" else "butt"}" stroke-linejoin="${if (rund) "round" else "miter"}"/>"""
    is Lag.Skrift -> """<text x="$x" y="$y" font-size="${hoyde / 0.711}" font-weight="700" font-family="Roboto, Noto Sans, sans-serif" text-anchor="${mapOf(Justering.VENSTRE to "start", Justering.MIDT to "middle", Justering.HOYRE to "end")[justering]}" fill="${farge.hex()}">$tekst</text>"""
    is Lag.Gruppe -> """<g transform="translate($x $y) rotate($grader) scale($skala)">${lag.joinToString("") { it.svg() }}</g>"""
}

class SkiltTest {
    @Test
    fun `alle skilt kan tegnes, og numrene og navnene er ulike`() {
        assertEquals(Skilt.entries.size, Skilt.entries.map { it.nummer }.toSet().size)
        assertEquals(Skilt.entries.size, Skilt.entries.map { it.navn }.toSet().size)
        for (skilt in Skilt.entries) assertTrue(skilt.bilde().tegning.lag.isNotEmpty())
        val side = Skilt.entries.joinToString("") { """<div>${it.bilde().tegning.svg()}<br>${it.nummer} ${it.navn}</div>""" } +
            """<div>${Skilt.PARKERING_FORBUDT.bilde(underskilt = listOf("08–17", "(08–15)", Skilt.ROED_SKRIFT + "18–20")).tegning.svg()}</div>"""
        File("build/skilt.html").writeText("""<!doctype html><meta charset="utf-8"><style>body{background:#cfd8dc;display:flex;flex-wrap:wrap;gap:8px;font:11px sans-serif;text-align:center;margin:6px}div{max-width:125px}</style>$side""")
    }
}
