package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Uttrykket a · x + b. */
private data class Lin(val a: Verdi, val b: Verdi) {
    operator fun plus(l: Lin) = Lin(a + l.a, b + l.b)
    operator fun minus(l: Lin) = Lin(a - l.a, b - l.b)
    operator fun times(k: Verdi) = Lin(a * k, b * k)
}

private val NULL_ = verdi(0)

private fun lin(side: String): Lin = regnUt(side, NULL_).let { Lin(regnUt(side, verdi(1)) - it, it) }

/** En linje slik den vises, løst i testen uten hjelp fra appen. */
private class Rad(val tekst: String) {
    val tegn = tekst.first { it in "=<>" }
    val sider = tekst.split(" $tegn ")
    val v = lin(sider[0])
    val h = lin(sider[1])
    val netto = v - h
    val harX = 'x' in tekst
    val rot: Verdi? = if (netto.a == NULL_) null else (NULL_ - netto.b) / netto.a
    val retning = if (netto.a > NULL_) tegn else when (tegn) { '<' -> '>'; '>' -> '<'; else -> '=' }
    val stemmer = when (tegn) { '=' -> v == h; '<' -> v.b < h.b; else -> v.b > h.b }
    fun side(navn: String) = if (navn == "venstre") v else h
    fun annen(navn: String) = if (navn == "venstre") h else v
}

class LikningsarkTest {
    private val typer = listOf("likningEnSide", "likningBeggeSider", "likningMedBrok", "ulikhet", "gammelPris")

    /** Tastene for en linje: uten mellomrom, parenteser og enheter. */
    private fun raa(linje: String) = linje.filterNot { it in " ()%\u00A0" }

    /** Taster linjene på samme måte som eleven. */
    private fun Linjeutregning.skriv(vararg linjer: String): Linjeutregning = linjer.foldIndexed(this) { nr, u, linje ->
        raa(linje).fold(if (nr == 0) u else u.nyLinje(), Linjeutregning::tast)
    }.also { assertEquals(raa(linjer.last()), it.linjer[it.valgt]) }

    private fun likning(stykke: String) = Linjeutregning(Likningsark(stykke, emptyList()))
    private fun ulikhet(stykke: String) = Linjeutregning(Likningsark(stykke, emptyList(), Linjetaster.ULIKHET))

    @Test
    fun `loesningene i appen kan skrives paa arket`() = hverOppgave(Kategori.MATTE) { o ->
        assertEquals(o.type in typer, o.ark is Likningsark)
        val ark = o.ark as? Likningsark ?: return@hverOppgave
        for (losning in o.losninger()) {
            val linjer = losning.linjer.map { it.regning.replace(" %", "") }
            val u = Linjeutregning(ark).skriv(*linjer.toTypedArray())
            assertEquals(linjer, u.linjer.map { ark.vis(it, '□') })
            assertNull(u.feil?.forklaring)
            assertEquals(Vurdering.Riktig(), o.vurder(u.svar))
            assertEquals(o.vis(o.svar), o.vis(u.svar).replace("\u00A0", if (o.svar.length > 5) "\u00A0" else ""))
            assertTrue(u.visHint().hinttekster.isEmpty())
        }
    }

    /** Gjør det hintet sier, og gir den neste linja. */
    private fun utfor(linje: String, tips: String): String {
        if (linje.isEmpty()) return Regex("altså (.+)\\.").find(tips)!!.groupValues[1] + " = " + Regex("Da er (\\d+) kr").find(tips)!!.groupValues[1]
        val rad = Rad(linje)
        val (v, h) = rad.sider
        Regex("(Trekk fra|Legg til) (\\S+) på begge sider\\.").matchEntire(tips)?.let {
            val ledd = (if (it.groupValues[1] == "Trekk fra") " − " else " + ") + it.groupValues[2]
            return "$v$ledd ${rad.tegn} $h$ledd"
        }
        Regex("(?:Fellesnevneren er (\\d+)\\. )?Gang (?:alle ledd )?med (\\d+)(?: på begge sider)?\\.").matchEntire(tips)?.let {
            val m = it.groupValues[2]
            return "$m · ${v.replace(" + ", " + $m · ")} ${rad.tegn} $m · ${if (h.startsWith("−")) "($h)" else h}"
        }
        Regex("Del på (\\S+) på begge sider\\.( Da må du snu tegnet\\.)?").matchEntire(tips)?.let {
            val m = it.groupValues[1]
            assertEquals(rad.tegn != '=' && m.startsWith("−"), it.groupValues[2].isNotEmpty(), tips)
            val tegn = if (it.groupValues[2].isEmpty()) rad.tegn else if (rad.tegn == '<') '>' else '<'
            fun del(tekst: String) = if ('−' in tekst || ',' in tekst) "($tekst)" else tekst
            return "${del(v)}/${del(m)} $tegn ${del(h)}/${del(m)}"
        }
        val nye = tips.removeSuffix(".").split(". ").associate { it.substringBefore(" = ") to it.substringAfter(" = ") }
        assertTrue(nye.keys.all { it in rad.sider }, "ukjent hint: $tips")
        return "${nye[v] ?: v} ${rad.tegn} ${nye[h] ?: h}"
    }

