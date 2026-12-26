# Fórmulas

*O que posso escrever numa fórmula, e como ela arredonda?*

Uma fórmula é uma conta com números, siglas de atributos, o nível, os sinais `+ - * /` e algumas funções. Cada tipo de número da ficha arredonda de um jeito.

## Um exemplo do começo ao fim

Marina quer que a Força pese mais no B.B.A, o bônus base de ataque. Bram tem Força 6, Agilidade 3 e está no nível 3.

| Ela escreve | A conta | Resultado | Entra no B.B.A |
|---|---|---|---|
| `(FOR + AGI) / 3` | `(6 + 3) / 3` | 3 | 3 |
| `(FOR + AGI) / 2` | `(6 + 3) / 2` | 4,5 | 5 |
| `floor((FOR + AGI) / 2)` | o mesmo, para baixo | 4 | 4 |
| `max(FOR, AGI)` | o maior dos dois | 6 | 6 |
| `FOR + nivel` | `6 + 3` | 9 | 9 |

## O que dá para usar

| Escreva | Faz | Com Bram |
|---|---|---|
| `+` `-` `*` `/` e parênteses | as quatro contas | `(FOR - AGI) * 2` dá 6 |
| `^` | potência | `FOR ^ 2` dá 36 |
| `%` | resto da divisão | `FOR % 4` dá 2 |
| `min(a, b)` e `max(a, b)` | o menor e o maior de dois | `max(FOR, AGI)` dá 6 |
| `floor(x)` | arredonda para baixo | `floor(FOR / 4)` dá 1 |
| `ceil(x)` | arredonda para cima | `ceil(FOR / 4)` dá 2 |
| `abs(x)` | tira o sinal de menos | `abs(AGI - FOR)` dá 3 |
| `sqrt(x)` | raiz quadrada | `sqrt(FOR)` dá 2,45 |

Três tropeços comuns:

- **Decimal é com ponto.** `FOR * 1.5` dá 9. `FOR * 1,5` é recusada.
- **`min` e `max` comparam dois valores.** Para três, ponha um dentro do outro: `max(FOR, max(AGI, VIG))`.
- **Função é toda minúscula ou toda maiúscula.** `max` e `MAX` valem, `Max` não. Nas siglas, tanto faz.

## Quais siglas valem

**Só as dos atributos.** Bônus e vantagens também têm sigla, mas ela serve para identificar e não entra em conta nenhuma:

![Janela Editar Bônus com a fórmula FOR + VTCO, o aviso vermelho "A sigla VTCO não existe neste jogo" e, embaixo, "Corrija a fórmula para salvar"](imagens/formula-recusada-computador.webp)
*VTCO é a sigla de uma vantagem. O aviso diz que ela não existe; leia "não vale nesta fórmula". As que valem são os botões de "Inserir variável".*

Para uma vantagem somar num bônus, o caminho é outro: um [efeito da vantagem](Vantagens-e-efeitos.md).

Além dos atributos, cada fórmula tem as suas palavras. Cuidado com `nivel`, que muda de sentido:

| Fórmula de | Aceita | `nivel` é |
|---|---|---|
| Bônus | siglas dos atributos, `nivel` | o nível do personagem |
| Ímpeto de um atributo | só `total`, o valor daquele atributo | não vale |
| Custo de vantagem | `nivel` ou `nivel_vantagem` | **o nível da vantagem** |
| Efeito de vantagem | siglas dos atributos, `nivel`, `nivel_vantagem` | o nível do personagem |
| Efeito de item | siglas dos atributos, `nivel` | o nível do personagem |

O custo também aceita `custo_base`, mas não o use: na compra ele vale sempre 0, e a vantagem sai de graça.

## Como arredonda

| Número | Regra | Exemplo |
|---|---|---|
| Bônus | o inteiro mais próximo; o meio sobe | 4,5 vira 5 e 3,33 vira 3 |
| Efeito de vantagem ou de item | igual ao bônus | 2,5 vira 3 |
| Custo de vantagem | sempre para cima | `nivel * 1.5` no nível 1 custa 2 |
| Ímpeto | guarda duas casas | `total / 3` com Agilidade 4 dá 1,33 |

Cada parcela arredonda antes de somar. Se a fórmula der 0,6 e a classe somar 3, entram 1 e 3.

## O que o sistema recusa

| Fórmula | Resposta |
|---|---|
| `(FOR + AGI` | Fórmula inválida. Confira os sinais, os parênteses e se não falta nenhum valor. |
| `FOR + XYZ` num bônus | Fórmula base usa variáveis não registradas no jogo: XYZ |
| `FOR * 2` num custo | Fórmula de custo usa variáveis inválidas: FOR |
| `FOR * 2` num ímpeto | Fórmula de ímpeto usa variáveis não permitidas: FOR |

Uma divisão por zero passa ao salvar, porque depende de cada personagem. Na ficha em que ela acontece, aquela parcela vale 0.

## No código

| Quero ver | Onde |
|---|---|
| O que a fórmula aceita e como é lida | `FormulaEvaluatorService` |
| Testar uma fórmula sem salvar | `POST /api/jogos/{jogoId}/formulas/preview` |
| O mesmo cálculo nas telas | `core/calculo/calculo-ficha.ts` |
| Contas prontas para comparar | `src/test/resources/calculos/casos-calculo.json` |

**Próximo passo:** a fórmula é só uma das parcelas. Veja as outras em [Bônus](Bonus.md).
