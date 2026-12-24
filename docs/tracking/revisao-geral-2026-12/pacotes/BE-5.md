# PACOTE BE-5
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be5 (branch fix/be-duplicar-jogo). Trabalhe só nela, por caminho absoluto.
Detalhe de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/BE.md. Raiz do código: src/main/java/br/com/hydroom/rpg/fichacontrolador.
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate e o que mudou de contrato para o front.

### BE-5 · Duplicar, exportar e importar jogo completos
Objetivo: o jogo duplicado ou importado tem as mesmas regras do original.
Não mudar: jogo de origem; fichas e participantes não são copiados. Arquivo exportado antes continua importável (campos novos opcionais).
Mudanças:
- `service/JogoDuplicacaoService.java:87-298` (BE-24) → copiar o que falta, com mapas id antigo → entidade nova, nesta ordem: categorias; vantagens com `tipoVantagem` e categoria; efeitos; pré-requisitos; pontos de vantagem; sub-recursos de classe e de raça; raridades, tipos, itens com efeitos e requisitos; equipamento inicial; habilidades; dificuldades de NPC; `permitirRenascimento`.
- `service/ConfigExportImportService.java`, `dto/response/ConfigExportResponse.java`, `dto/request/configuracao/ConfigImportRequest.java` (BE-25) → mesma cobertura, referências por nome ou sigla; validar sigla e fórmula como no cadastro.

Teste primeiro: `JogoDuplicacaoServiceIntegrationTest`: dado jogo padrão, quando duplica, então a contagem de cada tipo de configuração é igual à da origem.