    @Test
    fun `hintene leder steg for steg til svaret`() = hverOppgave(Kategori.MATTE) { o ->
        val ark = o.ark as? Likningsark ?: return@hverOppgave
        var u = Linjeutregning(ark)
        var forrige = if (o.type == "gammelPris") "" else o.sporsmal
        while (true) {
            u = u.nyLinje().visHint()
            if (u.hinttekster.isEmpty()) break
            assertEquals("", u.linjer[u.valgt], "hintet gir en ny linje")
            val (sporsmal, tips) = u.hinttekster
            assertTrue(sporsmal.endsWith("?"), sporsmal)
            u.hinttekster.forEach { sjekkTegn(it); sjekkAlt(it, regnUt(o.svar.substringAfter("< ").substringAfter("> "))) }
            forrige = utfor(forrige, tips)
            u = raa(forrige).fold(u, Linjeutregning::tast)
            assertEquals(forrige, ark.vis(u.linjer[u.valgt], '□'))
            assertNull(u.feil?.forklaring, forrige)
        }
        assertEquals(Vurdering.Riktig(), o.vurder(u.svar), "${u.linjer}")
    }

    private val tall = "\\(?−?\\d+(?:[\\d\u00A0]*\\d)?(?:,\\d+)?\\)?"
    private val atom = "\\(?−?(?:$tall)?x?\\)?(?:/$tall)?"
    private val uttrykk = "(?=[−(\\dx])$atom(?: [+−·:] (?=[−(\\dx])$atom)*"
    private val likhet = Regex("(?<![\\d,/x)(−]| [+−·:] )($uttrykk) = ($uttrykk)(?![\\d/x]|,\\d| [+−·:%])")
    private val ikke = Regex("= ($uttrykk), ikke ($uttrykk)")

    /** Alle likheter i teksten skal stemme når vi setter inn riktig x, og det som står etter «ikke», skal være noe annet. */
    private fun sjekkAlt(tekst: String, x: Verdi) {
        // «3 = 15 stemmer ikke» er ingen påstand om at de er like.
        likhet.findAll(if ("stemmer ikke." in tekst) "" else tekst.replace(galLinje, ".")).forEach { assertEquals(regnUt(it.groupValues[1], x), regnUt(it.groupValues[2], x), "«${it.value}» i: $tekst") }
        ikke.findAll(tekst).forEach { assertNotEquals(lin(it.groupValues[1]), lin(it.groupValues[2]), "«${it.value}» i: $tekst") }
    }

    private val galLinje = Regex(", ikke [^=.]+ = [^=.]+\\.$")
    private val monstre = ConcurrentHashMap<String, Regex>()

