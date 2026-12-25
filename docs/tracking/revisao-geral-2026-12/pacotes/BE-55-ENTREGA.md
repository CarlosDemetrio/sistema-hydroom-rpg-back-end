# BE-55 entregue (Builder BE - Sílaba)
Worktree wt-be-req, branch fix/be-requisito, sem push.

## Commits
- b172eeb1 fix(vantagem): requisito de atributo conta base + nível (sem "outros", vantagem, item)
- 0adb6d0c fix(bonus): 'base' fora das variáveis ao salvar (nenhum bônus padrão usa)
- 7a8b604c fix(formula): sigla com acento nos 3 padrões, com minúscula no cálculo

## diff --stat
 .../service/FichaCalculationService.java           |  4 +-
 .../service/FichaVantagemService.java              |  4 +-
 .../service/FormulaEvaluatorService.java           |  2 +-
 .../configuracao/BonusConfiguracaoService.java     |  2 +-
 .../configuracao/UsoConfiguracaoService.java       |  3 +-
 .../controller/FormulaDeBonusIntegrationTest.java  | 57 +++++++++++++++++++
 .../RequisitoDeAtributoIntegrationTest.java        | 65 ++++++++++++++++++++++
 .../BonusConfiguracaoServiceIntegrationTest.java   |  6 +-
 src/test/resources/calculos/casos-calculo.json     |  1 +
 9 files changed, 135 insertions(+), 9 deletions(-)

## Checks
um-teste.sh ./mvnw -B test -Dtest=RequisitoDeAtributoIntegrationTest,FormulaDeBonusIntegrationTest,CasosCalculoTest,BonusConfiguracaoServiceIntegrationTest,FormulaEvaluatorServiceTest,VantagemPreRequisitoPolimorficosIntegrationTest,ConfiguracaoEmUsoIntegrationTest,TotalCortadoEmZeroIntegrationTest
-> 119 testes, 0 falhas, BUILD SUCCESS (só o estado final; commits intermediários não testados um a um)
Vermelho antes: 4 falhas (requisito, 'base', sigla acentuada, caso "fé").
Foram 4 execuções, não 1: vermelha, duas com ajuste de teste (dado do meu teste; fixtures antigas com 'base') e a final.
jev: classify MEDIUM 0,77 · gate COMPLETE 0,99 (scope_creep 0,46, security 0,04)

## Para saber
- BonusConfiguracaoServiceIntegrationTest usava 'base' como fórmula válida: troquei a fixture.
- Bônus já gravado com 'base' carrega e calcula como antes, mas ao editá-lo (qualquer campo) o Mestre terá de corrigir a fórmula.
- Tela (só leitura): formula-parser.ts usa \p{L} e compara em minúsculas, aceita "FÉ"; o editor de bônus já não oferecia 'base'.
- Caso "fé" incluído em casos-calculo.json; o spec de casos da tela não foi rodado.
