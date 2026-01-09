#!/usr/bin/env bash
# Simple helper script to compile and run GradebookShell (Linux/macOS)
set -xe   # show commands and stop on error

CDIR="$(cd "$(dirname "$0")" && pwd)"
SRC="$CDIR/src"

# JAR is now inside src/
JDBC_JAR="mysql-connector-j-9.5.0.jar"

cd "$SRC"

# Compile with current dir (.) + JDBC JAR (in the same dir)
javac -cp .:"$JDBC_JAR" GradebookShell.java

# Run with current dir (.) + JDBC JAR
java -cp .:"$JDBC_JAR" GradebookShell
