package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** Matteoppgaver uten ark skal kunne regnes i hodet. Reglene står i kapittel 4 i docs/metodeguide.md. */
class IHodetTest {
    /** Sifrene uten nullene bak. 450 og 45 er like tunge å regne med. */
    private fun gjeldendeSifre(tall: Int) = "${abs(tall)}".trimEnd('0').length

    private fun enkelGange(nivaa: Nivaa, a: Int, b: Int): Boolean {
        val (liten, stor) = listOf(abs(a), abs(b)).sorted()
        // Kvadrattallene opp til 12 · 12 hører med til det vi øver på.
        if (nivaa != Nivaa.EN && liten == stor && stor <= 12) return true
        val ensifret = gjeldendeSifre(liten) <= 1
        return if (nivaa == Nivaa.EN) ensifret && (liten * stor <= 100 || gjeldendeSifre(stor) == 1) else ensifret && gjeldendeSifre(stor) <= 2
    }

    private fun enkelDeling(tall: Int, deler: Int) = (abs(deler) < 10 || abs(deler) == 10) && tall % deler == 0 && gjeldendeSifre(tall / deler) <= 2

    private fun enkelPlussOgMinus(nivaa: Nivaa, a: Int, b: Int, svar: Int) =
        if (nivaa == Nivaa.EN) listOf(a, b, svar).all { abs(it) <= 100 } else listOf(a, b, svar).all { abs(it) <= 1000 } && gjeldendeSifre(b) <= 2

    private val tall = """\(?(−?\d+)\)?"""
    private val gangeOgDele = Regex("""(?<![\d,/])$tall(?= ([·:]) $tall(?![\d,/²³⁴⁵⁶⁷⁸⁹]))""")
    private val ettSteg = Regex("""$tall ([+−]) $tall = $tall""")
    private val rot = Regex("""√(\d+)""")

    private fun Oppgave.regninger() = losning.linjer.map { it.regning.replace("\u00A0", "").replace(" kr", "") }

    /** Regnestykkene i løsningen som er for tunge å ta i hodet. */
    private fun forTunge(o: Oppgave): List<String> = buildList {
        val regninger = o.regninger()
        fun lest(t: String) = t.replace('−', '-').toInt()
        for (r in regninger) {
            for (treff in gangeOgDele.findAll(r)) {
                val (a, tegn, b) = treff.destructured
                val enkel = if (tegn == "·") enkelGange(o.nivaa, lest(a), lest(b)) else enkelDeling(lest(a), lest(b))
                if (!enkel) add("$a $tegn $b")
            }
            ettSteg.matchEntire(r)?.let {
                val (a, _, b, svar) = it.destructured
                if (!enkelPlussOgMinus(o.nivaa, lest(a), lest(b), lest(svar))) add(r)
            }
            rot.findAll(r).forEach { if (it.groupValues[1].toInt() > 144) add(it.value) }
            if (',' in r) add(r)
        }
        // I en potens er det bare ett tall å huske, så der kan det være flere steg.
        val steg = regninger.count { r -> r.substringBefore(" = ").count { it in "+−·:" } == 1 }
        if (o.type != "potens" && steg > 4) add("$steg steg")
    }

    @Test
    fun `oppgaver uten ark kan regnes i hodet`() {
        val brudd = ConcurrentHashMap<String, MutableSet<String>>()
        val antall = ConcurrentHashMap<String, Int>()
        hverOppgave(Kategori.MATTE) { o ->
            if (o.ark != null) return@hverOppgave
            antall.merge(o.type, 1, Int::plus)
            val tunge = forTunge(o)
            if (tunge.isNotEmpty()) brudd.getOrPut(o.type) { ConcurrentHashMap.newKeySet() }.add("${o.sporsmal}: ${tunge.joinToString("; ")}")
        }
        assertTrue(antall.keys.containsAll(listOf("negativeTall", "regnerekkefolge", "prosentAvTall", "brokLikNevner", "primtall", "potens", "kvadratrot", "avslag", "potensregel")), "$antall")
        assertTrue(brudd.isEmpty(), brudd.entries.joinToString("\n") { (type, linjer) -> "$type (${linjer.size} ulike): ${linjer.sorted().take(4)}" })
    }
}
