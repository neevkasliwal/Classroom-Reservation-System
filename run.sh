#!/bin/bash
set -e

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAVA_BIN="/Library/Java/JavaVirtualMachines/jdk-26.jdk/Contents/Home/bin/java"
if [ ! -x "$JAVA_BIN" ]; then
    JAVA_BIN="java"
fi

JFX_DIR="$HOME/.m2/repository/org/openjfx"
MYSQL_JAR="$HOME/.m2/repository/com/mysql/mysql-connector-j/9.2.0/mysql-connector-j-9.2.0.jar"

if command -v mvn >/dev/null 2>&1; then
    cd "$PROJECT_DIR"
    exec mvn javafx:run
fi

MODULE_PATH="$JFX_DIR/javafx-controls/26/javafx-controls-26-mac-aarch64.jar:$JFX_DIR/javafx-graphics/26/javafx-graphics-26-mac-aarch64.jar:$JFX_DIR/javafx-base/26/javafx-base-26-mac-aarch64.jar:$JFX_DIR/javafx-fxml/26/javafx-fxml-26-mac-aarch64.jar"
exec "$JAVA_BIN" \
    --module-path "$MODULE_PATH" \
    --add-modules javafx.controls,javafx.fxml \
    --enable-native-access=javafx.graphics \
    -cp "$PROJECT_DIR/target/classes:$MYSQL_JAR" \
    com.classroomreservation.Main
