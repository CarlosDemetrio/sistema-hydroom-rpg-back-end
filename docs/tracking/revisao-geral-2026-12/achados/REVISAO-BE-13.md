# Revisão 3a do BE-13 (896dff4..f6c1a46): AJUSTES. Revisor - Âncora, 24/12
O cálculo está certo: 25 personagens, 1050 números, todos fecham; nada é gravado; nenhum total mudou.
- **M1, testes.** 8 de 22 sabotagens passaram: nome de classe e de item trocados no bônus; vantagem sem nome e sem Insólitus; essência com item trocado e vantagem virando OUTROS; aptidão com classe como OUTROS; valor do atributo da fórmula errado; mesma fonte duas vezes sem juntar. Em FichaOrigensIntegrationTest, conferir a lista completa (origem, nome, valor, insolitus) em aptidão, bônus, vida e essência com containsExactlyInAnyOrder; os valores da fórmula; e dois efeitos da mesma vantagem no mesmo alvo.
- **M2, custo.** Resumo passou de 17 para 35 consultas. FichaResumoService:113 e FichaPreviewService:83-118 releem o que calcularEmMemoria já leu: guardar na Simulacao e usar em origensDosGravados. Origens só no GET /resumo; null nas respostas de escrita (PUT /vida, prospecção, XP, resetar-estado).
- **B1.** Sigla em minúscula ("vig + 1") e número colado ("2VIG") calculam certo mas saem sem os atributos usados: FichaCalculationService, usadasNaFormula. Ignorar maiúscula e aceitar o número colado.
- **B2, entra.** Incluir o nível na lista quando a fórmula usa "nivel"; sem ele a conta não se explica.
- NPC: feito em dc78e5b.
A Âncora repete as 22 sabotagens depois.