    /** Regner etter det forklaringen sier at eleven har gjort. */
    private fun erSann(f: Rad?, n: Rad, tekst: String): Boolean {
        fun m(monster: String) = monstre.getOrPut(monster) { Regex(monster) }.find(tekst)?.groupValues
        val x = lin("x")
        if ("Mangler det en x" in tekst || "stemmer ikke." in tekst) return !n.harX && !n.stemmer
        if ("blir x borte" in tekst) return n.netto.a == NULL_
        if (!n.harX) return m("^(.+) = (.+), ikke (.+)\\.$")!!.let { (_, a, _, c) -> setOf(a, c) == n.sider.toSet() }
        if (f == null) return true
        m("byttet fortegn bare på (.+?)\\. ")?.let { (_, hva) ->
            val s = if (f.v.a == NULL_) "høyre" else "venstre"
            return n.annen(s) == f.annen(s) && n.side(s) == if ("side" in hva) f.side(s) * verdi(-1) else Lin(NULL_ - f.side(s).a, f.side(s).b)
        }
        // En regneoperasjon på én side, for eksempel «delte» og «på 3».
        fun faktor(gjorde: String, tall: String) = regnUt(tall).let { if (gjorde.startsWith("del")) verdi(1) / it else it }
        fun endring(gjorde: String, ledd: String) = lin(ledd) * verdi(if (gjorde.startsWith("tr")) -1 else 1)
        val dv = n.v - f.v
        val dh = n.h - f.h
        m("du (trakk fra|la til) (\\S+) på venstre side, men (trakk fra|la til) (\\S+) på høyre side")?.let { (_, a, b, c, d) ->
            return dv - dh == endring(a, b) - endring(c, d) && endring(a, b) == endring(c, d) * verdi(-1)
        }
        m("du (trakk fra|la til) (\\S+) bare på (venstre|høyre) side")?.let { (_, a, b, side) ->
            return (if (side == "venstre") dv - dh else dh - dv) == endring(a, b)
        }
        m("ikke endret, så (venstre|høyre) side skal fortsatt være (.+), ikke (.+)\\.$")?.let { (_, side, a, b) ->
            return f.annen(side) == n.annen(side) && lin(a) == f.side(side) && lin(b) == n.side(side)
        }
        m("Når vi (trekker fra|legger til) (\\S+) på (venstre|høyre) side, må vi (?:trekke fra|legge til) (\\S+) på")?.let { (_, a, b, side, c) ->
            val e = endring(a, b)
            val del = { l: Lin -> if (e.a == NULL_) l.b else l.a }
            val gitt = lin(tekst.substringAfterLast("ikke ").removeSuffix("."))
            return b == c && "på $side side også" !in tekst && del(n.side(side) - f.side(side)) == del(e) && del(gitt) == del(n.annen(side))
        }
        m("du (delte|ganget) bare (venstre|høyre) side (?:på|med) (\\S+?)\\. ")?.let { (_, a, side, b) ->
            return n.side(side) == f.side(side) * faktor(a, b) && n.annen(side) == f.annen(side)
        }
        m("du (delte|ganget) bare (\\S*x\\S*) (?:på|med) (\\S+?)\\. ")?.let { (_, a, ledd, b) ->
            val s = if (f.v.a == NULL_) "høyre" else "venstre"
            return lin(ledd).a == f.side(s).a && n.side(s).a == f.side(s).a * faktor(a, b) && n.side(s).b == f.side(s).b && n.annen(s) == f.annen(s)
        }
        m("du ikke (delte|ganget) (\\S+) (?:på|med) (\\S+?)\\. ")?.let { (_, a, _, b) ->
            val s = if (f.v.a == NULL_) "høyre" else "venstre"
            return n.side(s).b == f.side(s).b && n.annen(s) == f.annen(s) * faktor(a, b) && n.side(s).a == f.side(s).a * faktor(a, b)
        }
        m("du (delte|ganget) (venstre|høyre) side (?:på|med) (\\S+?)\\. ")?.let { (_, a, side, b) ->
            return n.side(side) == f.side(side) * faktor(a, b) && n.annen(side) == x
        }
        m("du (trakk fra|la til) (\\S+) på (venstre|høyre) side\\. ")?.let { (_, a, b, side) ->
            return n.side(side) - f.side(side) == endring(a, b) && n.annen(side) == x
        }
        m("Når vi (deler|ganger) (venstre|høyre) side (?:på|med) (\\S+?), må vi (?:dele|gange) (venstre|høyre) side")?.let { (_, a, s, b, side) ->
            return s != side && n.side(s) == f.side(s) * faktor(a, b) && lin(tekst.substringAfterLast("ikke ").removeSuffix(".")) == n.side(side)
        }
        m("Når vi ganger alle leddene med (\\d+), får vi (.+ = .+), ikke (.+ = .+)\\.$")?.let { (_, k, a, c) ->
            val skal = Rad(a)
            return skal.v == f.v * regnUt(k) && skal.h == f.h * regnUt(k) && c == n.tekst && skal.sider != n.sider && skal.sider.none { '/' in it }
        }
        m("Når vi (deler|ganger) alle leddene (?:på|med) (\\S+?), får vi")?.let { (_, a, b) ->
            val s = if (f.v.a == NULL_) "høyre" else "venstre"
            return n.annen(s) == f.annen(s) * faktor(a, b) && lin(tekst.substringAfterLast("ikke ").removeSuffix(".")).b == n.side(s).b
        }
        m("Linja over gir (.+?)\\. Så")?.let { (_, a) -> return Rad(a).let { it.rot == f.rot && it.retning == f.retning && it.h.b == n.rot } }
        m("Når x er (\\S+), blir venstre side (\\S+) og høyre side (\\S+) i linja over")?.let { (_, a, b, c) ->
            val k = regnUt(a)
            val fortegn = "fortegnet er feil" !in tekst || k == NULL_ - f.rot!!
            return fortegn && k == n.rot && regnUt(b) == regnUt(f.sider[0], k) && regnUt(c) == regnUt(f.sider[1], k) && b != c
        }
        if ("bytter om på sidene" in tekst) return n.v == f.h && n.h == f.v && n.tegn == f.tegn && Rad(m("samme som (.+)\\.$")!![1]).retning == f.retning
        if ("glemte å snu" in tekst) return n.rot == f.rot && n.retning != f.retning && (n.netto.a > NULL_) != (f.netto.a > NULL_)
        if ("du snudde tegnet" in tekst) return n.rot == f.rot && n.retning != f.retning && n.tegn != f.tegn
        if ("peker feil vei" in tekst) return n.rot == f.rot && n.retning != f.retning
        m("^(.+) = (.+), ikke (.+)\\.$")?.let { (_, a, _, c) ->
            val s = if (a == f.sider[0]) 0 else 1
            return a == f.sider[s] && lin(c) == lin(n.sider[s])
        }
        return "ikke den samme løsningen" in tekst
    }

