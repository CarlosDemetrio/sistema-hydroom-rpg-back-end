Comporta (BE-24A) · ENTREGA FINAL

Commits em fix/be-partes (sem push, árvore limpa):
08d5ee1 A: partes do jogo que o Mestre liga e desliga
7b59afe B: o servidor respeita as partes desligadas
7444bf0 C: as partes vão na cópia do jogo (exportar, importar, duplicar)
b845c0b contrato do GET /resumo exige $.origens.vida.origens

jev-gate: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao (10 critérios, 0,79 a 0,96)
jev-decide gate: COMPLETE conf=0.96 scope_creep=0.4 security=0.29

Para saber na revisão:
- O arquivo exportado sempre leva `regras`, mesmo com tudo ligado. Importar esse arquivo num jogo com partes desligadas religa essas partes; só o arquivo antigo, sem o campo, não mexe.
- ConfigImportRequest ganhou um construtor sem `regras`, para os chamadores atuais não mudarem.
- efeito de HABILIDADES devolve a contagem de habilidades no campo `personagens`.
- Para o front: no resumo, essenciaAtual, essenciaTotal e ameacaTotal agora podem vir null.
- Único teste antigo alterado: o any() a mais no stub de concorrência (opção 1).

JSON (app real na porta 8124, sobre cópia do banco povoado de QA; jogo 1, ficha 8):
GET /api/v1/jogos/1/regras
{"usaDanoPorMembro":true,"danoMembroAfetaVidaTotal":true,"partes":{"PESO_CARGA":true,"DURABILIDADE":true,"DANO_MEMBRO":true,"ESSENCIA":true,"AMEACA":true,"PROSPECCAO":true,"APTIDOES":true,"HABILIDADES":true}}
GET /api/v1/jogos/1/regras/efeito?parte=ESSENCIA
{"parte":"ESSENCIA","personagens":4,"mensagem":"4 personagens usam. A essência some da ficha e da Sessão."}
GET /api/v1/fichas/8/estado-combate, essência desligada (membros abreviados, 7 no total)
{"vidaAtual":25,"vidaTotal":25,"essenciaAtual":null,"essenciaTotal":null,"membros":[{"membroCorpoConfigId":1,"nome":"Cabeça","vida":18,"danoRecebido":0,"vidaRestante":18,"perdido":false}, ...],"podeEditar":true,"restauracaoId":null}
Ação ESSENCIA com ela desligada: 200, motivo "A essência está desligada neste jogo.". Religada, voltou 13/13.
Meu banco (be24a) foi apagado e o app derrubado.

Testes (um por comando, um-teste.sh):
FichaCalculationServiceTest rc=0 Tests run: 17, Failures: 0, Errors: 0
FichaCalculationServiceBugsIntegrationTest rc=0 Tests run: 7, Failures: 0, Errors: 0
FichaPreviewServiceIntegrationTest rc=0 Tests run: 1, Failures: 0, Errors: 0
FichaPreviewServiceSecurityTest rc=0 Tests run: 5, Failures: 0, Errors: 0
FichaVidaServiceIntegrationTest rc=0 Tests run: 25, Failures: 0, Errors: 0
FichaVidaServiceResetIntegrationTest rc=0 Tests run: 6, Failures: 0, Errors: 0
FichaAcoesSessaoIntegrationTest rc=0 Tests run: 38, Failures: 0, Errors: 0
FichaAcoesSessaoControllerTest rc=0 Tests run: 5, Failures: 0, Errors: 0
FichaItemServiceIntegrationTest rc=0 Tests run: 20, Failures: 0, Errors: 0
ProspeccaoServiceIntegrationTest rc=0 Tests run: 12, Failures: 0, Errors: 0
FichaServiceIntegrationTest rc=0 Tests run: 72, Failures: 0, Errors: 0
FichaVantagemServiceIntegrationTest rc=0 Tests run: 39, Failures: 0, Errors: 0
FichaResumoServiceIntegrationTest rc=0 Tests run: 6, Failures: 0, Errors: 0
FichaOrigensIntegrationTest rc=0 Tests run: 9, Failures: 0, Errors: 0
FichaEssenciaResumoIntegrationTest rc=0 Tests run: 5, Failures: 0, Errors: 0
FichaCalculationItemEfeitoIntegrationTest rc=0 Tests run: 11, Failures: 0, Errors: 0
FichaAcoesSessaoConcorrenciaTest rc=0 Tests run: 6, Failures: 0, Errors: 0 (apos any() a mais no stub)
ConfigExportImportServiceIntegrationTest rc=0 Tests run: 19, Failures: 0, Errors: 0
JogoDuplicacaoServiceIntegrationTest rc=0 Tests run: 6, Failures: 0, Errors: 0
RegrasJogoControllerTest rc=0 Tests run: 6, Failures: 0, Errors: 0
PartesDoJogoIntegrationTest rc=0 Tests run: 14, Failures: 0, Errors: 0
FichaContratoIntegrationTest rc=0 Tests run: 3, Failures: 0, Errors: 0

