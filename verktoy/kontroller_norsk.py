#!/usr/bin/env python3
"""Kontrollerer ordene i NorskOrd.kt mot Norsk ordbank, NB Uttale og Bokmålsordboka.

Bruk: kontroller_norsk.py <nob-fullforms-sources.tsv> <nb_uttale_leksika.zip> <oppslag.json>

De to første filene hentes fra Språkbanken: Norsk ordbank (oai-nb-no-sbr-110) og NB Uttale (oai-nb-no-sbr-79). De skal ikke ligge i prosjektet.
Norsk ordbank mangler småord og faste uttrykk. De slås opp i Bokmålsordboka på nett, og svarene lagres i den siste fila.
"""
import collections, io, json, pathlib, re, sys, time, urllib.parse, urllib.request, zipfile

KILDE = pathlib.Path(__file__).parent.parent / "oppgaver/src/main/kotlin/no/topplue/oppgaver/NorskOrd.kt"
kode = KILDE.read_text(encoding="utf-8")
ordlister = {n: t.split() for n, t in re.findall(r'val (\w+) = ord\("+(.*?)"+\)', kode, re.S)}
tabeller = {n: [l.strip().split(" | ") for l in t.strip().splitlines()] for n, t in re.findall(r'val (\w+) = tabell\("""(.*?)"""\)', kode, re.S)}

former = collections.defaultdict(set)      # ordform -> trekk fra ordbanken
lemma = collections.defaultdict(set)       # (oppslagsord, trekk) -> ordformer
with open(sys.argv[1], encoding="utf-8") as fil:
    next(fil)
    for linje in fil:
        _, oppslag, _, form, klasse, trekk, *_ = linje.rstrip("\n").split("\t")
        former[form].add(f"{klasse} {trekk}")
        if klasse == "NOUN": lemma[oppslag, trekk].add(form)

feil = []
lager = pathlib.Path(sys.argv[3])
oppslag_ = json.loads(lager.read_text(encoding="utf-8")) if lager.exists() else {}

def i_ordboka(o):
    """Om Bokmålsordboka har ordet eller uttrykket, også som bøyd form."""
    if o not in oppslag_:
        adresse = "https://ord.uib.no/api/articles?" + urllib.parse.urlencode({"w": o, "dict": "bm", "scope": "ei"})
        with urllib.request.urlopen(adresse, timeout=30) as svar: oppslag_[o] = json.load(svar)["meta"]["bm"]["total"]
        lager.write_text(json.dumps(oppslag_, ensure_ascii=False, indent=0, sort_keys=True), encoding="utf-8")
        time.sleep(0.1)
    return oppslag_[o] > 0

# Uttale fra alle dialektområdene, i skriftnær og talenær form.
trengs = {o.lower() for l in ordlister.values() for o in l} | {f.lower() for t in tabeller.values() for r in t for f in r}
trengs |= {"".join(r[1:3]) for r in tabeller["SAMMENSATTE"]}
uttale = collections.defaultdict(lambda: collections.defaultdict(set))
with zipfile.ZipFile(sys.argv[2]) as z:
    for navn in z.namelist():
        if not navn.endswith(".csv"): continue
        with io.TextIOWrapper(z.open(navn), encoding="utf-8") as fil:
            for linje in fil:
                form = linje[:linje.index(",")]
                if form in trengs: uttale[form][navn.split("/")[-1].split("_pron")[0]].add(linje.split(",")[5])

def fonemer(o): return {u for omraade in uttale[o].values() for u in omraade}
def finnes(o):
    if o not in former and not i_ordboka(o): feil.append(f"{o}: ikke i Norsk ordbank eller Bokmålsordboka")

for nr, o in enumerate(ordlister["STAVELSESORD"]):
    finnes(o)
    ventet = nr // 20 + 1
    antall = {a: {len(re.findall(r"\d", u)) for u in us} for a, us in uttale[o].items()}
    alle = set().union(*antall.values()) if antall else set()
    if alle != {ventet}: feil.append(f"{o}: ventet {ventet} stavelser, uttalen gir {sorted(alle) or 'ikke noe svar'}")

for setning, riktig, galt, *betyr in tabeller["KONSONANTER"]:
    finnes(riktig)
    lang, kort = sorted((riktig, galt), key=len, reverse=True)
    i = next(i for i in range(1, len(lang)) if lang[i] == lang[i - 1] and lang[:i] + lang[i + 1:] == kort)
    dobbel = lang == riktig
    # Trykktung vokal: lang vokal skrives med to like tegn (AA), kort med H til slutt (AH).
    vokaler = {v for u in fonemer(riktig) for v in re.findall(r"\b([A-Z]+)[12]\b", u)}
    if not vokaler: feil.append(f"{riktig}: mangler uttale")
    elif any(v.endswith("H") != dobbel for v in vokaler): feil.append(f"{riktig}: vokallengden passer ikke, {vokaler}")
    if galt in former and not betyr: feil.append(f"{galt}: er et ord og må forklares, {sorted(former[galt])[:3]}")
    if galt not in former and betyr: feil.append(f"{galt}: har forklaring, men er ikke i ordbanken")