    private fun tekst(v: Verdi): String = (if (v < NULL_) "−" else "") + v.t.abs() + if (v.n.toInt() == 1) "" else "/${v.n}"

    private fun tekst(l: Lin): String {
        val a = tekst(l.a).let { if (l.a == verdi(1)) "x" else if (l.a == verdi(-1)) "−x" else if ('/' in it) it.replace("/", "x/") else "${it}x" }
        return when {
            l.a == NULL_ -> tekst(l.b)
            l.b == NULL_ -> a
            else -> "$a ${if (l.b < NULL_) "−" else "+"} ${tekst(if (l.b < NULL_) NULL_ - l.b else l.b)}"
        }
    }

    /** Mange linjer eleven kan finne på å skrive etter [forrige]. De fleste er gale. */
    private fun forsok(forrige: Rad, neste: Rad): Set<String> = buildSet {
        val tegnene = if (forrige.tegn == '=') listOf('=') else listOf('<', '>')
        fun ta(v: String, h: String) = tegnene.forEach { add("$v $it $h") }
        for (rad in listOf(forrige, neste)) {
            val (v, h) = rad.sider
            ta(h, v)
            // Ett tall er galt, eller et fortegn er byttet.
            for (treff in Regex("\\d+").findAll(rad.tekst.filter { it != '\u00A0' })) {
                val t = treff.value.toInt()
                for (ny in listOf(t + 1, t - 1, 2 * t, t + 10).filter { it > 0 && it != t }) {
                    val linje = rad.tekst.filter { it != '\u00A0' }.replaceRange(treff.range, "$ny")
                    linje.split(" ${rad.tegn} ").let { (a, b) -> ta(a, b) }
                }
            }
            for ((nr, c) in rad.tekst.withIndex()) if (c in "+−" && nr > 0 && rad.tekst[nr + 1] == ' ') {
                rad.tekst.replaceRange(nr, nr + 1, if (c == '+') "−" else "+").split(" ${rad.tegn} ").let { (a, b) -> ta(a, b) }
            }
            // Ulike ting er gjort på de to sidene.
            val ledd = listOf(rad.v.b, rad.h.b).filter { it != NULL_ }.map { Lin(NULL_, it) } + listOf(rad.v.a, rad.h.a).filter { it != NULL_ }.map { Lin(it, NULL_) } + Lin(NULL_, verdi(1))
            val endringer = ledd.flatMap { listOf(it, it * verdi(-1)) } + Lin(NULL_, NULL_)
            for (a in endringer) for (b in endringer) ta(tekst(rad.v + a), tekst(rad.h + b))
            val faktorer = (listOf(rad.v.a, rad.h.a).filter { it != NULL_ }.flatMap { listOf(verdi(1) / it, it) } + listOf(verdi(1), verdi(-1), verdi(2), verdi(6))).distinct()
            for (a in faktorer) for (b in faktorer) {
                ta(tekst(rad.v * a), tekst(rad.h * b))
                ta(tekst(Lin(rad.v.a * a, rad.v.b)), tekst(rad.h * b))
                ta(tekst(Lin(rad.v.a * a, rad.v.b * b)), tekst(rad.h * a))
            }
        }
        for (k in -40..40) { ta("x", "$k".replace('-', '−')); for (n in 2..3) if (k % n != 0) ta("x", "$k/$n".replace('-', '−')) }
        val rot = forrige.rot!!
        for (r in listOf(forrige.v.b, forrige.h.b, neste.h.b, rot * verdi(2), rot + verdi(1), NULL_ - rot)) if (r.n.toInt() == 1) ta("x", tekst(r))
        for (t in listOf("3 + 4 = 8", "7 = 3 + 5", "5 = 6", "3 + 4 = 7", "2 < 1", "3 − 5 > 1", "1 < 2")) if (t.any { it in tegnene }) add(t)
    }

