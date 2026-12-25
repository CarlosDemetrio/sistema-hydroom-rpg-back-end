# Estanho · BE-20C desvantagens no servidor

Worktree `/private/tmp/claude-501/s/713755736772/scratchpad/wt-be20c`, branch `fix/be-desvantagens`, sobre 631c4e6a. Sem push.

## Commits
```
cbb23a1d feat(desvantagem): novo tipo de vantagem e retirada dos CHECK que o barravam
a8a5a63e feat(regras): classe e vantagem aceitam valor negativo
8397f998 feat(desvantagem): cadastro com escolha do jogador e pontos devolvidos
e4398efd feat(desvantagem): pegar, subir e retirar na ficha, com os pontos no saldo
93d0e1f1 feat(desvantagem): exportar, importar e duplicar o jogo levam os campos novos
bdbcca74 feat(desvantagem): jogo novo nasce com cinco desvantagens

 .../config/ConstraintMigrationRunner.java          |  14 +
 .../config/defaults/DefaultVantagensProvider.java  |  45 ++-
 .../controller/FichaController.java                |   6 +-
 .../controller/PacoteRegrasController.java         |   3 +-
 .../dto/defaults/VantagemConfigDTO.java            |   2 +
 .../configuracao/ClasseAptidaoBonusRequest.java    |   4 +-
 .../request/configuracao/ClasseBonusRequest.java   |   4 +-
 .../configuracao/CreateVantagemRequest.java        |  13 +-
 .../configuracao/UpdateVantagemRequest.java        |   9 +-
 .../dto/response/ConfigExportResponse.java         |   4 +-
 .../dto/response/FichaVantagemResponse.java        |   3 +-
 .../response/configuracao/VantagemResponse.java    |   4 +-
 .../mapper/FichaVantagemMapper.java                |   1 +
 .../mapper/configuracao/VantagemConfigMapper.java  |   2 +
 .../fichacontrolador/model/ClasseAptidaoBonus.java |   4 +-
 .../rpg/fichacontrolador/model/FichaEssencia.java  |   1 -
 .../rpg/fichacontrolador/model/FichaVantagem.java  |   4 +
 .../rpg/fichacontrolador/model/VantagemConfig.java |   8 +
 .../fichacontrolador/model/enums/TipoVantagem.java |   4 +-
 .../repository/FichaVantagemRepository.java        |   7 +
 .../service/ConfigExportImportService.java         |   5 +-
 .../rpg/fichacontrolador/service/FichaService.java |   1 +
 .../service/FichaVantagemService.java              | 105 +++++-
 .../service/GameConfigInitializerService.java      |   2 +
 .../service/JogoDuplicacaoService.java             |   2 +
 .../service/PontosFichaService.java                |   6 +
 .../configuracao/ClasseConfiguracaoService.java    |   4 +
 .../configuracao/VantagemConfiguracaoService.java  |  31 ++
 .../config/DefaultGameConfigProviderImplTest.java  |  16 +-
 .../service/FichaDesvantagemIntegrationTest.java   | 387 +++++++++++++++++++++
 .../FichaVantagemServiceIntegrationTest.java       |   2 +-
 31 files changed, 657 insertions(+), 46 deletions(-)
```

## Verificação
- Rodada das classes relacionadas pela fila: 227 testes, 2 falhas (as duas no teste novo, cache do Hibernate no preparo). Corrigido o preparo; a classe nova passou.
- Depois: DoisMexendoJuntosTest, FichaServiceIntegrationTest e a nova, verdes. Relatórios acumulados das rodadas: 309 testes, 0 falhas.
- Após retirar o acréscimo (abaixo): FichaDesvantagem + FichaVantagemService, verdes.
- Suíte geral não rodada (é sua).
- **Não fiz teste vermelho antes:** escrevi o código e depois os testes.
- Jev: classify ESCALATE 0,76 (segui eu, sem subagente). Gate 1: COMPLETE 0,88, scope_creep 0,71. Gate 2, sem o acréscimo: **COMPLETE 0,89**, scope_creep 0,41, security 0,51. Abaixo de 0,90: revisei o diff de permissão e revogação, sem achado. Sugiro revisão OPUS.
- Contagens ajustadas: vantagens padrão 65→70, categorias 9→10, sigla de desvantagem começa com D, "custo acima de zero" passa a valer só para VANTAGEM.

## PostgreSQL (contêiner próprio, já removido)
Banco criado e povoado pelo jar da base (jogo com 65 vantagens, 1 ficha); o jar do branch subiu por cima.

