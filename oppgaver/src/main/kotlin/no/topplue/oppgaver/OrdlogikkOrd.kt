package no.topplue.oppgaver

// Ordene er kontrollert med verktoy/kontroller_ordlogikk.py. Kjør det på nytt når noe endres.

/** Fellesnavnet, hva én av dem er, hva flere av dem er, ordene, og hva gruppa ligner på. Et ord står bare i én gruppe. */
internal val GRUPPER = tabell("""
    fugl | en fugl | fugler | spurv, kråke, måke, ørn, ugle, svane, trost | dyr
    fisk | en fisk | fisk | laks, torsk, sei, makrell, sild, ørret, hyse | dyr
    pattedyr | et pattedyr | pattedyr | hval, flaggermus, ku, mus, sel, bjørn, elg | dyr
    krypdyr | et krypdyr | krypdyr | slange, øgle, skilpadde, krokodille | dyr
    insekt | et insekt | insekter | maur, bie, veps, flue, mygg, bille | dyr
    skalldyr | et skalldyr | skalldyr | reke, krabbe, hummer, kreps | dyr
    tre | et tre | trær | bjørk, gran, furu, eik, osp, rogn | plante
    frukt | en frukt | frukter | eple, pære, banan, appelsin, plomme, sitron | plante
    grønnsak | en grønnsak | grønnsaker | gulrot, blomkål, brokkoli, kålrot, løk, selleri | plante
    møbel | et møbel | møbler | stol, bord, sofa, seng, kommode, hylle | ting
    verktøy | et verktøy | verktøy | hammer, sag, skrutrekker, tang, meisel, øks | ting
    kjøretøy | et kjøretøy | kjøretøy | bil, buss, traktor, motorsykkel, moped, trikk | ting
    instrument | et instrument | instrumenter | fiolin, trompet, piano, gitar, tromme, cello | ting
    klesplagg | et klesplagg | klesplagg | genser, bukse, skjorte, jakke, kjole, skjørt | ting
    farge | en farge | farger | rød, blå, grønn, gul, lilla, brun | annet
    metall | et metall | metaller | jern, gull, sølv, kobber, aluminium, bly | annet
    yrke | et yrke | yrker | lærer, lege, snekker, baker, frisør, journalist | annet
    idrett | en idrett | idretter | fotball, håndball, svømming, skihopping, langrenn, friidrett | annet
    kroppsdel | en kroppsdel | kroppsdeler | arm, kne, albue, øre, nese, skulder | annet
    nedbør | nedbør | nedbør | regn, snø, hagl, sludd, yr | annet
""")