for setning, a, b in tabeller["SAMMENSATTE"]: finnes(a + b)

# Disse to er ikke egne oppslag i Bokmålsordboka, men står i Språkrådets liste over uttrykk som skrives i flere ord.
SPRAAKRAADET = {"i så fall", "så klart"}
# «Tilstede» er også et gammelt verb som betyr å tillate, men Språkrådet krever «til stede» i betydningen her.
for setning, riktig, galt, like in tabeller["FASTE_UTTRYKK"]:
    if riktig not in SPRAAKRAADET and not i_ordboka(riktig): feil.append(f"{riktig}: ikke i Bokmålsordboka")
    if galt != "tilstede" and (galt in former or i_ordboka(galt)): feil.append(f"{galt}: finnes også")
    for uttrykk in re.findall("«(.*?)»", like):
        if (" " in uttrykk) != (" " in riktig) or not i_ordboka(uttrykk): feil.append(f"{riktig}: «{uttrykk}» passer ikke eller er ikke i Bokmålsordboka")

LYD = {"kj": "KJ", "tj": "KJ", "k": "KJ", "skj": "SJ", "sj": "SJ", "sk": "SJ"}
for setning, riktig, *gale in tabeller["KJ_OG_SJ"]:
    finnes(riktig)
    start = re.match("skj|sj|kj|sk|k", riktig)[0]
    if any(not u.startswith(LYD[start]) for u in uttale[riktig].get("e_written", set())): feil.append(f"{riktig}: lyden er {uttale[riktig]['e_written']}")
    if not uttale[riktig]: feil.append(f"{riktig}: mangler uttale")
    for g in gale:
        if g in former: feil.append(f"{g}: er et ord, {sorted(former[g])[:3]}")

def kjonn(o): return {t.split()[0] for (l, t) in lemma if l == o and t.endswith("Sing Ind") and o in lemma[l, t]}
def bestemt(o, endelse): return (o[:-1] if o.endswith("e") else o) + endelse
for liste, riktige, endelser in (("INTETKJONN", {"Neuter"}, {"et": "Neuter"}), ("HANKJONN", {"Masc"}, {"en": "Masc"}), ("HUNKJONN", {"Masc", "Fem"}, {"en": "Masc", "a": "Fem"})):
    for o in ordlister[liste]:
        if kjonn(o) != riktige: feil.append(f"{o}: kjønn i ordbanken er {kjonn(o)}")
        for e, k in endelser.items():
            if bestemt(o, e) not in lemma[o, f"{k} Sing Def"]: feil.append(f"{o}: bestemt form {lemma[o, f'{k} Sing Def']}, ikke {bestemt(o, e)}")

for ett, to, *_ in tabeller["TO_BETYDNINGER"]:
    finnes(ett)
    if ett != to.replace(" ", "") and ett != "ettersom": feil.append(f"{ett}: er ikke {to} skrevet sammen")

# Disse to står ikke i Bokmålsordboka ennå. Krympflasjon var årets ord hos Språkrådet i 2022, og serr står under «slang» i Store norske leksikon.
ANDRE_KILDER = {"krympflasjon", "serr"}
for _, o, _, _, opphav in tabeller["NYE_ORD"]:
    if o in ANDRE_KILDER:
        if i_ordboka(o): feil.append(f"{o}: står nå i Bokmålsordboka")
    elif not i_ordboka(o): feil.append(f"{o}: ikke i Bokmålsordboka")
    if sammen := re.search("satt sammen av «(.*?)» og «(.*?)»", opphav):
        if re.sub(r"(.)\1\1", r"\1\1", "".join(sammen.groups())) != o: feil.append(f"{o}: er ikke {' + '.join(sammen.groups())}")

# Alle ord i setningene skal være skrevet riktig.
for navn, t in tabeller.items():
    for rad in t:
        for felt in rad:
            if " " not in felt or navn == "FASTE_UTTRYKK" and felt in rad[1:]: continue
            for o in re.findall(r"[a-zæøåéA-ZÆØÅ]+", felt):
                if o.lower() in ANDRE_KILDER or navn == "NYE_ORD" and f"«{o}»" in felt and "engelsk" in felt: continue
                if o not in former and o.lower() not in former and not i_ordboka(o.lower()): feil.append(f"{navn}: «{o}» i «{felt}»")

print("Rader:", {n: len(v) for n, v in {**ordlister, **tabeller}.items()})
print(f"{len(oppslag_)} oppslag i Bokmålsordboka")
print(f"{len(feil)} feil:", *feil, sep="\n  ")
sys.exit(bool(feil))
