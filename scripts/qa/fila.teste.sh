#!/usr/bin/env bash
# Prova da fila (fila.pl) numa trava so dela, com "sleep" no lugar dos testes: nao ocupa a fila de verdade.
# Cada cenario tem a sua trava, por isso correm juntos. Uso: scripts/qa/fila.teste.sh   (uns 6 s)
cd "$(dirname "$0")" || exit 1
T=$(mktemp -d)
cenario() { D="$T/$1"; mkdir "$D"; export FILA_TRAVA="$D/trava"; R="$D/registro"; falhas=0; "$1" >"$D/saida" 2>/dev/null
  confere "nada sobrou na fila ($1)" 0 "$(ls "$FILA_TRAVA.fila" | grep -vc historico)" >>"$D/saida"; echo $falhas >"$D/falhas"; }
confere() { if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "ERRO $1: esperado [$2], veio [$3]"; falhas=1; fi; }
trabalho() { echo "perl -e \"open F,'>>','$R'; syswrite F,'+$1 '; select undef,undef,undef,$2; syswrite F,'-$1 '\""; }
novo()   { ./um-teste.sh bash -c "$(trabalho "$1" "$2")" x "$3" 2>>"$D/avisos" & sleep 0.15; }
antigo() { /usr/bin/lockf -k "$FILA_TRAVA" bash -c "$(trabalho "$1" "$2")" & sleep 0.15; }
CURTO=a.spec.ts; LONGO=suite
ordem() { tr ' ' '\n' <"$R" | grep '^+' | tr -d '+\n'; }
juntos() { tr ' ' '\n' <"$R" | awk '/^\+/{n++; if(n>m)m=n} /^-/{n--} END{print m+0}'; }

chegada() {
  novo A 2 $CURTO; novo B 0.2 $CURTO; novo C 0.2 $CURTO; novo D 0.2 $CURTO; novo E 0.2 $CURTO
  VISTA=$(./um-teste.sh --fila); wait
  confere "curtos saem na ordem de chegada" ABCDE "$(ordem)"
  confere "um por vez" 1 "$(juntos)"
  confere "--fila mostra quem espera" 4 "$(grep -c '^[0-9]*\. curto' <<<"$VISTA")"
}
curto_antes() {
  novo A 2 $CURTO; novo L 0.2 $LONGO; novo M 0.2 $LONGO; novo B 0.2 $CURTO; novo C 0.2 $CURTO; wait
  confere "curto passa na frente do longo" ABCLM "$(ordem)"
}
limite_do_longo() {
  export FILA_ATRASO_LONGO=0.2; novo A 2 $CURTO; novo L 0.2 $LONGO; sleep 0.3; novo B 0.2 $CURTO; wait
  confere "longo que ja esperou o limite nao e mais ultrapassado" ALB "$(ordem)"
}
copia_antiga() {
  antigo A 1.5; novo B 0.3 $CURTO; antigo C 0.3; novo D 0.3 $CURTO; antigo E 0.3; wait
  confere "copia antiga e nova nunca rodam juntas" 1 "$(juntos)"
  confere "com copia antiga no meio, todos rodam" 5 "$(ordem | wc -c | tr -d ' ')"
}
morto() {
  novo A 1.5 $CURTO; novo B 0.2 $CURTO; MORTO=$!; novo C 0.2 $CURTO; kill -9 $MORTO; wait 2>/dev/null
  confere "quem morreu esperando sai da fila" AC "$(ordem)"
}
interrompido() {
  novo A 5 $CURTO; sleep 0.3; kill -TERM $!; wait; novo B 0.1 $CURTO; wait
  confere "interromper encerra o trabalho e solta a vez" "+A +B -B " "$(cat "$R")"
}
codigos() {
  ./um-teste.sh sh -c 'exit 7' 2>/dev/null; confere "devolve o codigo do comando" 7 $?
  MAX_SEG=1 ./um-teste.sh sleep 9 2>/dev/null; confere "limite de tempo continua" 124 $?
}

TODOS="chegada curto_antes limite_do_longo copia_antiga morto interrompido codigos"
for c in $TODOS; do cenario "$c" & done; wait
for c in $TODOS; do cat "$T/$c/saida"; done
ruins=$(cat "$T"/*/falhas | grep -vc "^0$"); rm -r "$T"; [ "$ruins" = 0 ]
