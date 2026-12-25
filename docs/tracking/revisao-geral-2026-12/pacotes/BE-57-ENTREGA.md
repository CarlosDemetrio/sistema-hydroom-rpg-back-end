# BE-57 · efeito por fórmula em vantagem passa a calcular

Worktree `wt-be-form`, branch `fix/be-efeito-formula`, sobre `5f2eae55`. Sem push. Árvore limpa.

## Commits
- `84c9a40e` grava o alvo (atributo ou bônus, conferido do jogo; opcional)
- `8a6e458b` calcula pelo caminho das fórmulas de item
- `0dd349f3` recusa fórmula inválida quando há alvo
- `6dbadc48`, `850a1758`, `a42e458e` testes de uso, exportar/importar, duplicar e condição

`diff --stat`: 6 arquivos, +415 / -44 (158 linhas de produção). Sem coluna nova.

## Checks
`um-teste.sh ./mvnw -B test` (vantagem, cálculo, item, condição, duplicar, exportar/importar, uso, recálculo): **549 testes, 0 falhas, BUILD SUCCESS**.
Vermelho antes: 4 de 6 falhavam no código antigo. Não é a suíte inteira.

## Portões
- `jev-gate` (pacote + diff + log): `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`
- `jev-decide gate` (resumo): `VERIFY_MORE conf=0.6 scope_creep=0.2 security=0.12` — **não chegou ao COMPLETE ≥ 0,90**. Passar pela revisão antes de integrar.

## Fichas existentes
Caso com os 8 tipos de efeito (fórmula sem alvo) muda exatamente o mesmo antes e depois: passa no código antigo e no novo.
Efeitos já gravados com alvo descartado continuam sem alvo, só descrição; as vantagens padrão também. Só ganha conta quem for recriado com alvo (não há edição de efeito: apagar e criar).
Exceção teórica: um efeito de fórmula que já tenha alvo no banco (só possível por arquivo de importação editado à mão) passa a calcular. Não conferi o banco.

## Condições temporárias
A ordem não mudou: a parcela da condição continua à parte. Atenção: como nas fórmulas de item, a fórmula **lê** os atributos já com a condição (Força com -1 entra no bônus calculado a partir dela).

## Exemplo
`POST /api/v1/jogos/{jogoId}/configuracoes/vantagens/{vantagemId}/efeitos`
```json
{"tipoEfeito": "FORMULA_CUSTOMIZADA", "atributoAlvoId": 12, "formula": "nivel_vantagem * 2"}
```
(bônus derivado: `bonusAlvoId` no lugar de `atributoAlvoId`; os dois juntos são recusados)

Parcela em `resumo.origens.atributos[].origens[]`, vantagem no nível 3:
```json
{"origem": "VANTAGEM", "nome": "Braço de Ferro", "valor": 6, "insolitus": false,
 "formula": "nivel_vantagem * 2", "atributos": null}
```
Recusa: `{"message": "Fórmula usa siglas que não existem: total"}`

## FE-77
A tela **não repete essa conta**: `core/calculo` não refaz efeitos de vantagem e `casos-calculo.json` não muda. Falta, em `efeito-form.component.ts`:
1. A dica oferece `total` e `base`, que o servidor agora recusa. Trocar por: siglas dos atributos, `nivel` (do personagem) e `nivel_vantagem`; placeholder `nivel_vantagem * 2`.
2. O alvo é obrigatório na tela e opcional no servidor. Sugiro opcional, com o texto "sem campo alvo, é só descrição".
3. Mostrar a mensagem do servidor quando a fórmula for recusada (conferir).
4. Na lista de efeitos, indicar "só descrição" nos de fórmula sem alvo.
5. A parcela agora pode vir com `origem: VANTAGEM` **e** `formula`: conferir como a origem do número a mostra. Ao distribuir pontos, o valor por fórmula só atualiza com a resposta do servidor (igual a item).

## Sugestão (fora do pacote)
Excluir um atributo citado só no texto de uma fórmula de item ou vantagem não é barrado (a conta vira zero); hoje só as fórmulas de bônus protegem.