    @Test
    fun `hver gale linje blir funnet og faar en sann forklaring`() {
        val moenstre = ConcurrentHashMap<String, String>()
        val usanne = ConcurrentHashMap<String, String>()
        val sjekket = ConcurrentHashMap.newKeySet<String>()
        val stykker = typer.flatMap { type ->
            val lagere = Kategori.MATTE.lagere(if (type == "likningEnSide") Nivaa.TO else Nivaa.TRE)
            val random = Random(5)
            generateSequence { lagere.random(random)(random) }.filter { it.type == type }.distinctBy { it.sporsmal }.take(30).toList()
        }
        stykker.parallelStream().forEach { o ->
            val ark = o.ark as Likningsark
            val pris = o.type == "gammelPris"
            val fasit = if (o.form is Svarform.Ulikhet) Rad(o.svar) else Rad("x = ${o.svar}")
            val steg = (if (pris) emptyList() else listOf(o.sporsmal)) + o.losning.linjer.map { it.regning }.filter { 'x' in it }
            // Eleven kan også hoppe over et steg.
            val par = steg.zipWithNext().withIndex() + steg.zip(steg.drop(2)).withIndex()
            for ((nr, linjepar) in par) {
                val (forrige, neste) = linjepar.toList().map(::Rad)
                // I gammel pris prøver vi også hver linje som den første.
                for (somStart in if (pris) listOf(true, false) else listOf(nr == 0)) for (forsoket in forsok(forrige, neste)) {
                    val linjer = if (somStart) listOf(raa(forsoket)) else listOf(raa(forrige.tekst), raa(forsoket))
                    if (!ark.erFerdig(linjer.last())) throw AssertionError("kan ikke lese $forsoket")
                    // Regn på linja slik den vises, så også visningen blir kontrollert.
                    val n = Rad(ark.vis(linjer.last(), '□'))
                    val f = if (pris && somStart) null else forrige
                    val riktig = if (n.harX) n.rot == fasit.rot && n.retning == fasit.retning else n.stemmer
                    val feil = Linjeutregning(ark, linjer).feil
                    if (riktig || feil == null) {
                        if (!riktig || feil != null) usanne["$riktig ${o.type}"] = "${f?.tekst} → ${n.tekst}: riktig er $riktig, men appen sier ${feil?.forklaring}"
                        continue
                    }
                    val tekst = feil.forklaring
                    val ny = sjekket.add("$tekst ${fasit.rot}")
                    // Mønsteret samler forklaringer som bare har ulike tall.
                    fun monster() = "${if (pris) "pris" else if (n.tegn == '=') "likning" else "ulikhet"} " + tekst.replace(Regex("$atom(?![a-zæøå])( [+−·] $atom| : $atom)*"), "N")
                    try {
                        assertEquals(listOf(Rute(linjer.lastIndex, 0)), feil.ruter)
                        if (ny) {
                            sjekkTegn(tekst)
                            sjekkAlt(tekst, fasit.rot!!)
                            moenstre.putIfAbsent(monster(), "${f?.tekst} → ${n.tekst}: $tekst")
                        }
                        if (o.kjenteFeil.none { it.forklaring == tekst }) assertTrue(erSann(f, n, tekst), "ikke sant")
                    } catch (e: Throwable) {
                        usanne.putIfAbsent(monster(), "${f?.tekst} → ${n.tekst}: «$tekst» ${e.message}")
                    }
                }
            }
        }
        java.io.File("build/likningsforklaringer.txt").writeText(moenstre.entries.sortedBy { it.key }.joinToString("\n") { "${it.key.substringBefore(' ')} | ${it.value}" })
        assertTrue(usanne.isEmpty(), "${usanne.size} usanne\n" + usanne.values.take(25).joinToString("\n"))
    }

