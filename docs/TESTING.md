# Testování

Pro sestavení jsou potřeba JDK 17, Android SDK Platform 36 a Build Tools 36.0.0. Příkazy se spouštějí v kořeni projektu.

## Herní pravidla, gesta a časování

Linux / macOS:

```bash
./scripts/test-engine.sh
```

Windows:

```bat
scripts\test-engine.cmd
```

Skripty spouštějí pět samostatných sad pro JVM bez emulátoru.

| Sada | Ověřené případy | Ověření |
| --- | --- | --- |
| `EngineTests` | 26 | 68 138 |
| `HistoryTests` | 15 | 3 087 |
| `PaletteTests` | 4 motivy | 63 |
| `ArcadeTests` | 5 sad | 16 812 |
| `AchievementTests` | postup, migrace, reset a herní události | 498 |

`EngineTests` pokrývá pravidla hry, validaci pozice, vstupní frontu, gesta a plánování kroků. `HistoryTests` ověřuje omezení na 20 řádků, filtrování, souhrnné statistiky, opakované dokončení stejné partie, verzované formáty, poškozené vstupy a časování přes pauzu a obnovení. Zahrnuje také návaznost na skutečný uložený engine a 1 000 střídavě dokončených nebo opuštěných partií.

Testy Arcade ověřují souvislost map, 3 000 startů, kolize, časový limit, platnost uložených pozic, bonusy, přetrvání úspěchů, všech 54 rekordů a odmítnutí poškozených i nadměrných záloh.

## Android build a lint

```bash
./gradlew --no-daemon lintDebug assembleDebug assembleDebugAndroidTest assembleRelease
```

Ve Windows použít `gradlew.bat`. Release APK bez podpisových proměnných zůstane nepodepsané; postup podpisu je v [RELEASING.md](RELEASING.md).

## Instrumentační testy

**Runner na začátku maže nastavení, rekordy, historii a uloženou hru Hadrobyte.** Testy proto patří na vyhrazený emulátor nebo testovací zařízení s Androidem 11+.

