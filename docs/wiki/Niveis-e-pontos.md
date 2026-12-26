# Níveis e pontos

*O que muda quando o personagem sobe de nível?*

O Mestre dá XP. Quando o total alcança o valor da tabela, o nível sobe sozinho: os números da classe crescem na hora, e chegam pontos para o jogador distribuir.

## Um exemplo do começo ao fim

Bram é guerreiro humano, nível 3, com 6.000 XP. O nível 4 pede 10.000.

<img src="imagens/nivel-na-ficha-celular.webp" alt="Aba Ficha de Bram no celular: nível 3, 6.000 XP, faltam 4.000 XP para o nível 4, aviso de 9 pontos de aptidão e 7 de vantagem para usar" width="280">

*A linha sob a barra diz quanto falta. O aviso amarelo lista os pontos guardados.*

Marina dá 3.999 de XP, e nada muda. Com mais 1, Bram chega ao nível 4:

| | Nível 3 | Nível 4 | Por quê |
|---|---|---|---|
| B.B.A | 10 | 12 | guerreiro ganha 2 por nível |
| Bloqueio | 8 | 10 | guerreiro ganha 2 por nível |
| Defesa | 4 | 5 | guerreiro ganha 1 por nível |
| Vida máxima | 6 | 7 | o nível entra na conta |
| Essência máxima | 4 | 5 | o nível entra na conta |

Chegam também 4 pontos de atributo e 3 de aptidão. Lívia põe os 4 em Força, que vai de 6 a 10. A fórmula do B.B.A passa a `(10 + 3) / 3 = 4,33`, vira 4, e o B.B.A sobe de 12 para 13.

<!-- BE-75: lugar da regra sobre a vida e a essência atuais ao subir de nível. Escrever só depois de publicada. -->

## De onde vêm os pontos

Os pontos se acumulam: cada nível soma aos anteriores, e o que não foi usado fica guardado.

| Pontos de | Quem dá |
|---|---|
| Atributo | a tabela de níveis, a classe e a raça |
| Aptidão | só a tabela de níveis |
| Vantagem | a tabela de pontos de vantagem, a classe, a raça e o que uma [desvantagem](Vantagens-e-efeitos.md#os-quatro-tipos) devolver |

No jogo padrão, cada nível dá 3 pontos de atributo e 3 de aptidão. Os de vantagem vêm em degraus:

| Nível | 1 | 5 | 10 | 15 | 20 | 25 | 30 | 35 |
|---|---|---|---|---|---|---|---|---|
| Pontos de vantagem | 6 | 3 | 10 | 3 | 10 | 3 | 15 | 3 |

O humano ganha mais 1 de vantagem em cada um desses degraus. Já a classe muda o tipo de ponto. Dois humanos no nível 3:

| | Atributo | Aptidão | Vantagem |
|---|---|---|---|
| Guerreiro | 9 + 3 da classe = **12** | **9** | 6 + 1 da raça = **7** |
| Ladrão | **9** | **9** | 6 + 1 da raça + 3 da classe = **10** |

**Pular níveis não perde nada.** Um guerreiro humano que vai direto a 15.000 XP chega ao nível 5 com 20 pontos de atributo, 15 de aptidão e 11 de vantagem, os mesmos de quem subiu um por um.

## O teto de cada atributo

Ter pontos não basta: cada nível limita quanto se pode pôr num atributo só.

| Nível | 1 | 2 a 20 | 21 a 25 | 26 a 30 | 31 a 35 |
|---|---|---|---|---|---|
| Teto por atributo | 10 | 50 | 75 | 100 | 120 |

No nível 13, o guerreiro tem 52 pontos. Se puser 51 em Força, a ficha recusa: "Atributos acima do limitador do nível 13 (50): Força". Com 50 em Força e 2 em Agilidade, passa.

O teto conta só os pontos distribuídos. O que vem de raça, vantagem ou item pode ir além.

## Quando o Mestre erra o XP

O Mestre faz uma correção, com motivo. O lançamento errado continua no histórico, e a correção aparece ao lado.

**A correção pode baixar o nível, mas não tira nada da ficha.** Marina tira 4.000 XP de Bram, que já tinha gastado os 4 pontos novos. Antes de confirmar, ela lê:

> Sobram 4 pontos de atributo gastos a mais.

Bram volta ao nível 3 com esses 4 pontos em dívida. Enquanto dever, Lívia pode tirar pontos ou trocá-los de lugar, mas não aumentar o total. As vantagens recebidas também ficam.

O XP nunca fica abaixo de zero.

## O que o Mestre pode mudar

A tabela de XP, os pontos e o teto de cada nível, os pontos de vantagem e os extras de cada classe e raça. Só o Mestre dá e corrige XP.

## No código

| Quero ver | Onde |
|---|---|
| Quantos pontos a ficha tem | `PontosFichaService` |
| Dar XP e subir de nível | `FichaService.concederXp` |
| Corrigir o XP e montar os avisos | `FichaXpService` |
| O teto por atributo | `FichaValidationService.atributosAcimaDoLimitador` |
| As tabelas do jogo padrão | `DefaultNiveisProvider` e `DefaultPontosVantagemProvider` |

**Próximo passo:** a Força também decide quanto o personagem aguenta carregar. Veja em [Itens e carga](Itens-e-carga.md).
