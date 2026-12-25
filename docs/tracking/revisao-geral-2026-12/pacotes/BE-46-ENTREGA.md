# BE-46 · fechamento do NPC visível e ordem do resumo

`fix/be-npc-visivel` (wt-npc) em `d4926071`, sem push, árvore limpa. `fix/revisao-geral` juntada antes em `d5b249ab` (sem conflito).

| Commit | Item |
|---|---|
| `6a020e39` | 1 · pôr, trocar ou tirar o avatar do NPC avisa quem o vê, sem texto; galeria só o Mestre |
| `605261dc` | 4 · teste não grava JSON |
| `f8ed5943` | 2 · lista do Jogador busca os NPCs liberados de uma vez |
| `bfdc262e` | 3 · NPC escondido = ficha que não existe (404, mesma mensagem) |
| `f045e2bb` | 5 · listas da ficha em `ordemExibicao`, depois nome |
| `d4926071` | 6 · comentário de `daFicha` |

## Como ficou o item 3
Uma trava só (`NpcEscondidoConfig` + `NpcEscondido`), para toda rota `/api/v1/fichas/{id}/...`, inclusive as futuras. Roda depois do `@PreAuthorize` e da validação do corpo: antes deles, o escondido daria 404 onde a ficha inexistente dá 403 ou 400. Administrador passa direto; Mestre do jogo segue como antes; jogador liberado e participante vê como antes.

## Para saber
- **Ficha inexistente, para quem não é administrador, agora sai sempre "Ficha não encontrada: id"**, também nas sub-rotas que antes procuravam primeiro a imagem, o item etc. Foi o que deixou as duas respostas iguais.
- O teste do item 3 compara escondido e inexistente em todas as rotas, com jogador, estranho e Mestre de outro jogo, usando corpo vazio e sub-ids falsos. Nas rotas que validam o corpo, os dois lados param no 400; a recusa com corpo válido é coberta pela trava única, não rota a rota.
- **Não conferi a tela:** o aviso do avatar sai como `ficha/imagens`. Falta ver se a lista do Jogador recarrega com ele (FE-64).
- Itens, anotações, imagens e ajustes não têm `ordemExibicao` de configuração: ficaram como estavam.
- Cada rota de ficha ganhou 1 consulta (mais até 3 quando é NPC escondido).

## Ordem em PostgreSQL (banco próprio na porta 5497, já removido)
`FichaOrdemIntegrationTest`, 2 testes:
- antes da correção: a ordem cadastrada falha no PostgreSQL e no H2 (`["FOR","AGI",...]` onde se esperava a invertida);
- a troca de lugar ao regravar uma linha (o que o revisor viu) só apareceu no PostgreSQL com o uso de índice desligado na conexão (`enable_indexscan/bitmapscan/indexonlyscan=off`): no banco pequeno o índice único esconde a ordem física;
- sem os `ORDER BY`, índice desligado: 2 falhas; com eles: verde com e sem índice.

## Verificação
- Vermelho antes: itens 1, 2 e 3 (4 testes: `consultasDaLista`, `escondido`, `escondidoComoInexistente`, `avatarDoNpc`) e item 5. Itens 4 e 6 não têm teste.
- Execução única por `um-teste.sh`, incluindo `ForaDoJogoIntegrationTest`, `NpcVisivelIntegrationTest` e `VersaoDasRegrasTest`: **685 testes, 0 falhas, 0 erros, BUILD SUCCESS**. Suíte geral é sua.
- `jev-gate`: `DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao`
- `jev-decide gate`: `COMPLETE conf=0.85 scope_creep=0.45 security=0.37` — **abaixo de 0,90**. Os dois critérios mais fracos foram o do comentário (0,81) e "Mestre e administrador não mudam" (0,82; a ressalva é a da mensagem de ficha inexistente, acima). `jev-decide classify` no início deu `ESCALATE conf=0.31`; segui sem abrir outro agente. **Peça a revisão.**

## diff --stat (`d5b249ab..d4926071`)
```
 .../com/hydroom/rpg/fichacontrolador/config/NpcEscondidoConfig.java   |  62 +++++++++++++++
 .../com/hydroom/rpg/fichacontrolador/controller/FichaController.java  |   9 ++-
 .../rpg/fichacontrolador/repository/FichaAptidaoRepository.java       |   4 +-
 .../rpg/fichacontrolador/repository/FichaAtributoRepository.java      |   4 +-
 .../hydroom/rpg/fichacontrolador/repository/FichaBonusRepository.java |   2 +-
 .../rpg/fichacontrolador/repository/FichaProspeccaoRepository.java    |   2 +-
 .../com/hydroom/rpg/fichacontrolador/repository/FichaRepository.java  |   7 ++
 .../rpg/fichacontrolador/repository/FichaVantagemRepository.java      |   3 +-
 .../rpg/fichacontrolador/repository/FichaVidaMembroRepository.java    |   2 +-
 .../rpg/fichacontrolador/repository/FichaVisibilidadeRepository.java  |   8 ++
 .../com/hydroom/rpg/fichacontrolador/service/FichaImagemService.java  |  13 ++-
 .../rpg/fichacontrolador/service/FichaVisibilidadeService.java        |  25 +++---
 .../br/com/hydroom/rpg/fichacontrolador/service/NpcEscondido.java     |  59 ++++++++++++++
 .../fichacontrolador/service/configuracao/RecalculoFichasService.java |   6 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/eventos/Eventos.java  |  14 +++-
 .../rpg/fichacontrolador/controller/FichaOrdemIntegrationTest.java    | 137 ++++++++++++++++++++++++++++++++
 .../rpg/fichacontrolador/controller/NpcVisivelIntegrationTest.java    | 111 ++++++++++++++++++++++----
 .../rpg/fichacontrolador/service/eventos/LigacaoEventosTest.java      |  36 +++++++++
 18 files changed, 455 insertions(+), 49 deletions(-)
```
