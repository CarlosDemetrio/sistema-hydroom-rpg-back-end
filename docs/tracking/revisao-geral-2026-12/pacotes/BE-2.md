# BE-2
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md antes. Detalhes em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados. Worktree a criar pelo Orquestrador.

#### PACOTE N3 · Pontos e vantagens coerentes (back)
- **Objetivo:** pontos acumulam por nível, a compra respeita o saldo e a vantagem muda os números na hora.
- **Vem primeiro:** sem ele, o level-up do FE-4 abre, mas mostra e grava saldo errado.
- **Não mudar:** fórmulas e configuração padrão.
- **Mudanças** (detalhe em BE.md): `FichaResumoService` (BE-33), `FichaValidationService` (BE-03), `FichaVantagemService` (BE-20, BE-30, BE-31, `custoProximoNivel` do J41, recusar Insólitus na compra do J22), `FichaCalculationService` (BE-32, BE-35), `FichaService` (BE-34).
- **Teste primeiro** (integração): dado nível 3 na configuração padrão, então o total de pontos de atributo é 9; dado saldo 0, quando compra vantagem, então 422.
- **Verificação:** `./mvnw -q test -Dtest=<classes tocadas>`.
- **Depende de:** BE-1, que também altera `FichaService`.


Também BE-23, BE-36, BE-37. Rode cada classe de teste pela fila.
