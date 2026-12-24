# Cancela · BE-25 pronto (quem saiu do jogo não lê nem grava a ficha)

Branch fix/be-acesso-ficha, worktree limpa, sem push.

## Hashes
- fd64ee5 fix(fichas): quem saiu do jogo não lê nem grava mais a ficha
- 8f83e66 merge da fix/revisao-geral em bd3dadc (be4fc7a incluído)
A fix/revisao-geral já está em eecc306; o merge com essa ponta sai sem conflito (git merge-tree).

## diff --stat (bd3dadc..8f83e66)
 .../rpg/fichacontrolador/service/AnotacaoPastaService.java      |   2 +
 .../rpg/fichacontrolador/service/AuthorizationService.java      |  24 +-
 .../rpg/fichacontrolador/service/FichaAnotacaoService.java      |   5 +
 .../rpg/fichacontrolador/service/FichaImagemService.java        |   2 +
 .../hydroom/rpg/fichacontrolador/service/FichaItemService.java  |   4 +
 .../rpg/fichacontrolador/service/FichaPreviewService.java       |   2 +
 .../rpg/fichacontrolador/service/FichaResumoService.java        |   3 +
 .../com/hydroom/rpg/fichacontrolador/service/FichaService.java  |  12 +
 .../rpg/fichacontrolador/service/FichaVantagemService.java      |  23 +-
 .../hydroom/rpg/fichacontrolador/service/FichaVidaService.java  |   4 +
 .../hydroom/rpg/fichacontrolador/service/ProspeccaoService.java |   5 +
 .../fichacontrolador/controller/ForaDoJogoIntegrationTest.java  | 401 ++++++++++++++++++++++++++++
 .../rpg/fichacontrolador/service/AuthorizationServiceTest.java  |  41 +++
 .../fichacontrolador/service/FichaOrigensIntegrationTest.java   |   2 +
 14 files changed, 519 insertions(+), 11 deletions(-)

## Como ficou
- Regra só em AuthorizationService (participaDoJogo / exigirParticipacao): APROVADO, Mestre do jogo ou admin. isDonoDaFicha usa a mesma.
- Recusas antigas mantêm a mensagem; a nova vem depois delas. NPC revelado também exige participar. Listas voltam vazias, uma checagem por lista.
- FichaResumoService: o git uniu sem conflito textual; os três saldos seguem sem Math.max.
- atualizar, completar e atualizarAtributos: a participação é conferida antes de dívida, limitador e saldo.

## Testes
35 classes afetadas, uma por comando pela fila, todas exit 0 depois do merge. Teste novo ForaDoJogoIntegrationTest (12); sem a correção falhava em 11.
Saídas: /private/tmp/claude-501/s/618523892385/scratchpad/be25-testes.log
Vermelho antes da correção: /private/tmp/claude-501/s/618523892385/scratchpad/be25-vermelho.log
Preparo ajustado (só preparo): FichaOrigensIntegrationTest, AuthorizationServiceTest (+3 casos).

## Veredito
jev-gate --base bd3dadc: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao
Início: jev-decide classify = ESCALATE (0,83), por isso a implementação foi feita no opus-escalation; conferi o diff de produção e rodei o gate de novo.

## Para o revisor
1. Em comprar e concederInsolitus a checagem de acesso passou para antes do "já possui" (409). Quem não é dono agora recebe 403 nesse caso.
2. POST /jogos/{id}/fichas já recusava não aprovado, com outra mensagem; não mexi.

## Sugestão (não feita, decisão do dono)
JogoService.listarMeus ainda mostra o jogo a banido, rejeitado ou pendente e conta as fichas em meusPersonagens.