diff --stat 08d5ee1~1..HEAD:
 .../hydroom/rpg/fichacontrolador/controller/FichaItemController.java  |  44 ++-
 .../hydroom/rpg/fichacontrolador/controller/RegrasJogoController.java |  47 +++
 .../rpg/fichacontrolador/dto/request/AtualizarRegrasJogoRequest.java  |   9 +
 .../dto/request/configuracao/ConfigImportRequest.java                 |  30 +-
 .../rpg/fichacontrolador/dto/response/ConfigExportResponse.java       |   9 +-
 .../rpg/fichacontrolador/dto/response/EfeitoParteResponse.java        |   7 +
 .../rpg/fichacontrolador/dto/response/FichaEstadoCombateResponse.java |   5 +-
 .../rpg/fichacontrolador/dto/response/FichaResumoResponse.java        |   7 +-
 .../rpg/fichacontrolador/dto/response/OrigensFichaResponse.java       |   2 +-
 .../hydroom/rpg/fichacontrolador/dto/response/RegrasJogoResponse.java |  10 +
 .../hydroom/rpg/fichacontrolador/model/ConjuntoDeNomesConverter.java  |  30 ++
 .../java/br/com/hydroom/rpg/fichacontrolador/model/RegrasJogo.java    |  38 +++
 .../br/com/hydroom/rpg/fichacontrolador/model/enums/ParteDoJogo.java  |  20 ++
 .../hydroom/rpg/fichacontrolador/repository/RegrasJogoRepository.java |  11 +
 .../rpg/fichacontrolador/service/ConfigExportImportService.java       |  31 +-
 .../hydroom/rpg/fichacontrolador/service/FichaCalculationService.java |  33 ++-
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaItemService.java |   7 +-
 .../com/hydroom/rpg/fichacontrolador/service/FichaPreviewService.java |  31 +-
 .../com/hydroom/rpg/fichacontrolador/service/FichaResumoService.java  |  13 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaService.java     |  13 +-
 .../hydroom/rpg/fichacontrolador/service/FichaVantagemService.java    |  18 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaVidaService.java |  50 +++-
 .../hydroom/rpg/fichacontrolador/service/JogoDuplicacaoService.java   |  12 +
 .../br/com/hydroom/rpg/fichacontrolador/service/PartesDoJogo.java     |  15 +
 .../com/hydroom/rpg/fichacontrolador/service/PartesDoJogoService.java |  47 +++
 .../com/hydroom/rpg/fichacontrolador/service/ProspeccaoService.java   |  15 +
 .../com/hydroom/rpg/fichacontrolador/service/RegrasJogoService.java   | 153 ++++++++++
 .../com/hydroom/rpg/fichacontrolador/service/RegrasSessaoService.java |   9 +-
 .../rpg/fichacontrolador/controller/FichaContratoIntegrationTest.java |   3 +
 .../rpg/fichacontrolador/controller/RegrasJogoControllerTest.java     |  92 ++++++
 .../service/ConfigExportImportServiceIntegrationTest.java             |  41 +++
 .../fichacontrolador/service/FichaAcoesSessaoConcorrenciaTest.java    |   2 +-
 .../service/JogoDuplicacaoServiceIntegrationTest.java                 |  19 ++
 .../rpg/fichacontrolador/service/PartesDoJogoIntegrationTest.java     | 501 ++++++++++++++++++++++++++++++++
 34 files changed, 1316 insertions(+), 58 deletions(-)
