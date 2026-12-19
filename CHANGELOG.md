# Changelog

## 1.5.0 – Achievements Update · 2026-12-19

- Ke stávajícím osmi úspěchům přibylo 24 nových. Sbírka má čtyři úrovně, vlastní pixelové medaile a ukazatele postupu.
- V přehledu si můžeš zobrazit všechny, získané nebo nezískané medaile. Nově odemčené poznáš při prvním otevření podle označení „NOVÉ“.
- Po dohrání klepnutím projdeš všechny nové medaile. Podle nejtěžší získané medaile zazní jedna ze čtyř melodií. Zvuk i hmatovou odezvu lze vypnout.
- Na záložce Statistiky můžeš samostatně vynulovat úspěchy. Hra si před smazáním vyžádá potvrzení.
- Ikona nastavení má pravidelných osm zubů a zachovává původní dotykovou plochu.

## 1.4.1 – Map Shortcut · 2026-12-17

- Výběr mapy a rychlosti otevřeš ikonou složené mapy v horní liště. Stejnou ikonu najdeš na obrazovce výsledků.
- Pod názvem HADROBYTE je opět nápis „Pixel arcade“. Klepnutí na název už hru nepozastaví.
- Na užších displejích má výběr mapy přednost před zkratkami k rekordům a nastavení.

## 1.4.0 – One Thumb Update · 2026-12-16

- Nový kruhový ovladač se čtyřmi směry. Mezi šipkami lze přejíždět bez zvednutí prstu. Střed nevyvolá žádnou akci.
- Nabídka a pauza jsou v horní liště. Menší ikony mají dotykové plochy alespoň 48 dp. Start a pokračování fungují i klepnutím na hrací plochu.
- Kratší tah pro střední a vysokou citlivost, stabilnější změny směru na hranici dvou šipek a střídání palců.
- Více prostoru pro LCD, přehlednější skóre, nový náhled ovládání a testy rychlých změn směru.

## 1.3.2 – Controls & Resume Fix · 2026-12-16

- Spodní šipka zůstává nad navigační lištou Androidu i v režimu celé obrazovky. Hra počítá také s boční navigací a prostorem pro systémová gesta.
- Tlačítko Pokračovat a střed ovladače reagují při stisku. Po pauze lze hned zatočit, odpočet zůstal u nové hry.
- Přerušený tah prstem se po návratu z jiné aplikace zruší. Během pauzy neběží čas Sprintu ani diamantu.

## 1.3.1 – Fullscreen & Results Fix · 2026-12-16

- Při startu a pokračování hry v režimu celé obrazovky zůstávají rozměry hrací plochy stabilní. Dočasné zobrazení systémových lišt už nemění rozložení hry.
- Výsledek partie se vejde na jednu obrazovku. Na šířku jsou skóre a statistiky vedle sebe.
- Hrát znovu, Historie, Rekordy a Mapy jsou dostupné bez posouvání. Mezi novými úspěchy lze přepínat klepnutím na řádek s hvězdičkou.

## 1.3.0 – Arcade Update · 2026-12-16

- Nový výběr her s náhledy map, rychlostí a rekordem.
- Sprint na 60 sekund a tři mapy s pevnými překážkami. Původní režimy si zachovávají pravidla i rekordy.
- Diamant na osm sekund za trojnásobek bodů s vlastním zvukem.
- Osm úspěchů, statistiky času, diamantů a Sprintů. Samostatné rekordy pro všech 54 kombinací režimu a rychlosti.
- Tři vzhledy hada a tři vzory pozadí s náhledem.
- Export a obnova nastavení a rekordů s kontrolou souboru a potvrzením před zápisem.

## 1.2.2 — 2026-12-16

- Opravena volba **Nabídka → Ukončit**. Po zavření hry zmizí i její karta z přehledu posledních aplikací.
- Tlačítko **Domů** dál pozastaví hru a ponechá ji v přehledu. Rozehraná partie se zachová v obou případech.

## 1.2.1 — GUI Update

- Ikonový přepínač zvuku a zkratky k rekordům a nastavení.
- Ikony startu, pauzy, opakování a aktualizovaný přehled skóre a rychlosti.
- Čtyři sladěné motivy včetně ledově modrého.
- Režim pouze gesty, celá obrazovka a volitelná LCD mřížka.
- Rychlá navigace v nastavení, graf skóre v historii a zvýraznění nového rekordu.
- Samostatný distribuční GitHub workflow s ověřením podpisu a konceptem vydání.
- Zachované herní pravidlo, ID aplikace a formáty uložených dat.

## 1.2.0 — 2026-12-15

### Novinky

- Tři citlivosti tahů, tři velikosti směrových tlačítek, poloha pro levou nebo pravou ruku a vyšší umístění ovladače.
- Samostatný náhled pro vyzkoušení ovládání v nastavení.
- Zelený, jantarový a tmavý kontrastní motiv pro celé rozhraní.
- Výsledek partie se skóre, počtem soust, délkou hada, časem a tlačítkem pro opakování stejného režimu a rychlosti.
- Historie posledních 20 dokončených her, filtrování a souhrnné statistiky.
- Samostatné vypnutí zvuku zatáčení a nový zvuk osobního rekordu.

### Ukládání a sestavení

- Zachování rekordů, nastavení a rozehraných her z verze 1.1.0.
- Časování partií bez pauzy, odpočtu a času na pozadí; ochrana proti duplicitnímu zápisu výsledku.
- Cílové Android API 36 při zachování podpory Androidu 11+.
- APK i Android App Bundle a automatické testy historie a časování.
- CI s instrumentačními testy na Androidu 11 a 16.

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
