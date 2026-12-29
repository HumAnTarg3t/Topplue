package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Finner svarene på nytt fra teksten og tegningen, med utregningen i testene. */
class FunksjonerTest {
    private fun tall(tekst: String) = tekst.replace(MINUS, '-').toInt()
    private fun Verdi.heltall(): Int { assertEquals(1, n.toInt(), "ikke et heltall"); return t.toInt() }
    private fun verdi(formel: String, x: Int) = regnUt(formel, verdi(x)).heltall()

    /** Stigningstallet og konstantleddet, regnet ut av formelen. */
    private fun ledd(formel: String) = verdi(formel, 0).let { b -> verdi(formel, 1) - b to b }
    private val punkt = Regex("\\((−?\\d+), (−?\\d+)\\)")
    private fun punkter(tekst: String) = punkt.findAll(tekst).map { tall(it.groupValues[1]) to tall(it.groupValues[2]) }.toList()
    private fun gjennom(punkter: List<Pair<Int, Int>>): Pair<Int, Int> {
        val (p, q) = punkter
        val a = (verdi(q.second - p.second) / verdi(q.first - p.first)).heltall()
        return a to p.second - a * p.first
    }

    /** Leser tegningen som eleven gjør: aksene og tallene på dem sier hvor ting er. */
    private class Graf(bilde: Bilde) {
        private val lag = bilde.tegning.lag
        private val skrift = lag.filterIsInstance<Lag.Skrift>()
        private fun ender(sti: String) = Regex("-?\\d+\\.\\d+").findAll(sti).map { it.value.toDouble() }.toList()
        private val akser = lag.filterIsInstance<Lag.Strek>().filter { it.farge == Farge.SVART }.map { ender(it.sti) }
        private val nullX = akser.single { it[0] == it[2] }[0]
        private val nullY = akser.single { it[1] == it[3] }[1]
        val oppover = skrift.filter { it.tekst.last().isDigit() && abs(it.x - nullX) < 9 }
        val bortover = skrift.filter { it.tekst.last().isDigit() && it !in oppover }
        /** Rutenettet er det man leser av mot, så avstanden hentes derfra og ikke fra tallene. */
        private val rute = lag.filterIsInstance<Lag.Strek>().filter { it.farge == Farge.FORTAU }.map { ender(it.sti) }.filter { it[0] == it[2] }.map { it[0] }.sorted().zipWithNext { a, b -> b - a }.min()
        private fun x(x: Double) = (x - nullX) / rute
        private fun y(y: Double) = (nullY - y) / rute
        val linje = lag.filterIsInstance<Lag.Strek>().singleOrNull { it.farge == Farge.FORSTE }?.let { ender(it.sti) }?.let { (a, b, c, d) -> listOf(x(a) to y(b), x(c) to y(d)) }
        val punkter = skrift.filter { it.farge == Farge.ROED }.associate { it.tekst to (x(it.x - 8) to y(it.y + 4)) }

        init {
            for (s in bortover) assertEquals(s.tekst.replace(MINUS, '-').toDouble(), x(s.x), 0.36, "tallet skal stå nærmest sin egen strek")
            for (s in oppover) assertEquals(s.tekst.replace(MINUS, '-').toDouble(), y(s.y - 2.3), 0.36, "tallet skal stå nærmest sin egen strek")
            assertTrue(bortover.size >= 8 && bortover.size == oppover.size)
            for (s in bortover) assertTrue(abs(s.y - nullY) < 12, "tallene på x-aksen skal stå ved aksen")
            // Uten negative tall står tallene utenfor rutenettet, og da skal ingen av dem være flyttet.
            if (bortover.none { it.tekst.first() == MINUS }) for (s in bortover + oppover) assertTrue(abs(x(s.x) - x(s.x).roundToInt()) < 0.01 || abs(y(s.y - 2.3) - y(s.y - 2.3).roundToInt()) < 0.01)
            else linje?.let { (fra, til) ->
                // Linja skal være hel, og ikke gå gjennom noen av tallene.
                val strek = lag.indexOfFirst { it is Lag.Strek && it.farge == Farge.FORSTE }
                assertTrue(lag.drop(strek).none { it is Lag.Flate && it.farge == Farge.HVIT }, "noe hvitt ligger over linja")
                val (dx, dy) = til.first - fra.first to til.second - fra.second
                for (s in bortover + oppover) {
                    val (tx, ty) = x(s.x) to y(s.y - 2.3)
                    val avstand = abs(dx * (ty - fra.second) - dy * (tx - fra.first)) / kotlin.math.sqrt(dx * dx + dy * dy) * rute
                    assertTrue(avstand >= 5, "linja går gjennom ${s.tekst}: $avstand i ${bilde.beskrivelse}")
                }
            }
            // Alt som er skrevet, skal være inne på tegningen.
            for (s in skrift) assertTrue(s.x - 5 >= 0 && s.x + 5 <= bilde.tegning.bredde && s.y - s.hoyde >= 0 && s.y + 1 <= bilde.tegning.hoyde, "$s")
        }

