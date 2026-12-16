# Ověření Hadrobyte 1.3.0

16. 12. 2026 · podepsané APK · emulátor AOSP s Androidem 11 (API 30) · 720 × 1280 px

## Aktualizace z verze 1.2.2

Na emulátoru proběhla instalace přes vydané APK verze 1.2.2 bez odinstalování. Po spuštění zůstalo zachováno všech 38 sledovaných hodnot, včetně pozastavené partie, jejího času, 18 původních rekordů, tří výsledků v historii a nastavení. Nové režimy používají samostatné rekordy.

## Výsledky

| Kontrola | Výsledek |
| --- | --- |
| [Herní pravidla, historie, palety a režimy Arcade](jvm-1.3.0.txt) | Prošlo 85 231 kontrol na JVM. |
| [Ovládání a chování aplikace na Androidu](android-1.3.0.txt) | Prošlo 40 scénářů se 4 577 kontrolami. |
| Sestavení | Gradle 8.11.1 a JDK 17 úspěšně sestavily aplikaci i instrumentační testy. |
| Android Lint | Bez chyb a upozornění v úloze `lintDebug`. |
| Podpis a zarovnání | `apksigner verify` i `zipalign -c 4` prošly. Certifikát je shodný s vydáním 1.2.2. |

Testy zahrnují průchodnost map, 3 000 startovních pozic, nárazy do překážek, přesný limit Sprintu, pauzu, vypršení bonusu a trojnásobné skóre. Ověřují také původní režimy, zachování úspěchů po zaplnění historie a odmítnutí poškozených i příliš velkých záloh.

Na Androidu testy ověřují výběr map, návrat do původní partie, obnovení časovače po novém spuštění, získání úspěchu, vzhled hry i rozdíl mezi volbami Domů a Ukončit. Některé scénáře začínají z připravených herních pozic. Snímky obrazovky pocházejí z emulátoru s ukázkovými daty.

## Záloha přes systémový výběr souboru

Na emulátoru proběhl export do složky Stažené soubory. Po kontrole SHA-256 a formátu souboru následoval import do čistého profilu. Před potvrzením zůstaly původní hodnoty beze změny. Po potvrzení se všech 18 nastavení a 54 polí rekordů shodovalo s obsahem souboru, včetně obou nenulových rekordů. Historie a statistiky z exportované partie se do čistého profilu nepřenesly.

## Identita vydání

- Balíček `cz.belohoubek.hadrobyte`, verze `1.3.0`, kód verze `6`, minimum API 30, cílové API 36.
- Distribuční sestavení nevyžaduje oprávnění a má vypnuté ladění.
- SHA-256 certifikátu `3e6f324cc47ffb7f556b5d2cce1afdb15ce6425bebb63c53a9974289d7cd33cf`.
- SHA-256 distribučního APK `4454db148a088a06a586377868b23fa920eefa5e3e0570f1cdeee33ad00e3388`.

Toto ověření nezahrnuje fyzický telefon, Android 16 ani vzdálený běh GitHub Actions.

[Postup testování](TESTING.md) · [Ověření verze 1.2.2](VERIFICATION-1.2.2.md)
