# Architektura

Hadrobyte používá nativní Android Views a Canvas. Herní pravidla, historie a časování jsou oddělené od rozhraní a lze je testovat bez Androidu. Aplikace nemá externí běhové knihovny. Verze 1.5.0 podporuje Android 11+ (`minSdk 30`) a používá `compileSdk` i `targetSdk 36`.

| Součást | Odpovědnost |
| --- | --- |
| `MainActivity.java` | Ovládání, nastavení, výsledek partie, historie, životní cyklus a ukládání. |
| `GameBoardView.java` | Vykreslení hrací plochy a příjem dotykových událostí. |
| `GameToolbar.java` | Horní lišta s ikonou výběru mapy a dotykovými plochami 48 dp. V úzkém okně schová nejdřív rekordy, poté nastavení a zvuk. |
| `DirectionPad.java` | Kruhový ovladač, čtyři přístupné směrové akce, zvýraznění stisku a průběžné zpracování pohybu. |
| `game/PadTracker.java` | Rozpoznání směru, neutrálního středu a změny aktivního prstu. |
| `RetroLayout.java` | Rozložení plochy a ovladače podle dostupného prostoru, režimu celé obrazovky a nastavení ovladače. Výřez displeje a záhlaví okna zůstávají vyhrazené i při skrytých lištách. |
| `ResultPanel.java` | Výsledky bez posouvání. Panel nejdřív vyhradí prostor pro ovládání, poté rozloží souhrn, statistiky a řádek úspěchů podle rozměrů okna. |
| `GameTheme.java` | Čtyři palety: zelený LCD, jantarový, tmavý a ledově modrý motiv. |
| `GlyphButton.java` | Ikonová tlačítka se standardním dotykem a přístupností. |
| `HistoryChartView.java` | Graf filtrovaných skóre z existující historie. |
| `ControlPreviewView.java` | Samostatná zkušební plocha pro gesta a tlačítka. |
| `game/SnakeEngine.java` | Pohyb, potrava, kolize, skóre, fronta zatáček a validace uloženého stavu. |
| `ModeCard.java` | Výběr režimu a kreslení překážek podle pravidel herního jádra. |
| `game/Achievements.java` | Pravidla 32 úspěchů, postup, migrace a samostatný reset. |
| `MedalDrawable.java` | Původní pixelové motivy a palety medailí. |
| `MedalPanel.java` | Filtrovatelná sbírka medailí a záložka statistik. |
| `game/ArcadeStats.java` | Souhrnné statistiky a ochrana před dvojím započtením. |
| `game/Backup.java` | Výběr povolených nastavení, validace rekordů a kontrolního součtu. |
| `game/SwipeTracker.java` | Zpracování směrových gest. |
| `game/StepClock.java` | Plánování herních kroků. |
| `game/SessionStats.java` | Doba aktivního hraní, identita partie a vazba na uloženou pozici. |
| `game/GameHistory.java` | Posledních 20 výsledků, filtrování, souhrnné statistiky a ochrana před dvojím započítáním. |
| `SoundEffects.java` | Načítání a přehrávání zvuků, hlasitost a uvolnění prostředků. |
| `app/src/main/res/raw/` | Třináct krátkých zvukových efektů včetně oslavy osobního rekordu. |
| `app/src/androidTest/` | Instrumentační testy pro Android. |

Java zdroje jsou v `app/src/main/java/cz/belohoubek/hadrobyte/`.

## Bezpečný prostor ovládání

Aplikace počítá na každé straně s větší hodnotou z viditelných a trvalých okrajů systémových lišt a výřezu. Dole navíc respektuje povinnou oblast pro gesta. Při návratu do popředí si vyžádá aktuální rozměry. V režimu celé obrazovky na výšku se při nedostatku místa nejdřív zmenší mezery a velikost ovladače s ohledem na zvolenou velikost a minimální dotykové plochy.

## Herní smyčka a vstup

Novou hru spouští odpočet. Obnovení začíná až výslovným pokynem hráče a nepouští další odpočet. Metoda `StepClock.resume` nastaví nový termín běžného pohybu a zachová čas posledního kroku. První platný pokyn v režimu rychlé odezvy tedy může po delší pauze vyvolat krok hned. Krátká pauza neobejde minimální odstup mezi dvěma skutečnými kroky. Rozpracované gesto se při pauze ruší.

