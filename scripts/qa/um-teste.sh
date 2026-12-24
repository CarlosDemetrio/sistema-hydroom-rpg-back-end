#!/usr/bin/env bash
# Fila unica: so um processo de teste ou build por vez na maquina.
# Uso: scripts/qa/um-teste.sh ./mvnw -q test -Dtest=MinhaClasse
exec /usr/bin/lockf -k "${TMPDIR:-/tmp}/ficha-controlador-teste.lock" "$@"
