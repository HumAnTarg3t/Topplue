package no.topplue.oppgaver

import java.math.BigDecimal

// Leser og skriver likninger og ulikheter med x, slik eleven skriver dem på et linjeark.

internal val NULL = Brok.av(0, 1)
internal val EN = Brok.av(1, 1)

private const val LIKHETSTEGN = "=<>"
private const val REGNETEGN = "+$MINUS·:"

/** Uttrykket [x] · x + [tall]. */
internal data class Lineaer(val x: Brok, val tall: Brok) {
    operator fun plus(l: Lineaer) = Lineaer(x + l.x, tall + l.tall)

    operator fun minus(l: Lineaer) = Lineaer(x - l.x, tall - l.tall)

    operator fun times(k: Brok) = Lineaer(x * k, tall * k)

    fun medX(verdi: Brok): Brok = x * verdi + tall
}

private val gyldigAtom = Regex("""(−?)(\d+(?:,\d+)?)?(x?)""")

/** Et tall, x eller et tall foran x, kanskje med minus foran. */
internal class Atom private constructor(val tall: Brok, val medX: Boolean, val desimal: Boolean) {
    val verdi get() = if (medX) Lineaer(tall, NULL) else Lineaer(NULL, tall)

    companion object {
        fun les(tekst: String): Atom? {
            val (minus, tall, x) = gyldigAtom.matchEntire(tekst)?.destructured ?: return null
            if (tall.isEmpty() && x.isEmpty()) return null
            val verdi = if (tall.isEmpty()) EN else lesBrok(tall)!!
            return Atom(if (minus.isEmpty()) verdi else -verdi, x.isNotEmpty(), ',' in tall)
        }
    }
}

/** Et tall eller en brøk, med eller uten x. */
internal class Faktor(val teller: Atom, val nevner: Atom?) {
    val verdi: Lineaer? = when {
        nevner == null -> teller.verdi
        nevner.medX -> null
        else -> EN.delt(nevner.tall)?.let { teller.verdi * it }
    }

    /** Usann når brøken kan forkortes eller regnes ut. */
    val erForkortet: Boolean = nevner == null || (
        !teller.desimal && !nevner.desimal && nevner.tall > EN && verdi != null &&
            Brok.av(teller.tall.teller, nevner.tall.teller).nevner == nevner.tall.teller
        )
}

/** Faktorer med gange- og deletegn mellom, og fortegnet foran. */
internal class Ledd(val negativt: Boolean, val faktorer: List<Faktor>, val tegn: List<Char>) {
    private val divisorer = faktorer.mapNotNull { it.nevner?.verdi } + faktorer.drop(1).filterIndexed { nr, _ -> tegn[nr] == ':' }.mapNotNull { it.verdi }

    val verdi: Lineaer? = run {
        var produkt = faktorer[0].verdi ?: return@run null
        for ((nr, t) in tegn.withIndex()) {
            val neste = faktorer[nr + 1].verdi ?: return@run null
            produkt = when {
                t == ':' -> if (neste.x.erNull) produkt * (EN.delt(neste.tall) ?: return@run null) else return@run null
                neste.x.erNull -> produkt * neste.tall
                produkt.x.erNull -> neste * produkt.tall
                else -> return@run null
            }
        }
        if (negativt) produkt * -EN else produkt
    }

    /** Hvorfor leddet ikke kan regnes ut. */
    val umulig: String? = if (verdi != null) null else when {
        divisorer.any { it.x.erNull && it.tall.erNull } -> "Vi kan ikke dele på 0."
        divisorer.any { !it.x.erNull } -> "Her skal vi dele på et tall, ikke på noe med x."
        else -> "Her skal vi ikke gange x med x."
    }

    /** «80/100 · x» regnes som ferdig, for det er slik vi skriver prosent av x. */
    val erForenklet: Boolean = when (faktorer.size) {
        1 -> faktorer[0].erForkortet
        2 -> tegn[0] == '·' && !faktorer[0].teller.medX && faktorer[1].let { it.nevner == null && it.teller.medX && it.teller.tall == EN }
        else -> false
    }
}

/** Én side av en likning eller ulikhet. */
internal class Side(val tekst: String, val ledd: List<Ledd>) {
    val umulig: String? = ledd.firstNotNullOfOrNull { it.umulig }
    private val sum = if (umulig != null) null else ledd.map { it.verdi!! }.reduce(Lineaer::plus)
    val verdi: Lineaer get() = checkNotNull(sum) { umulig!! }
    val harX = 'x' in tekst

    /** Sann når det ikke er noe mer å trekke sammen eller regne ut. */
    val erForenklet: Boolean = umulig == null && ledd.all { it.erForenklet } &&
        ledd.count { !it.verdi!!.x.erNull } <= 1 && ledd.count { it.verdi!!.x.erNull } <= 1 && (ledd.size == 1 || ledd.none { it.verdi == Lineaer(NULL, NULL) })