/** Gruppa, ordet som ikke hører til den, og hvorfor. */
internal val UTENFOR = tabell("""
    fugl | flaggermus | Flaggermusa er et pattedyr. Den har vinger, men verken fjær eller nebb.
    fugl | sommerfugl | Sommerfuglen er et insekt, uansett hva navnet prøver å få deg til å tro.
    fugl | fly | Et fly er en maskin. Det kan fly, men det legger ikke egg.
    fisk | hval | Hvalen er et pattedyr. Den puster med lunger og må opp for å hente luft.
    fisk | sel | Selen er et pattedyr. Den puster med lunger og har pels.
    fisk | reke | Reka er et skalldyr.
    pattedyr | krokodille | Krokodilla er et krypdyr, og den legger egg.
    pattedyr | pingvin | Pingvinen er en fugl. Den kan ikke fly, men den legger egg og har fjær.
    pattedyr | frosk | Frosken er et amfibium. Den begynner livet som rumpetroll i vann.
    krypdyr | padde | Padda er et amfibium. Den har fuktig hud og ikke skjell.
    krypdyr | meitemark | Meitemarken er en leddorm. Den har ikke skjelett.
    krypdyr | ål | Ålen er en fisk, selv om den ligner på en slange.
    insekt | edderkopp | Edderkoppen har åtte bein. Insekter har seks. Tellingen får noen andre ta.
    insekt | snegl | Sneglen er et bløtdyr. Den har ikke bein i det hele tatt.
    insekt | spurv | Spurven er en fugl. Den spiser insekter.
    skalldyr | torsk | Torsken er en fisk. Den har skjell, ikke skall.
    skalldyr | manet | Maneten er et nesledyr. Den er helt myk, og har ikke noe skall.
    skalldyr | skilpadde | Skilpadda er et krypdyr. Den har skall, men skalldyr er dyr som reker og krabber.
    tre | løvetann | Løvetann er en blomst.
    tre | kongle | Kongla vokser på et tre, men er ikke et tre selv.
    tre | planke | Planken er laget av et tre. Den vokser ikke lenger.
    frukt | potet | Poteten vokser under jorda og er en knoll, ikke en frukt.
    frukt | brød | Brød er bakt av mel. Det vokser ikke på trær.
    frukt | gulrot | Gulrota er en rot, og vi regner den som en grønnsak.
    grønnsak | sopp | Sopp er ikke en plante engang. Den hører til et eget rike.
    grønnsak | pære | Pæra vokser på et tre og er en frukt.
    grønnsak | sjokolade | Sjokolade er godteri. Du kan prøve å argumentere, men ordboka gir seg ikke.
    møbel | vindu | Vinduet er en del av huset. Det blir med på salget.
    møbel | trapp | Trappa er en del av huset, og ikke noe du flytter på.
    møbel | gulv | Gulvet er en del av rommet. Møblene står på det.
    verktøy | spiker | Spikeren er det du slår på. Hammeren er verktøyet.
    verktøy | murstein | Mursteinen er noe du bygger av, ikke noe du bygger med.
    verktøy | snekker | En snekker er et yrke. Snekkeren bruker verktøyet.
    kjøretøy | garasje | I garasjen står kjøretøyet. Den bør stå stille.
    kjøretøy | robåt | En robåt er et fartøy. Den går på vann.
    kjøretøy | motor | Motoren er en del av kjøretøyet. Alene kommer den ikke langt.
    instrument | høyttaler | Høyttaleren spiller av lyd, men ingen spiller på den.
    instrument | dirigent | Dirigenten leder orkesteret, og lager ikke en lyd.
    instrument | note | Noten viser hvilken tone du skal spille.
    klesplagg | koffert | I kofferten legger du klærne.
    klesplagg | symaskin | Med symaskinen lager du klær. Den er vond å ha på seg.
    klesplagg | paraply | Paraplyen holder deg tørr, men du har den ikke på deg.
    farge | rund | Rund er en form.
    farge | stripete | Stripete er et mønster. Stripene kan ha alle slags farger.
    farge | tung | Tung sier noe om vekta.
    metall | glass | Glass er laget av sand.
    metall | plast | Plast er som regel laget av olje.
    metall | diamant | Diamanten er en edelstein. Den er hard, men ikke et metall.
    yrke | nabo | Nabo er noe du er, men ingen betaler deg for det.
    yrke | onkel | Onkel er en i familien. Lønna er dårlig.
    yrke | pasient | Pasienten er den legen behandler.
    idrett | medalje | Medaljen er premien.
    idrett | stadion | På et stadion driver man idrett.
    idrett | tilskuer | Tilskueren ser på. Det er slitsomt nok.
    kroppsdel | vott | Votten har du utenpå hånda.
    kroppsdel | parykk | Parykken sitter på hodet, men den kan tas av. Ikke prøv det med hodet.
    kroppsdel | ring | Ringen sitter på fingeren, men den er et smykke.
    nedbør | tåke | Tåke er små vanndråper som svever i lufta. Nedbør faller ned.
    nedbør | vind | Vind er luft som flytter på seg.
    nedbør | torden | Torden er lyden av et lyn.
""")

