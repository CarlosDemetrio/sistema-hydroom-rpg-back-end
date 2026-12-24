# PACOTE FE-12B · Editor de fórmulas
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe12b (branch fix/fe-formulas, node_modules já instalado). Depende de: FE-2 e BE-4. Vem antes de FE-12 e FE-9.
Regras comuns, verificação e entrega: as do cabeçalho de [FE-12](FE-12.md) e a [FICHA](../FICHA.md). Se algo não bater, PARE e reporte.
Arquivos do pacote e seus specs (não toque em outros): src/app/shared/components/formula-editor/**.

## Desenho: [TELAS-2](../achados/TELAS-2.md) parte 7.4
- Mantém `formula`, `variaveisFixas`, `variaveisDinamicas`, `label`, `placeholder`, `disabled` e `validationChange`. Novas entradas opcionais: `valoresExemplo` (Record<sigla, número>), `fraseResultado` (ex.: "o ímpeto é") e `tabelaNiveis` ({ variavel, ate }).
- Variáveis como botões com sigla e nome; exemplo em frase; erros em português; efeito do campo vazio por entrada `textoVazio`.
- QA-26: aceitar `min`, `max` e as funções que o BE-4 registrou (conferir no FormulaEvaluatorService antes de listar).
- Sem `Function(...)` novo: estender o avaliador atual só com as funções registradas.
Teste primeiro: `min(total / 20, 3)` é válida e mostra o resultado; `FOR +` mostra "Falta um número depois do +."; sigla inexistente é nomeada; com `tabelaNiveis` até 3 e `nivel_vantagem * 2`, mostra 2, 4, 6.
Pronto quando: specs verdes, build limpo, sem rolagem lateral em 390 com 30 variáveis, gate COMPLETE ≥ 0,90.
