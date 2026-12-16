# Hadrobyte

<img src="branding/hadrobyte-icon-512.png" width="144" height="144" alt="Ikona Hadrobyte: zelený pixelový had se zlatým soustem">

**Retro had pro Android 11 a novější. Offline, bez reklam a bez účtu.**  
Verze **1.2.2**

Sbírej sousta, prodlužuj hada a překonej svůj rekord. Hadrobyte spojuje zelený pixelový displej s dotykovým ovládáním, retro zvuky a možností pokračovat v rozehrané hře.

**Autor: Martin Bělohoubek** · [English](docs/README.en.md) · [Instalace](docs/INSTALL.md) · [Novinky](CHANGELOG.md)

## Vzhled hry

<img src="docs/screenshots/hadrobyte-portrait.png" width="180" alt="Zelený LCD displej"> <img src="docs/screenshots/hadrobyte-amber.png" width="180" alt="Jantarový displej"> <img src="docs/screenshots/hadrobyte-dark.png" width="180" alt="Tmavý motiv"> <img src="docs/screenshots/hadrobyte-ice.png" width="180" alt="Ledově modrý motiv">

[Výsledek hry](docs/screenshots/hadrobyte-result.png) · [Historie s grafem skóre](docs/screenshots/hadrobyte-history.png)

## Co hra nabízí

- **Dva režimy:** průchozí okraje nebo pevné stěny.
- **Devět rychlostí** a postupné zrychlování během hry.
- **Tlačítka i tahy prstem**, tři citlivosti tahu a volitelná rychlá odezva zatáčení.
- **Přizpůsobitelné ovládání:** tři velikosti tlačítek, poloha uprostřed nebo pro levou či pravou ruku a vyšší umístění.
- **Náhled ovládání** v nastavení pro vyzkoušení gest bez změny rozehrané partie.
- **Čtyři motivy:** zelený LCD, jantarový displej, tmavý kontrastní vzhled a ledově modrý.
- **Nové rozhraní:** ikonový přepínač zvuku, rychlé zkratky k nastavení a rekordům, přehlednější skóre a rychlost.
- **Volitelná celá obrazovka, LCD mřížka a režim pouze gesty** bez směrového ovladače.
- **Osm retro zvuků**, samostatná volba zvuku zatáčení, hlasitost a hmatová odezva.
- **18 místních rekordů**, zvlášť pro každý režim a počáteční rychlost.
- **Výsledková obrazovka:** skóre, sousta, délka hada, čas a opakování se stejnými pravidly.
- **Historie posledních 20 her**, graf skóre, filtrování podle režimu a rychlosti a celkové statistiky.
- **Uložení rozehrané hry** a automatická pauza při opuštění aplikace.
- **Čeština a angličtina**, rozložení na výšku i na šířku.
- **Otevřený zdrojový kód** pod licencí MIT.

## Instalace

1. V sekci **Releases** tohoto repozitáře stáhni nejnovější soubor `.apk`.
2. Otevři jej na telefonu s **Androidem 11 nebo novějším**.
3. Pokud Android požádá o povolení instalace z prohlížeče nebo správce souborů, povol tento zdroj a dokonči instalaci.

Podrobnosti k instalaci a aktualizacím jsou v [návodu](docs/INSTALL.md).

## Jak hrát

Stiskni **START** a po odpočtu začni sbírat potravu. Každé sousto hada prodlouží. Náraz do vlastního těla ukončí hru; v režimu pevných okrajů se vyhýbej také stěnám.

| Akce | Dotykové ovládání | Klávesnice |
| --- | --- | --- |
| Změna směru | Směrové tlačítko nebo tah na hrací ploše | Šipky, WASD nebo 2/4/6/8 |
| Start, pauza, pokračování | Tlačítko START/PAUZA nebo střed ovladače | Mezerník, Enter nebo 5 |
| Nastavení, rekordy, nápověda | NABÍDKA | Výběr tlačítka nabídky |

Směr lze měnit i souvislým tahem bez zvednutí prstu. Otočit se přímo zpět není možné. V nastavení můžeš přepnout mezi rychlou odezvou zatáčení a klasickým pravidelným tempem.

Za každé sousto získáš **10 × počáteční rychlost bodů**. Po každých pěti soustech se hra mírně zrychlí. Zvuk používá hlasitost médií telefonu a úroveň nastavenou ve hře.

## Pauza a ukončení

Tlačítko **Domů** hru pozastaví. K rozehrané partii se můžeš vrátit přes přehled posledních aplikací.

Volba **Nabídka → Ukončit** uloží partii, zavře hru a odstraní její kartu z přehledu. Až Hadrobyte znovu otevřeš, klepni na **POKRAČOVAT**.

## Nastavení a výsledky

Ikona reproduktoru zapíná a vypíná zvuk. Ikona ozubeného kola otevře nastavení; pohár otevře rekordy. V nastavení najdeš rychlé odkazy na jednotlivé kategorie, náhled ovládání, volbu režimu pouze gesty a celou obrazovku. Motiv se změní ihned. Režim a počáteční rychlost platí pro novou partii; současná hra si ponechá svá pravidla.

Po dohrání můžeš přes **HRÁT ZNOVU** spustit stejný režim a rychlost. Čas hry nezahrnuje odpočet ani pauzu. Výsledky najdeš také v **Nabídka → Historie her**. Při aktualizaci používej oficiální APK se stejným podpisem a neodinstalovávej původní hru.

## Soukromí

Hadrobyte neobsahuje reklamy, analytiku ani uživatelské účty. Nastavení, rekordy, historie a rozehraná hra zůstávají v telefonu. Podrobnosti jsou v [zásadách soukromí](PRIVACY.md).

## Vývoj a příspěvky

Projekt používá **Javu, JDK 17, Android SDK 36 a Build Tools 36.0.0**. Otevři kořen projektu v Android Studiu, nebo sestav ladicí APK z příkazové řádky:

Windows:

```powershell
.\gradlew.bat --no-daemon assembleDebug
```

Linux / macOS:

```bash
chmod +x gradlew scripts/test-engine.sh
./gradlew --no-daemon assembleDebug
```

Výsledné APK je v `app/build/outputs/apk/debug/`. Podepsané vydání APK a automatizaci GitHub Releases popisuje [dokumentace pro vydávání](docs/RELEASING.md).

Náměty a chyby lze hlásit přes **Issues**. Úpravy kódu jsou vítané prostřednictvím pull requestů.

- [Jak přispět](CONTRIBUTING.md)
- [Architektura](docs/ARCHITECTURE.md), [testování](docs/TESTING.md) a [CI](docs/CI.md)
- [Plán dalšího vývoje](docs/ROADMAP.md)
- [Popis hry v češtině a angličtině](docs/STORE_LISTING.md)
- [Hlášení bezpečnostních problémů](SECURITY.md)

## Autor a licence

**Hadrobyte vytváří Martin Bělohoubek s pomocí AI při programování a tvorbě grafiky.**

Kód a prostředky projektu jsou dostupné pod [licencí MIT](LICENSE). Licence přiložených nástrojů a původ prostředků jsou uvedené v [oznámeních třetích stran](THIRD_PARTY_NOTICES.md).

© 2026 Martin Bělohoubek
