#!/bin/bash
# Starts the server on port 6000 (change the number to use another port). Data is stored in ./data
cd "$(dirname "$0")"
java -cp out HostelServer 6000 data
