#!/bin/bash
# Compilar el simulador
mkdir -p out
find src -name "*.java" | xargs javac -d out
javac -d out Main.java
echo "Compilación exitosa. Ejecuta: java -cp out Main"
