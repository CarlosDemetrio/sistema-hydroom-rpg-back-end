#!/usr/bin/env bash
# Fila unica: so um processo de teste ou build por vez na maquina.
# Uso: scripts/qa/um-teste.sh ./mvnw -q test -Dtest=MinhaClasse
# Quem passar de MAX_SEG segundos (padrao 900) e encerrado, para nao prender a fila.
exec /usr/bin/lockf -k "${TMPDIR:-/tmp}/ficha-controlador-teste.lock" \
  /usr/bin/perl -e 'alarm shift; exec @ARGV or die "nao executou: $!\n"' "${MAX_SEG:-900}" "$@"
