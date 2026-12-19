#!/usr/bin/env sh
set -eu
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
classes_dir="$project_dir/build/engine-tests"
mkdir -p "$classes_dir"
if [ -n "${JAVA_HOME:-}" ]; then
    javac_command="$JAVA_HOME/bin/javac"
    java_command="$JAVA_HOME/bin/java"
else
    javac_command=javac
    java_command=java
fi
"$javac_command" -encoding UTF-8 --release 8 -d "$classes_dir" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/SnakeEngine.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/StepClock.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/SwipeTracker.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/PadTracker.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/GameHistory.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/SessionStats.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/Backup.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/ArcadeStats.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/game/Achievements.java" \
    "$project_dir/tests/ArcadeTests.java" \
    "$project_dir/tests/AchievementTests.java" \
    "$project_dir/tests/EngineTests.java" \
    "$project_dir/tests/HistoryTests.java" \
    "$project_dir/app/src/main/java/cz/belohoubek/hadrobyte/GameTheme.java" \
    "$project_dir/tests/PaletteTests.java"
"$java_command" -ea -cp "$classes_dir" cz.belohoubek.hadrobyte.game.EngineTests
"$java_command" -ea -cp "$classes_dir" cz.belohoubek.hadrobyte.game.HistoryTests
"$java_command" -ea -cp "$classes_dir" cz.belohoubek.hadrobyte.PaletteTests
"$java_command" -ea -cp "$classes_dir" cz.belohoubek.hadrobyte.game.ArcadeTests
"$java_command" -ea -cp "$classes_dir" cz.belohoubek.hadrobyte.game.AchievementTests
