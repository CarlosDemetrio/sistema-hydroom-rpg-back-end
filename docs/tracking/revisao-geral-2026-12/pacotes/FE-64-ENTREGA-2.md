# Lamparina · ajuste do FE-64 (NPC liberado abre sem a ida a mais) — pronto

Worktree wt-npc-fe, branch fix/fe-npc-visivel, sem push.

## Commit
52d573e perf(npc): o NPC liberado abre pedindo ficha e resumo juntos

 fichas-api.service.ts                 |  4 +-
 ficha-business.service.spec.ts        | 61 +++++++++++++++++++---
 ficha-business.service.ts             | 47 +++++++++++++----
 skip-error.token.ts                   |  3 ++
 ficha-detail.component.ts             |  2 +-   (só comentário)
 error.interceptor.spec.ts             | 12 ++++-
 error.interceptor.ts                  |  4 +-
 7 files changed, 110 insertions(+), 23 deletions(-)

## O que mudou
- NPC já listado como liberado: ficha e resumo saem juntos.
- Retirado entre a lista e o clique: o 403 do resumo é tolerado só se a ficha voltar travada (e o resumo fica vazio, mesmo que tenha chegado antes da retirada). Com a ficha liberada, ou outra falha, o erro segue.
- Para não aparecer o aviso de permissão: marca nova SEM_AVISO_DE_RECUSA, que cala só o 403 desse pedido; 500 e sem conexão continuam avisando. O parecer não pedia essa marca.
- A mesma tolerância vale para a ficha reaberta por link direto (sem lista), que já pedia os dois juntos.
- NPC travado conhecido e ficha nunca vista: como antes, ficha primeiro.

## Teste antigo trocado
"NPC já listado como liberado e travado depois: a ficha vai primeiro" descrevia o comportamento que o parecer manda mudar; virou o caso "retirado no meio". Consequência: nesse caso o resumo passa a ser pedido e recusado (403); nenhum número chega à tela.

## Checks
- Vermelho antes: 4 falhas.
- Uma execução pela fila: 6 arquivos, 195/195 (ficha-business, fichas-api, error.interceptor, ficha-detail.component, fichas-list, ficha-travada).
- tsc -p tsconfig.app.json: ok. ng build: ok. Lint e suíte geral não rodados.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,66 a 0,75).
- jev-decide gate: a 1ª, com resumo curto, deu RETRY conf=0.6 security=0.80; a 2ª, com o resumo completo e o mesmo código, COMPLETE conf=1 scope_creep=0.20 security=0.69. Como a 1ª bateu no limite de segurança, vale olhar isso na revisão.

## Navegador a 390 (servidor fix/be-npc-visivel, cada resposta atrasada 800 ms)
- Liberado, clique na lista: ficha 240 ms, resumo 242 ms; respostas 1128 e 1200 ms. Sem aviso.
- Retirado no meio (avisos ao vivo bloqueados, para a lista ficar velha): ficha e resumo 139/140 ms; resumo 403; tela "O Mestre ainda não liberou esta ficha", 0 avisos, sem "sem acesso".
  Há um 2º GET da ficha logo após o 403: é a conferência de acesso que já existia (FE-57).
- Sem rolagem lateral. Prints em entregas/lamparina-prints/. Só o tema escuro.

Ambiente meu (lamparina-pg 5671, portas 8171, 8172, 4271) derrubado; dist/ apagado.
