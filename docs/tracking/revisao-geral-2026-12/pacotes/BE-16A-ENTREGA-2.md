# BE-16A · os dois ajustes do parecer (Cinábrio)

Worktree wt-canal, branch `fix/be-total-cortado`, sem push.

- `15a96122` merge da `fix/revisao-geral` (sem conflito; comentário do RecalculoFichasService não tocado)
- `9ef71b54` fix(itens): ficha duplicada nasce com os totais dos efeitos próprios
- `78e7b671` fix(itens): excesso de peso enxerga a Força com as fórmulas de item

## O que mudou
1. `FichaService.copiarSubRegistros`: os efeitos copiados entram na lista do item novo.
2. `FichaCalculationService`: fórmulas de atributo de item → excesso de peso → demais fórmulas. As de atributo usam os totais de antes da penalidade (antes viam os totais já penalizados). CargaService não mudou.

## diff --stat (depois do merge)
```
 .../service/FichaCalculationService.java           | 35 +++++----
 .../rpg/fichacontrolador/service/FichaService.java | 20 ++---
 .../service/ExcessoDePesoIntegrationTest.java      | 90 ++++++++++++++++++++++
 .../service/FichaItemEfeitoIntegrationTest.java    | 31 ++++++++
 4 files changed, 154 insertions(+), 22 deletions(-)
```

## Testes
Antes (vermelho): 23 testes, 4 falhas, as 4 novas
- cópia: esperado [bônus 11, vida 22, ameaça 3], veio [7, 16, 6]
- fórmula que sobe o limite: Agilidade 8, esperado 10
- fórmula que baixa o limite: Agilidade 10, esperado 5
- fórmula de atributo antes da penalidade: Força 15, esperado 20

Depois: uma execução por um-teste.sh, 100 testes, 0 falhas, 0 erros, 0 pulados
ExcessoDePeso 15, ExcessoDePesoConcorrencia 3, FichaItemEfeito 8, FichaItemUso 9, FichaDuplicacao 7, TotalCortadoEmZero 5,
FichaCalculationItemEfeito 11, FichaCalculationService* 7+17, FichaCalculationIntegration 8, FichaPreview 1, FichaOrigens 9.
Suíte geral não rodada (é sua).

## Prova em PostgreSQL 16 próprio, pelos endpoints (nível e base dos atributos ajustados por SQL)
```
1 original {'vida': '22', 'ameaca': '3', 'essencia': '16', 'bba': '11'}
1 copia    {'vida': '22', 'ameaca': '3', 'essencia': '16', 'bba': '11'} ids 4 5
2+ (nivel * 50) peso 120
   antes  | limite 80.0 80.0 | faixa True | vida gravada 10 | previa 10 | origens [('Excesso de peso', -1)]
   cinto  | limite 480.0 480.0 | faixa False | vida gravada 11 | previa 11 | origens []
   refeito | limite 480.0 480.0 | faixa False | vida gravada 11 | previa 11 | origens []
2- (0 - 5) peso 80.0
   antes  | limite 80.0 80.0 | faixa False | vida gravada 11 | previa 11 | origens []
   cinto  | limite 40.0 40.0 | faixa True | vida gravada 10 | previa 10 | origens [('Excesso de peso', -1)]
   refeito | limite 40.0 40.0 | faixa True | vida gravada 10 | previa 10 | origens [('Excesso de peso', -1)]
```
No caso 1 o 1º bônus é 11 (no parecer, 10): a ficha da prova não é a mesma; vida 22 e ameaça 3 batem.
No caso 2+, vida 10 → 11 = saiu o -1 do excesso. "refeito" = depois de outro recálculo (item de peso zero).

Portas 5623, 8523, 8524; app, login falso e container `cinabrio-be16a-pg` derrubados.

## Gate
jev-decide gate: COMPLETE conf=0.97 scope_creep=0.14 security=0.09
