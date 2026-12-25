# BE-16A · reconferência (Cântaro) — os 2 ajustes APROVADOS; 1 achado novo do BE-16A a corrigir

9ef71b54 e 78e7b671, provados em PostgreSQL 16 próprio, pelos endpoints. O código segue a decisão da ordem.

## Achado novo (escapou no meu primeiro parecer; não veio destes dois commits)
**Penalidade temporária tira vida e essência atuais de vez quando o item tem fórmula em Vida ou Essência.**
A regra do projeto é "penalidade temporária não tira vida atual: o teto é o total sem ela".
`FichaCalculationService.calcularVidaTotal` / `calcularEssenciaTotal` só devolvem ao teto a penalidade direta e a de VIG/SAB
(`PenalidadesTemporarias`); a queda que chega pela fórmula do item não volta.
Provado: item com `FOR * 2` em Vida e em Essência, faixa de peso que tira 3 de Força, personagem cheio:
| | vida | essência |
|---|---|---|
| cheio | 28/28 | 28/28 |
| com excesso | 22/22 | 22/22 |
| peso retirado | **22/28** | **22/28** |

Deveria voltar a 28/28. Pelo código, ajuste negativo do Mestre no atributo da fórmula cai no mesmo caso (não rodei).
Correção sugerida: o teto somar também a diferença entre a fórmula com os atributos sem as penalidades e com elas.
Teste: encher, passar do peso, tirar o peso, conferir a vida e a essência atuais.

## 1. Cópia: certa
Original e cópia iguais ao nascer e depois de outro recálculo (vida 22, ameaça 3, 1º bônus 10). Repetido em 12 fichas com
efeito próprio e fórmulas, dentro e fora do excesso: atributos, bônus, aptidões, vida, essência e ameaça iguais, origens fechando.

## 2. Ordem: certa
Faixa que tira 3 de FOR e 2 de AGI; fórmulas FOR += AGI/2, AGI += FOR/3, bônus += FOR, vida += AGI, aptidão += FOR + AGI;
base 9, limite esperado 112 kg:
| peso | FOR | AGI | bônus | aptidão | vida | faixa na tela |
|---|---|---|---|---|---|---|
| 100 e 112 | 14 | 12 | 23 | 26 | 22 | não |
| 113 e 900 | 11 | 10 | 18 | 21 | 20 | sim |

- FOR e AGI batem com a conta feita à mão: fórmulas sobre os totais de antes da penalidade, sem desconto dobrado.
- Mesmo resultado equipando em 3 ordens diferentes e em dois recálculos seguidos.
- Gravado, prévia e origens iguais; as parcelas somam o total em todos os números.
- O caso do parecer (`nivel * 50` em FOR, 120 kg): limite 480, sem faixa e sem o -1 na vida.

## 3. O que estava na fila: verde
Em 78e7b671: ExcessoDePeso 15/15, ConfigExportImport 20/20, FichaItemEfeito 8/8. Repeti também totais e origens com ameaça
negativa, exportar/importar e duplicar jogo, e o recálculo em massa: iguais ao primeiro parecer.

## Lembrete
O comentário "Nenhuma delas tem cascata nem coleção" em `RecalculoFichasService` continua lá e já não é verdade.