    @Test
    fun `forklarer de typiske feilene`() {
        fun forklaring(u: Linjeutregning, vararg linjer: String) = assertNotNull(u.skriv(*linjer).feil).forklaring
        val en = likning("3x + 5 = 20")
        assertEquals("Det ser ut som du trakk fra 5 på venstre side, men la til 5 på høyre side. Vi må gjøre det samme på begge sider.", forklaring(en, "3x = 25"))
        assertEquals("Det ser ut som du trakk fra 5 bare på venstre side. Vi må gjøre det samme på begge sider.", forklaring(en, "3x = 20"))
        assertEquals("20 − 5 = 15, ikke 14.", forklaring(en, "3x + 5 − 5 = 20 − 5", "3x = 14"))
        assertEquals("Det ser ut som du delte bare venstre side på 3. Vi må dele på 3 på begge sider: 15 : 3 = 5.", forklaring(en, "3x = 15", "x = 15"))
        assertEquals("Det ser ut som du trakk fra 3 på høyre side. 3x betyr 3 · x, så vi må dele på 3 på begge sider: 15 : 3 = 5.", forklaring(en, "3x = 15", "x = 12"))
        assertEquals("Når vi deler venstre side på 3, må vi dele høyre side på 3 også: 15 : 3 = 5, ikke 6.", forklaring(en, "3x = 15", "x = 6"))
        assertEquals("3 = 15 stemmer ikke. Mangler det en x?", forklaring(en, "3 = 15"))
        assertEquals("Vi kan ikke dele på 0.", forklaring(en, "3x/0 = 15/0"))
        assertEquals("Her skal vi dele på et tall, ikke på noe med x.", forklaring(en, "3x/x = 15/x"))
        assertEquals("Her skal vi ikke gange x med x.", forklaring(en, "x · x = 15"))

        val to = likning("5x − 4 = 2x + 8")
        assertEquals("Når vi trekker fra 2x på høyre side, må vi trekke fra 2x på venstre side også: 5x − 2x = 3x, ikke 4x.", forklaring(to, "4x − 4 = 8"))
        assertEquals("Det ser ut som du trakk fra 2x bare på høyre side. Vi må gjøre det samme på begge sider.", forklaring(to, "5x − 4 = 8"))
        assertContains(forklaring(likning("x/3 + 2 = 5"), "x + 2 = 15"), "Det ser ut som du ikke ganget 2 med 3.")

        val ulik = ulikhet("5 − 2x < 11")
        assertContains(forklaring(ulik, "−2x < 6", "x < −3"), "Det ser ut som du glemte å snu tegnet.")
        assertContains(forklaring(ulik, "−2x > 6"), "Det ser ut som du snudde tegnet.")
        assertEquals("Når vi bytter om på sidene, må vi snu tegnet også. −2x < 6 er det samme som 6 > −2x.", forklaring(ulik, "−2x < 6", "6 < −2x"))
        assertEquals("Når vi deler venstre side på −2, må vi dele høyre side på −2 også: 6 : (−2) = −3, ikke 3.", forklaring(ulik, "−2x < 6", "x > 3"))
    }

    /** Tabellene i docs/metodeguide.md, kapittel 7 og 9. */
    @Test
    fun `hint og forklaringer er som i metodeguiden`() {
        fun sjekk(u: Linjeutregning, sporsmal: String, tips: String, feil: String, forklaring: String) {
            val linjer = u.linjer.filter { it.isNotEmpty() }
            assertEquals(listOf(sporsmal, tips), (if (linjer.isEmpty()) u else u.nyLinje()).visHint().visHint().hinttekster)
            assertEquals(forklaring, assertNotNull((if (linjer.isEmpty()) u else u.nyLinje()).let { feil.replace(" ", "").fold(it, Linjeutregning::tast) }.feil).forklaring)
        }
        sjekk(likning("3x + 5 = 20"), "Hva må bort for at 3x skal stå alene?", "Trekk fra 5 på begge sider.", "3x = 25",
            "Det ser ut som du trakk fra 5 på venstre side, men la til 5 på høyre side. Vi må gjøre det samme på begge sider.")
        sjekk(likning("3x + 5 = 20").skriv("3x + 5 − 5 = 20 − 5"), "Kan du regne ut hver side for seg?", "3x + 5 − 5 = 3x. 20 − 5 = 15.", "3x = 14", "20 − 5 = 15, ikke 14.")
        sjekk(likning("3x + 5 = 20").skriv("3x = 15"), "3x betyr 3 · x. Hvordan får du x alene?", "Del på 3 på begge sider.", "x = 12",
            "Det ser ut som du trakk fra 3 på høyre side. 3x betyr 3 · x, så vi må dele på 3 på begge sider: 15 : 3 = 5.")
        sjekk(likning("5x − 4 = 2x + 8"), "Hvordan kan du få alle leddene med x på samme side?", "Trekk fra 2x på begge sider.", "5x − 4 = 8",
            "Det ser ut som du trakk fra 2x bare på høyre side. Vi må gjøre det samme på begge sider.")
        sjekk(likning("x/2 + x/3 = 5"), "Hva kan du gange med for å bli kvitt brøkene?", "Fellesnevneren er 6. Gang alle ledd med 6.", "3x + 2x = 5",
            "Det ser ut som du ganget bare venstre side med 6. Vi må gange med 6 på begge sider: 5 · 6 = 30.")
        sjekk(ulikhet("5 − 2x < 11").skriv("−2x < 6"), "−2x betyr −2 · x. Hvordan får du x alene?", "Del på −2 på begge sider. Da må du snu tegnet.", "x < −3",
            "Det ser ut som du glemte å snu tegnet. Når vi ganger eller deler med et negativt tall, må vi snu tegnet.")
        assertEquals("Når vi ganger alle leddene med 6, får vi 3x + 2x = 30, ikke 3x + 3x = 30.", likning("x/2 + x/3 = 5").skriv("3x + 3x = 30").feil?.forklaring)
        assertEquals("x/2 + x/3 = 5x/6, ikke 2x/5.", likning("x/2 + x/3 = 5").skriv("2x/5 = 5").feil?.forklaring)
        val pris = Linjeutregning(Prisark("Hva kostet den før?", 20, 720, 900, emptyList()))
        sjekk(pris, "Hvilken pris er 100 %, den gamle eller den nye?", "Den gamle prisen er 100 %. Da er 720 kr det samme som 80 % av x, altså 80/100 · x.", "0,2x = 720",
            "Det ser ut som du regnet med 20 %. Det er avslaget. 720 kr er 80 % av den gamle prisen.")
        assertNull(pris.skriv("720 : 0,8 = 900", "900").feil)
        assertTrue(ulikhet("5 − 2x < 11").skriv("−2x < 6", "x > 6 : (−2)".filter { it !in "()" }).ark.vis("x>6:−2", '□').endsWith("6 : (−2)"))
    }

