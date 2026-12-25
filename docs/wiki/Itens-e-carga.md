# Itens e carga

*O que um item muda na ficha, e quanto dá para carregar?*

Um item só soma enquanto está equipado, mas pesa sempre, equipado ou na mochila. Quem passa do limite de peso perde Agilidade.

## Um exemplo do começo ao fim

Bram tem Força 6 e Agilidade 3. O kit de guerreiro dele pesa 27,38 kg.

**1. O limite sai da Força.** A fórmula padrão é `total * 8`: `6 × 8 = 48 kg`. Bram está folgado.

**2. Lívia põe uma Cota de Malha na mochila.** São mais 27,2 kg: `27,38 + 27,2 = 54,58 kg`. Passou.

<img src="imagens/carga-na-mochila-celular.webp" alt="Mochila de Bram no celular: carga de 54,58 de 48 kg, barra vermelha e o aviso Agilidade menos 2, alivie 6,58 kg para voltar ao normal" width="280">

*O aviso diz o que Bram perdeu e quantos quilos precisa largar.*

**3. A Agilidade cai, e leva junto o que depende dela.**

| | Antes | Com 54,58 kg | Conta |
|---|---|---|---|
| Agilidade | 3 | 1 | −2 pelo peso |
| B.B.A | 10 | 9 | a fórmula vai de 3 para `(6 + 1) / 3 = 2,33`, que vira 2 |
| Esquiva | 1 | 0 | `1 / 5 = 0,2` vira 0 |
| Reflexo | 1 | 0 | `1 / 3 = 0,33` vira 0 |

Ao largar a cota, tudo volta.

## As faixas de excesso

| Peso | Para Bram | No jogo padrão, perde |
|---|---|---|
| Até o limite | até 48 kg | nada |
| Acima do limite | mais de 48 kg | 2 de Agilidade |
| Acima de uma vez e meia | mais de 72 kg | 5 de Agilidade |

- **Exatamente no limite não perde nada.** Com 48 kg, Agilidade 3. Com 48,01, Agilidade 1.
- **As faixas não somam.** Com 74,98 kg, Bram perde 5, e não 7.
- **Força passageira também conta.** Um ajuste de +3 em Força leva o limite a `9 × 8 = 72 kg`.

O peso de cada item é multiplicado pela quantidade. O Mestre muda as faixas, o que cada uma tira e o atributo que define o limite, ou desliga o peso inteiro.

## O que um item equipado pode somar

| Efeito | Exemplo do jogo padrão |
|---|---|
| Bônus | Couro Batido: +2 em Defesa |
| Atributo | Anel da Força +1 |
| Vida ou essência | Amuleto de Saúde: +5 de vida |

O Mestre também pode criar efeitos em aptidão, com dado ou com [fórmula](Formulas.md).

Com o Couro Batido equipado, a Defesa de Bram vai de 4 a 6. **Não há limite de peças:** se ele equipar também uma Cota de Escamas, que dá +4, a Defesa vai a 10. Se duas armaduras juntas não fazem sentido na sua mesa, combine com o grupo.

## Por que não consigo equipar?

| A ficha diz | O que falta |
|---|---|
| Precisa do nível 4 | o nível mínimo do item |
| Precisa de Força 9 | um valor na ficha |
| Precisa ser da classe Mago ou Ladrão | uma das classes aceitas |
| Item quebrado não pode ser equipado. | o Mestre restaurar a durabilidade |

Bram pode carregar a Cota de Malha no nível 3, mas só vesti-la no 4.

Parece com os [requisitos de vantagem](Requisitos.md), com duas diferenças:

| | Requisito de vantagem | Requisito de item |
|---|---|---|
| Pede dois atributos | basta um | **precisa dos dois** |
| Conta a Força de um ajuste, de raça ou de outro item | não | **sim** |

Assim, com +3 de Força por um ajuste, Bram chega a 9 e atende a um item que pede Força 9. Para classe e raça, basta uma das listadas nos dois casos.

O item não conta a favor dele mesmo. E, depois de equipado, não sai sozinho se o personagem deixar de atender.

## Quem pode pôr um item na mochila

A raridade decide. No jogo padrão, o jogador pega sozinho só os itens de raridade Comum. Os outros vêm do Mestre:

> Jogadores não podem adicionar itens de raridade 'Incomum' ao inventário.

Só o Mestre cria um item avulso, que não está no catálogo.

## Itens que se gastam

- **Durabilidade.** A Espada Longa +1 tem 10. Quando o Mestre a leva a 0, ela quebra e sai da mão, e o B.B.A de Bram cai de 11 para 10. Restaurada, volta para 10 de durabilidade, mas é preciso equipar de novo.
- **Consumíveis.** Usar uma poção tira 1 da quantidade e **não cura sozinho**. "Recupera 10 de vida" é um lembrete: some a vida na aba Sessão.

## No código

| Quero ver | Onde |
|---|---|
| Limite, faixas e penalidade | `CargaService` |
| Adicionar, equipar e desgastar | `FichaItemService` |
| Requisito de item | `AvaliadorRequisitosItem` |
| As faixas do jogo | `/api/v1/jogos/{id}/faixas-carga` |
| O catálogo padrão | `DefaultItensProvider` |

**Próximo passo:** o peso é só um dos jeitos de perder números por um tempo. Veja os outros em [Condições](Condicoes.md).
