@echo off
setlocal
set "PROJECT_DIR=%~dp0.."
set "CLASSES_DIR=%PROJECT_DIR%\build\engine-tests"
if not exist "%CLASSES_DIR%" mkdir "%CLASSES_DIR%"
set "JAVAC_COMMAND=javac"
set "JAVA_COMMAND=java"
if defined JAVA_HOME set "JAVAC_COMMAND=%JAVA_HOME%\bin\javac.exe"
if defined JAVA_HOME set "JAVA_COMMAND=%JAVA_HOME%\bin\java.exe"
"%JAVAC_COMMAND%" -encoding UTF-8 --release 8 -d "%CLASSES_DIR%" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\SnakeEngine.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\StepClock.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\SwipeTracker.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\PadTracker.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\GameHistory.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\SessionStats.java" "%PROJECT_DIR%\tests\EngineTests.java" "%PROJECT_DIR%\tests\HistoryTests.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\GameTheme.java" "%PROJECT_DIR%\tests\PaletteTests.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\Backup.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\ArcadeStats.java" "%PROJECT_DIR%\tests\ArcadeTests.java" "%PROJECT_DIR%\app\src\main\java\cz\belohoubek\hadrobyte\game\Achievements.java" "%PROJECT_DIR%\tests\AchievementTests.java"
if errorlevel 1 exit /b 1
"%JAVA_COMMAND%" -ea -cp "%CLASSES_DIR%" cz.belohoubek.hadrobyte.game.EngineTests
if errorlevel 1 exit /b 1
"%JAVA_COMMAND%" -ea -cp "%CLASSES_DIR%" cz.belohoubek.hadrobyte.game.HistoryTests
if errorlevel 1 exit /b 1
"%JAVA_COMMAND%" -ea -cp "%CLASSES_DIR%" cz.belohoubek.hadrobyte.PaletteTests
if errorlevel 1 exit /b 1
"%JAVA_COMMAND%" -ea -cp "%CLASSES_DIR%" cz.belohoubek.hadrobyte.game.ArcadeTests
if errorlevel 1 exit /b 1
"%JAVA_COMMAND%" -ea -cp "%CLASSES_DIR%" cz.belohoubek.hadrobyte.game.AchievementTests
exit /b %errorlevel%