    @Test
    fun `andre riktige maater blir godtatt`() {
        val pris = Linjeutregning(Prisark("Hva kostet den før?", 20, 720, 900, emptyList()))
        for ((u, linjer) in listOf(
            likning("3x + 5 = 20") to listOf("3x = 15", "15 : 3 = 5", "5 = x"),
            likning("3x + 5 = 20") to listOf("x = 5"),
            likning("3x + 5 = 20") to listOf("5"),
            likning("5x − 4 = 2x + 8") to listOf("−4 = −3x + 8", "−12 = −3x", "4 = x"),
            likning("x/2 + x/3 = 5") to listOf("3x/6 + 2x/6 = 5", "5x/6 = 5", "5x = 30", "x = 6"),
            likning("x/3 + 2 = 5") to listOf("3 · x/3 + 3 · 2 = 3 · 5", "x + 6 = 15", "x = 9"),
            ulikhet("5 − 2x < 11") to listOf("5 < 11 + 2x", "−6 < 2x", "−3 < x"),
            pris to listOf("100 − 20 = 80", "0,8x = 720", "x = 720/(0,8)", "x = 900"),
            pris to listOf("720 : 80 = 9", "9 · 100 = 900", "900"),
            pris to listOf("x − 0,2x = 720", "0,8 · x = 720", "900"),
            pris to listOf("x − 20/100 · x = 720", "x = 900"),
        )) {
            val ferdig = u.skriv(*linjer.toTypedArray())
            assertNull(ferdig.feil?.forklaring, "$linjer")
            assertEquals(linjer, ferdig.linjer.map { ferdig.ark.vis(it, '□') })
            assertTrue(ferdig.svar in listOf("5", "4", "6", "9", "900", "−3 < x"), ferdig.svar)
            assertTrue(ferdig.visHint().hinttekster.isEmpty(), "$linjer")
        }
    }

    @Test
    fun `forklarer feil i gammel pris`() {
        val o = finn(Kategori.MATTE, Nivaa.TRE) { it.type == "gammelPris" && "20 %" in it.sporsmal && it.svar == "900" }
        fun forklaring(vararg linjer: String) = assertNotNull(Linjeutregning(o.ark as Linjeark).skriv(*linjer).feil).forklaring
        assertEquals("Det ser ut som du regnet med 20 %. Det er avslaget. 720 kr er 80 % av den gamle prisen.", forklaring("0,2x = 720"))
        assertEquals("Det ser ut som du regnet med 120 %. Men prisen gikk ned, så 720 kr er 80 % av den gamle prisen.", forklaring("1,2x = 720"))
        assertContains(forklaring("864"), "Det ser ut som du la til 20 % av 720 kr.")
        assertContains(forklaring("80x = 720"), "prosent betyr hundredel")
        assertEquals("Hvis den gamle prisen var 800 kr, ville den nye blitt 80 % av det, altså 640 kr. Men den nye prisen er 720 kr.", forklaring("x = 800"))
        assertEquals("100 − 20 = 80, ikke 70.", forklaring("100 − 20 = 70"))
        assertEquals("Det ser ut som du ganget bare venstre side med 100. Vi må gange med 100 på begge sider: 720 · 100 = 72 000.".replace("72 000", "72\u00A0000"), forklaring("80/100 · x = 720", "80x = 720"))
        assertContains(forklaring("0,8x = 720", "x = 576"), "Det ser ut som du ganget høyre side med 0,8. 0,8x betyr 0,8 · x")
    }

