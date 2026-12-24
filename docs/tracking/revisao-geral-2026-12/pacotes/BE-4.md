# PACOTE BE-4
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be4 (branch fix/be-formulas). Trabalhe só nela, por caminho absoluto.
Detalhe de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/BE.md. Raiz do código: src/main/java/br/com/hydroom/rpg/fichacontrolador.
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate e o que mudou de contrato para o front.

### BE-4 · Fórmulas, dados padrão, imagem e visibilidade
Objetivo: Intuição pode ser editada, fórmulas calculam igual à validação e o jogo novo nasce completo.
Não mudar: valores, custos e textos da configuração padrão; jogos já criados.
Mudanças:
- `service/FormulaEvaluatorService.java:44-68,89-99` e demais `ExpressionBuilder` (BE-38) → `.functions(MIN, MAX)`:
  ```java
  private static final Function MIN = new Function("min", 2) { public double apply(double... a) { return Math.min(a[0], a[1]); } };
  ```
- `:143-149` (BE-13) → a sigla na fórmula aceita minúsculas tanto na validação quanto no cálculo.
- `:184-192` (BE-14) → regex `\b(MIN|MAX|ABS|SQRT|CEIL|FLOOR)(?=\s*\()`.
- `config/defaults/DefaultClassesProvider.java` (BE-29) → preencher a sigla (2º argumento, hoje `null`): Treinamento Mágico `VTM`, em Percepção Mágica `VTPM`, Lógico `VTL`, em Manipulação `VTMA`, Saúde de Ferro `VSFE`, Concentração `VCON`, Saque Rápido `VSRQ`, Memória Fotográfica `VMF`, Herança `VHER`, Ofícios `VOFI`, Vínculo com Organização `VVO`.
- `config/defaults/DefaultItensProvider.java:132` (BE-29) → `"Percepcao"` vira `"Percepção"`.
- `application.properties` (BE-43) → `spring.servlet.multipart.max-file-size=10MB` e `max-request-size=11MB`.
- `service/FichaImagemService.java` (BE-44) → tratar falha do Cloudinary como erro de negócio.
- `service/FichaVisibilidadeService.java:71-97` (BE-19) → excluir só quem saiu, inserir só quem entrou, restaurar linha excluída.

Teste primeiro: `FormulaEvaluatorServiceTest`: `min(total / 20, 3)` com total 80 dá 3. Novo teste de inicialização: toda vantagem pré-definida de classe do provider existe no jogo criado.



Autorizado também: service/CloudinaryUploadService.java (BE-44), só em volta da chamada ao cliente; falha de qualquer tipo segue o mesmo 502 do IOException, com mensagem clara.
