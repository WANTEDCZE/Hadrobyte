# Ověření Hadrobyte 1.5.0

19. 12. 2026 · podepsané APK · testování na emulátoru

## Aktualizace a místní data

Přes oficiální APK 1.4.1 byla na Androidu 11 nainstalována verze 1.5.0. Testovací profil obsahoval 25 dohraných partií, původních osm odemčených úspěchů, rozehraný Labyrint, rekordy a vlastní nastavení. Po instalaci se shodovalo všech 16 původních kontrolovaných hodnot. Sbírka převzala také původní úspěchy, jejichž jednotlivé výsledky už nebyly v posledních dvaceti hrách.

## Herní rozhraní

Při dohrání připravené pozice v Labyrintu na Androidu 11 hra udělila za 560 bodů a délku 15 políček medaile Dlouhán a Pětistovka. Výsledky zachycují snímky [na výšku](screenshots/hadrobyte-result.png) a [na šířku](screenshots/hadrobyte-result-wide.png).

Instrumentace zkontrolovala všechny názvy medailí, přepínání filtrů, označení nových úspěchů a přístup ke statistikám. Ověřila zrušení i potvrzení resetu, opětovné spuštění a zachování historie, statistik, rekordů a rozehrané hry. Prošla všech 32 medailí ve výsledcích a při otočení telefonu kontrolovala dostupnost ovládacích prvků bez posouvání.

[Úspěchy](screenshots/hadrobyte-medals.png) · [Nezískané](screenshots/hadrobyte-locked.png) · [Statistiky](screenshots/hadrobyte-stats.png) · [Výsledky](screenshots/hadrobyte-result.png)

| Kontrola | Výsledek |
| --- | --- |
| [Android 11, API 30](android-1.5.0.txt) | Prošlo 50 scénářů a 5 920 kontrol. |
| [Android 16, API 36](android-1.5.0-api36.txt) | Prošlo 50 scénářů a 5 920 kontrol. |
| [Herní logika a další testy JVM](jvm-1.5.0.txt) | Prošlo 88 598 kontrol v pěti sadách včetně 498 kontrol nového systému úspěchů. |
| Sestavení | Gradle 8.11.1, JDK 17, debug i release. Android Lint bez chyb a upozornění. |
| Identita | Balíček `cz.belohoubek.hadrobyte`, verze 1.5.0, kód verze 11, minimum API 30 a cíl API 36. |
| Podpis APK | Stejný certifikát jako u 1.4.1. Kontroly `apksigner verify` a `zipalign -c 4` prošly. |
| Oprávnění | Výpis `aapt dump permissions` neobsahuje žádná požadovaná oprávnění. |
| Grafika a zvuk | 32 různých pixelových motivů a 13 různých zvukových souborů. Zvuky v APK se shodují s výstupem generátoru. |

SHA-256 distribučního APK je `e64b134997a83ee1207c196df776ffae57f8c20e5d3d46e812f3903f4b13cba1`.

První pokusy na čistě softwarovém emulátoru Androidu 16 překročily výchozí časový limit 15 sekund při načítání zvuků, přepnutí do popředí nebo přechodu na plochu. Při dokončeném místním běhu čekal testovací program na odezvu nejvýše 60 sekund a průběžně vypisoval dokončené scénáře. Kontrolní podmínky, podepsané APK i limity v repozitáři zůstaly stejné.

Snímky pocházejí z připravených herních pozic na Androidu 11. Testy emulátoru nehodnotí subjektivní hlasitost, sílu hmatové odezvy ani latenci fyzického displeje. Výsledky vzdálených běhů Android CI pro API 30 a 36 jsou samostatně v GitHub Actions.

[Předchozí ověření verze 1.4.1](VERIFICATION-1.4.1.md)
