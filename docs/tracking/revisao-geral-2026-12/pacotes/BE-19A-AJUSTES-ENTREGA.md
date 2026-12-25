# Faro · ajustes das condições temporárias · pronto

Branch `fix/be-condicoes`, worktree `wt-be-cond`, sem push e limpa.

| Commit | Item |
|---|---|
| 9f01c29b | 1 · lote e rodada travam todas as fichas em ordem de id e só depois leem regras, condição e duração |
| 1bebd3c8 | 2 · condição travada ao aplicar (uma e lote), editar e excluir; ordem sempre fichas → condição |
| 36d049a6 | 3 · só o Mestre retira de morta ou abandonada, sem recalcular; `podeRemover` falso para o jogador |
| 61e6409f | 4 · id da rodada passa a `acaoId:fichaId` |

`git diff --stat cc59e31e HEAD`: 8 arquivos, +413 −20. JSON igual, fora o `podeRemover`.

## Provas
- Vermelho antes de cada item (`faro-vermelho1..5.log`). No item 2, a edição que grava a linha da condição deu `Deadlock detected` enquanto só aplicar e excluir travavam.
- Final: 174 testes, 0 falhas, 2 pulados (`ListasDoBanco*`), BUILD SUCCESS (`faro-final.log`).
  Foram duas execuções: a primeira reprovou em `VersaoDasRegrasTest`, que lista as gravações de configuração e não tinha os novos `atualizar` e `deletar` da condição.
- PostgreSQL 16 meu (porta 5493, container já removido): 6 de corrida + 17 cenários do revisor, 23 verdes; 90 pedidos misturados, 18 de cada tipo, todos OK (`faro-pg.log`).
  A edição do cenário do revisor passou a mudar também o nome, para gravar a linha da condição. O arquivo dele foi só copiado e depois apagado.

## Para saber
- Editar condição agora trava as fichas em jogo do jogo, mesmo quando muda só nome ou cor.
- Ficha criada no meio de uma edição fica fora da trava; aplicar nela nesse instante ainda poderia dar impasse (não testado).
- Não conferi a tela: ver se o botão de retirar aparece em morta ou abandonada para o Mestre (`podeEscrever` é falso nelas).
- O `jev-gate` por pacote não foi rodado: não há arquivo de pacote; usei `jev-decide gate`.
