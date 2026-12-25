# BE-14A · kit inicial no servidor: AJUSTES

Revisado: `547bf938..38ebb68c` mais o acréscimo `92f2ff9d`. São 3 ajustes; o resto passou. A worktree do autor não foi tocada.
Caminhos relativos a `src/main/java/br/com/hydroom/rpg/fichacontrolador/service/`; linhas na `92f2ff9d`.

## Ajustes

**1. Equipar pela Mochila durante a troca de escolha traz de volta o item removido, e a escolha nova se perde.** `FichaItemService.java:211` (equipar), `:240` (desequipar), `:266` (durabilidade), `:313` (remover)
- Esses métodos leem o `FichaItem` antes da trava da ficha. Se o kit remove o item nesse intervalo, a gravação atrasada escreve a linha inteira e apaga o `deleted_at`.
- Sonda (PostgreSQL 16): 25 rodadas de "equipar a Espada" junto com "trocar para o Machado". Todos os pedidos responderam ok, e em **24** a ficha ficou com os dois itens do grupo.
- No salvar seguinte fica a Espada, a opção antiga: sai o Machado, que o jogador escolheu por último.
- Só reproduzi em equipar. Desequipar e durabilidade têm a mesma leitura antes da trava. Remover x trocar: 25 rodadas sem erro, mas convém a mesma ordem.
- Correção: chamar `fichaRepository.findByIdParaAlterar(fichaId)` antes de `buscarFichaItem` nos quatro. O contrato dos endpoints não muda.

**2. O PUT do kit equipa item quebrado.** `KitInicialService.java:193`; o GET também diz que pode, em `KitInicialFichaService.java:145`
- Sonda: item do kit com durabilidade 0 e desgaste ligado. A Mochila recusa ("Item quebrado não pode ser equipado."); o PUT devolve `equipado=true`, `podeEquipar=true`, `motivos=[]`. O bônus não entra na conta, então a tela mostra equipado sem efeito.
- Correção: com `DURABILIDADE` ligada e `duracaoAtual == 0`, não equipar, e devolver `podeEquipar=false` com o motivo "Item quebrado".

**3. Mestre transforma um fixo em opção e a escolha do jogador some.** `KitInicialService.java:128-133`
- Sonda: Espada fixa, jogador escolheu Lança no grupo 1. O Mestre passa a Espada para o grupo 1. O GET já mostra Espada como escolhida, e no salvar seguinte a Lança é removida, sem aviso.
- Causa: todo item entregue vale como escolha, e o `findFirst` fica com a linha de menor id.
- Correção: com mais de uma opção entregue no mesmo grupo, manter a de `FichaItem` mais recente, no `reconciliar` e no `escolhidoId` (`KitInicialFichaService`, `responder`). Isso não substitui a trava do ajuste 1.

Cada ajuste pede um teste; o 1 precisa de duas transações reais.

## Decisão sua (não bloqueia)
**Cópia de ficha concluída volta a receber o kit.** `FichaService.duplicar` cria a cópia em RASCUNHO. Sonda: ficha ATIVA sem itens de kit (como as anteriores a esta entrega), duplicada; ao salvar, a cópia ganhou os fixos, e ao concluir foi cobrada a escolha dos grupos. Segue a letra do pacote ("entrega só em RASCUNHO"), mas personagem ou NPC antigo copiado ganha item que o original não tem. Se não quiser isso, a cópia de ficha fora do rascunho precisa de uma marca própria: `kitPulado` hoje só vale para NPC.

## Passou nas sondas

| Ponto | Resultado |
|---|---|
| PUT repetido e simultâneo | 50 pedidos, todos ok; 0 duplicados, sempre 1 item por grupo |
| PUT x troca de classe | 24 pedidos: 17 ok e 7 recusados com 422 (escolha da classe antiga); nada sobrou do kit antigo |
| Classe ida e volta 3x, raça ida e volta | sem duplicar nem perder fixo; números voltam ao início. A escolha do grupo se perde na ida, como o pacote manda |
| Remover pela Mochila no rascunho | o fixo volta no próximo salvar, como a entrega avisa |
| Outro jogo, origem trocada, jogador banido | 422 na escolha e no equipar; banido recebe 403 no GET e no PUT; item de outro jogo não entra no kit da raça |
| Ficha alheia e NPC | 403, pelo teste do autor, que rodei |
| Mestre exclui a opção escolhida | vira pendência; PUT com a escolha velha dá 422; o item sai no próximo salvar |
| Requisito perdido na troca de classe | o item sai no PUT seguinte; ver observação |
| Peso e penalidade | PUT repetido e recálculo dão os mesmos números; GET igual ao PUT |
| Ordem nova em `completar` | classe excluída: recusa por ficha incompleta, não conclui |
| Exportar e importar | kit da raça vai inteiro e aponta para o jogo novo; reimportar não duplica; arquivo antigo importa |
| Ficha antiga | ATIVA não recebe nada; rascunho recebe no primeiro PUT ou salvar |
| Acréscimo `92f2ff9d` | um 422 só, com 7 campos da ficha e 2 do kit; só kit pendente mantém a mensagem do kit |

## Observações (sem pedido)
- Saldo de pontos excedido ainda aparece só depois de resolver ficha e kit: o acréscimo junta os campos obrigatórios, não os pontos.
- Trocar de classe no rascunho mantém equipado, com o bônus, um item que deixou de atender o requisito, até o próximo PUT ou concluir. É o que o pacote prevê.
- A penalidade de peso conta no requisito: Agilidade 10 com carga excedida não equipa item que pede 10.

## O que rodei
- Pela fila `um-teste.sh`, na `92f2ff9d`: minhas 12 sondas (10 em H2, 2 em PostgreSQL próprio, já removido) e 3 classes do autor (`KitInicialIntegrationTest`, `KitInicialContratoIntegrationTest`, `RacaEquipamentoInicialServiceIntegrationTest`): 20 testes, 0 falhas.
- As sondas registram o comportamento, não são testes de aprovação. Estão em `/private/tmp/claude-501/s/103668491166/scratchpad/kit/src/test/java/br/com/hydroom/rpg/fichacontrolador/service/SondaKitTest.java` e, na mesma pasta, `SondaCorridaTest.java`.
- Não rodei a suíte geral, nem a subida sobre banco já povoado (só li o relato do autor). Na sonda de peso a conclusão foi barrada pelo saldo de pontos, então não medi os números depois de uma conclusão com sucesso sob penalidade.

## Decisões do Orquestrador (24/12, 22:34)
- Ajustes 1, 2 e 3: corrigir como sugerido.
- Cópia de ficha que não está em rascunho é igual à original: não recebe nem cobra kit (marca própria na cópia, também para personagem de jogador). Cópia de rascunho segue o kit normalmente.
