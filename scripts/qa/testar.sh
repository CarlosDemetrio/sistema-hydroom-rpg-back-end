#!/usr/bin/env bash
# Roda varios testes numa vez so da fila, com saida curta. Rode de dentro da worktree:
#   scripts/qa/testar.sh FichaServiceTest AuthServiceTest            classes do servidor (com as @Nested)
#   scripts/qa/testar.sh src/app/a.spec.ts src/app/b.spec.ts         telas
# Se os mesmos testes ja passaram com o codigo exatamente igual, mostra aquele resultado e nao roda de novo.
# REPETIR=1 obriga a rodar. O registro completo fica no arquivo indicado na saida.
AQUI="$(cd "$(dirname "$0")" && pwd)"
GUARDA="${TMPDIR:-/tmp}/ficha-controlador-testados"; mkdir -p "$GUARDA"
AGORA=; [ "${1:-}" = --agora ] && { AGORA=1; shift; }
[ $# -gt 0 ] || { sed -n '2,6s/^# \{0,1\}//p' "$0" >&2; exit 2; }

TELAS=0; CLASSES=
for a in "$@"; do
  case "$a" in
    *.spec.ts) TELAS=$((TELAS + 1)); [ -f "$a" ] || { echo "testar.sh: nao achei $a" >&2; exit 2; } ;;
    *) a="${a##*/}"; a="${a%.java}"
       [ -n "$(find src/test/java -name "$a.java" 2>/dev/null)" ] || { echo "testar.sh: nao achei a classe $a em $PWD/src/test/java" >&2; exit 2; }
       CLASSES="$CLASSES,$a,$a\$*" ;;
  esac
done
[ "$TELAS" -gt 0 ] && [ -n "$CLASSES" ] && { echo "testar.sh: telas e servidor sao pastas diferentes; rode um de cada vez" >&2; exit 2; }

# Variavel de ambiente pode trocar o banco ou o modo do teste: se houver alguma, nunca reaproveita (olha so os nomes).
compgen -e | grep -qE '^(SPRING_|LOGGING_|APP_|JAVA_TOOL|MAVEN_|NODE_OPTIONS|VITEST|TZ$)' && REPETIR=1

# Impressao digital: tudo o que o git ve na pasta (gravado, alterado e novo) e o pedido.
marca() {
  { git rev-parse 'HEAD^{tree}'; git diff HEAD --binary; git ls-files -z --others --exclude-standard | xargs -0 shasum
    printf '%s\n' "$PWD" "$@"
  } 2>&1 | shasum | cut -d' ' -f1
}
M=$(marca "$@")
if [ -z "${REPETIR:-}" ] && [ -f "$GUARDA/$M" ]; then
  echo "ja passou com este mesmo codigo (REPETIR=1 para rodar de novo):"; cat "$GUARDA/$M"; exit 0
fi
[ -n "$AGORA" ] || exec "$AQUI/um-teste.sh" bash "$AQUI/testar.sh" --agora "$@"

LOG="$GUARDA/$(basename "$PWD")-$(date +%d-%H%M%S)-$$.log"
if [ "$TELAS" -gt 0 ]; then
  node_modules/.bin/vitest run "$@" >"$LOG" 2>&1; cod=$?
  RESUMO=$(perl -pe 's/\e\[[0-9;]*m//g' "$LOG" | grep -E '^ +(Test Files|Tests|Duration|Errors) ')
  ERROS=$(perl -pe 's/\e\[[0-9;]*m//g' "$LOG" | sed -n '/Failed \(Tests\|Suites\)/,$p' | head -60)
else
  source "$AQUI/maven-leve.sh"; maven_leve ./mvnw -o test -Dtest="${CLASSES#,}"
  ./mvnw -o test -Dtest="${CLASSES#,}" ${LEVE[@]+"${LEVE[@]}"} >"$LOG" 2>&1; cod=$?
  RESUMO=$(grep -aE 'Tests run:.*[0-9]$|Total time' "$LOG" | tail -2)
  ERROS=$(grep -aE '^\[ERROR\]' "$LOG" | head -40)
fi
RESUMO="$RESUMO
registro: $LOG"
echo "$RESUMO"
[ $cod = 0 ] || { echo "$ERROS"; exit $cod; }
# So guarda se ninguem mexeu no codigo enquanto o teste rodava.
[ "$(marca "$@")" = "$M" ] && echo "$RESUMO" >"$GUARDA/$M"
find "$GUARDA" -type f -mtime +2 -delete
exit 0
