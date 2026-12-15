# Přispívání do Hadrobyte

Projekt spravuje **Martin Bělohoubek**. Hlášení chyb, návrhy i pull requesty jsou vítané v češtině a angličtině. Pro citlivé bezpečnostní hlášení slouží [SECURITY.md](SECURITY.md).

## Návrh změny

Před větší úpravou založ issue a popiš, co má změna přinést hráčům. Při práci vycházej z aktuální větve `main` a seznam se s [architekturou](docs/ARCHITECTURE.md) a [roadmapou](docs/ROADMAP.md).

## Práce s kódem

- Zachovej podporu Androidu 11 a kompatibilitu uložených her.
- Herní pravidla, zpracování vstupu a časování udržuj oddělené od Android rozhraní.
- Herní stav měň na UI vlákně; samotné vykreslení neposouvá hada.
- Při změně uloženého formátu doplň migraci a test předchozího formátu.
- U nového režimu nebo bodování zohledni samostatné rekordy.
- Texty rozhraní aktualizuj česky i anglicky.
- U nových knihoven, obrázků, zvuků a fontů dolož původ a licenci v [oznámeních třetích stran](THIRD_PARTY_NOTICES.md).

## Kontrola změn

Na JDK 17 s Android SDK projektu spusť:

```bash
./scripts/test-engine.sh
./gradlew --no-daemon lintDebug assembleDebug assembleDebugAndroidTest assembleRelease
```

Ve Windows použij `scripts\test-engine.cmd` a `gradlew.bat`. Změny ovládání, životního cyklu nebo rozložení ověř také podle [návodu k běhovým testům](docs/TESTING.md).

Pull request má stručně popsat problém, provedenou změnu a výsledky testů. U úpravy rozhraní přilož snímek obrazovky. Zdrojové změny neobsahují soukromé klíče, hesla, místní SDK ani sestavovací výstupy.

Příspěvky do vlastního kódu a prostředků projektu se poskytují pod [MIT licencí](LICENSE). Převzaté součásti si ponechávají své licence a požadovaná oznámení.

## English summary

Contributions in Czech and English are welcome. Discuss larger changes in an issue, preserve Android 11 support and saved-game compatibility, and include relevant tests with each pull request. Document the source and license of new assets or dependencies. The project is maintained by **Martin Bělohoubek**.