/** Ordklasse, temaer, ordet, et ord som betyr nesten det samme, og det motsatte. Ord som deler et tema, kommer aldri i samme oppgave. */
internal val ORDTREKLOVER = tabell("""
    adjektiv | mot | modig | tapper | feig
    adjektiv | folk | gavmild | raus | gjerrig
    adjektiv | penger | dyr | kostbar | billig
    adjektiv | penger | rik | velstående | fattig
    adjektiv | fart | rask | hurtig | langsom
    adjektiv | humør | glad | lykkelig | trist
    adjektiv | humør | sur | gretten | blid
    adjektiv | arbeid | flittig | arbeidsom | lat
    adjektiv | renhet | skitten | møkkete | ren
    adjektiv | størrelse | stor | svær | liten
    adjektiv | størrelse | sterk | kraftig | svak
    adjektiv | størrelse, humør, hode | vanskelig | innviklet | enkel
    adjektiv | fare | farlig | risikabel | trygg
    adjektiv | lyd | bråkete | høylytt | stille
    adjektiv | hode | smart | intelligent | dum
    adjektiv | sannhet | ærlig | oppriktig | løgnaktig
    adjektiv | sannhet | ekte | genuin | falsk
    adjektiv | søvn | trøtt | søvnig | våken
    adjektiv | vann | våt | gjennomvåt | tørr
    adjektiv | interesse | spennende | interessant | kjedelig
    adjektiv | utseende | vakker | nydelig | stygg
    adjektiv | mat | mett | forsynt | sulten
    adjektiv | arbeid | nøyaktig | presis | slurvete
    adjektiv | interesse | sjelden | uvanlig | alminnelig
    adjektiv | åpenhet | hemmelig | fortrolig | offentlig
    adjektiv | varighet | midlertidig | foreløpig | varig
    adjektiv | folk | beskjeden | ydmyk | skrytete
    adjektiv | folk | snill | vennlig | slem
    adjektiv | folk, hode | høflig | dannet | frekk
    verb | tid | begynne | starte | slutte
    verb | arbeid | bygge | konstruere | rive
    verb | kamp | vinne | seire | tape
    verb | kamp | angripe | overfalle | forsvare
    verb | hode | huske | minnes | glemme
    verb | lov | forby | nekte | tillate
    verb | hjelp | hjelpe | bistå | hindre
    verb | mengde | samle | sanke | spre
    verb | mengde | øke | vokse | minke
    verb | mengde | løfte | heve | senke
    verb | mening | rose | berømme | kritisere
    verb | mening | hate | avsky | elske
    verb | penger | kjøpe | handle | selge
    verb | dør | stenge | lukke | åpne
    verb | humør | gråte | hulke | le
    substantiv | kamp | krig | strid | fred
    substantiv | kamp | seier | triumf | nederlag
    substantiv | folk | venn | kamerat | fiende
    substantiv | tid | begynnelse | start | slutt
    substantiv | nytte | fordel | gode | ulempe
    substantiv | humør, kamp | glede | fryd | sorg
    substantiv | sannhet | løgn | skrøne | sannhet
    substantiv | fare, kamp | fare | risiko | trygghet
    substantiv | lyd, kamp | bråk | støy | stillhet
    substantiv | penger, nytte, kamp | fortjeneste | profitt | tap
    substantiv | penger | mangel | knapphet | overflod
    substantiv | mot | mot | tapperhet | feighet
""")

/**
 * Sammenhengen, de to ordene, sammenhengen som setning, og et ord som hører til det første på en annen måte, med forklaring.
 * De andre gale svarene kommer fra par med samme sammenheng. Etter «ikke» står de som også kunne vært riktige.
 */
