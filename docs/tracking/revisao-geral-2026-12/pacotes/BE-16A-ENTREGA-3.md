# Betume · BE-16A: penalidade temporária x fórmula de item

Commit `0c4cdc48` em `fix/be-total-cortado`, sem push.

## Causa
O teto do atual só somava de volta a penalidade direta em Vida/Essência e a de VIG/SAB.
A queda que chegava pela fórmula do item ficava de fora.

## Correção
`FichaCalculationService.recalcular` roda as parcelas duas vezes, em memória: a primeira sem os efeitos
temporários negativos (dá o teto), a segunda com todos (dá os números que valem).
`PenalidadesTemporarias` foi apagada. O teto nunca fica abaixo do total.
Nenhum total muda. Custo: o cálculo em memória de cada ficha roda duas vezes; a consulta de excesso de peso, uma só.

## diff --stat
    FichaCalculationService.java           | 115 +++++++++++++--------
    PenalidadesTemporarias.java            |  47 ---------
    ExcessoDePesoIntegrationTest.java      | 111 +++++++++++++++++++-
    3 files changed, 181 insertions(+), 92 deletions(-)

## Testes (um-teste.sh)
- Antes da correção: ExcessoDePeso 19 testes, 4 falhas (os 4 novos; caso do parecer voltava 22/28).
- Depois: 29 classes, 365 testes, 0 falhas, 0 erros. A suíte geral não rodei.
- `-Dtest='ExcessoDePeso*Test,FichaItem*Test,TotalCortadoEmZero*,FichaCalculation*Test,FichaTeto*Test,CasosCalculoTest,RecalculoEmMassa*Test,FichaAcoesSessao*Test,FichaVida*Test,FichaAjuste*Test,FichaDuplicacao*Test,FichaEfeitos*Test,FichaOrigens*Test,FichaPreview*Test,FichaResumo*Test,FichaDesvantagem*Test,PartesDoJogo*Test'`

## Prova em PostgreSQL 16 próprio, pelos endpoints (vida e essência atual/total)
| caminho | cheio | com penalidade | 2x em massa | retirada |
|---|---|---|---|---|
| faixa -3 FOR (parecer) | 28/28 | 22/22 | 22/22 | 28/28 |
| ajuste -3, depois + faixa -2 | 28/28 | 22/22, 18/18 | 18/18 | 28/28 |
| fórmula em Vigor, ajuste -4 (vida · essência) | 18/18 · 13/13 | 14/14 · 11/11 | - | 18/18 · 13/13 |
| ferido (vida · essência), ajuste -3 | 25/28 · 10/28 | 22/22 · 10/22 | igual | 25/28 · 10/28 |

O gravado não se mexeu em nenhum passo. Base dos atributos e status ATIVA foram postos por SQL
(limite de pontos e exigências para completar); o resto, pelos endpoints.
Portas 5583, 8383 e 8384; processos e container derrubados.

## Gate
`jev-decide gate`: COMPLETE conf=0.92, scope_creep=0.58, security=0.09.

## Fora do escopo
- Ficha que já perdeu atual por este defeito não recupera sozinha: o valor gravado já foi cortado.
- O comentário "Nenhuma delas tem cascata nem coleção" em `RecalculoFichasService` continua desatualizado (lembrete do parecer).