        fun stigning() = linje!!.let { (p, q) -> (q.second - p.second) / (q.first - p.first) }
        fun iNull() = linje!!.let { (p, _) -> p.second - stigning() * p.first }
    }

    private fun formel(tekst: String) = Regex("(?:y|f\\(x\\)) = ([−\\dx +]+?)(?= krysser| og|\\?|\\.|$)").findAll(tekst).map { it.groupValues[1] }.toList()

    private fun fasit(o: Oppgave): String {
        val valg = (o.form as? Svarform.Valg)?.alternativer.orEmpty()
        return when (o.type) {
            "koordinater" -> {
                val sett = Regex("(?:Punktet )?([A-D]) ligger (\\d) til (høyre|venstre) og (\\d) (opp|ned)").findAll(o.bilde!!.beskrivelse).associate { m ->
                    val (navn, bort, side, opp, vei) = m.destructured
                    navn to (bort.toInt() * (if (side == "høyre") 1 else -1) to opp.toInt() * if (vei == "opp") 1 else -1)
                }
                val tegnet = Graf(o.bilde!!).punkter
                assertEquals(sett.keys, tegnet.keys)
                for ((navn, p) in sett) { assertEquals(p.first.toDouble(), tegnet.getValue(navn).first, 0.02); assertEquals(p.second.toDouble(), tegnet.getValue(navn).second, 0.02) }
                if ("Hvilket" in o.sporsmal) sett.filterValues { it == punkter(o.sporsmal).single() }.keys.single() else valg.single { punkter(it).single() == sett.getValue("A") }
            }
            "funksjonsverdi" -> "${verdi(formel(o.sporsmal).single(), Regex("f\\((\\d)\\)").find(o.sporsmal)!!.groupValues[1].toInt())}"
            "leseGraf" -> {
                val (ukjent, _, kjentTall) = Regex("Hva er ([xy]) når ([xy]) er (\\d)\\?").matchEntire(o.sporsmal)!!.destructured
                val (a, b) = gjennom(punkter(o.bilde!!.beskrivelse))
                "${if (ukjent == "y") a * kjentTall.toInt() + b else (verdi(kjentTall.toInt() - b) / verdi(a)).heltall()}"
            }
            "leddeneIFormelen" -> ledd(formel(o.sporsmal).single()).let { (a, b) -> if ("stigningstallet" in o.sporsmal) a else b }.norsk()
            "stigningIGraf" -> gjennom(punkter(o.bilde!!.beskrivelse)).first.norsk()
            "finnXIFunksjon" -> {
                val c = tall(Regex("når f\\(x\\) er (−?\\d+)\\?").find(o.sporsmal)!!.groupValues[1])
                (-50..50).single { verdi(formel(o.sporsmal).single(), it) == c }.norsk()
            }
            "formelFraTekst" -> {
                // Det tallet som gjelder «per», «i uka», «i minuttet» og så videre, følger x. Det andre er der fra før.
                val a = Regex("(\\d+) (?:kr|liter|cm|%) (?:per|i uka|i minuttet|i året|i timen|kortere for hver)").find(o.sporsmal)!!.groupValues[1].toInt()
                val b = Regex("\\d+").findAll(o.sporsmal).map { it.value.toInt() }.single { it != a }
                val fortegn = if ("kortere" in o.sporsmal || "bruker" in o.sporsmal) -1 else 1
                valg.single { ledd(it.removePrefix("y = ")) == fortegn * a to b }
            }
            "stigningToPunkter" -> gjennom(punkter(o.sporsmal)).first.norsk()
            "nullpunkt" -> (-50..50).single { verdi(formel(o.sporsmal).single(), it) == 0 }.norsk()
            "skjaeringspunkt" -> formel(o.sporsmal).let { (f, g) -> (-50..50).single { verdi(f, it) == verdi(g, it) } }.norsk()
            "grafTilFormel" -> valg.single { ledd(it.removePrefix("y = ")) == gjennom(punkter(o.bilde!!.beskrivelse)) }
            else -> error("Ukjent type ${o.type}")
        }
    }

