# Ověření Hadrobyte 1.4.1

17. 12. 2026 · podepsané APK · emulátor AOSP s Androidem 11 (API 30) · 320 dpi

## Výběr mapy a horní lišta

Klepnutí na ikonu složené mapy otevřelo výběr režimu a rychlosti. Po zavření výběru zůstala připravená hra beze změny. U rozehrané hry šlo procházet mapy, vrátit se k původní pozici nebo po potvrzení spustit Sprint. Zkratka na obrazovce výsledků otevřela stejnou nabídku.

Na výšku i na šířku prošla kontrola čitelnosti nápisů **HADROBYTE** a **Pixel arcade**, oddělení tlačítek a minimální dotykové plochy 48 × 48 dp. Test ověřil i český a anglický popisek ikony a všech 36 kombinací velikosti, polohy a zvýšení ovladače v obou orientacích.

Doplňková kontrola na displeji 640 × 1280 px se systémovým písmem na 150 % ověřila otevření map dotykem. Při měření lišty v šířkách od 144 do 520 dp zůstala v testovaných rozměrech dostupná nabídka, mapa i hlavní tlačítko.

[Snímek hry](screenshots/hadrobyte-portrait.png) · [Výběr mapy](screenshots/hadrobyte-maps.png) · [Na šířku](screenshots/hadrobyte-controls-wide.png) · [Výsledky](screenshots/hadrobyte-result.png)

## Sestavení a aktualizace

| Kontrola | Výsledek |
| --- | --- |
| [Instrumentační testy Androidu](android-1.4.1.txt) | Prošlo 48 scénářů a 5 739 kontrol. |
| [Herní logika, historie, palety a režimy Arcade](jvm-1.4.1.txt) | Prošlo 88 092 kontrol na JVM. |
| Instalace přes 1.4.0 | Všech 16 ověřených hodnot se shodovalo včetně rozehraného Labyrintu, rekordů a nastavení. |
| Gradle a Android Lint | Sestavení s Gradle 8.11.1 a JDK 17 prošlo. Lint bez chyb a upozornění. |
| Identita | Balíček `cz.belohoubek.hadrobyte`, verze 1.4.1, kód verze 10, minimum API 30, cílové API 36. |
| Podpis APK | Stejný certifikát jako u 1.4.0. Kontroly `apksigner verify` a `zipalign -c 4` prošly. |

SHA-256 distribučního APK `3c2a351aa2b80c150f27015f5950d014f1dd30d5812c9e9d2c07f40e219b1719`.

Ukázkové snímky pocházejí z připravených herních pozic na emulátoru s Androidem 11. Výsledky vzdálených běhů Android CI pro API 30 a 36 jsou samostatně v GitHub Actions.

[Předchozí ověření verze 1.4.0](VERIFICATION-1.4.0.md)