Aplikace a testovací APK musí mít shodný podpis. Následující příkazy používají debug varianty sestavené na stejném počítači:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r cz.belohoubek.hadrobyte.test/cz.belohoubek.hadrobyte.SmokeInstrumentation
```

Úspěch vyžaduje `INSTRUMENTATION_RESULT: passed=true`, závěrečný výpis `PASS`, nenulový počet dokončených případů a ověření a `INSTRUMENTATION_CODE: -1`. Samotný návratový kód `adb` nemusí selhání runneru vyjádřit. Případné pády aplikace ukáže `adb logcat -b crash -d`.

Runner pokrývá původní scénáře a nové kontroly GUI. Pokrývá start a odpočet, pauzu, návrat z pozadí, tlačítka, vstřikované dotykové události, nastavení, jazyk, klávesnici a obě orientace. Regrese gest zahrnují krátký tah bez MOVE, historii sloučených pohybů, plnou frontu zatáček, změnu aktivního prstu a zrušení dotyku.

Nové kontroly ověřují tři citlivosti tahu, všechny motivy a zachování polohy posunu v nastavení, oddělený náhled ovládání a uložení voleb po opětovném spuštění aktivity. Celkem **36 rozložení** pokrývá všechny velikosti, polohy a vyšší umístění ovladače v obou orientacích, včetně dotykových ploch alespoň 48 dp a nepřekrývání prvků.

Další scénáře ověřují ikonový přepínač reproduktoru, přímé zkratky, čtyři motivy, graf historie, uložení režimu pouze gesty a mřížky, celou obrazovku i návrat k tlačítkům.

Skutečná herní smyčka prochází přes sebrání sousta a náraz k výsledkové obrazovce. Testy ověřují jediný zápis výsledku, opakování se stejnými pravidly, historii a její filtry, čas bez odpočtu a pauzy i převzetí starší uložené partie. Zvuková část kontroluje načtení všech třinácti vzorků, samostatné vypnutí zvuku zatáčení a životní cyklus přehrávače.

Debug podpis se liší od distribučního. Pro debug testy použít prostředí bez oficiální release instalace nebo zařízení určené k vývoji.

Test klepne na ikonu mapy přes systémový vstup Androidu a zavře výběr bez změny hry. V obou orientacích ověří texty HADROBYTE a Pixel arcade i polohu tlačítek. Kontroluje také český a anglický popisek ikony, spuštění Sprintu, zastavení hodin při pauze a obnovu hry. Připravená pozice s 59 odehranými sekundami prochází přes sebrání diamantu k vypršení limitu s kontrolou výsledku, úspěchu a oddělených rekordů.

## Sbírka úspěchů

Testy JVM ověřují původních osm cílů po více než 20 hrách, dosažitelnost všech 32 medailí, mezní časy, uložení a samostatný reset. Instrumentace kontroluje filtrování, označení nových medailí, změnu orientace, potvrzení i zrušení resetu a zachování ostatních dat při opětovném spuštění. Test výsledků projde všech 32 názvů v jednom řádku.

## Směrový ovladač

1. Za pohybu doprava přejet z horní šipky na levou přes střed. Zkontrolovat postupné zatočení bez pauzy a otevření nabídky.
2. Vyzkoušet přímý dotyk středu. Při pohybu i v pauze se stav hry musí zachovat.
3. Přiložit druhý palec na další směr, zvednout ho a nechat první přiložený. První se nesmí znovu aktivovat.
4. Klepnout na Nabídku, Nastavení a v náhledu vyzkoušet souvislý tah po ovladači. Po zavření zkontrolovat původní pozici, čas i skóre.

## Ovládání po návratu

1. Zapnout celou obrazovku a největší ovladač. Na telefonu s třítlačítkovou navigací vysunout lištu. Spodní část ovladače musí zůstat celá nad lištou. Vyzkoušet také otočení a navigaci gesty.
2. Během pohybu doprava přepnout na plochu, chvíli počkat a vrátit se do hry. Had musí zůstat stát. Klepnout na střed ovladače a ověřit, že hra zůstala v pauze. Stisknout ▶ v horní liště a ihned šipku dolů. Had musí zatočit při prvním kroku bez odpočtu.
3. Zopakovat s klepnutím na hrací plochu a rychlým tahem. V klasickém tempu musí pokyn platit od prvního pravidelného kroku. Při nové hře se musí zobrazit odpočet 3–2–1.

## Celá obrazovka a výsledky

1. V Labyrintu porovnat šířku plochy s vypnutou a zapnutou volbou Celá obrazovka. Se zapnutou volbou zkontrolovat stejné rozměry při odpočtu, za hry, v pauze a po obnovení. Dočasným vysunutím systémových lišt se nesmí změnit poloha ovládání.
2. Vyzkoušet tlačítka i tahy prstem v obou orientacích. Na telefonu s výřezem zkontrolovat, že nezakrývá důležité prvky.
3. Po dohrání musí být najednou vidět skóre, čtyři statistiky, zavření, opakování, historie, rekordy a mapy. Při více úspěších ověřit postupné zobrazení všech názvů a stabilní umístění tlačítek.
4. Otočit telefon při otevřených výsledcích. Zkontrolovat všechna tlačítka i návrat k výběru map. Výsledek se v historii nesmí duplikovat.

## Ukončení a návrat do hry

1. Během partie stisknout **Domů**. Ověřit přítomnost karty Hadrobyte v přehledu posledních aplikací a návrat k pozastavené hře.
2. Vybrat **Nabídka → Ukončit**. Zkontrolovat zmizení karty ještě před opětovným spuštěním. V `adb shell dumpsys activity recents` nesmí zůstat úloha hry.
3. Spustit hru z ikony. Ověřit původní pozici a skóre bez automatického spuštění odpočtu.

Instrumentační test kontroluje počet vlastních úloh přes `ActivityManager.getAppTasks()`, zánik aktivity, uvolnění zvukového přehrávače a obnovu uložené partie.

## Aktualizace a zachování dat

Tuto kontrolu provést před instrumentací, která data aplikace resetuje:

1. V předchozí verzi vytvořit známý rekord, upravit nastavení a pozastavit rozehranou hru.
2. Nainstalovat novou verzi se stejným `applicationId`, distribučním podpisem a vyšším `versionCode`.
3. Ověřit zachování rekordů a nastavení a obnovení hry v pozastaveném stavu.
4. Při přechodu z 1.1.0 ověřit, že historie začíná prázdná a starší rozehraná partie po dohrání neuvádí vymyšlený úplný čas.
5. U nových partií ověřit výsledek, rychlé opakování, filtrování historie a zachování údajů po restartu. Dokončení stejné partie nesmí přidat druhý řádek.
6. Zaznamenat verze a výsledek kontroly.

## Kontrola na telefonu

Na fyzickém zařízení ověřit zvuk při různých hlasitostech, samostatné vypnutí zvuku zatáčení, efekt rekordu, hmatovou odezvu, systémová gesta a návrat z pozadí. Pro všechny čtyři motivy a polohy ovladače zkontrolovat menší displeje, zvětšené písmo, orientaci na šířku a dostupnost tlačítek. Změny v náhledu ovládání nesmějí změnit skutečnou rozehranou hru.

Při měření odezvy použít systémový záznam s úseky `Hadrobyte.input`, `Hadrobyte.direction`, `Hadrobyte.step` a `Hadrobyte.draw`. Porovnat rychlé dvojice zatáček, krátké tahy a běžné hraní při zapnutých i vypnutých zvucích. Úmyslné tempo pohybu je potřeba odlišit od prodlevy zpracování vstupu a zobrazení.

Výsledky konkrétního vydání a rozsah měření jsou v [VERIFICATION.md](VERIFICATION.md). [GitHub CI](CI.md) má nakonfigurované JVM testy, lint, sestavení APK a instrumentaci na emulátorech API 30 a 36. Úspěch konkrétního běhu dokládají jeho protokoly.