    @Test
    fun `svaret stemmer med formelen, punktene og grafen`() = hverOppgave(Kategori.FUNKSJONER) { o -> assertEquals(fasit(o), o.svar) }

    @Test
    fun `linja paa bildet er den samme som i beskrivelsen, og naar helt ut til kanten`() = hverOppgave(Kategori.FUNKSJONER) { o ->
        val bilde = o.bilde ?: return@hverOppgave
        val graf = Graf(bilde)
        val (p, q) = graf.linje ?: return@hverOppgave
        val (a, b) = gjennom(punkter(bilde.beskrivelse))
        assertEquals(a.toDouble(), graf.stigning(), 0.02)
        assertEquals(b.toDouble(), graf.iNull(), 0.05)
        val kant = setOf(-5, 0, 5, 9)
        for (ende in listOf(p, q)) assertTrue(kant.any { abs(ende.first - it) < 0.02 || abs(ende.second - it) < 0.02 }, "$ende")
        assertTrue(q.first - p.first >= 2.99, "linja er for kort til å leses av")
    }

    /** Linjene med «y =» og «f(4) =» kontrolleres her, for der er ikke x svaret på oppgaven. Resten tar AlleOppgaverTest. */
    @Test
    fun `alle linjene i losningen stemmer for funksjonen`() = hverOppgave(Kategori.FUNKSJONER) { o ->
        for (linje in o.linjer()) {
            val (venstre, hoyre) = linje.regning.split(" = ").takeIf { it.size == 2 } ?: continue
            when {
                venstre == "y" -> {
                    val riktig = if (o.type == "leddeneIFormelen") formel(o.sporsmal).single() else o.svar.removePrefix("y = ")
                    assertEquals(ledd(riktig), ledd(hoyre), linje.regning)
                }
                venstre.startsWith("f(") -> assertEquals(verdi(formel(o.sporsmal).single(), tall(venstre.drop(2).dropLast(1))), regnUt(hoyre).heltall(), linje.regning)
            }
        }
    }

    @Test
    fun `beskrivelsen av grafen roper ikke svaret`() = hverOppgave(Kategori.FUNKSJONER) { o ->
        if (o.type != "leseGraf") return@hverOppgave
        val (ukjent, _, kjentTall) = Regex("Hva er ([xy]) når ([xy]) er (\\d)\\?").matchEntire(o.sporsmal)!!.destructured
        val svaret = if (ukjent == "y") kjentTall.toInt() to o.svar.toInt() else o.svar.toInt() to kjentTall.toInt()
        assertTrue(svaret !in punkter(o.bilde!!.beskrivelse))
    }

    @Test
    fun `forklarer det man ofte gjor feil`() {
        val verdi = finn(Kategori.FUNKSJONER, Nivaa.EN) { it.sporsmal == "f(x) = 3x + 2. Hva er f(4)?" }
        assertEquals("14", verdi.svar)
        assertContains(verdi.forklaringPaa("36"), "ikke tallet 34")
        assertContains(verdi.forklaringPaa("9"), "ikke 3 + 4")
        val null_ = finn(Kategori.FUNKSJONER, Nivaa.TRE) { it.sporsmal == "Hva er nullpunktet til f(x) = 2x − 6?" }
        assertEquals("3", null_.svar)
        assertEquals(listOf("2x − 6 = 0", "2x = 6", "x = 3"), null_.losning.linjer.map { it.regning })
        assertContains(null_.forklaringPaa("−6"), "y-aksen")
        val snudd = finn(Kategori.FUNKSJONER, Nivaa.TO) { it.sporsmal == "Hva er stigningstallet i y = 5 − 2x?" }
        assertEquals("−2", snudd.svar)
        assertContains(snudd.forklaringPaa("5"), "konstantleddet")
    }
}