    override fun toString() = visSide(tekst)
}

/** Alle x som passer: «x = 5» eller «x > −3». */
internal data class Losningsmengde(val tegn: Char, val tall: Brok)

internal fun snudd(tegn: Char): Char = when (tegn) { '<' -> '>'; '>' -> '<'; else -> tegn }

internal class Likning(val venstre: Side, val tegn: Char, val hoyre: Side) {
    val v get() = venstre.verdi
    val h get() = hoyre.verdi
    val harX = venstre.harX || hoyre.harX
    val umulig: String? = venstre.umulig ?: hoyre.umulig

    /** Null når x blir borte, eller når en av sidene ikke kan regnes ut. */
    val losning: Losningsmengde? = if (umulig != null) null else (v - h).let { d ->
        (-d.tall).delt(d.x)?.let { Losningsmengde(if (d.x.fortegn > 0) tegn else snudd(tegn), it) }
    }

    /** Sann når x står alene på den ene siden, og et ferdig utregnet tall står på den andre. */
    val erLost: Boolean = umulig == null && listOf(venstre to hoyre, hoyre to venstre).any { (x, tall) -> x.tekst == "x" && !tall.harX && tall.erSvar() }

    /** Et regnestykke uten x stemmer eller stemmer ikke. */
    val stemmer: Boolean get() = when (tegn) { '=' -> v == h; '<' -> v.tall < h.tall; else -> v.tall > h.tall }

    override fun toString() = "$venstre $tegn $hoyre"
}

/** 25/3 er et svar, for det kan ikke skrives som et helt tall. 15/3 må regnes ut. */
private fun Side.erSvar() = ledd.size == 1 && ledd[0].faktorer.size == 1 && ledd[0].faktorer[0].let { f ->
    f.nevner == null || (!f.teller.desimal && !f.nevner.desimal && !verdi.tall.erHeltall)
}

/** Deler siden i faktorer med regnetegn mellom. Et minus er et fortegn når det ikke står noe foran det som kan trekkes fra. */
private fun del(side: String): List<String> {
    val deler = mutableListOf(StringBuilder())
    for ((nr, tegn) in side.withIndex()) {
        if (tegn in REGNETEGN && !erFortegn(side, nr)) {
            deler += StringBuilder().append(tegn)
            deler += StringBuilder()
        } else {
            deler.last().append(tegn)
        }
    }
    return deler.map { it.toString() }
}

private fun erFortegn(tekst: String, plass: Int) = tekst[plass] == MINUS && (plass == 0 || tekst[plass - 1] in "$LIKHETSTEGN·:/")

private fun lesSide(tekst: String): Side? {
    val deler = del(tekst)
    val ledd = mutableListOf<Ledd>()
    var faktorer = mutableListOf<Faktor>()
    var tegn = mutableListOf<Char>()
    var negativt = false
    for ((nr, del) in deler.withIndex()) {
        if (nr % 2 == 0) {
            val teller = Atom.les(del.substringBefore('/')) ?: return null
            faktorer += Faktor(teller, if ('/' in del) Atom.les(del.substringAfter('/')) ?: return null else null)
        } else if (del[0] in "·:") {
            tegn += del[0]
        } else {
            ledd += Ledd(negativt, faktorer, tegn)
            faktorer = mutableListOf()
            tegn = mutableListOf()
            negativt = del[0] == MINUS
        }
    }
    return Side(tekst, ledd + Ledd(negativt, faktorer, tegn))
}

/** Leser en linje uten mellomrom. Gir null når den ikke er skrevet ferdig. */
internal fun lesLikning(linje: String): Likning? {
    val plass = linje.indexOfFirst { it in LIKHETSTEGN }
    if (plass == -1) return null
    return Likning(lesSide(linje.take(plass)) ?: return null, linje[plass], lesSide(linje.drop(plass + 1)) ?: return null)
}

/** Leser et ferdig svar som «x > −3» eller «−3 < x». */
internal fun lesLosning(tekst: String): Losningsmengde? = lesLikning(tekst.filterNot { it in " ()" })?.takeIf { it.erLost }?.losning

private val langtTall = Regex("""\d{5,}""")

private fun visAtom(tekst: String, tomPlass: Char) =
    langtTall.replace(tekst) { BigDecimal(it.value).norsk() }.let { if (it.isEmpty() || it == "$MINUS") it + tomPlass else it }

private fun visFaktor(tekst: String, etterGange: Boolean, tomPlass: Char): String {
    if ('/' !in tekst) return visAtom(tekst, tomPlass).let { if (etterGange && it.startsWith(MINUS)) "($it)" else it }
    // Brøkstreken holder uttrykkene sammen på skjermen, men i teksten må de ha parentes.
    return listOf(tekst.substringBefore('/'), tekst.substringAfter('/')).joinToString("/") { del ->
        visAtom(del, tomPlass).let { if (MINUS in it || ',' in it) "($it)" else it }
    }
}

