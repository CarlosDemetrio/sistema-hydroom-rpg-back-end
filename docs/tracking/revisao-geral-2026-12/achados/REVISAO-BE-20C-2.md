# BE-20C, reconferência: AJUSTES, um pequeno commit (3a, Goniômetro)

Revisado: `bdbcca74..f8b1014b`, em clone próprio. Os quatro ajustes e os três miúdos estão certos. O caso que o autor deixou **é furo**, e a conversão da escolhida em desvantagem da raça deixou um detalhe de nível.

## Ajustes

**1. O caso do autor: raça perdoada pelo Mestre vira desvantagem que rende pontos.**
`service/FichaVantagemService.java:128` (`comprar`)

Com uma raça que dá Corpo Fraco e devolução 5, o Mestre retira a desvantagem e o jogador a escolhe em rascunho. Duas consequências, ambas provadas:
- O saldo vai de 10 para 15, contra a regra de que a dada por raça ou classe não devolve ponto.
- Se o jogador depois a retira, a linha é apagada e a raça concede de novo. A retirada do Mestre é desfeita sem ele saber.

Correção: em `comprar`, logo depois de `exigirRascunho`, recusar ao jogador (422) a desvantagem que a raça ou a classe atuais já dão até o nível da ficha. Sugestão de mensagem: "Sua raça ou classe já dá esta desvantagem". O conjunto já é calculado em `trocarPreDefinidas`; basta extraí-lo para um método. A lista de disponíveis precisa mostrar o mesmo motivo, com `podeComprar=false`. O Mestre continua podendo dar.

**2. A escolhida que vira da raça mantém o nível que o jogador tinha subido.**
`service/VantagemAutoConcessaoService.java:130`

Quem sobe Saúde Frágil ao nível 3 e depois pega a raça que a dá fica no nível 3, sem pontos e sem poder retirar. Pegando a raça primeiro, ficaria no nível 1. Correção: `setNivelAtual(1)` junto com a origem e a devolução 0.

Testei as duas correções só no meu clone: as três sondas novas passaram, e as classes FichaDesvantagem e VantagemAutoConcessao seguiram verdes. O motivo na lista eu não escrevi nem testei.

## Reconferência

| Item | Resultado |
| --- | --- |
| Livrar-se da desvantagem da raça | Corrigido, nos dois caminhos |
| Escolher antes da raça rende pontos | Corrigido, saldo 10 nas duas ordens |
| Subir a não permitida, ou com saldo negativo | Corrigido. Recusar só quando a devolução diminui é leitura correta |
| Importação com custo | Corrigido, grava "0" |
| Miúdos: motivo na lista, "pegou" ou "deu", pontos de 0 a 100 | Certos |

Sem pedido de mudança: no caso do saldo negativo ao subir, a lista ainda mostra `podeComprar=true`. O pedido é recusado com mensagem clara.

## Testes

- Do projeto, a entrega e classes vizinhas: 123, nenhuma falha.
- Minhas 15 sondas anteriores: todas passaram, incluindo as de concorrência e CHECK no PostgreSQL 16.
- Sondas novas: 3, todas reprovadas no código entregue (duas do ajuste 1, uma do ajuste 2).
- O merge trouxe o BE-32 corrigido para este intervalo. Rodei ExcessoDePeso (12, verdes), mas **não o reconferi aqui**. Também não rodei a suíte geral.

Não editei a worktree do autor nem commitei. O contêiner que criei foi removido. As sondas estão em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/goniometro-provas-be20c2/`.
