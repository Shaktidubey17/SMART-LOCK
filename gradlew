#!/bin/sh
#
# Gradle start up script for POSIX shells (Termux, Linux, macOS).
# Delegates to gradle/wrapper/gradle-wrapper.jar, which reads distributionUrl from
# gradle/wrapper/gradle-wrapper.properties (Gradle 8.9).
#

APP_HOME=$( cd "${0%"${0##*/}"}." > /dev/null && pwd -P ) || exit

CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ -n "$JAVA_HOME" ] ; then
    if [ -x "$JAVA_HOME/jre/sh/java" ] ; then
        JAVACMD="$JAVA_HOME/jre/sh/java"
    else
        JAVACMD="$JAVA_HOME/bin/java"
    fi
    if [ ! -x "$JAVACMD" ] ; then
        echo "ERROR: JAVA_HOME is set to an invalid directory: $JAVA_HOME" >&2
        exit 1
    fi
else
    JAVACMD=java
    if ! command -v java >/dev/null 2>&1 ; then
        echo "ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH." >&2
        echo "Install a JDK 17 and set JAVA_HOME." >&2
        exit 1
    fi
fi

exec "$JAVACMD" -Xmx64m -Xms64m -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
