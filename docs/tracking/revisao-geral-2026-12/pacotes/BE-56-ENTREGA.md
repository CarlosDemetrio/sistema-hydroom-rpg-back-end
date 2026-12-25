# BE-56 entregue (Builder BE - Sílaba)
Worktree wt-be-req, branch fix/be-custo (sobre 7a8b604c), sem push.

## Commits
- 66050585 feat(regras): modoCustoVantagem nas regras e no pacote de regras; troca trava as fichas
- d668031e feat(vantagem): POR_NIVEL cobra o preço de cada nível
- 3f7e9b2c feat(jogo): duplicar e exportar levam o modo

## Regras (JSON)
GET /api/v1/jogos/{id}/regras
```json
{"usaDanoPorMembro": true, "danoMembroAfetaVidaTotal": true,
 "partes": {"PESO_CARGA": true, "DURABILIDADE": true, "DANO_MEMBRO": true, "ESSENCIA": true, "AMEACA": true, "PROSPECCAO": true, "APTIDOES": true, "HABILIDADES": true, "CONDICOES": true},
 "modoCustoVantagem": "TOTAL"}
```
PUT (só muda o que veio): `{"modoCustoVantagem": "POR_NIVEL"}`. Valor desconhecido: 400.
GET /api/v1/jogos/{jogoId}/pacote-regras ganha no topo `"modoCustoVantagem"`.
Exportação: `regras.modoCustoVantagem`; sem o campo, a importação não mexe no modo.
Coluna `regras_jogo.modo_custo_vantagem`, nullable, nulo = TOTAL.

## Conferido
- Comprar: custoPago = f(1) nos dois modos. Subir em POR_NIVEL cobra f(n+1) e soma.
- Retirar devolve todo o custoPago (a soma dos níveis). Recomprar começa em f(1).
- Desvantagem igual nos dois modos; rascunho do jogador e NPC cobram por nível (NPC sem conferir saldo).
- Vantagem dada de graça (custoPago 0): em POR_NIVEL paga só o nível novo.
- Trava: a troca do modo trava as fichas em jogo (menos mortas e abandonadas); o modo é lido uma vez, depois da trava da ficha. Sem a trava o teste falha (conferido).

## DECIDIR (não mudei)
Voltar de POR_NIVEL para TOTAL pode DEVOLVER pontos na próxima subida. Ex.: fórmula "4", 3 níveis em POR_NIVEL (pagou 12), troca para TOTAL, sobe o 4º: cobra -8, custoPago vira 4, e a lista mostra custo -8. É a conta de TOTAL de sempre (o pacote manda não mudar), mas contraria "trocar o modo não recalcula o que foi comprado". Sugestão: em TOTAL nunca cobrar menos que 0; isso também tira a devolução de hoje quando o Mestre barateia a fórmula.

## Para o FE-76
- core/calculo/calculo-ficha.ts custoProximoNivel, em POR_NIVEL, faz soma(1..n+1) - custoPago. Tem de ser f(n+1). Difere quando a vantagem foi dada de graça ou comprada em TOTAL.
- casos-calculo.json ganhou 6 casos do tipo novo "custoProximoNivel". O calculo-ficha.casos.spec.ts da tela VAI FALHAR ("tipo de caso desconhecido") assim que este arquivo estiver no repo do back ao lado, até o FE-76 registrar o tipo (custoProximoNivel(entrada)) e corrigir a conta.

## diff --stat
 .../controller/FichaController.java                |  13 +-
 .../controller/PacoteRegrasController.java         |   3 +-
 .../dto/request/AtualizarRegrasJogoRequest.java    |   8 +-
 .../dto/response/ConfigExportResponse.java         |  12 +-
 .../dto/response/PacoteRegrasResponse.java         |   4 +-
 .../dto/response/RegrasJogoResponse.java           |   4 +-
 .../rpg/fichacontrolador/model/RegrasJogo.java     |   6 +
 .../model/enums/ModoCustoVantagem.java             |  11 +
 .../service/ConfigExportImportService.java         |   6 +-
 .../service/FichaVantagemService.java              |  43 ++--
 .../service/FormulaEvaluatorService.java           |  10 +
 .../service/JogoDuplicacaoService.java             |   1 +
 .../service/PacoteRegrasService.java               |   8 +-
 .../rpg/fichacontrolador/service/PartesDoJogo.java |   6 +-
 .../service/PartesDoJogoService.java               |   5 +-
 .../service/RegrasJogoService.java                 |  33 ++-
 .../controller/CustoDeVantagemIntegrationTest.java | 234 +++++++++++++++++++++
 .../fichacontrolador/service/CasosCalculoTest.java |   3 +
 .../service/CustoDeVantagemConcorrenciaTest.java   | 124 +++++++++++
 .../FichaVantagemServiceIntegrationTest.java       |   2 +-
 src/test/resources/calculos/casos-calculo.json     |   6 +
 21 files changed, 507 insertions(+), 35 deletions(-)

## Checks
um-teste.sh ./mvnw -B test, 19 classes: 245 testes, 0 falhas, BUILD SUCCESS (CustoDeVantagem*, CasosCalculo, PartesDoJogo, ExcessoDePeso, RecalculoEmMassa, FichaCondicaoConcorrencia, RequisitoDeAtributo, RequisitoExcluidoENpc, XpEVantagemAcesso, FichaVantagemService, FichaTitulo, JogoDuplicacao, ConfigExportImport, PacoteRegras, VantagemListaConsultas, FichaDesvantagem, DoisMexendoJuntos, TotalCortadoEmZero).
Vermelho antes: 7 testes de API; o da trava, vermelho com a chamada comentada.
Foram 5 execuções, não 1: vermelha, erro de compilação num teste antigo, ajustes nos meus testes, final e prova da trava.
Só o estado final foi testado, não cada commit. A subida da versão das regras no commit não tem teste novo.
jev: gate COMPLETE 0,99 (scope_creep 0,33, security 0,10)
# BE-56b entregue (Builder BE - Sílaba)
Branch fix/be-custo, sem push. Commit: 5f2eae55 fix(vantagem): em TOTAL, subir nunca devolve pontos

Em TOTAL a subida cobra max(0, f(n+1) - custoPago): custoPago fica, a lista mostra 0, retirar devolve o que foi pago.
Vale para a troca de POR_NIVEL para TOTAL e para fórmula barateada. Muda o que havia antes para a barateada (não devolve mais na subida), conforme a decisão.

## diff --stat
 .../model/enums/ModoCustoVantagem.java               |  2 +-
 .../service/FormulaEvaluatorService.java             |  3 ++-
 .../controller/CustoDeVantagemIntegrationTest.java   | 20 ++++++++++++++++++++
 src/test/resources/calculos/casos-calculo.json       |  2 ++
 4 files changed, 25 insertions(+), 2 deletions(-)

## Checks
um-teste.sh ./mvnw -B test -Dtest=CustoDeVantagemIntegrationTest,CustoDeVantagemConcorrenciaTest,CasosCalculoTest
-> 71 testes, 0 falhas, BUILD SUCCESS. Vermelho antes: 3 falhas (1 de API, 2 casos).
Duas execuções (vermelha e final). FichaVantagemServiceIntegrationTest não rodou de novo (fora do pedido).
jev: COMPLETE conf=0.8 scope_creep=0.36 security=0.24

## Para o FE-76
2 casos novos (tipo custoProximoNivel, TOTAL, esperado 0): core/calculo/calculo-ficha.ts custoProximoNivel também precisa de Math.max(0, ...) em TOTAL, só para quem já tem a vantagem. O alerta anterior segue: o spec de casos da tela falha até registrar o tipo.
