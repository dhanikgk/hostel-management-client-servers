#!/bin/bash
# Runs the socket test (93 checks) and the UI test (24 checks, also re-creates docs/screenshots).
cd "$(dirname "$0")"
java -cp out HostelTest && java -Djava.awt.headless=true -cp out UiDemo docs/screenshots
