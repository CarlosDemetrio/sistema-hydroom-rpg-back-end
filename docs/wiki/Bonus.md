# Bônus

*De onde sai cada bônus, e o que soma nele?*

Um bônus é a fórmula dele mais tudo o que a classe, as vantagens, os itens e os ajustes do Mestre somam. Lívia toca no número e vê cada parcela.

## Um exemplo do começo ao fim

Bram é guerreiro de nível 3, com Vigor 3. O Bloqueio dele é 8. Lívia equipa o Escudo de Aço, que estava na mochila, e ele vai a 10:

| De onde vem | Conta | Quanto |
|---|---|---|
| Fórmula do Bloqueio | `VIG / 3 = 3 / 3` | 1 |
| Classe: Guerreiro | +2 por nível, no nível 3 | 6 |
| Vantagem: Treinamento em Combate Defensivo | +1 por nível, no nível 1 | 1 |
| Item: Escudo de Aço | +2 enquanto equipado | 2 |
| **Bloqueio** | | **10** |

<img src="imagens/bloqueio-na-ficha-celular.webp" alt="Ficha de Bram no celular com o Bloqueio aberto: classe +6, vantagem +1, equipamento +2, atributos +1, total 10" width="280">

*Na ficha, a parcela "Atributos" é a fórmula, com os números de Bram no lugar das siglas.*

De volta à mochila, o escudo para de contar e o Bloqueio volta a 8.

## O que cada parcela faz

| Parcela | Quanto soma | Quando muda |
|---|---|---|
| Fórmula | a conta com os atributos, [arredondada](Formulas.md#como-arredonda) | ao mudar um atributo ou a fórmula |
| Classe | o valor por nível vezes o nível | ao subir de nível |
| Vantagem | o que o [efeito](Vantagens-e-efeitos.md) disser | ao comprar, subir ou perder a vantagem |
| Item | o que o efeito do item disser | ao equipar ou guardar |
| Ajuste | o que o Mestre escrever, para mais ou para menos | quando o Mestre põe ou tira |

O valor por nível da classe pode ser quebrado. Com +0,5 por nível, Bram, no nível 3, ganharia 1,5, que vira 2.

A raça não soma direto num bônus: ela muda os atributos, e a fórmula sente.

## Direto no bônus ou pelo atributo

O caminho muda o resultado. Compare dois ajustes que Marina pode dar a Bram, com B.B.A 10:

| Ajuste | O que acontece | B.B.A |
|---|---|---|
| "Braço ferido", −2 no B.B.A | entra inteiro | 8 |
| "Fúria", +3 em Força | `(9 + 3) / 3 = 4`, só 1 a mais | 11 |

O primeiro mexe num número só. O segundo mexe em tudo o que usa Força, mas passa pela divisão da fórmula.

**Um bônus pode ficar negativo.** Com −5 na Esquiva, que é 1, Bram fica com −4.

## Os nove do jogo padrão

| Bônus | Fórmula | Guerreiro soma, por nível |
|---|---|---|
| B.B.A, ataque físico | `(FOR + AGI) / 3` | 2 |
| B.B.M, ataque mágico | `(SAB + INT) / 3` | |
| Defesa | `VIG / 5` | 1 |
| Esquiva | `AGI / 5` | |
| Iniciativa | `INTU / 5` | |
| Percepção | `INTU / 3` | |
| Raciocínio | `INT / 3` | |
| Bloqueio | `VIG / 3` | 2 |
| Reflexo | `AGI / 3` | |

São um ponto de partida. O Mestre troca a fórmula, cria outros e exclui os que nada mais usa. Um bônus não entra na fórmula de outro.

## No código

| Quero ver | Onde |
|---|---|
| A soma das parcelas | `FichaBonus.recalcularTotal` |
| Quem preenche cada parcela | `FichaCalculationService` |
| Os bônus de cada classe | `ClasseBonus` |
| Os ajustes do Mestre | `/api/v1/fichas/{id}/ajustes` |
| De onde veio cada número | `origens`, em `GET /api/v1/fichas/{id}/resumo` |

**Próximo passo:** a parcela que o jogador mais escolhe é a das vantagens. Veja quanto custam e o que mudam em [Vantagens e efeitos](Vantagens-e-efeitos.md).
