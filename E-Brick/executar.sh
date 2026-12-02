#!/bin/sh
# Compila e inicia o &Brick. Depois abra http://localhost:7777 no navegador.
cd "$(dirname "$0")" || exit 1

if ! command -v javac >/dev/null 2>&1; then
    echo "Java JDK 17 ou superior não encontrado. Instale o JDK e tente de novo."
    exit 1
fi

echo "Compilando..."
rm -rf bin
javac -encoding UTF-8 -cp "lib/*" -sourcepath src -d bin src/br/edu/unoesc/ebrick/main/Main.java || { echo "Falha ao compilar."; exit 1; }

exec java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp "bin:lib/*" br.edu.unoesc.ebrick.main.Main
