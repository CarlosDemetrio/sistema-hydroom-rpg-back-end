# retros · FE-64 (NPC visível sem números liberados) · pronto

Worktree wt-npc-fe, branch fix/fe-npc-visivel, sem push. Publicar só junto com o servidor (fix/be-npc-visivel 98222229).

## Commits
- f59b901 feat(npc): o Jogador vê só nome e imagem do NPC não liberado
- 6fb9f47 perf(ficha): releitura da ficha já aberta pede ficha e resumo juntos

 src/app/core/models/ficha.model.ts                 | 13 ++++++-
 .../business/ficha-business.service.spec.ts        | 43 +++++++++++++++++++++-
 .../services/business/ficha-business.service.ts    | 27 +++++++++-----
 .../ficha-travada/ficha-travada.component.spec.ts  | 31 ++++++++++++++++
 .../ficha-travada/ficha-travada.component.ts       | 36 ++++++++++++++++++
 .../ficha-detail/ficha-detail.component.spec.ts    | 29 +++++++++++++++
 .../pages/ficha-detail/ficha-detail.component.ts   | 32 +++++++++++++---
 .../fichas-list/fichas-list.component.spec.ts      | 29 +++++++++++++++
 .../pages/fichas-list/fichas-list.component.ts     | 10 +++--
 .../mestre/pages/npcs/npcs.component.spec.ts       | 14 +++++++
 .../features/mestre/pages/npcs/npcs.component.ts   | 14 ++++++-
 .../shared/components/tema/emblema.component.ts    |  7 ++--
 src/app/shared/components/tema/tema.spec.ts        | 12 ++++++
 13 files changed, 271 insertions(+), 26 deletions(-)

## O que mudou
- Lista do Jogador e lista de NPCs do Mestre: miniatura com o app-emblema (o do cabeçalho da ficha); sem avatar, ou se a imagem falhar, a inicial.
- Link direto do travado: faixa com voltar, imagem, nome e "NPC"; "O Mestre ainda não liberou esta ficha" e "Voltar para as fichas".
- Para não pedir o resumo do travado: quando a ficha pode ser de NPC travado (ficha nunca aberta neste aparelho, ou NPC visto por quem não é Mestre), a ficha vai primeiro e o resumo depois. Uma ida a mais na primeira abertura por link direto, inclusive do Mestre e do dono.

## Checks
- Vermelho antes: 8 falhas nos testes novos; a correção da releitura, 1 falha.
- Specs mexidos, uma execução na fila (um-teste.sh): 28 arquivos, 546/546 (lista não vazia; o filtro "ficha-detail" pega a pasta toda).
- tsc -p tsconfig.app.json: ok. ng build: ok. O tsconfig.spec.json já tem erros em outros specs; lint e suíte geral não rodados.
- Navegador a 390, claro e escuro, Jogador e Mestre, sem rolagem lateral: retros-prints/ (12 imagens). Não olhei 1440 (a tabela de NPCs do computador só tem teste).
- Rede no link travado: só GET /fichas/{id} e a miniatura (mais usuário, jogos, avisos e regras do jogo). Sem resumo, atributos ou aparência.
- Com a tela aberta: liberar mostra o resumo e retirar volta ao travado, sem erro nem aviso solto.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,75 a 0,83).
- jev-decide gate: COMPLETE conf=0.96 scope_creep=0.27 security=0.77 (perto de 0,80: é a regra do que o Jogador vê; vale a revisão).
- O jev-decide classify do início não foi rodado.

## Sugestões (não feitas)
- Na lista, o card do NPC travado continua sem abrir ao toque, como antes; agora o link direto funciona e ele poderia abrir.
- "Crie seu primeiro personagem" aparece acima dos NPCs quando o Jogador não tem ficha (já era assim).

Ambiente meu (retros-pg, portas 8133, 8134, 4233, 9233) derrubado.