internal val ORDPAR = tabell("""
    unge | ku | kalv | Ungen til ei ku heter kalv. | melk | Melk er noe vi får fra kua.
    unge | sau | lam | Ungen til en sau heter lam. | ull | Ull er noe vi får fra sauen.
    unge | hest | føll | Ungen til en hest heter føll. | stall | Stallen er der hesten bor.
    unge | geit | kje | Ungen til ei geit heter kje. | horn | Horn er noe geita har på hodet.
    unge | hund | valp | Ungen til en hund heter valp. | bånd | Båndet er til å holde hunden i.
    unge | høne | kylling | Ungen til ei høne heter kylling. | egg | Egget er noe høna legger.
    lyd | hund | bjeffe | Når hunden lager lyd, sier vi at den bjeffer. | logre | Logre er det hunden gjør med halen.
    lyd | katt | mjaue | Når katta lager lyd, sier vi at den mjauer. | klore | Klore er det katta gjør med klørne, og ofte med sofaen.
    lyd | ku | raute | Når kua lager lyd, sier vi at den rauter. | beite | Beite er det kua gjør når den spiser gress.
    lyd | hest | vrinske | Når hesten lager lyd, sier vi at den vrinsker. | galoppere | Galoppere er det hesten gjør når den løper fort.
    lyd | gris | grynte | Når grisen lager lyd, sier vi at den grynter. | rulle | Rulle er det grisen gjør i søla.
    lyd | hane | gale | Når hanen lager lyd, sier vi at den galer. | flakse | Flakse er det hanen gjør med vingene.
    lyd | frosk | kvekke | Når frosken lager lyd, sier vi at den kvekker. | hoppe | Hoppe er det frosken gjør med beina.
    hjem | fugl | rede | Fuglen holder til i et rede. | vinge | Vingen er en del av fuglen.
    hjem | bie | kube | Bia holder til i en kube. | honning | Honning er det biene lager.
    hjem | maur | tue | Mauren holder til i ei tue. | barnål | Barnåla er det mauren bygger med. | ikke rede
    hjem | bjørn | hi | Bjørnen holder til i et hi om vinteren. | labb | Labben er en del av bjørnen.
    hjem | hest | stall | Hesten holder til i en stall. | sal | Salen er det rytteren sitter på.
    hjem | edderkopp | nett | Edderkoppen holder til i et nett. | flue | Flua er det edderkoppen fanger.
    arbeidssted | lærer | skole | Læreren arbeider på en skole. | elev | Eleven er den læreren underviser.
    arbeidssted | lege | sykehus | Legen kan arbeide på et sykehus. | medisin | Medisin er noe legen gir. | ikke skole
    arbeidssted | bonde | gård | Bonden arbeider på en gård. | traktor | Traktoren er det bonden kjører.
    arbeidssted | skuespiller | teater | Skuespilleren arbeider på et teater. | rolle | Rollen er det skuespilleren spiller.
    arbeidssted | baker | bakeri | Bakeren arbeider i et bakeri. | brød | Brødet er det bakeren lager.
    arbeidssted | dommer | domstol | Dommeren arbeider i en domstol. | lov | Loven er det dommeren følger.
    redskap | snekker | hammer | Snekkeren bruker en hammer i arbeidet. | hus | Huset er det snekkeren bygger.
    redskap | maler | pensel | Maleren bruker en pensel i arbeidet. | vegg | Veggen er det maleren maler.
    redskap | frisør | saks | Frisøren bruker ei saks i arbeidet. | hår | Håret er det frisøren klipper. | ikke pensel
    redskap | fotograf | kamera | Fotografen bruker et kamera i arbeidet. | bilde | Bildet er det fotografen tar.
    redskap | kokk | gryte | Kokken bruker ei gryte i arbeidet. | middag | Middagen er det kokken lager. | ikke pensel, saks
    redskap | gartner | spade | Gartneren bruker en spade i arbeidet. | blomst | Blomsten er det gartneren planter. | ikke saks
    redskap | fisker | garn | Fiskeren bruker et garn i arbeidet. | torsk | Torsken er det fiskeren vil ha tak i.
    bruk | penn | skrive | Pennen bruker vi til å skrive. | låne | Låne er det du gjør med en penn du aldri leverer tilbake. | ikke male
    bruk | saks | klippe | Saksa bruker vi til å klippe. | slipe | Slipe er det vi gjør med saksa når den er sløv.
    bruk | spade | grave | Spaden bruker vi til å grave. | ruste | Ruste er det spaden gjør når den står ute.
    bruk | kost | feie | Kosten bruker vi til å feie. | lene | Lene er det vi gjør med kosten når vi tar pause. | ikke male
    bruk | nål | sy | Nåla bruker vi til å sy. | miste | Miste er det vi gjør med nåla. Så leter vi med bare føtter.
    bruk | øks | hogge | Øksa bruker vi til å hogge. | bære | Bære er det vi gjør med øksa på vei til skogen.
    bruk | pensel | male | Penselen bruker vi til å male. | tørke | Tørke er det malingen gjør etterpå. | ikke skrive
    del | finger | hånd | En finger er en del av ei hånd. | negl | Neglen er en del av fingeren, og ikke omvendt.
    del | tå | fot | Ei tå er en del av en fot. | sokk | Sokken har du utenpå tærne.
    del | side | bok | En side er en del av ei bok. | tekst | Teksten er det som står på siden. | ikke hus
    del | bokstav | ord | En bokstav er en del av et ord. | skrift | Skrift er mange bokstaver, men ikke noe bokstaven er en del av. | ikke bok
    del | mast | seilbåt | Masta er en del av en seilbåt. | seil | Seilet henger på masta.
    del | grein | tre | Ei grein er en del av et tre. | kvist | Kvisten er en del av greina, og ikke omvendt.
    del | streng | gitar | En streng er en del av en gitar. | tone | Tonen er det strengen lager.
    del | tak | hus | Taket er en del av et hus. | snø | Snøen ligger på taket. | ikke seilbåt
    stoff | brød | mel | Brød er laget av mel. | smør | Smøret har vi på brødet. | ikke melk
    stoff | ost | melk | Ost er laget av melk. | hull | Hull er det noen oster har. De er ikke laget av det.
    stoff | glass | sand | Glass er laget av sand. | vindu | Vinduet er laget av glass, og ikke omvendt.
    stoff | genser | ull | En genser kan være laget av ull. | erme | Ermet er en del av genseren. | ikke lær
    stoff | sko | lær | En sko kan være laget av lær. | lisse | Lissa er en del av skoen. | ikke ull
    stoff | syltetøy | bær | Syltetøy er laget av bær. | skive | På skiva har vi syltetøyet.
    måling | termometer | temperatur | Med et termometer måler vi temperatur. | kvikksølv | Kvikksølv var inni gamle termometre.
    måling | klokke | tid | Med ei klokke måler vi tid. | viser | Viseren er en del av klokka.
    måling | linjal | lengde | Med en linjal måler vi lengde. | strek | Streken er det du tegner langs linjalen.
    måling | barometer | lufttrykk | Med et barometer måler vi lufttrykk. | vegg | Veggen er der barometeret henger.
    måling | speedometer | fart | Med et speedometer måler vi fart. | bil | Bilen er der speedometeret sitter.
""")

