# Changelog

## 1.1.0 — 2026-12-15

### Novinky

- Název **Hadrobyte**, vlastní ikona a aktualizované rozhraní.
- Volba **Rychlá odezva** pro svižnější zatáčení, ve výchozím stavu zapnutá.
- Sedm retro zvuků: start, sousto, pauza, konec hry, výhra, odpočet a přijatá zatáčka.
- Nastavení hlasitosti 0–100 % a rychlé vypnutí zvuku.
- Informace o hře a licencích v nabídce.

### Opravy a úpravy

- Zpracování krátkých tahů prstem včetně posledního pohybu při zvednutí.
- Spolehlivější navazující zatáčky a zpracování sloučených dotykových událostí.
- Opětovné přijetí pokračujícího tahu po uvolnění fronty zatáček.
- Bezpečné převzetí ovládání dalším prstem při vícedotykovém gestu.
- Časování kroků bez kumulovaného zpoždění a nárazového dohánění pohybu.
- Načítání zvuků na pozadí a zastavení přehrávání po opuštění aplikace.

### Pro vývojáře

- Česká a anglická dokumentace, GitHub Actions a formuláře Issues a pull requestů.
- Rozšířené testy pravidel, časování, gest a běhu na Androidu.
- Samostatný identifikátor `cz.belohoubek.hadrobyte` a podpora externího podepisování vydání.

Hadrobyte lze používat současně s původním Snake Retro. Automatický přenos rekordů a rozehrané hry mezi aplikacemi není k dispozici.

## 1.0.0 — 2026-12-15

První verze pod názvem Snake Retro: zelený pixelový displej, dotyková tlačítka a tahy prstem, dva režimy okrajů, devět rychlostí, místní rekordy, ukládání rozehrané hry a české i anglické rozhraní.

[Náměty pro další verze](docs/ROADMAP.md)