Herní stav se mění na hlavním vlákně; vykreslení ho pouze čte. Základní interval pohybu určuje rychlost a počet snědených soust. `StepClock` používá monotónní čas, takže změna hodin telefonu neovlivní průběh hry.

Při zapnuté rychlé odezvě může přijatá změna směru zkrátit čekání na další krok. Mezi kroky plánovač zachovává odstup alespoň 50 ms. Po zdržení provede jeden krok a pokračuje v časování bez série doháněcích pohybů.

Dotyková vrstva zpracovává průběžný pohyb, historii sloučených událostí i poslední polohu při zvednutí prstu. Při změně aktivního prstu znovu nastaví počátek tahu; zrušené gesto nevyvolá klepnutí. Tah odmítnutý plnou frontou se může přijmout při pokračování gesta po jejím uvolnění.

Herní jádro blokuje otočení přímo zpět a uchovává nejvýše dvě platné zatáčky. Hrací plocha žádá Android o průběžné doručování pohybu bez čekání na další vykreslení. Při šikmém tahu má probíhající směr mírnou přednost, aby drobná odchylka nepřidala další zatáčku.

Ovladač vyhodnocuje polohu vůči svému středu. Na hranici sousedních směrů používá hysterezi. Přechod do jiné výseče vyšle nový směr ještě před zvednutím prstu. Poslední přiložený prst přebírá řízení. Po jeho zvednutí se předchozí dotyk sám neobnoví. Tlačítka pro nabídku a pauzu jsou samostatnými prvky horní lišty. V náhledu posílá stejný ovladač vstupy jen zkušebnímu hadovi.

Tři citlivosti tahu používají práh 20, 10 nebo 6 dp. Zkušební plocha sdílí stejné rozpoznávání gest, ale má vlastní stav; nemění rozehranou hru ani rekordy. Velikost ovladače, jeho poloha a vyvýšení se ukládají do nastavení. Barevný motiv používá společnou paletu pro hrací plochu, tlačítka i dialogy.

Sekce `Hadrobyte.input`, `Hadrobyte.direction`, `Hadrobyte.step` a `Hadrobyte.draw` umožňují sledovat průchod vstupu při systémovém trasování. Samotné časování herních kroků není měřením celkové latence telefonu.

## Arcade

Šest hodnot `SnakeEngine.Mode` odděluje pravidla, rekordy a historii. Pevné překážky na desce 24 × 24 určuje stejná metoda pro zobrazení, náhled i kolize. Při výběru potravy se z volných polí vyloučí zdi, tělo hada i druhý typ potravy. Vítězství vyžaduje zaplnění všech průchozích polí.

Krok zohledňuje aktivní čas z `SessionStats`. Ve Sprintu má časový limit 60 000 ms přednost před dalším pohybem. Diamant je dostupný do okamžiku vypršení 8 000 ms. Jeho sebrání prodlouží hada o jeden článek a přidá trojnásobek běžných bodů. Počet diamantů lze přesně odvodit z počtu soust, skóre a rychlosti. Záznam do historie proto nevyžaduje nový sloupec.

## Úspěchy

Po přijetí výsledku metodou `GameHistory.add` se aktualizuje sbírka pro dané ID partie. Formát `MEDALS1` ukládá poslední zpracované ID a 31 omezených hodnot v pořadí definovaném výčtem `Badge`. Pro cíle s více mapami slouží bitové masky. Poslední medaile se odvozuje ze splnění všech ostatních. Její bit v 32bitové masce je znaménkový, proto se testuje nenulovost.

Při prvním spuštění po aktualizaci se postup sestaví z dostupných výsledků a souhrnů. Reset uloží prázdnou sbírku s ID poslední dokončené hry. Historie se poté znovu nezapočítá. Přejezdy a poslední sekunda diamantu z rozehrané partie se načtou pouze pro odpovídající uloženou pozici a ID. Stávající formáty pozic, historie a exportu zůstaly zachované.

## Zvuk

Efekty vytváří [generátor zvuků](../tools/generate_audio.py) ve standardním Pythonu 3. WAV soubory mají 44,1 kHz, 16 bitů, jeden kanál a délku 28–485 ms.

