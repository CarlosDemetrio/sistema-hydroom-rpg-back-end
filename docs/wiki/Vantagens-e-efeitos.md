# Vantagens e efeitos

*Quanto custa subir uma vantagem, e o que ela muda na ficha?*

O custo sai da fórmula da vantagem e do modo de custo do jogo. O que ela muda são os efeitos cadastrados nela. O texto da descrição não muda número nenhum.

## Um exemplo do começo ao fim

Bram está no nível 3, com 7 pontos de vantagem e 6 de vida. Lívia compra **Saúde de Ferro**, que custa 3 e dá +5 de vida por nível.

| | Antes | Depois |
|---|---|---|
| Pontos de vantagem | 7 | 4 |
| Vida total | 6 | 11 |

A vida total sobe na hora. A vida atual não: Bram estava com 3 e continua com 3, agora de 11.

## Quanto custa subir

Em Regras do jogo, a parte "Custo das vantagens" tem duas opções. Elas leem a mesma fórmula de jeitos diferentes:

- **O número é o custo total** (assim nasce todo jogo). A fórmula diz quanto a vantagem custou até ali. Subir cobra só a diferença.
- **Cada nível é pago à parte.** A fórmula diz o preço daquele nível, e os preços se somam.

| Vantagem | Fórmula | No modo total, cada nível | No modo por nível, cada nível |
|---|---|---|---|
| Riqueza, 3 níveis | `nivel * 5` | 5, 5, 5: **15 ao todo** | 5, 10, 15: **30 ao todo** |
| Saúde de Ferro, 4 níveis | `3` | 3, 0, 0, 0: **3 ao todo** | 3, 3, 3, 3: **12 ao todo** |

**Atenção ao preço fixo.** No modo total, uma fórmula sem `nivel` cobra só o primeiro nível; os outros saem de graça. Das 28 vantagens do jogo padrão que o jogador compra e que têm mais de um nível, 27 são assim. Se não é o que você quer, troque o modo ou escreva `nivel * 3`.

Trocar o modo não mexe no que já foi comprado. Só vale da próxima compra em diante.

O que a classe ou a raça deu começa sem custo, e subir é pago. Bram ganhou Treinamento em Combate Ofensivo da classe:

<img src="imagens/vantagem-na-ficha-celular.webp" alt="Treinamento em Combate Ofensivo aberto no celular: nível 1 de 10, pontos gastos 0, da classe ou raça, e o botão Subir para o nível 2, 4 pontos" width="280">

*"Pontos gastos: 0", porque veio da classe. O botão já diz quanto custa o próximo nível.*

## O que um efeito pode mudar

| Efeito | Exemplo no jogo padrão |
|---|---|
| Atributo, aptidão ou bônus | Treinamento em Combate Ofensivo: +1 no B.B.A por nível |
| Vida total ou essência | Saúde de Ferro: +5 de vida por nível |
| Vida de um membro do corpo | nenhuma; é para o Mestre criar |
| Dado que sobe | Treinamento em Combate Ofensivo: D3 no nível 1, D4 no 2, até D10 no 8 |
| Fórmula | nenhuma; veja o exemplo abaixo |

O valor é uma parte fixa mais uma parte por nível da vantagem. Uma vantagem pode ter vários efeitos: a do ataque tem dois.

Passado o D10, um segundo dado começa do D3. No nível 9, o dado de ataque é 1D10 + 1D3.

### Efeito com fórmula

Serve quando o ganho depende do personagem. Marina cria "Golpe Pesado", com a fórmula `floor(FOR / 4) + nivel_vantagem` somando no B.B.A. Com Força 6:

| Nível da vantagem | Conta | B.B.A de Bram |
|---|---|---|
| sem ela | | 10 |
| 1 | `1 + 1 = 2` | 12 |
| 2 | `1 + 2 = 3` | 13 |

Os sinais e as siglas que valem estão em [Fórmulas](Formulas.md).

### Vantagem que é só texto

Das 73 vantagens do jogo padrão, 22 mudam um número ou um dado sozinhas. As outras 51 são regra de mesa: a ficha mostra o texto, e o grupo aplica. Contra-Ataque é uma delas. Para que uma dessas mude um número, o Mestre cadastra o efeito.

## Os quatro tipos

| Tipo | Quem põe na ficha | Custa pontos? |
|---|---|---|
| Vantagem | o jogador compra | sim |
| Insólitus | só o Mestre | não |
| Desvantagem | o Mestre a qualquer hora; o jogador, só na criação e se o Mestre liberar aquela | não, e pode devolver pontos |
| Título | só o Mestre | não |

O jogador não vê os Insólitus que não tem.

A desvantagem devolve o que o Mestre definir, por nível. Se Saúde Frágil devolver 2, um personagem com 7 pontos vai a 9 ao pegá-la e a 11 no nível 2. No jogo padrão nenhuma devolve nada.

## Tirar uma vantagem

Só o Mestre tira. O efeito sai da ficha e os pontos pagos voltam: sem Saúde de Ferro, Bram volta a 6 de vida e 7 pontos. A exceção é a desvantagem que o jogador escolheu: enquanto a ficha é rascunho, ele mesmo pode desfazer.

O Mestre não consegue excluir do jogo uma vantagem em uso. A recusa diz onde ela está:

> Não é possível excluir: está em uso em 1 ficha (Bram). Troque ou remova nesses lugares e exclua de novo.

## No código

| Quero ver | Onde |
|---|---|
| Comprar, subir e tirar | `FichaVantagemService` |
| Os dois modos de custo | `ModoCustoVantagem` |
| Aplicar cada efeito | `FichaCalculationService` |
| Cadastrar efeitos | `/api/v1/jogos/{jogoId}/configuracoes/vantagens/{id}/efeitos` |
| As vantagens do jogo padrão | `DefaultVantagensProvider` |

**Próximo passo:** ter os pontos nem sempre basta. Veja por que uma vantagem aparece travada, em [Requisitos](Requisitos.md).
