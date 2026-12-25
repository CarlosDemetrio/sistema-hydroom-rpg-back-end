# BE-45 · a liberação do Mestre não cai por outro campo

`fix/be-liberacao` (na wt-kit) em `0d311bc4`, sobre `79b847b0`, sem push. Nenhuma outra branch trazida. `wt-npc` intocada.

- Regra para quem não é Mestre: a liberação fica se nenhum campo limitado mudou, ou se tudo o que mudou está dentro da raça e ainda há algum campo fora. Produção: só `FichaAparenciaService`.
- Testes: os quatro casos, no Humano, com o PUT do parecer (peso 80, idade 100, liberado true -> 200, `liberado: true`). Os dois do defeito vermelhos antes; recusa (422, nada gravado) e Mestre já passavam.
- Fila, só as duas classes de aparência: **27 testes, 0 falhas**.
- `jev-decide gate`: `COMPLETE conf=0.96 scope_creep=0.24 security=0.16`.
- Junção com `fix/revisao-geral`: simulada sem conflito.
- Sem mudança de JSON; a tela não muda.

No rascunho, valor novo fora da raça digitado pelo jogador continua entrando e derrubando a liberação, como antes (a exceção não cobre valor que o Mestre não viu).
