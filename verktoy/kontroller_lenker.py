#!/usr/bin/env python3
"""Prøver alle lenkene i appen og i dokumentasjonen. Kjøres før hver utgivelse.

Bruk: ./gradlew :oppgaver:test && verktoy/kontroller_lenker.py

Testene skriver adressene til oppgaver/build/kilder.txt. For hver av dem sjekker vi at siden svarer, og at ordene i navnet
står på den. Ordene i Bokmålsordboka og Wiktionary slår vi opp, for de sidene svarer også når ordet ikke finnes.
"""
import collections, concurrent.futures, functools, html, json, pathlib, re, socket, sys, threading, time, urllib.parse, urllib.request

ROT = pathlib.Path(__file__).parent.parent
KLIENT = {"User-Agent": "lenkekontroll/1.0", "Accept": "text/html,application/json,*/*", "Accept-Language": "nb,en;q=0.7"}
BOKMAAL, WIKTIONARY = "https://ordbokene.no/nob/bm/", "https://en.wiktionary.org/wiki/"

# Få kall om gangen til hvert nettsted, så vi ikke er til bry.
plasser = collections.defaultdict(lambda: threading.Semaphore(5))

# Husk adressen til hvert nettsted. Hundrevis av like oppslag på noen sekunder får enkelte rutere til å slutte å svare.
socket.getaddrinfo = functools.lru_cache(maxsize=None)(socket.getaddrinfo)

def hent(adresse, data=None, forsok=3):
    for nr in range(forsok):
        try:
            with plasser[urllib.parse.urlsplit(adresse).netloc], urllib.request.urlopen(urllib.request.Request(adresse, data=data, headers=KLIENT), timeout=12) as svar:
                return svar.headers.get_content_type(), svar.read()
        except OSError as feil:
            if nr == forsok - 1 or getattr(feil, "code", None) == 404: raise
            time.sleep(2)

def side(adresse, navn):
    """Null når siden er i orden, ellers hva som er galt."""
    try:
        innhold, data = hent(adresse)
    except OSError as feil:
        return str(feil)
    if not navn or innhold == "application/pdf": return None
    tekst = html.unescape(re.sub(r"<[^>]+>", " ", data.decode("utf-8", "replace"))).lower()
    mangler = [ord_ for ord_ in re.findall(r"\w{4,}", navn.lower()) if ord_ not in tekst]
    return f"siden sier ikke noe om {', '.join(mangler)}" if mangler else None

def bokmaal(adresse, _):
    try:
        _, data = hent("https://ord.uib.no/api/articles?dict=bm&scope=ei&w=" + adresse.removeprefix(BOKMAAL))
    except OSError as feil:
        return str(feil)
    return None if json.loads(data)["meta"]["bm"]["total"] else "ordet står ikke i Bokmålsordboka"

def wiktionary(ordene):
    """Ordene som ikke har en engelsk del i Wiktionary."""
    galt = []
    for i in range(0, len(ordene), 50):
        kall = {"action": "query", "prop": "revisions", "rvprop": "content", "rvslots": "main", "format": "json", "formatversion": 2, "titles": "|".join(ordene[i:i + 50])}
        _, data = hent("https://en.wiktionary.org/w/api.php", urllib.parse.urlencode(kall).encode())
        sider = json.loads(data)["query"]["pages"]
        galt += [s["title"] for s in sider if "==English==" not in s.get("revisions", [{"slots": {"main": {"content": ""}}}])[0]["slots"]["main"]["content"]]
        time.sleep(1)
    return galt

fil = ROT / "oppgaver/build/kilder.txt"
if not fil.exists(): sys.exit("Kjør testene først: ./gradlew :oppgaver:test")
kilder = dict(l.split(" | ") for l in fil.read_text(encoding="utf-8").splitlines())
engelske = [urllib.parse.unquote(a.removeprefix(WIKTIONARY).split("#")[0]) for a in kilder if a.startswith(WIKTIONARY)]
prover = [(bokmaal if a.startswith(BOKMAAL) else side, a, n.partition(": ")[2]) for a, n in kilder.items() if not a.startswith(WIKTIONARY)]
# I dokumentasjonen har lenkene ikke noe fast navn, så der prøver vi bare at siden svarer.
docs = {a for f in (ROT / "docs").glob("*.md") for a in re.findall(r"https://[^\s)>|]+[^\s)>|.,;:]", f.read_text(encoding="utf-8"))}
prover += [(side, a, "") for a in sorted(docs - kilder.keys())]

with concurrent.futures.ThreadPoolExecutor(40) as arbeidere:
    engelsk = arbeidere.submit(wiktionary, engelske)
    svar = list(arbeidere.map(lambda p: p[0](p[1], p[2]), prover))
feil = [f"{a}: {s}" for (_, a, _), s in zip(prover, svar) if s] + [f"{WIKTIONARY}{o}: mangler en engelsk del" for o in engelsk.result()]
print("\n".join(feil))
print(f"{len(prover) + len(engelske)} lenker prøvd, {len(feil)} feil")
sys.exit(bool(feil))
