# Hadrobyte

<img src="branding/hadrobyte-icon-512.png" width="144" height="144" alt="Ikona Hadrobyte: zelený pixelový had se zlatým soustem">

**Retro had pro Android 11 a novější. Offline, bez reklam a bez účtu.**

Sbírej sousta, prodlužuj hada a překonej svůj rekord. Hadrobyte spojuje zelený pixelový displej s dotykovým ovládáním, retro zvuky a možností pokračovat v rozehrané hře.

**Autor: Martin Bělohoubek** · [English](docs/README.en.md) · [Instalace](docs/INSTALL.md) · [Novinky](CHANGELOG.md)

<img src="docs/screenshots/hadrobyte-portrait.png" width="270" alt="Hadrobyte: zelená hrací plocha a směrová tlačítka">

## Co hra nabízí

- **Dva režimy:** průchozí okraje nebo pevné stěny.
- **Devět rychlostí** a postupné zrychlování během hry.
- **Tlačítka i tahy prstem**, volitelná rychlá odezva zatáčení.
- **Sedm retro zvuků**, nastavitelná hlasitost a hmatová odezva.
- **18 místních rekordů**, zvlášť pro každý režim a počáteční rychlost.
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
| Změna směru | Směrové tlačítko nebo tah na zelené ploše | Šipky, WASD nebo 2/4/6/8 |
| Start, pauza, pokračování | Zelené tlačítko nebo střed ovladače | Mezerník, Enter nebo 5 |
| Nastavení, rekordy, nápověda | NABÍDKA | Výběr tlačítka nabídky |

Směr lze měnit i souvislým tahem bez zvednutí prstu. Otočit se přímo zpět není možné. V nastavení můžeš přepnout mezi rychlou odezvou zatáčení a klasickým pravidelným tempem.

Za každé sousto získáš **10 × počáteční rychlost bodů**. Po každých pěti soustech se hra mírně zrychlí. Zvuk používá hlasitost médií telefonu a úroveň nastavenou ve hře.

## Soukromí

Hadrobyte neobsahuje reklamy, analytiku ani uživatelské účty. Nastavení, rekordy a rozehraná hra zůstávají v telefonu. Podrobnosti jsou v [zásadách soukromí](PRIVACY.md).

## Vývoj a příspěvky

Projekt používá **Javu, JDK 17, Android SDK 35 a Build Tools 35.0.0**. Otevři kořen projektu v Android Studiu, nebo sestav ladicí APK z příkazové řádky:

Windows:

```powershell
.\gradlew.bat --no-daemon assembleDebug
```

Linux / macOS:

```bash
chmod +x gradlew scripts/test-engine.sh
./gradlew --no-daemon assembleDebug
```

Výsledné APK je v `app/build/outputs/apk/debug/`. Postup podepsaného vydání je v [dokumentaci pro vydávání](docs/RELEASING.md).

Náměty a chyby lze hlásit přes **Issues**. Úpravy kódu jsou vítané prostřednictvím pull requestů.

- [Jak přispět](CONTRIBUTING.md)
- [Architektura](docs/ARCHITECTURE.md), [testování](docs/TESTING.md) a [CI](docs/CI.md)
- [Plán dalšího vývoje](docs/ROADMAP.md)
- [Hlášení bezpečnostních problémů](SECURITY.md)

## Autor a licence

**Hadrobyte vytváří Martin Bělohoubek s pomocí AI při programování a tvorbě grafiky.**

Kód a prostředky projektu jsou dostupné pod [licencí MIT](LICENSE). Licence přiložených nástrojů a původ prostředků jsou uvedené v [oznámeních třetích stran](THIRD_PARTY_NOTICES.md).

© 2026 Martin Bělohoubek