    @Test
    fun `svaret maa vaere ferdig regnet ut`() {
        fun sjekk(o: Oppgave, vararg linjer: String) = Runde(Kategori.MATTE, o.nivaa, listOf(o)).regn { (it as Linjeutregning).skriv(*linjer) }.let { it.svar(it.utregning!!.svar) }
        val o = finn(Kategori.MATTE, Nivaa.TO) { it.type == "likningEnSide" && it.sporsmal == "3x + 5 = 20" }
        assertEquals(Vurdering.Ufullstendig, sjekk(o, "3x = 15").vurdering)
        assertEquals(Vurdering.Ufullstendig, sjekk(o, "x = 15/3").vurdering)
        assertEquals(Vurdering.Ufullstendig, sjekk(o, "x = 20 − 15").vurdering)
        assertEquals(Vurdering.Ufullstendig, sjekk(o, "x = 5", "15 : 3 = 5").vurdering)
        assertEquals(Vurdering.Riktig(), sjekk(o, "3x = 15", "x = 5").vurdering)
        assertEquals(listOf(Utfall.RIKTIG), sjekk(o, "5").utfall)
        assertContains(assertIs<Vurdering.Riktig>(sjekk(o, "3x = 14", "x = 5").vurdering).merknad!!, "Men det er en feil i utregningen.")
        val galt = assertIs<Vurdering.Galt>(sjekk(o, "3x = 25", "x = 25/3").vurdering)
        assertContains(galt.forklaring!!, "la til 5 på høyre side")
        assertEquals(listOf(Rute(0, 0)), galt.ruter)

        val u = finn(Kategori.MATTE, Nivaa.TRE) { it.type == "ulikhet" && it.svar == "x > −3" }
        assertEquals(Vurdering.Ufullstendig, sjekk(u, u.sporsmal).vurdering)
        assertEquals(Vurdering.Riktig(), sjekk(u, "x > −3").vurdering)
        assertEquals(Vurdering.Riktig(), sjekk(u, "−3 < x").vurdering)
        assertIs<Vurdering.Galt>(sjekk(u, "x < −3").vurdering)
        assertIs<Vurdering.Galt>(sjekk(u, "x > 7").vurdering)
    }

    @Test
    fun `sier hva som mangler`() {
        fun mangel(u: Linjeutregning, taster: String) = taster.fold(u, Linjeutregning::tast).mangel
        assertEquals("En av linjene er ikke skrevet ferdig.", mangel(likning("3x + 5 = 20"), "3x="))
        assertEquals("En av linjene er ikke skrevet ferdig.", mangel(likning("3x + 5 = 20"), "3x+"))
        assertEquals("En av linjene mangler et likhetstegn.", mangel(likning("3x + 5 = 20"), "3x"))
        assertEquals("En av linjene mangler < eller >.", mangel(ulikhet("5 − 2x < 11"), "5"))
        assertEquals("Den siste linja er ikke et ferdig svar. Fortsett til det står x = og et tall.", mangel(likning("3x + 5 = 20"), "3x=15"))
        assertEquals("Den siste linja er ikke et ferdig svar. Fortsett til det står x < eller x > og et tall.", mangel(ulikhet("5 − 2x < 11"), "−2x<6"))
    }

    @Test
    fun `man kan bare skrive det som gir mening`() {
        fun tast(taster: String, u: Linjeutregning = likning("3x + 5 = 20")) = taster.fold(u, Linjeutregning::tast).linjer[0]
        for ((taster, linje) in listOf(
            "+·:/=" to "", "3x5" to "3x", "3xx" to "3x", "3x+−5" to "3x−5", "3x−−5" to "3x−5", "3x·+5" to "3x+5", "3x==15" to "3x=15",
            "3x=15=2" to "3x=152", "3x=+15" to "3x=15", "3x=−−15" to "3x=15", "3·−4=2" to "3·−4=2", "3x//3" to "3x/3", "05" to "5",
            "3x+=" to "3x+", "3x=15/−3" to "3x=15/−3", "1234567" to "123456", "3x<5" to "3x5".take(2),
        )) assertEquals(linje, tast(taster), taster)
        assertEquals("x>5", tast("x<>5", ulikhet("5 − 2x < 11")))
        assertEquals("0,8x", tast(",8x"))
        assertEquals("0,8", tast("0,,8"))
        assertEquals(26, tast("1+2+3+4+5+6+7+8+9+1+2+3+4+5+6+7").length)
        val ark = likning("3x + 5 = 20").ark
        for ((linje, vist) in listOf("3·−" to "3 · (−□)", "3x/" to "3x/□", "3x+" to "3x + ", "3x=" to "3x = ", "−2x/−2" to "(−2x)/(−2)", "80x=72000" to "80x = 72\u00A0000", "0,8x/0,8" to "(0,8x)/(0,8)")) {
            assertEquals(vist, ark.vis(linje, '□'))
        }
    }
}
