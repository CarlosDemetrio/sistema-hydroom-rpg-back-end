# BE-41 · limite da sorte (`083db756`) — APROVADO

- A regra está no único pedido que grava sorte (`PUT /fichas/{id}/aptidoes`). Os outros usos no código só copiam o valor (duplicar ficha e simulação).
- Fora de −999 a 999 dá 400 com o motivo; os extremos passam; ficha com valor antigo abre, salva a base e aceita a correção. Os 2 testes do autor passam.
- O diff tem só a validação e o teste. Junta sem conflito com `fix/revisao-geral` e `fix/be-itens-uso`.

**Para saber:** a sorte enviada pelo Jogador é ignorada, mas agora fora da faixa dá 400 no pedido inteiro. Na leitura da tela, o assistente e a subida de nível não a reenviam.

A tabela de campos sem máximo da entrega é decisão do dono; não faz parte deste item.
