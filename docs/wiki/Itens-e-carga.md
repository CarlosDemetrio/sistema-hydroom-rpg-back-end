# Itens e carga

*O que um item muda na ficha, e quanto dá para carregar?*

Um item só soma enquanto está equipado, mas pesa sempre, equipado ou na mochila. Quem passa do limite de peso perde Agilidade.

## Um exemplo do começo ao fim

Bram tem Força 6 e Agilidade 3. O kit de guerreiro dele, com a Espada Longa e o Escudo de Aço, pesa 13,6 kg.

**1. O limite sai da Força.** A fórmula padrão é `total * 8`: `6 × 8 = 48 kg`. Bram está folgado.

**2. Lívia pede que Bram leve duas Cotas de Malha na mochila.** São mais 18 kg cada: `13,6 + 18 + 18 = 49,6 kg`. Passou.

**3. A Agilidade cai, e leva junto o que depende dela.**

| | Antes | Com 49,6 kg | Conta |
|---|---|---|---|
| Agilidade | 3 | 1 | −2 pelo peso |
| B.B.A | 10 | 9 | a fórmula vai de 3 para `(6 + 1) / 3 = 2,33`, que vira 2 |
| Esquiva | 1 | 0 | `1 / 5 = 0,2` vira 0 |
| Reflexo | 1 | 0 | `1 / 3 = 0,33` vira 0 |

Ao largar uma das cotas, tudo volta.

## As faixas de excesso

| Peso | Para Bram | No jogo padrão, perde |
|---|---|---|
| Até o limite | até 48 kg | nada |
| Acima do limite | mais de 48 kg | 2 de Agilidade |
| Acima de uma vez e meia | mais de 72 kg | 5 de Agilidade |

- **Exatamente no limite não perde nada.** Com 48 kg, Agilidade 3. Com 48,01, Agilidade 1.
- **As faixas não somam.** Com quatro cotas são 85,6 kg, e Bram perde 5, não 7.
- **Força passageira também conta.** Um ajuste de +3 em Força leva o limite a `9 × 8 = 72 kg`.

O peso de cada item é multiplicado pela quantidade. O Mestre muda as faixas, o que cada uma tira e o atributo que define o limite, ou desliga o peso inteiro.

## O que um item equipado pode somar

| Efeito | Exemplo do jogo padrão |
|---|---|
| Bônus | Couro Batido: +2 em Defesa |
| Atributo | Anel da Força: +2 em Força |
| Vida ou essência | Amuleto de Saúde: +5 de vida |
| Aptidão | Ferramentas de Ladrão: +2 em Operação de Mecanismos |
| Dado | Espada Longa: 1D6 de Corte |

Um efeito também pode tirar: a Placa Completa dá −3 em Furtividade. E o Mestre pode criar efeitos com [fórmula](Formulas.md).

Com o Couro Batido equipado, a Defesa de Bram vai de 4 a 6. **Não há limite de peças:** se ele equipar também uma Cota de Escamas, que dá +4, a Defesa vai a 10. Se duas armaduras juntas não fazem sentido na sua mesa, combine com o grupo.

## Por que não consigo equipar?

| A ficha diz | O que falta |
|---|---|
| Precisa do nível 3 | o nível mínimo do item |
| Precisa de Força 9 | um valor na ficha |
| Precisa ser da classe Mago ou Ladrão | uma das classes aceitas |
| Item quebrado não pode ser equipado. | o Mestre restaurar a durabilidade |

Bram pode carregar a Cota de Malha no nível 2, mas só vesti-la no 3.

Parece com os [requisitos de vantagem](Requisitos.md), com duas diferenças:

| | Requisito de vantagem | Requisito de item |
|---|---|---|
| Pede dois atributos | basta um | **precisa dos dois** |
| Conta a Força de um ajuste, de raça ou de outro item | não | **sim** |

Assim, com +3 de Força por um ajuste, Bram chega a 9 e atende a um item que pede Força 9. Para classe e raça, basta uma das listadas nos dois casos.

O item não conta a favor dele mesmo. E, depois de equipado, não sai sozinho se o personagem deixar de atender.

## O catálogo de um jogo novo

Um jogo novo nasce com 194 itens, o equipamento inicial das 12 classes e os preços em Prata: a Adaga vale 60. O Mestre muda, apaga e cria à vontade. Jogos que já existiam continuam como estavam. Em "Atualizar itens prontos", o Mestre vê o que o catálogo mudou e atualiza os itens que não alterou; os alterados ficam como estão. Um item equipado também pode aumentar ou diminuir a carga máxima, em kg.

## Quem pode pôr um item na mochila

A raridade decide. No jogo padrão, o jogador pega sozinho só os itens de raridade Comum. Os outros vêm do Mestre:

> Jogadores não podem adicionar itens de raridade 'Incomum' ao inventário.

Só o Mestre cria um item avulso, que não está no catálogo.

## Itens que se gastam

- **Durabilidade.** O Couro Batido tem 15. Quando o Mestre leva a durabilidade a 0, ele quebra e sai do corpo, e a Defesa de Bram volta de 6 para 4. Restaurado, volta para 15 de durabilidade, mas é preciso equipar de novo.
- **Consumíveis.** Usar uma poção tira 1 da quantidade e **não cura sozinho**. "Recupera 10 de vida" é um lembrete: some a vida na aba Sessão.

## No código

| Quero ver | Onde |
|---|---|
| Limite, faixas e penalidade | `CargaService` |
| Adicionar, equipar e desgastar | `FichaItemService` |
| Requisito de item | `AvaliadorRequisitosItem` |
| As faixas do jogo | `/api/v1/jogos/{id}/faixas-carga` |
| O catálogo padrão | `defaults/itens-padrao.json`, lido por `CatalogoPadraoDeItens` |

**Próximo passo:** o peso é só um dos jeitos de perder números por um tempo. Veja os outros em [Condições](Condicoes.md).
