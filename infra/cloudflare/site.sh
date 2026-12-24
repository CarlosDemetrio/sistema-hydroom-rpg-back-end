#!/bin/sh
# Copia o front já compilado (ng build) para site/. FRONT_DIR = pasta do repositório do front.
set -eu
cd "$(dirname "$0")"
origem="${FRONT_DIR:-../../../ficha-controlador-front-end}/dist/ficha-controlador-front-end/browser"
[ -f "$origem/index.html" ] || { echo "front não compilado em $origem" >&2; exit 1; }
rm -rf site
cp -R "$origem" site
