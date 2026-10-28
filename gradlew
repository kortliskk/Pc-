#!/usr/bin/env sh
set -eu

APP_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"

if [ -f "$APP_DIR/gradle/wrapper/gradle-wrapper.jar" ] &&
   [ -f "$APP_DIR/gradle/wrapper/gradle-wrapper.properties" ]; then
    exec java -classpath "$APP_DIR/gradle/wrapper/gradle-wrapper.jar" \
        org.gradle.wrapper.GradleWrapperMain "$@"
fi

echo "ERROR: Gradle Wrapper dosyalari eksik."
echo "gradle/wrapper/gradle-wrapper.jar ve"
echo "gradle/wrapper/gradle-wrapper.properties gerekli."
exit 1
