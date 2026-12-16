# Hadrobyte

<img src="branding/hadrobyte-icon-512.png" width="144" height="144" alt="Ikona Hadrobyte: zelený pixelový had se zlatým soustem">

**Retro had pro Android 11 a novější. Offline, bez reklam a bez účtu.**  
Verze **1.3.1 – Fullscreen & Results Fix**

Sbírej sousta, prodlužuj hada a překonej svůj rekord. Hadrobyte spojuje zelený pixelový displej s dotykovým ovládáním, retro zvuky a možností pokračovat v rozehrané hře.

**Autor: Martin Bělohoubek** · [English](docs/README.en.md) · [Instalace](docs/INSTALL.md) · [Novinky](CHANGELOG.md)

## Celá obrazovka a výsledky

V nastavení zapni **Celou obrazovku**. Zmizí spodní nápověda a hrací plocha využije uvolněné místo. Při startu a pokračování hry zůstane stejně velká.

Po dohrání vidíš skóre, statistiky a všechny čtyři volby bez posouvání. Když získáš několik úspěchů najednou, klepnutím na řádek s hvězdičkou zobrazíš další.

[Labyrint na celou obrazovku](docs/screenshots/hadrobyte-fullscreen.png) · [Výsledky na výšku](docs/screenshots/hadrobyte-result.png) · [Výsledky na šířku](docs/screenshots/hadrobyte-result-wide.png)

## Arcade Update

Klepni na **HADROBYTE** nad hrací plochou nebo otevři **Nabídka → Nová hra a mapy**. Vyber mapu a rychlost. Pokud už máš rozehranou hru, můžeš si mapy prohlédnout a vrátit se k ní bez ztráty postupu.

<img src="docs/screenshots/hadrobyte-maps.png" width="181" alt="Výběr šesti režimů"> <img src="docs/screenshots/hadrobyte-islands.png" width="181" alt="Ostrovy"> <img src="docs/screenshots/hadrobyte-maze.png" width="181" alt="Ledový Labyrint"> <img src="docs/screenshots/hadrobyte-sprint.png" width="181" alt="Minutový Sprint">

| Režim | Okraje | Jak hrát |
| --- | --- | --- |
| Průchozí okraje | Průchozí | Přejeď přes okraj a pokračuj na protější straně. |
| Pevné okraje | Pevné | Otoč se před hranicí herní plochy. |
| Sprint | Průchozí | Za 60 sekund nasbírej co nejvíc bodů. Náraz do těla ukončí pokus. |
| Ostrovy | Pevné | Projeď mezi čtyřmi bloky a nech si místo na otočku. |
| Brány | Pevné | Při průjezdu úzkými otvory plánuj další zatáčku předem. |
| Labyrint | Pevné | Najdi cestu kolem dlouhých stěn a krátkých odboček. |

**Diamant za trojnásobek bodů** se objevuje jen ve Sprintu a na mapách s překážkami. Po každých třech běžných soustech máš na jeho sebrání 8 sekund. Proužek dole na displeji ukazuje zbývající čas. Pauza a úvodní odpočet zastaví oba časovače.

[Zelený LCD](docs/screenshots/hadrobyte-portrait.png) · [Jantarový](docs/screenshots/hadrobyte-amber.png) · [Tmavý](docs/screenshots/hadrobyte-dark.png) · [Ledově modrý](docs/screenshots/hadrobyte-ice.png) · [Výsledek](docs/screenshots/hadrobyte-result.png) · [Historie](docs/screenshots/hadrobyte-history.png)

## Co hra nabízí

- **Šest režimů** včetně minutového Sprintu a tří map s překážkami.
- **Devět rychlostí** a postupné zrychlování během hry.
- **Tlačítka i tahy prstem**, tři citlivosti tahu a volitelná rychlá odezva zatáčení.
- **Přizpůsobitelné ovládání:** tři velikosti tlačítek, poloha uprostřed nebo pro levou či pravou ruku a vyšší umístění.
- **Náhled ovládání** v nastavení pro vyzkoušení gest bez změny rozehrané partie.
- **Čtyři motivy:** zelený LCD, jantarový displej, tmavý kontrastní vzhled a ledově modrý.
- **Tři vzhledy hada a tři vzory plochy** s okamžitým náhledem v nastavení.
- **Osm úspěchů** a statistiky celkového času, průměrné délky partie, diamantů a Sprintů.
- **Přenos nastavení a rekordů** pomocí souboru.
- **Rozhraní:** ikonový přepínač zvuku, rychlé zkratky k nastavení a rekordům, přehlednější skóre a rychlost.
- **Volitelná celá obrazovka, LCD mřížka a režim pouze gesty** bez směrového ovladače.
- **Devět retro zvuků**, samostatná volba zvuku zatáčení, hlasitost a hmatová odezva.
- **54 místních rekordů**, zvlášť pro každý režim a počáteční rychlost.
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

Za každé běžné sousto získáš **10 × počáteční rychlost bodů**. Po každých pěti soustech se hra mírně zrychlí. Zvuk používá hlasitost médií telefonu a úroveň nastavenou ve hře.

## Pauza a ukončení

Tlačítko **Domů** hru pozastaví. K rozehrané partii se můžeš vrátit přes přehled posledních aplikací.

Volba **Nabídka → Ukončit** uloží partii, zavře hru a odstraní její kartu z přehledu. Až Hadrobyte znovu otevřeš, klepni na **POKRAČOVAT**.

## Nastavení a výsledky

Ikona reproduktoru zapíná a vypíná zvuk. Ikona ozubeného kola otevře nastavení; pohár otevře rekordy. V nastavení najdeš rychlé odkazy na jednotlivé kategorie, náhled ovládání, volbu režimu pouze gesty a celou obrazovku. Motiv se změní ihned. Režim a počáteční rychlost platí pro novou partii; současná hra si ponechá svá pravidla.

Po dohrání můžeš přes **HRÁT ZNOVU** spustit stejný režim a rychlost. Čas hry nezahrnuje odpočet ani pauzu. Výsledky najdeš také v **Nabídka → Historie her**. Při aktualizaci používej oficiální APK se stejným podpisem a neodinstalovávej původní hru.

## Úspěchy a záloha

V **Nabídka → Statistiky a úspěchy** uvidíš, kolik ti chybí k dalšímu úspěchu. Úspěchy získáváš po dohrání partie. Celkový čas zahrnuje i rozehranou hru a od verze 1.3.0 také čas v opuštěných partiích. Průměr počítá pouze dokončené hry se známou dobou hraní.

V **Nabídka → Záloha a obnova** vyber **Uložit zálohu**. Na druhém telefonu zvol **Obnovit ze souboru**. Po potvrzení se nahradí všechna nastavení a rekordy včetně případných vyšších hodnot. Před obnovou si můžeš uložit další kopii. [Ukázka statistik](docs/screenshots/hadrobyte-stats.png) · [Záloha](docs/screenshots/hadrobyte-backup.png)

## Soukromí

Hadrobyte neobsahuje reklamy, analytiku ani uživatelské účty. Hra ukládá data v telefonu. Při ručním exportu vybereš umístění souboru s rekordy a nastavením. Podrobnosti jsou v [zásadách soukromí](PRIVACY.md).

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
