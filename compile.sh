#!/bin/bash
# Compiles all the Java files into the "out" folder.
cd "$(dirname "$0")"
mkdir -p out && javac -d out src/*.java && echo "Compiled OK -> out/"
