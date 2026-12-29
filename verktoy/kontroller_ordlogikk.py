#!/usr/bin/env python3
"""Kontrollerer ordene i OrdlogikkOrd.kt mot Norsk ordbank og Bokmålsordboka.

Bruk: kontroller_ordlogikk.py <nob-fullforms-sources.tsv> <oppslag.json>

Norsk ordbank hentes fra Språkbanken (oai-nb-no-sbr-110) og skal ikke ligge i prosjektet. Svarene fra Bokmålsordboka lagres i den siste fila.
Det som må vurderes av et menneske, skrives ut med «SE PÅ» foran.
"""
import collections, json, pathlib, re, sys, time, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor

KILDE = pathlib.Path(__file__).parent.parent / "oppgaver/src/main/kotlin/no/topplue/oppgaver/OrdlogikkOrd.kt"
tabeller = {n: [l.strip().split(" | ") for l in t.strip().splitlines()] for n, t in re.findall(r'val (\w+) = tabell\("""(.*?)"""\)', KILDE.read_text(encoding="utf-8"), re.S)}
KLASSE = {"adjektiv": "ADJ", "verb": "VERB", "substantiv": "NOUN"}

former, oppslagsord = set(), collections.defaultdict(set)
with open(sys.argv[1], encoding="utf-8") as fil:
    next(fil)
    for linje in fil:
        _, lemma, _, form, klasse, *_ = linje.rstrip("\n").split("\t")
        former.add(form); oppslagsord[lemma].add(klasse)

lager = pathlib.Path(sys.argv[2])
ordboka = json.loads(lager.read_text(encoding="utf-8")) if lager.exists() else {}

def hent(adresse):
    time.sleep(0.2)
    with urllib.request.urlopen(urllib.request.Request(adresse, headers={"User-Agent": "ordkontroll/1.0"}), timeout=20) as svar: return json.load(svar)

def forklaringer(o):
    """All tekst i forklaringene, der henvisninger er byttet ut med ordet de peker på."""
    if isinstance(o, list): return [x for v in o for x in forklaringer(v)]
    if not isinstance(o, dict): return []
    ut = []
    if o.get("type_") == "explanation":
        tekst = o.get("content", "")
        for i in o.get("items", []): tekst = tekst.replace("$", str(i.get("text") or i.get("id") or (i.get("lemmas") or [{}])[0].get("lemma") or "?"), 1)
        ut.append(tekst)
    return ut + [x for v in o.values() for x in forklaringer(v)]

def slaa_opp(o):
    treff = hent("https://ord.uib.no/api/articles?" + urllib.parse.urlencode({"w": o, "dict": "bm", "scope": "e"}))["articles"]["bm"][:4]
    return [t for nr in treff for t in forklaringer(hent(f"https://ord.uib.no/bm/article/{nr}.json")["body"].get("definitions", []))] if treff else None

feil, se_paa = [], []
grupper = {r[0]: r[3].split(", ") for r in tabeller["GRUPPER"]}
trenger = {o for l in grupper.values() for o in l} | set(grupper) | {r[1] for r in tabeller["UTENFOR"]}
trenger |= {o for r in tabeller["ORDTREKLOVER"] for o in r[2:5]} | {o for r in tabeller["ORDPAR"] for o in (r[1], r[2], r[4])} | {r[1] for r in tabeller["BEGGE_PLASSER"]}

def prov(o):
    try: return o, slaa_opp(o)
    except Exception as e: return o, f"FEIL {e}"
with ThreadPoolExecutor(6) as p:
    for o, svar in p.map(prov, sorted(trenger - set(ordboka))):
        if isinstance(svar, str): feil.append(f"{o}: {svar}")
        else: ordboka[o] = svar
lager.write_text(json.dumps(ordboka, ensure_ascii=False, indent=0, sort_keys=True), encoding="utf-8")
for o in sorted(trenger):
    if o in ordboka and ordboka[o] is None: feil.append(f"{o}: har ikke eget oppslag i Bokmålsordboka")

def nevner(a, b): return any(b in t.lower() for t in ordboka.get(a) or [])

# Hvert ord står i én gruppe, og ordet utenfor er ikke i gruppa.
alle = [o for l in grupper.values() for o in l]
feil += [f"{o}: står i to grupper" for o in set(alle) if alle.count(o) > 1]
for g, o, _ in tabeller["UTENFOR"]:
    if o in grupper[g]: feil.append(f"{o}: står i gruppa {g}")
    if nevner(o, g): se_paa.append(f"{o} utenfor {g}: {ordboka[o]}")
for g, l in grupper.items():
    for o in l:
        if not nevner(o, g): se_paa.append(f"{o} i {g}: {' ; '.join(ordboka.get(o) or [])[:150]}")

for klasse, tema, *tre in tabeller["ORDTREKLOVER"]:
    for o in tre:
        if KLASSE[klasse] not in oppslagsord[o]: feil.append(f"{o}: er ikke {klasse} i ordbanken, {oppslagsord[o]}")
    a, b, c = tre
    if not (nevner(a, b) or nevner(b, a)): se_paa.append(f"{a} ≈ {b}: {' ; '.join(ordboka.get(a) or [])[:140]} || {' ; '.join(ordboka.get(b) or [])[:140]}")
    if not (nevner(a, c) or nevner(c, a)): se_paa.append(f"{a} ↔ {c}")

for foran, svar, bak, passer_forst, passer_sist in tabeller["BEGGE_PLASSER"]:
    skal = [foran + svar, svar + bak] + [foran + o for o in passer_forst.split(", ")] + [o + bak for o in passer_sist.split(", ")]
    skal_ikke = [o + bak for o in passer_forst.split(", ")] + [foran + o for o in passer_sist.split(", ")]
    feil += [f"{o}: ikke i ordbanken" for o in skal if o not in former] + [f"{o}: er også et ord" for o in skal_ikke if o in former]

# Ordbanken mangler småord som «det» og «på». De slås opp i Bokmålsordboka, også som bøyde former.
ukjente = collections.defaultdict(set)
for navn, t in tabeller.items():
    for rad in t:
        for felt in rad:
            if navn == "BEGGE_PLASSER" or felt.startswith("ikke "): continue
            for o in re.findall(r"[a-zæøåéA-ZÆØÅ]+", felt):
                if o not in former and o.lower() not in former: ukjente[o.lower()].add(f"{navn}: «{o}» i «{felt}»")

def finnes(o): return hent("https://ord.uib.no/api/articles?" + urllib.parse.urlencode({"w": o, "dict": "bm", "scope": "ei"}))["meta"]["bm"]["total"] > 0
smaa = ordboka.setdefault("", [])
nye = sorted(set(ukjente) - set(smaa))
with ThreadPoolExecutor(6) as p: smaa += [o for o, ok in zip(nye, p.map(finnes, nye)) if ok]
lager.write_text(json.dumps(ordboka, ensure_ascii=False, indent=0, sort_keys=True), encoding="utf-8")
feil += [f"{o}: {sorted(ukjente[o])[0]}" for o in sorted(set(ukjente) - set(smaa))]

print("Rader:", {n: len(v) for n, v in tabeller.items()})
print(*(f"SE PÅ {s}" for s in se_paa), sep="\n")
print(f"{len(feil)} feil:", *feil, sep="\n  ")
sys.exit(bool(feil))
