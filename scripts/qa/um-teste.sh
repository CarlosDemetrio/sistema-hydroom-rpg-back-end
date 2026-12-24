#!/usr/bin/env bash
# Fila unica: so um processo de teste ou build por vez na maquina.
# Uso: scripts/qa/um-teste.sh ./mvnw -q test -Dtest=MinhaClasse
# Quem passar de MAX_SEG segundos (padrao 900) e encerrado (codigo 124), para nao prender a fila.
# Build do front leva segundos, mas o ng as vezes termina e nao sai: limite menor.
# Build dentro de "sh -c" (com pipe ou outro comando junto) esconde o fim do ng e prende a fila de todos.
case "$1 ${2:-}" in
  *sh\ -c|*sh\ -lc)
    case "${3:-}" in
      *ng.js\ build*|*"npm run build"*|*"ng build"*)
        echo "um-teste.sh: rode o build sozinho, sem sh -c: scripts/qa/um-teste.sh npx ng build > arquivo.log" >&2
        exit 2 ;;
    esac ;;
esac
case "$*" in
  *ng.js\ build*|*"npm run build"*|*"ng build"*) : "${MAX_SEG:=300}" ;;
esac
exec /usr/bin/lockf -k "${TMPDIR:-/tmp}/ficha-controlador-teste.lock" \
  /usr/bin/perl "$(cd "$(dirname "$0")" && pwd)/limite.pl" "${MAX_SEG:-900}" "$@"
