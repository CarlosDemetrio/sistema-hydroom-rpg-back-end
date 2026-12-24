# BE-20A entregue · aparência e origem no servidor (Espelho, 24/12 20:26)

Branch `fix/be-aparencia`, HEAD `06b856dc`, sem push. **Não integrar sem o FE-33** (sem a tela, personagem não conclui).

## Commits
- 288e5a2f feat(racas): faixas de altura, idade e peso e cores possíveis por raça
- a64a8a48 feat(fichas): aparência e origem do personagem, exigidas para concluir
- 3de5688e feat(jogos): duplicar e exportar levam a aparência da raça
- 3e5c600b feat(jogos): jogo novo traz faixas e cores nas seis raças
- 99db6dd4 fix(jogos): arquivo sem aparência não apaga a da raça restaurada

`fix/revisao-geral` (BE-33 e BE-34 incluídos) entrou por merge, sem conflito.

## diff --stat contra fix/revisao-geral
```
 .../rpg/fichacontrolador/config/defaults/DefaultRacasProvider.java    |  54 ++++-
 .../rpg/fichacontrolador/controller/FichaAparenciaController.java     |  38 +++
 .../rpg/fichacontrolador/controller/configuracao/RacaController.java  |   9 +
 .../com/hydroom/rpg/fichacontrolador/dto/defaults/RacaConfigDTO.java  |  23 ++
 .../hydroom/rpg/fichacontrolador/dto/request/AparenciaRequest.java    |  35 +++
 .../dto/request/configuracao/RacaAparenciaRequest.java                |  17 ++
 .../hydroom/rpg/fichacontrolador/dto/response/AparenciaResponse.java  |  19 ++
 .../rpg/fichacontrolador/dto/response/ConfigExportResponse.java       |  16 +-
 .../rpg/fichacontrolador/dto/response/configuracao/RacaResponse.java  |  12 +-
 .../rpg/fichacontrolador/exception/CampoForaDaRegraException.java     |  11 +
 .../rpg/fichacontrolador/exception/GlobalExceptionHandler.java        |  15 ++
 .../hydroom/rpg/fichacontrolador/mapper/configuracao/RacaMapper.java  |  18 ++
 .../com/hydroom/rpg/fichacontrolador/model/FichaDescricaoFisica.java  |   8 +
 .../com/hydroom/rpg/fichacontrolador/model/ListaTextoConverter.java   |  22 ++
 src/main/java/br/com/hydroom/rpg/fichacontrolador/model/Raca.java     |  38 +++
 .../com/hydroom/rpg/fichacontrolador/service/AvaliadorAparencia.java  |  79 ++++++
 .../rpg/fichacontrolador/service/ConfigExportImportService.java       |  34 ++-
 .../hydroom/rpg/fichacontrolador/service/FichaAparenciaService.java   | 195 +++++++++++++++
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaService.java     |  14 +-
 .../hydroom/rpg/fichacontrolador/service/FichaValidationService.java  |  29 ++-
 .../rpg/fichacontrolador/service/GameConfigInitializerService.java    |   9 +
 .../hydroom/rpg/fichacontrolador/service/JogoDuplicacaoService.java   |  10 +
 .../service/configuracao/RacaConfiguracaoService.java                 |  76 ++++++
 .../rpg/fichacontrolador/controller/Bloco3IntegrationTest.java        |   1 +
 .../hydroom/rpg/fichacontrolador/controller/ContratoMvcTestBase.java  |   9 +
 .../controller/FichaRevisaoContratoIntegrationTest.java               |   1 +
 .../rpg/fichacontrolador/controller/ForaDoJogoIntegrationTest.java    |   1 +
 .../rpg/fichacontrolador/controller/Revisao3aIntegrationTest.java     |   1 +
 .../fichacontrolador/controller/TrocaEmRascunhoIntegrationTest.java   |   2 +
 .../rpg/fichacontrolador/service/FichaAparenciaIntegrationTest.java   | 413 ++++++++++++++++++++++++++++++++
 .../rpg/fichacontrolador/service/FichaServiceIntegrationTest.java     |  17 ++
 .../fichacontrolador/service/FichaVantagemServiceIntegrationTest.java |  10 +
 .../rpg/fichacontrolador/service/PartesDoJogoIntegrationTest.java     |   2 +
 .../service/configuracao/RacaConfiguracaoServiceIntegrationTest.java  |  61 +++++
 .../rpg/fichacontrolador/service/eventos/LigacaoEventosTest.java      |   5 +
 .../rpg/fichacontrolador/service/eventos/VersaoDasRegrasTest.java     |   2 +
 36 files changed, 1290 insertions(+), 16 deletions(-)
```

