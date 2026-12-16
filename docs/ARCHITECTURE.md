# Architektura

Hadrobyte používá nativní Android Views a Canvas. Herní pravidla, historie a časování jsou oddělené od rozhraní a lze je testovat bez Androidu. Aplikace nemá externí běhové knihovny. Verze 1.2.2 podporuje Android 11+ (`minSdk 30`) a používá `compileSdk` i `targetSdk 36`.

| Součást | Odpovědnost |
| --- | --- |
| `MainActivity.java` | Ovládání, nastavení, výsledek partie, historie, životní cyklus a ukládání. |
| `GameBoardView.java` | Vykreslení hrací plochy a příjem dotykových událostí. |
| `RetroLayout.java` | Rozložení plochy a ovladače podle prostoru okna a zvolených rozměrů a polohy. |
| `GameTheme.java` | Čtyři palety: zelený LCD, jantarový, tmavý a ledově modrý motiv. |
| `GlyphButton.java` | Ikonová tlačítka se standardním dotykem a přístupností. |
| `HistoryChartView.java` | Graf filtrovaných skóre z existující historie. |
| `ControlPreviewView.java` | Samostatná zkušební plocha pro gesta a tlačítka. |
| `game/SnakeEngine.java` | Pohyb, potrava, kolize, skóre, fronta zatáček a validace uloženého stavu. |
| `game/SwipeTracker.java` | Zpracování směrových gest. |
| `game/StepClock.java` | Plánování herních kroků. |
| `game/SessionStats.java` | Doba aktivního hraní, identita partie a vazba na uloženou pozici. |
| `game/GameHistory.java` | Posledních 20 výsledků, filtrování, souhrnné statistiky a ochrana před dvojím započítáním. |
| `SoundEffects.java` | Načítání a přehrávání zvuků, hlasitost a uvolnění prostředků. |
| `app/src/main/res/raw/` | Osm krátkých zvukových efektů včetně oslavy osobního rekordu. |
| `app/src/androidTest/` | Instrumentační testy pro Android. |

Java zdroje jsou v `app/src/main/java/cz/belohoubek/hadrobyte/`.

## Herní smyčka a vstup

Herní stav se mění na hlavním vlákně; vykreslení ho pouze čte. Základní interval pohybu určuje rychlost a počet snědených soust. `StepClock` používá monotónní čas, takže změna hodin telefonu neovlivní průběh hry.

Při zapnuté rychlé odezvě může přijatá změna směru zkrátit čekání na další krok. Mezi kroky plánovač zachovává odstup alespoň 50 ms. Po zdržení provede jeden krok a pokračuje v časování bez série doháněcích pohybů.

Dotyková vrstva zpracovává průběžný pohyb, historii sloučených událostí i poslední polohu při zvednutí prstu. Při změně aktivního prstu znovu nastaví počátek tahu; zrušené gesto nevyvolá klepnutí. Tah odmítnutý plnou frontou se může přijmout při pokračování gesta po jejím uvolnění.

Engine blokuje otočení přímo zpět a uchovává nejvýše dvě platné zatáčky.

Tři citlivosti tahu používají práh 20, 12 nebo 7 dp. Zkušební plocha sdílí stejné rozpoznávání gest, ale má vlastní stav; nemění rozehranou hru ani rekordy. Velikost ovladače, jeho poloha a vyvýšení se ukládají do nastavení. Barevný motiv používá společnou paletu pro hrací plochu, tlačítka i dialogy.

Sekce `Hadrobyte.input`, `Hadrobyte.direction`, `Hadrobyte.step` a `Hadrobyte.draw` umožňují sledovat průchod vstupu při systémovém trasování. Samotné časování herních kroků není měřením celkové latence telefonu.

## Zvuk

Efekty vytváří [generátor zvuků](../tools/generate_audio.py) ve standardním Pythonu 3. WAV soubory mají 44,1 kHz, 16 bitů, jeden kanál a délku 28–483 ms.

`SoundEffects` používá `SoundPool` na samostatném vlákně. Událost s dosud nenačteným vzorkem nebo starší než 200 ms přeskočí. Hlasitost ve hře se kombinuje s hlasitostí médií telefonu; výchozí úroveň je 70 %. Zvuk zatáčení má samostatný přepínač. Nový rekord má vlastní efekt `RECORD`. Vypnutí zvuku a přechod na pozadí zastaví přehrávání.

## Uložená data

Identifikátor aplikace i namespace jsou `cz.belohoubek.hadrobyte`. Nastavení a místní data používají SharedPreferences `snake_retro`.

| Formát | Obsah |
| --- | --- |
| `SNAKE1` | Rozehraná pozice, pravidla, skóre a tělo hada; zachovává kompatibilitu s verzí 1.1.0. |
| `SESSIONSTATS1` | Identita partie, předchozí rekord, aktivní čas, příznak úplnosti času a otisk uložené pozice. |
| `HISTORY1` | Posledních 20 výsledků, souhrnné statistiky a čítače identit partií. |

Každý výsledek obsahuje datum dokončení, režim, počáteční rychlost, skóre, počet soust, délku hada, aktivní čas a porovnání s předchozím rekordem. Historie uchovává i informaci o vítězství a rychlé odezvě. Souhrnné počty dokončených her, snědených soust a největší délka hada přetrvávají po vyřazení starších řádků. Nové ID se přiděluje při založení partie; do součtů vstoupí až její dokončení. Uložený čítač dokončených ID zabraňuje opakovanému započítání.

Aktivní čas běží od konce odpočtu do pauzy nebo dokončení. Obnovený časovač vždy zůstává zastavený. Metadata se ověřují proti SHA-256 otisku přesného uloženého řetězce enginu. Pozice, časová metadata a historie se zapisují společným editorem SharedPreferences.

Při načtení engine ověřuje rozměry plochy, tělo hada, potravu, skóre a konzistenci stavu. Běžící hra se obnoví pozastavená. Parsování historie je omezené velikostí a při neplatném formátu nemění dosavadní objekt. Uložené nastavení má přednost před výchozími hodnotami nové instalace.

## Ukončení hry

Při volbě **Nabídka → Ukončit** volá jediná aktivita aplikace `finishAndRemoveTask()`. Otevření nabídky již pozastavilo hru a uložilo stav. Při `onPause()` se zastaví zvuky i herní smyčka, při `onDestroy()` se uvolní přehrávač. Přechod na plochu ani do jiné aplikace úlohu neodebírá.

## Aktualizace dat

Verze 1.2.0 zachovává rekordy, nastavení a pozici z Hadrobyte 1.1.0. Starší rozehraná partie nemá změřený úplný čas; po dohrání se jeho hodnota zobrazí jako nedostupná. Dříve dokončené hry se zpětně do nové historie nedoplňují. Hadrobyte a původní Snake Retro mají samostatný datový prostor.

Verze 1.2.1 nemění formáty uložení ani existující klíče; přidává pouze `gesture_only`, `full_screen` a `lcd_grid`.

Změna formátu uložení vyžaduje migraci a test starších stavů. Nové režimy a rychlosti musí mít jednoznačné klíče rekordů.
