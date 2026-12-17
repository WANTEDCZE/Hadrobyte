# Ověření Hadrobyte 1.4.0

16. 12. 2026 · podepsané APK · emulátor AOSP s Androidem 11 (API 30) · 320 dpi

## Ovládání a návrat do hry

- Přejetí z horní šipky přes střed na levou vyvolalo dvě po sobě jdoucí zatáčky. Samotný střed žádnou akci nevyvolal. V náhledu ovládání zůstala skutečná partie beze změny.
- Po stisku **Domů** a návratu zůstala hra pozastavená. Při obnovení přes **▶** a okamžitém stisku šipky dolů zatočil had při prvním kroku. Po ruční pauze fungovala první zatáčka doleva. Hra nezopakovala odpočet ani přerušené gesto.
- Na hrací ploše prošel krátký tah bez mezilehlé události pohybu, souvislá zatáčka, změna aktivního prstu i zrušení tahu. Testy herního jádra pokryly rychlé zatáčky ve všech 54 kombinacích režimu a rychlosti.
- Všech 36 nastavení velikosti, polohy, zvýšení a orientace ovladače na displeji 720 × 1280 px zachovalo dotykové plochy alespoň 48 dp bez vzájemného překrytí.

## Rozložení

Na displeji 720 × 1600 px končil standardní ovladač na souřadnici 1 453 px. [Vysunutá systémová lišta](screenshots/hadrobyte-navigation-1.4.0.png) začínala na 1 504 px. Zůstala tedy mezera **51 px**. Panel hry si při zobrazení i skrytí lišty zachoval rozměry 696 × 814 px.

V Labyrintu na displeji 720 × 1280 px zvětšilo zapnutí celé obrazovky šířku panelu z 553 na 581 px. Jeho velikost zůstala stabilní během odpočtu, za hry i po opětovném otevření. Na šířku měl panel 560 × 655 px. Výsledky i všechny čtyři volby se v obou orientacích vešly bez posouvání.

Samostatná simulace výpočtu rozměrů prověřila 27 648 kombinací pro hru a 1 536 pro výsledky. V testovaných kombinacích se ovladač vešel do vyhrazeného prostoru a přepnutí na celou obrazovku nezmenšilo hrací plochu.

## Sestavení a aktualizace

| Kontrola | Výsledek |
| --- | --- |
| [Instrumentační testy Androidu](android-1.4.0.txt) | Prošlo 47 scénářů a 4 782 kontrol. |
| [Herní logika, historie, palety a režimy Arcade](jvm-1.4.0.txt) | Prošlo 88 092 kontrol na JVM. |
| Aktualizace z 1.3.2 | Po instalaci přes původní APK se shodovalo všech 16 testovaných hodnot včetně nastavení, rekordů a rozehraného Labyrintu. |
| Gradle a Android Lint | Sestavení pomocí Gradle 8.11.1 a JDK 17 prošlo. Lint bez chyb a upozornění. |
| Identita | Balíček `cz.belohoubek.hadrobyte`, verze 1.4.0, kód verze 9, minimum API 30, cílové API 36. |
| Podpis APK | Stejný certifikát jako u 1.3.2. Kontroly `apksigner verify` a `zipalign -c 4` prošly. |

SHA-256 distribučního APK `a9ce0eb2fa1b3c1007176eef989ed87ee52ce8bfda34216132fff863d5a6591f`.

Emulátor ověřuje reakci hry na doručené vstupy. Fyzickou prodlevu dotykového panelu, hmatovou odezvu a hlasitost na konkrétním telefonu je potřeba posoudit na zařízení. Tento protokol nezahrnuje Android 16 ani vzdálený běh GitHub Actions.

[Předchozí ověření verze 1.3.2](VERIFICATION-1.3.2.md)
