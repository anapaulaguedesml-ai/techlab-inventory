#!/usr/bin/env bash
# ==============================================================
#  TechLab Inventory & Service Desk - compilar e executar (Linux/macOS)
#  Uso: ./executar.sh
# ==============================================================
set -e
cd "$(dirname "$0")"

DRIVER="lib/sqlite-jdbc.jar"
DRIVER_URL="https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.46.1.3/sqlite-jdbc-3.46.1.3.jar"

mkdir -p lib
if [ ! -f "$DRIVER" ]; then
    echo "Baixando o driver do SQLite (somente na primeira vez)..."
    curl -f -L -s -o "$DRIVER" "$DRIVER_URL" || { echo "AVISO: download falhou; o sistema usará arquivos CSV."; rm -f "$DRIVER"; }
fi

echo "Compilando..."
rm -rf out
javac -encoding UTF-8 -d out -sourcepath src src/techlab/Main.java

java -cp "out:$DRIVER" techlab.Main
