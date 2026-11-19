#!/usr/bin/env bash
# Compila todas as classes Java para a pasta out/
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name '*.java')
echo "Compilado em out/"
