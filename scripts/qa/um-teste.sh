#!/usr/bin/env bash
# Fila unica: so um processo de teste ou build por vez na maquina.
# Uso: scripts/qa/um-teste.sh ./mvnw -q test -Dtest=MinhaClasse
# Ordem de chegada, com o trabalho curto na frente (regra em fila.pl). Ver a fila: scripts/qa/um-teste.sh --fila
# Quem passar de MAX_SEG segundos (padrao 900) e encerrado (codigo 124), para nao prender a fila.
# Build do front leva segundos, mas o ng as vezes termina e nao sai: limite menor.
# Build dentro de "sh -c" (com pipe ou outro comando junto) esconde o fim do ng e prende a fila de todos.
TRAVA="${FILA_TRAVA:-${TMPDIR:-/tmp}/ficha-controlador-teste.lock}"
[ "${1:-}" = --fila ] && exec /usr/bin/perl "$(cd "$(dirname "$0")" && pwd)/fila.pl" "$TRAVA" --ver
case "$1 ${2:-}" in
  *sh\ -c|*sh\ -lc)
    case "${3:-}" in
      *ng.js\ build*|*"npm run build"*|*"ng build"*)
        echo "um-teste.sh: rode o build sozinho, sem sh -c: scripts/qa/um-teste.sh npx ng build > arquivo.log" >&2
        exit 2 ;;
    esac ;;
esac
# O mesmo vale para o build escondido num arquivo de script.
for f in "$1" "${2:-}"; do
  case "$f" in *.sh)
    if [ -f "$f" ] && grep -qE 'npm run build|ng(\.js)? build' "$f"; then
      echo "um-teste.sh: tire o build de dentro de $f e rode sozinho: scripts/qa/um-teste.sh npm run build > arquivo.log" >&2
      exit 2
    fi ;;
  esac
done
case "$*" in
  *ng.js\ build*|*"npm run build"*|*"ng build"*) : "${MAX_SEG:=300}" ;;
esac
source "$(cd "$(dirname "$0")" && pwd)/maven-leve.sh"
case "$1" in mvn|*mvnw) maven_leve "$@"; set -- "$@" ${LEVE[@]+"${LEVE[@]}"} ;; esac
exec /usr/bin/perl "$(cd "$(dirname "$0")" && pwd)/fila.pl" "$TRAVA" "${MAX_SEG:-900}" "$@"
