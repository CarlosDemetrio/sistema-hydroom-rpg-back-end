# Condições

*O que uma condição muda, e quando ela sai?*

Uma condição soma ou tira números da ficha enquanto dura. Quando sai, os números voltam sozinhos.

## Um exemplo do começo ao fim

Bram está com 3 de 6 de vida quando Marina aplica **Envenenado**: Vigor −5, 1 de dano por rodada, por 3 rodadas.

<img src="imagens/condicao-na-sessao-celular.webp" alt="Aba Sessão de Bram no celular: Envenenado, faltam 3 rodadas, Vigor menos 5, 1 de dano por rodada, e a vida em 1 de 1" width="280">

*A condição aparece no alto da Sessão, com o tempo que falta e o que ela tira. A vida já mudou.*

O Vigor vai de 3 a −2, e leva junto tudo o que depende dele:

| | Antes | Envenenado | Conta |
|---|---|---|---|
| Vida máxima | 6 | 1 | nível 3 + Vigor −2 |
| Essência máxima | 4 | 2 | `(−2 + 0) / 2 = −1`, mais nível 3 |
| Defesa | 4 | 3 | `−2 / 5 = −0,4` vira 0 |
| Bloqueio | 8 | 6 | `−2 / 3 = −0,67` vira −1 |

A vida mostrada nunca passa da máxima: por isso 1 de 1. Os 3 que Bram tinha ficam guardados. Se o veneno sair sem ele tomar dano, volta a 3 de 6.

**Dano nessa hora pesa mais.** A perda é tirada do número mostrado. Se Bram tomar 1 de dano, vai a 0, e continua em 0 de 6 depois que o veneno sair.

## Quando ela sai

| Duração | Sai |
|---|---|
| Em rodadas | quando a contagem chega a zero, ou no descanso |
| Até descansar | no descanso |
| Até retirar | só quando alguém toca em Retirar |

O descanso é o "Restaurar tudo", que só o Mestre usa. Ele encerra as condições dos dois primeiros tipos e enche vida e essência. Sangrando, que é "até retirar", continua.

Quem aplica pode mudar a duração só daquela vez.

## Passar a rodada

No Painel, o Mestre toca em "Avançar rodada". Cada condição contada em rodadas perde uma.

**O dano por rodada só é avisado.** O sistema diz "Envenenado: 1 de dano", e a vida só muda se o Mestre confirmar. Assim, quem já descontou na mesa não perde duas vezes.

## Aplicar a mesma de novo

Depende de a condição acumular:

| | Acumula: Envenenado | Não acumula: Caído |
|---|---|---|
| Efeito | dobra: Vigor −10 e 2 de dano por rodada | continua −2 de Esquiva |
| Duração | fica a mais longa | recomeça |

Com dois venenos, a vida máxima de Bram seria negativa, e a ficha mostra 0. O limite é de 10 acúmulos.

## Quem pode aplicar

O Mestre aplica qualquer uma, em um personagem ou em vários de uma vez pelo Painel. O jogador só aplica e retira, na própria ficha, as que o Mestre liberou. No jogo padrão são duas: Caído e Sangrando. Nas outras, a resposta é "Só o Mestre aplica esta condição."

Só recebe condição quem está em jogo: nem rascunho, nem personagem morto ou abandonado.

## As oito do jogo padrão

| Condição | Muda | Dura |
|---|---|---|
| Envenenado | Vigor −5, 1 de dano por rodada | 3 rodadas |
| Caído | Esquiva −2, Reflexo −2 | até retirar |
| Atordoado | Iniciativa −3, Reflexo −3 | 1 rodada |
| Cego | Percepção −5, B.B.A −3, Esquiva −3 | até retirar |
| Amedrontado | B.B.A −2, B.B.M −2 | 3 rodadas |
| Sangrando | 2 de dano por rodada | até retirar |
| Abençoado | B.B.A +2, B.B.M +2 | até descansar |
| Inspirado | Percepção +2, Raciocínio +2 | até descansar |

Repare em Envenenado: Vigor −5 é muito para quem está nos primeiros níveis. O Mestre muda os números, cria outras ou desliga as condições em Regras do jogo. Uma condição em uso não pode ser excluída.

## No código

| Quero ver | Onde |
|---|---|
| Aplicar, retirar e avançar a rodada | `FichaCondicaoService` |
| O que sai no descanso | `CondicoesDaFicha.encerrarComODescanso` |
| Como o efeito entra na conta | `CondicoesDaFichaFonte` |
| A vida que fica guardada | `FichaCalculationService.atualAposGravar` |
| As condições do jogo padrão | `DefaultCondicoesProvider` |

**Próximo passo:** para ver em que ordem tudo isso é somado, volte ao [Motor de cálculo](Motor-de-calculo.md#a-ordem-das-contas).