/** Begynnelsen, ordet som passer begge steder, slutten, de som bare passer etter begynnelsen, og de som bare passer foran slutten. */
internal val BEGGE_PLASSER = tabell("""
    snø | ball | kjole | mann, fnugg | sommer
    fot | ball | spill | spor | kort, data
    blå | bær | busk | hval, veis | rose
    regn | vann | flaske | bue, jakke | glass
    dag | bok | hylle | lys, tid | hatte
    sol | skinn | jakke | brille, stråle | dun
    fjell | topp | lue | geit, vegg | strikke
    sjokolade | kake | form | plate, is | brød
    brann | bil | dør | mann, slange | hus
    jule | tre | hus | gave, nisse | stein
    tann | lege | kontor | krem, børste | post
    smør | brød | skive | kniv, krem | sitron
    skole | tur | buss | gård, klasse | natt
    natt | bord | duk | kjole, vakt | flagg
    kjøle | skap | dør | bag, væske | ytter
    sommer | ferie | tur | jobb, kjole | fjell
    mat | pakke | tur | boks, rett | sykkel
    vinter | sko | krem | frakk, dekk | hånd
    lomme | bok | merke | lykt, tyv | fri
    post | kort | spill | kasse, mann | data
    vann | kran | bil | melon, glass | laste
    øre | ring | finger | dobb, propp | peke
    hoved | vei | skilt | stad, rolle | politi
    skog | tur | sti | brann, bunn | sykkel
    søppel | kasse | apparat | sekk, bøtte | høre
    kjøkken | dør | klokke | benk, hage | kirke
    sjø | stjerne | himmel | mann, hest | natte
    papir | fly | plass | kurv, pose | leke
    bil | nøkkel | hull | dekk, vask | knapp
    ski | bukse | lomme | løper, føre | jakke
    hage | stol | bein | gang, slange | kinn
    is | krem | kake | bit, bjørn | sjokolade
""")