`SoundEffects` používá `SoundPool` na samostatném vlákně. Událost s dosud nenačteným vzorkem nebo starší než 200 ms přeskočí. Hlasitost ve hře se kombinuje s hlasitostí médií telefonu; výchozí úroveň je 70 %. Zvuk zatáčení má samostatný přepínač. Nový rekord má vlastní efekt `RECORD`. Vypnutí zvuku a přechod na pozadí zastaví přehrávání.

## Uložená data

Identifikátor aplikace i namespace jsou `cz.belohoubek.hadrobyte`. Nastavení a místní data používají SharedPreferences `snake_retro`.

| Formát | Obsah |
| --- | --- |
| `SNAKE1` | Rozehraná pozice, pravidla, skóre a tělo hada; zachovává kompatibilitu s verzí 1.1.0. |
| `SESSIONSTATS1` | Identita partie, předchozí rekord, aktivní čas, příznak úplnosti času a otisk uložené pozice. |
| `ARCADE1` | Herní pozice nových režimů včetně aktivního času, pozice diamantu a jeho expirace. |
| `STATS1` | Souhrnné počty, poslední započtená partie, překonané mapy a čas přerušených partií. |
| `MEDALS1` | Postup k medailím a ID poslední zpracované partie pro samostatnou obnovu nebo reset. |
| `HADROBYTE-BACKUP-1` | Uživatelský textový export 18 nastavení a 54 rekordů se SHA-256 pro kontrolu poškození. |
| `HISTORY1` | Posledních 20 výsledků, souhrnné statistiky a čítače identit partií. |

Každý výsledek obsahuje datum dokončení, režim, počáteční rychlost, skóre, počet soust, délku hada, aktivní čas a porovnání s předchozím rekordem. Historie uchovává i informaci o vítězství a rychlé odezvě. Souhrnné počty dokončených her, snědených soust a největší délka hada přetrvávají po vyřazení starších řádků. Nové ID se přiděluje při založení partie; do součtů vstoupí až její dokončení. Uložený čítač dokončených ID zabraňuje opakovanému započítání.

Aktivní čas běží od konce odpočtu do pauzy nebo dokončení. Obnovený časovač vždy zůstává zastavený. Metadata se ověřují proti SHA-256 otisku přesného uloženého řetězce enginu. Pozice, časová metadata a historie se zapisují společným editorem SharedPreferences.

Při načtení engine ověřuje rozměry plochy, tělo hada, potravu, skóre a konzistenci stavu. Běžící hra se obnoví pozastavená. Parsování historie je omezené velikostí a při neplatném formátu nemění dosavadní objekt. Uložené nastavení má přednost před výchozími hodnotami nové instalace.

## Ukončení hry

Při volbě **Nabídka → Ukončit** volá jediná aktivita aplikace `finishAndRemoveTask()`. Otevření nabídky již pozastavilo hru a uložilo stav. Při `onPause()` se zastaví zvuky i herní smyčka, při `onDestroy()` se uvolní přehrávač. Přechod na plochu ani do jiné aplikace úlohu neodebírá.

## Ruční export

Android systémovým výběrem souborů předá URI pro čtení nebo zápis. Vstup a výstup probíhá mimo hlavní vlákno. Import omezuje objem na 16 KiB, kontroluje verzi, otisk, přesnou sadu klíčů, typy a rozsahy. SHA-256 slouží k detekci poškození. Neověřuje původ dat. Teprve po potvrzení uživatelem se nastavení a rekordy zapíší jedním editorem. Export nezahrnuje osobní historii, statistiky ani pozici.

## Aktualizace dat

Verze 1.2.0 zachovává rekordy, nastavení a pozici z Hadrobyte 1.1.0. Starší rozehraná partie nemá změřený úplný čas; po dohrání se jeho hodnota zobrazí jako nedostupná. Dříve dokončené hry se zpětně do nové historie nedoplňují. Hadrobyte a původní Snake Retro mají samostatný datový prostor.

Verze 1.2.1 nemění formáty uložení ani existující klíče; přidává pouze `gesture_only`, `full_screen` a `lcd_grid`.

Změna formátu uložení vyžaduje migraci a test starších stavů. Nové režimy a rychlosti musí mít jednoznačné klíče rekordů.
