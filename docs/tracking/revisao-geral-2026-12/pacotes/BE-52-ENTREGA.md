# Entrega BE-52 (Mealheiro)

Branch fix/be-juncao-4, HEAD 43181124. Sem push. Árvore limpa.

## Commits depois da junção 86d6993f
- 43ff016e travas: duplicar ficha; excluir moeda x lançar (2.1 e 2.2, um commit só)
- d24c9d3c ordem das moedas desfeita devolve o valor
- d413300b importação de moedas
- debfdb07 1.5 dá 400; gravação junta e página enorme sem 500; moeda inválida 422 com o campo (moedas[0].cor)
- 128b292e dinheiro inicial no rascunho
- c631985c BE-51: aviso do título em NPC; vantagem retirada não volta pela cópia
- 99ea07fd VersaoDasRegras com moedas, padrão e dinheiro inicial (todas já avisavam)
- 43181124 junção de bca46a2e, com @NotNull @Valid nas moedas e no dinheiro inicial

## Testes
- Lista pedida numa execução: 263, 0 falhas, 2 pulados (ambos em ListasDoBanco).
  Classes: ForaDoJogo, ConfiguracaoSoDoJogo, FichaTitulo, DinheiroContrato, *Npc*, FichaDuplicacao, JogoDuplicacao,
  KitInicial*, CarteiraConcorrencia, *ExportImport*, VersaoDasRegras, ErroForaDosControllers, LogSemEmail, FichaVida*,
  ListasDoBanco*, LigacaoEventos.
- CarteiraConcorrencia no PostgreSQL 16 próprio (porta 5781, já derrubado): 6/6 no HEAD.
- Cada ajuste teve teste vermelho antes (a dívida que desconta de outro inicial já passava).
- Suíte geral não rodada.

## jev-gate (só os ajustes, 86d6993f..99ea07fd, um critério por item)
DECISAO=PRONTO REVISAO=OPUS RISCOS=dinheiro,movimento (critérios 0,78 a 0,97; escopo 0,30)
A 1ª rodada, sem lista de critérios e com o diff das junções, deu RETRY por falta de prova.

## Para saber
- Coluna nova ficha_moedas.inicial_restante (padrão 0, ddl-auto). Carteira gravada antes dela fica com 0:
  a troca de classe não tira nada. O dinheiro ainda não foi publicado.
- A dívida do rascunho vale por moeda: Prata inicial gasta não desconta de um Ouro inicial de outra classe.
- A primeira moeda agora devolve a relação guardada (ex.: 100), embora valha 1. Conferir na tela de moedas.
- Importação que substitui as padrão: se o arquivo não marca moeda do preço, o jogo fica sem. Jogo sem moeda recebe a lista como veio.
- A cópia leva como retirada toda vantagem que o Mestre retirou, não só as de classe ou raça.
- MoedaConfigService.recalcular perdeu o @Transactional próprio (só roda dentro de outra gravação).
- Na junção 1, o ForaDoJogo também precisava dos corpos de POST /titulos e PUT /titulos/exibido.
- FichaVidaService e GlobalExceptionHandler: não editei; só entraram pela junção de bca46a2e.

## diff --stat 86d6993f..99ea07fd
 .../dto/request/MovimentoCarteiraRequest.java      |   3 +-
 .../dto/request/QuantiaInteira.java                |  18 +++
 .../dto/request/TrocaCarteiraRequest.java          |   3 +-
 .../configuracao/DinheiroInicialRequest.java       |   4 +-
 .../request/configuracao/MoedaConfigRequest.java   |   4 +-
 .../configuracao/MoedaConfigUpdateRequest.java     |   4 +-
 .../dto/response/ConfigExportResponse.java         |   6 +-
 .../rpg/fichacontrolador/model/FichaMoeda.java     |   6 +
 .../repository/ConfiguracaoClasseRepository.java   |   7 +
 .../repository/ConfiguracaoRacaRepository.java     |   7 +
 .../repository/DinheiroInicialRepository.java      |   2 +
 .../repository/FichaMoedaMovimentoRepository.java  |   2 +
 .../repository/FichaMoedaRepository.java           |   2 +
 .../repository/FichaVantagemRepository.java        |   5 +
 .../repository/MoedaConfigRepository.java          |  15 ++
 .../service/CarteiraLancamentos.java               |  17 +-
 .../fichacontrolador/service/CarteiraService.java  |   7 +-
 .../service/ConfigExportImportService.java         |  72 +++++++--
 .../fichacontrolador/service/DinheiroDoKit.java    |   9 +-
 .../rpg/fichacontrolador/service/FichaService.java |  20 ++-
 .../service/FichaVantagemService.java              |   8 +
 .../configuracao/DinheiroInicialService.java       |   3 +
 .../service/configuracao/MoedaConfigService.java   |  64 +++++++-
 .../DinheiroContratoIntegrationTest.java           | 180 +++++++++++++++++++++
 .../service/CarteiraConcorrenciaTest.java          |  90 +++++++++++
 .../service/eventos/LigacaoEventosTest.java        |  45 ++++++
 .../service/eventos/VersaoDasRegrasTest.java       |  23 +++
 27 files changed, 593 insertions(+), 33 deletions(-)