pg_constraint antes:
```
classe_aptidao_bonus|classe_aptidao_bonus_bonus_check|CHECK ((bonus >= 0))
ficha_essencia|ficha_essencia_vantagens_check|CHECK ((vantagens >= 0))
vantagem_config|vantagem_config_tipo_vantagem_check|CHECK (((tipo_vantagem)::text = ANY ((ARRAY['VANTAGEM'::character varying, 'INSOLITUS'::character varying])::text[])))
```
Depois: nenhuma linha (os três nomes do pacote conferem). Desvantagem criada (201), essencia vantagens = -5 gravada, aptidão-bônus -2 aceito (201), jogo novo com DCFR, DDES, DSFR, DSPE, DMAL; segunda subida sem erro.

## Para a tela
Campos novos: VantagemResponse e VantagemExport ganham permiteEscolhaJogador e pontosDevolvidos (no cadastro nunca nulos na resposta); FichaVantagemResponse ganha pontosDevolvidos; tipoVantagem pode ser DESVANTAGEM. No create/update os dois campos são opcionais (pontos 0 a 100).

POST /api/v1/configuracoes/vantagens (201)
```json
{"id":66,"jogoId":1,"nome":"Maldição da prova","sigla":"DPRV","descricao":null,"categoriaVantagemId":null,"categoriaNome":null,"tipoVantagem":"DESVANTAGEM","nivelMaximo":3,"formulaCusto":"0","descricaoEfeito":null,"ordemExibicao":66,"preRequisitos":[],"efeitos":[],"dataCriacao":"2026-12-24T21:36:45.260985","dataUltimaAtualizacao":"2026-12-24T21:36:45.260985","permiteEscolhaJogador":true,"pontosDevolvidos":2}
```
GET /api/v1/fichas/{id}/vantagens/disponiveis (linha da desvantagem, vista pelo Mestre)
```json
[{"vantagemConfigId": 66, "nivelAtual": 0, "nivelMaximo": 3, "custoProximoNivel": 0, "podeComprar": true, "motivos": [], "exclusivaDe": {"racas": [], "classes": []}, "foraDoPerfil": false, "irregular": false}]
```
POST /api/v1/fichas/{id}/vantagens {"vantagemConfigId":66} dada pelo Mestre (201)
```json
{"id":1,"vantagemConfigId":66,"nomeVantagem":"Maldição da prova","categoriaNome":null,"tipoVantagem":"DESVANTAGEM","nivelAtual":1,"nivelMaximo":3,"custoPago":0,"concedidoPeloMestre":true,"origem":"MESTRE","custoProximoNivel":0,"dados":[],"pontosDevolvidos":2}
```
Erro (422)
```json
{"timestamp":"2026-12-24T21:37:14.363587","status":422,"message":"Informe um valor diferente de zero","path":"/api/v1/configuracoes/classes/13/bonus"}
```
Mensagens para o jogador:
- 422 "Só o Mestre pode dar esta desvantagem"
- 422 "Desvantagem só pode ser escolhida na criação"
- 422 "Você já usou os pontos desta desvantagem. Peça ao Mestre para retirá-la."
- 403 no DELETE da que o Mestre deu, ou fora do rascunho
- 409 ao mudar o tipo de ou para DESVANTAGEM com a vantagem em ficha
- na lista, fora do rascunho: motivo "Só na criação"

O DELETE /api/v1/fichas/{id}/vantagens/{vid} agora aceita o jogador (só a desvantagem que ele escolheu, em rascunho).

## Perguntas
1. Lista de disponíveis, jogador, desvantagem que o Mestre (ou classe/raça) deu, em rascunho: hoje sai podeComprar=true (se não estiver no nível máximo), mas subir devolve 422. O pacote não prevê motivo. Acrescento "Só o Mestre pode dar esta desvantagem"? São 2 linhas; tirei por estar fora do pacote.

## Sugestões (não feitas)
- O pacote de regras e a lista de vantagens do jogo mostram ao jogador também as não permitidas (ex.: DMAL); a tela deve filtrar por permiteEscolhaJogador.
- O aviso ao vivo diz "comprou a vantagem X" também para desvantagem.
- A importação não confere o intervalo 0 a 100 dos pontos devolvidos.
- Publicar junto com o FE-37.

## Decisões do Orquestrador (24/12, 21:42)
- Pergunta 1: sim, a lista de disponíveis mostra podeComprar=false com o motivo "Só o Mestre pode dar esta desvantagem".
- Aceitas também: o aviso ao vivo diz "pegou a desvantagem X" (ou "deu", quando for o Mestre), e a importação recusa pontos devolvidos fora de 0 a 100.
- A tela filtra as não permitidas para o jogador (FE-37). Publica junto com o FE-37.