private fun visSide(tekst: String, tomPlass: Char = '□'): String {
    val deler = del(tekst)
    return deler.withIndex().joinToString("") { (nr, del) ->
        when {
            nr % 2 == 1 -> " $del "
            del.isEmpty() -> ""
            else -> visFaktor(del, nr > 0 && deler[nr - 1] in "·:", tomPlass)
        }
    }
}

/** Linja med mellomrom rundt tegnene og parentes rundt negative tall etter gange og dele. */
internal fun visLikning(linje: String, tomPlass: Char): String {
    val plass = linje.indexOfFirst { it in LIKHETSTEGN }
    if (plass == -1) return visSide(linje, tomPlass)
    return "${visSide(linje.take(plass), tomPlass)} ${linje[plass]} ${visSide(linje.drop(plass + 1), tomPlass)}"
}

private const val MAKS_SIFRE = 6
private const val MAKS_TEGN = 26

/** Linja etter et tastetrykk. [tegnene] er likhetstegnet eller ulikhetstegnene som hører til oppgaven. */
internal fun skrivLikning(linje: String, tegn: Char, tegnene: String): String {
    val side = linje.takeLastWhile { it !in LIKHETSTEGN }
    val faktor = del(side).last()
    val atom = faktor.substringAfter('/').removePrefix("$MINUS")
    val sist = linje.lastOrNull()
    val etterTall = sist != null && (sist.isDigit() || sist == 'x')
    val ny = when (tegn) {
        in '0'..'9' -> when {
            'x' in atom || atom.count { it.isDigit() } == MAKS_SIFRE -> linje
            atom == "0" -> linje.dropLast(1) + tegn
            else -> linje + tegn
        }
        'x' -> if ('x' in atom || sist == ',') linje else linje + tegn
        ',' -> if (',' in atom || 'x' in atom) linje else if (atom.isEmpty()) "${linje}0," else linje + tegn
        '/' -> if (etterTall && '/' !in faktor) linje + tegn else linje
        MINUS -> when {
            etterTall -> linje + tegn
            sist == '+' -> linje.dropLast(1) + tegn
            // Et minus til tar bort fortegnet igjen.
            sist == MINUS -> if (erFortegn(linje, linje.lastIndex)) linje.dropLast(1) else linje
            sist == ',' -> linje
            else -> linje + tegn
        }
        '+', '·', ':' -> when {
            etterTall -> linje + tegn
            sist != null && sist in REGNETEGN && !erFortegn(linje, linje.lastIndex) -> linje.dropLast(1) + tegn
            else -> linje
        }
        in tegnene -> when {
            sist != null && sist in LIKHETSTEGN -> linje.dropLast(1) + tegn
            etterTall && linje.none { it in LIKHETSTEGN } -> linje + tegn
            else -> linje
        }
        else -> linje
    }
    return if (ny.length > MAKS_TEGN) linje else ny
}

/** Skriver tall og uttrykk i forklaringene. Med [desimal] skriver vi 0,8 og ikke 4/5. */
internal class Skriver(private val desimal: Boolean) {
    fun tall(b: Brok): String = when {
        b.erHeltall -> BigDecimal(b.teller).norsk()
        desimal -> desimaltall(b) ?: brok(b)
        else -> brok(b)
    }

    /** Er brøken negativ, står minustegnet i telleren. */
    private fun brok(b: Brok) = if (b.fortegn < 0) "($MINUS${b.teller.abs()})/${b.nevner}" else "${b.teller}/${b.nevner}"

    /** Null når tallet ikke kan skrives med høyst tre desimaler. */
    private fun desimaltall(b: Brok): String? {
        val tusendeler = b * Brok.av(1000, 1)
        return if (tusendeler.erHeltall) BigDecimal(tusendeler.teller, 3).norsk() else null
    }

    fun iParentes(b: Brok) = tall(b).let { if (it.startsWith(MINUS)) "($it)" else it }

    /** Leddet med [a] foran x. */
    fun x(a: Brok): String = when {
        a.erNull -> "0"
        a == EN -> "x"
        '/' in tall(a) -> x(Brok.av(a.teller, EN.nevner)).let { if (a.fortegn < 0) "($it)" else it } + "/${a.nevner}"
        a.fortegn < 0 -> "$MINUS${x(-a)}"
        else -> "${tall(a)}x"
    }

    fun uttrykk(l: Lineaer): String = when {
        l.x.erNull -> tall(l.tall)
        l.tall.erNull -> x(l.x)
        else -> "${x(l.x)} ${if (l.tall.fortegn < 0) MINUS else '+'} ${tall(l.tall.abs)}"
    }
}
