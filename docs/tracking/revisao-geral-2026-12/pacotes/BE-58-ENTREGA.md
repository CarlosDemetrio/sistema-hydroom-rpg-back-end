# BE-58 · jogo nasce com dificuldades de NPC

Worktree `wt-be-form`, branch `fix/be-dificuldades`, sobre `a42e458e`. Sem push. Árvore limpa.

## Commits
- `5b405a7e` 10 modelos criados na inicialização, depois dos atributos; sigla ausente é pulada
- `9cdba576` excluir atributo tira as linhas dele das dificuldades, na mesma transação (exclusão de fato, pela chave única)
- `bcd7f3e8` consultar dificuldade com atributo já excluído não falha (dava 500)
- `4859ef46` ajuste de 2 testes antigos

`diff --stat`: 13 arquivos, +259 / -6. Sem coluna nova.

## Checks
`um-teste.sh ./mvnw -B test` (dificuldade, inicialização, duplicar, exportar/importar, configuração, jogo, contrato, uso, exclusão): **691 testes, 0 falhas, 2 pulados, BUILD SUCCESS**. Não é a suíte inteira.
Vermelho antes: item 1 (lista vazia), item 2 (409), item 3 (500).

## Portões
`jev-gate`: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`. `jev-decide gate`: ver o fim da mensagem ao dono.

## Testes antigos mudados
- `ConfiguracaoEmUsoIntegrationTest`: exigia o bloqueio por dificuldade, que o pacote manda tirar.
- `VersaoDasRegrasTest`: entrou `AtributoConfiguracaoService.deletar` na lista, com teste do aviso de regras.

## Escolha minha, para o dono rever
Os nomes precisam ser únicos por jogo, então ficaram `Fácil (Físico)` … `Chefe (Mágico)` (físicos 1 a 5, mágicos 6 a 10). Sem descrição. Números só os da tabela.

## Duplicar e exportar/importar
Duplicar copia as do jogo de origem, sem somar as de fábrica; jogo antigo sem dificuldades gera cópia sem. Importar em jogo novo ignora as de mesmo nome e **mantém os valores de fábrica do destino**, mesmo que o arquivo traga outros.

## Para saber
- Jogos já criados não recebem nada.
- O atributo recriado depois não volta sozinho para as dificuldades.
- Num jogo novo, FOR e outros seguem presos por raça, vantagem e item de fábrica; AST sai.
- FE-78: os novos jogos já vêm com as 10, 7 atributos cada.