## Testes
- Depois do merge do BE-33/34: 23 classes, 307 testes, 0 falhas (lista: Bloco3IntegrationTest,FichaAparenciaIntegrationTest,FichaRevisaoContratoIntegrationTest,FichaServiceIntegrationTest,FichaVantagemServiceIntegrationTest,ForaDoJogoIntegrationTest,LigacaoEventosTest,PartesDoJogoIntegrationTest,RacaConfiguracaoServiceIntegrationTest,Revisao3aIntegrationTest,TrocaEmRascunhoIntegrationTest,ContaPendenteIntegrationTest,ConfiguracaoSoDoJogoIntegrationTest,ConfigExportImportServiceIntegrationTest,JogoDuplicacaoServiceIntegrationTest,FichaDuplicacaoIntegrationTest,VersaoDasRegrasTest,JogoPadraoCompletoIntegrationTest,FichaContratoIntegrationTest,CitadoEDoMesmoJogoIntegrationTest,RacaSubResourcesIntegrationTest,RacaPontosConfigServiceIntegrationTest,FichaPreviewServiceSecurityTest).
- Depois da última correção (só a importação): FichaAparencia + ConfigExportImport verdes; a suíte inteira não rodei.
- PostgreSQL (cópia de banco povoado, 16 jogos / 98 raças): as 11 colunas novas entraram, 0 ERROR no log, raças antigas seguem sem faixa, jogo novo com acentos corretos. Banco temporário derrubado; portas 8493/8494 minhas, encerradas.

## Diferenças do pacote (decidir)
1. **Concluir incompleto responde 400, não 422.** O pacote dizia que o mapa de erros já era 422; o código devolve 400 e mantive o contrato. 422 com chaves ficou só nas rotas novas (PUT de aparência da ficha fora do rascunho e da raça). O FE-33 fala em "422 com chaves aparencia.*" no concluir: a tela precisa olhar o 400. Se quiser 422, é uma troca pequena.
2. A mensagem geral do concluir continua "Ficha incompleta: campos obrigatórios ausentes" mesmo quando o problema é só valor fora da raça (o detalhe vem por campo).
3. Cores da raça repetidas ou vazias são descartadas, não recusadas. Peso aceita até 2 casas.
4. Importação não valida faixas nem cores vindas de arquivo editado à mão (sugestão).

## Gate
- jev-gate: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao (antes da última correção).
- jev-decide gate: **COMPLETE conf=0,87** (scope_creep 0,27, security 0,46), abaixo do 0,90 do papel. Primeira passada deu 0,69. Recomendo a revisão Opus, com foco no acesso em FichaAparenciaService.

## JSON · GET /api/v1/fichas/{id}/aparencia
```json
{"altura":190,"peso":30.5,"idade":30,"olhos":"Azul-Celeste","cabelo":"preto","pele":null,"origem":"Montanhas do Norte","foraDaRacaLiberado":false,"foraDaRaca":[{"campo":"altura","mensagem":"Altura 1,90 m fora da faixa de Ikarúz: de 1,00 a 1,40 m"},{"campo":"cabelo","mensagem":"Cabelo \"preto\" não existe em Ikarúz. Opções: branco, prateado, loiro, azul-acinzentado"}]}
```

## JSON · GET /api/v1/configuracoes/racas/{id} (descrição e bônus omitidos)
```json
{"id":107,"jogoId":18,"nome":"Ikarúz","ordemExibicao":3,"alturaMin":100,"alturaMax":140,"idadeMin":18,"idadeMax":150,"pesoMin":25.0,"pesoMax":50.0,"coresOlhos":["azul-celeste","prateados","dourados","violeta"],"coresCabelo":["branco","prateado","loiro","azul-acinzentado"],"coresPele":["pálida","clara","dourada","azulada"]}
```
