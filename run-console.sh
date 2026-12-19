#!/bin/bash
# Raw protocol client: type commands like LOGIN|admin|admin123 and see the server's answers.
cd "$(dirname "$0")"
java -cp out ConsoleClient localhost 6000
