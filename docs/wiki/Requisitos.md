# Requisitos

*Por que não consigo pegar esta vantagem?*

Porque falta um requisito ou faltam pontos, e a tela diz qual. Ao comprar, as vantagens travadas ficam em "Ainda não", cada uma com o motivo.

## Um exemplo do começo ao fim

Lívia quer Domínio de Força para Bram. Tem 7 pontos e ela custa 2, mas está travada:

<img src="imagens/vantagem-travada-celular.webp" alt="Aba Ainda não da compra de vantagens, com Domínio de Força, 2 pontos, e o motivo ao lado de um cadeado: Requer Capacidade de Força Máxima nível 1, você tem 0" width="280">

*O motivo, ao lado do cadeado, diz o que falta e quanto Bram já tem.*

1. Ela compra Capacidade de Força Máxima, que custa 6. Sobra 1 ponto.
2. O requisito está cumprido, e o motivo muda para "Falta 1 ponto".
3. Quando Bram ganhar mais um ponto, a compra é liberada.

## O que pode ser pedido

| Pede | O que conta | O motivo na tela |
|---|---|---|
| Outra vantagem | o nível dela | Requer Capacidade de Força Máxima nível 1 (você tem 0) |
| Atributo | os pontos distribuídos e os ganhos por nível | Requer Força 8 (você tem 6) |
| Aptidão | só os pontos distribuídos | Requer Guarda 2 (você tem 0) |
| Nível | o nível do personagem | Requer nível 5 (você está no 3) |
| Classe ou raça | a da ficha | Exclusiva da classe Ladrão (a ficha é Guerreiro) |

**Força emprestada não conta.** Com um ajuste de +3, a Força de Bram vai a 9, e a vantagem que pede 8 continua travada: para o requisito, ele tem 6. O mesmo vale para o que vem de raça, vantagem ou item.

## Quando há mais de um

**Do mesmo tipo, basta um. De tipos diferentes, precisa de todos.** Marina põe três requisitos em Contra-Ataque:

| Requisito | Bram | |
|---|---|---|
| Força 8 | 6 | não |
| Agilidade 3 | 3 | sim |
| Nível 5 | 3 | não |

Os dois atributos são do mesmo tipo, e a Agilidade resolve por ambos. O nível é outro tipo, e segura a compra: "Requer nível 5 (você está no 3)".

Quando nenhum do grupo é atendido, o motivo mostra as saídas: "Requer Força 8 (você tem 6) ou Agilidade 5 (você tem 3)".

## Quando é conferido

- **Ao comprar e a cada nível comprado.** Se o requisito deixou de valer, subir é recusado.
- **Perder o requisito não tira a vantagem.** Ela fica na ficha com o efeito valendo, mas não sobe até o requisito voltar.
- **Raça e classe também são conferidas ao concluir a criação.** Quem trocou de classe e ficou com uma vantagem exclusiva da antiga só conclui depois que o Mestre a tirar ou a classe voltar.
- **O Mestre segue a mesma regra numa vantagem comum**, até para um NPC. Desvantagem, título e Insólitus ele dá sem requisito.

## Para o Mestre: a descrição não trava nada

Só vale o que está cadastrado em "Quem pode ter" e em "Outros pré-requisitos", ao editar a vantagem. Escrever "Requer" na descrição é só um lembrete para a mesa.

O jogo padrão tem muitos desses lembretes. A descrição de Treinamento Lógico diz "Requer Raciocínio (B.RAC) 5+", e Bram, com Raciocínio 0, compra sem aviso. Só três vantagens já vêm com requisito que trava:

| Vantagem | Pede |
|---|---|
| Domínio de Força | Capacidade de Força Máxima |
| Domínio de Vigor | Tenacidade |
| Ação em Cadeia | Ataque Adicional |

Raciocínio é um bônus, e bônus não pode ser pedido. Para chegar perto, peça o atributo da fórmula dele, a Inteligência.

Duas proteções ao cadastrar:

- **Círculo é recusado.** Se Domínio de Força pede Capacidade de Força Máxima, o contrário dá erro: "Adicionar este pré-requisito criaria uma dependência circular entre vantagens."
- **Segredo continua segredo.** Se o requisito é um Insólitus que o jogador não conhece, ele lê só "Tem um requisito que só o Mestre conhece".

## No código

| Quero ver | Onde |
|---|---|
| Conferir e escrever o motivo | `FichaVantagemService` |
| Cadastrar, e recusar o círculo | `VantagemConfiguracaoService` |
| Raça e classe ao concluir | `FichaValidationService.validarVantagensDoPerfil` |
| O que cada ficha pode comprar | `GET /api/v1/fichas/{id}/vantagens/disponiveis` |

**Próximo passo:** para ver como a compra muda os números da ficha, volte a [Vantagens e efeitos](Vantagens-e-efeitos.md).
