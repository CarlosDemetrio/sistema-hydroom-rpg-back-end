# Entrega BE-54, travas (Mealheiro)

Branch fix/be-juncao-4, commit 6a92151c. Sem push. Árvore limpa.

## O que mudou
- Lançar, trocar e o dinheiro do kit travam as moedas em ordem de id (compartilhada) antes de ler os valores.
- Criar, mudar, excluir, reordenar e importar moeda travam todas as do jogo em ordem de id antes de ler.
- Impasse ou trava esgotada no banco: 409 "Outra mudança aconteceu ao mesmo tempo. Tente de novo."

## Prova de 20 s (roteiro do Cunho, só travas, PostgreSQL 16 próprio)
3 rodadas: 0 impasses (antes, 21). Saldo igual à soma do extrato, nenhum negativo.
As recusas "Você tem N de Prata" são o saldo que a própria prova esgota.

## Testes
- Vermelho antes: 3 de ordem de trava (H2 e PostgreSQL) e o 409 (vinha 500).
- Uma execução, dinheiro, moedas e erros: 163, 0 falhas, 1 pulado (trava esgotada, só no PostgreSQL).
- CarteiraConcorrencia no PostgreSQL: 10/10, com a trava esgotada.
- A cópia do CunhoProvaTest saiu da worktree; servidor de banco derrubado.

## Para saber
- O 409 vale para todo o sistema, não só moedas.
- Mexer na configuração de moedas agora espera os lançamentos em curso no jogo, e vice-versa.
