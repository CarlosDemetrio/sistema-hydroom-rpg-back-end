# Contrapeso · BE-32 fechado: penalidade por peso, com os ajustes do BE-17A

Branch fix/be-peso-penalidade, worktree wt-be17, ponta 37cadee9, sem push, árvore limpa.
Contém fix/be-ajuste-dado até 1f91afb7. BE-32 da Roldana: 7e841823.

## O que fiz
- fa9835eb merge dos 3 ajustes: restaurar e duplicar usam o teto gravado e não consultam mais o peso. manterGravadoSobPenalidade saiu.
- No mesmo merge: saíram calcularCapacidadeCarga, calcularPesoTotal e calcularPesoEfetivo do FichaItemService; o controller usa o CargaService.
- Teste novo: cópia de ficha com excesso de peso nasce cheia e continua cheia sem o peso.
- 37cadee9 merge do conserto do aviso (1f91afb7).

## Checks
- Conjunto relacionado em 37cadee9: 85 classes, 1110 testes, 0 falhas. Suíte geral não rodada.
- PostgreSQL 16, contêiner próprio (já removido): banco povoado pela fix/revisao-geral (40ca2332), sem nenhuma coluna nova; código novo com ddl-auto=update criou ajuste (6 tabelas), teto, vida_corte, essencia_corte, faixas_carga e dado_faces. As 6 fichas e a linha de regras antigas recalculam, leem e restauram, e ganham teto. Concorrência verde. Feito sobre fa9835eb; o que veio depois só muda o texto do aviso. O teste da prova foi temporário, não commitado.
- jev-decide gate: COMPLETE conf=0,92 scope_creep=0,63 security=0,76. O scope_creep vem do diff, que inclui o BE-32 inteiro da Roldana.

## Para a revisão olhar
1. PenalidadesTemporarias continua existindo (a passagem dizia que sumiria): só o FichaCalculationService usa, para calcular o teto. Os métodos usados por fora saíram.
2. Ficha restaurada antes de qualquer recálculo num banco antigo enche até o total (teto nulo vale o total).
3. O BE-32 não tem revisão ainda.
4. A passagem da Roldana ficou com "__HASH__" e "__ULTIMO__" sem preencher; o ConfiguracaoSoDoJogoIntegrationTest entrou verde no conjunto acima.
