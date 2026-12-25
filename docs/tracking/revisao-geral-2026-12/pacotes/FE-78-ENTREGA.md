# Gralha · FE-78 (tela das dificuldades de NPC): PRONTO, falta a revisão

Worktree wt-fe-dif, branch fix/fe-dificuldades, sem push. Árvore limpa.

Commits sobre 0df42f9:
- af3d4ca feat(npc): gravar e excluir dificuldades de NPC
- d90aef2 feat(config): tela das dificuldades de NPC
- 389c19b feat(npc): link para cadastrar dificuldades no NPC novo

diff --stat: 11 arquivos, +665 / -9.

## Checks
- Vermelho antes: 2 arquivos de spec falhando (tela inexistente; link ausente).
- Fim, uma execução: 5 specs (tela, npcs, menu, config-api, voltar-fecha.cobertura), 146/146.
- tsc app 0; ng build 0; eslint sem erros.
- tsc dos specs sai com erros que não são deste pacote (ex.: TS4111 em linhas antigas de npcs.component.spec).
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum

## Prova no navegador (Chrome sem janela, jar qa-58, banco e portas próprios, já derrubados)
- Jogo novo: 10 dificuldades, 7 atributos.
- Criar (os 7 gravados), editar com Enter sem sair do campo (FOR 21), nome repetido (mensagem do servidor, diálogo aberto).
- Lista e edição a 390, 360 e 1440, claro e escuro: sem rolagem lateral.
- NPC com a dificuldade: preenchido FOR 21, mudado para 30 antes de criar, gravado 30.
- Jogo com todas excluídas: link no NPC leva à tela; vazio certo.
- Depois dessa rodada passei os atributos para antes da descrição e tirei a coluna Ordem. Refeito só o diálogo novo a 390 e 360, claro: 7 de 7 à vista a 390; 6 de 7 a 360 (o 7º rola).
- NPC só a 390 claro.
- Um 404 no console na rodada completa; nenhuma resposta 404 apareceu na página nem no log do servidor. Origem não confirmada.

## Onde difere do texto do pacote
- Sem coluna "Ordem": a tabela base esconde ordemExibicao em todas as telas.
- Vazio: título é o da tabela base; a frase pedida aparece como descrição.
- Chaves de ajuda já existiam; ajuda.textos.ts não mudou.
- Aviso "mudou em outro lugar": só quando os dados chegam diferentes (a própria gravação não avisa).

## Sugestão (não fiz)
- No diálogo de NPC a 390, o X fica no meio do cabeçalho.

Prints: entregas/gralha-prints/
