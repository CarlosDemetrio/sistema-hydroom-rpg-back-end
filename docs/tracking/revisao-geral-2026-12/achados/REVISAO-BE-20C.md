# BE-20C, desvantagens: AJUSTES (3a, Goniômetro)

Revisado: `631c4e6a..bdbcca74`, em clone próprio. O saldo está bem protegido: não achei como repetir a devolução de pontos, nem em sequência nem com pedidos ao mesmo tempo. O problema está no encontro da desvantagem com a raça ou a classe. São dois ajustes que valem segurar a entrega e dois pequenos. Os três miúdos combinados ainda não chegaram e não entram aqui.

## Ajustes

**1. O jogador consegue se livrar da desvantagem da raça ou da classe.**
`service/FichaVantagemService.java:317` (`revogarVantagem`) com `service/VantagemAutoConcessaoService.java:140` (`concederSeNaoExiste`)

Provei dois caminhos, com uma raça que dá Corpo Fraco:
- O jogador escolhe Corpo Fraco, retira, e só então escolhe a raça. A raça não dá mais a desvantagem.
- O jogador escolhe Corpo Fraco, escolhe a raça e depois retira. A ficha fica com a raça e sem a desvantagem.

A causa é a regra "o que foi retirado não volta sozinho". Ela foi feita para a retirada do Mestre, e agora vale também para a do jogador. A classe usa o mesmo código.

Correção sugerida: quando é o jogador que retira, apagar a linha, como `trocarPreDefinidas` já faz, e conceder de novo o que a raça e a classe atuais dão. A retirada do Mestre continua como está.

**2. Escolher a desvantagem antes da raça rende pontos que a raça não daria.**
`service/VantagemAutoConcessaoService.java:107` (`trocarPreDefinidas`)

Com Corpo Fraco devolvendo 5, quem o escolhe e depois pega a raça que já o dá fica com saldo 15. Na ordem contrária fica com 10. O pacote diz que a dada por classe ou raça não devolve ponto.

Correção sugerida: na troca de raça ou classe, a desvantagem escolhida pelo jogador que o novo perfil também dá passa a origem `SISTEMA`, com devolução 0. Se os pontos já foram gastos, o concluir barra pelo saldo, como já faz hoje.

**3. Subir de nível usa a configuração nova sem conferir o que mudou** (pequeno).
`service/FichaVantagemService.java:186-190` e `:220` (`aumentarNivel`)

- Se o Mestre deixa de permitir a escolha, o jogador que já tinha a desvantagem ainda sobe o nível dela e ganha pontos.
- Se o Mestre baixa a devolução, subir pode reduzir o saldo. Com a devolução indo de 5 para 1, o saldo foi de 0 a −3.

Correção sugerida: para o jogador, exigir `permiteEscolhaJogador` também ao subir e recusar se o saldo ficar negativo.

**4. A importação aceita desvantagem com custo** (pequeno).
`service/ConfigExportImportService.java:563`

Um arquivo editado com fórmula "9" grava "9". A compra continua de graça, mas a lista de disponíveis mostraria custo 9 e poderia bloquear a escolha por falta de pontos. Forçar "0" para `DESVANTAGEM`; cabe no mesmo commit do miúdo que confere os pontos importados.

## O que você pediu para procurar

| Ponto | Resultado |
| --- | --- |
| Pontos infinitos | Não achei. Em 12 sequências sorteadas de 25 passos (pegar, gastar, subir, retirar), o saldo bateu sempre com a conta e nunca ficou negativo |
| Dois pedidos ao mesmo tempo | Certo, no PostgreSQL. Seis escolhas iguais: entra uma. Cinco subidas: para no nível máximo. Retirar e gastar juntos, 15 vezes: só um passa em cada vez, e os dois desfechos ocorreram |
| Tirar a do Mestre ou pegar a não permitida | Recusado, por HTTP. Colega de mesa e Mestre de outro jogo recebem 403 |
| Desvantagem de classe ou raça | Não devolve pontos, nem quando o Mestre sobe o nível, e o jogador não sobe nem retira. Furos: ajustes 1 e 2 |
| Troca de raça | A desvantagem da raça sai e volta com a troca, sem pontos |
| Concluir com saldo negativo | Recusado; conferi por leitura, sem sonda própria |
| Desfazer | Não há rota que volte uma ficha para rascunho |
| Vida e essência abaixo de zero | Não ficam, nem com três desvantagens somadas no nível máximo; retirar tudo devolve a vida |
| Atributo abaixo de zero | Fica: base 0 com −2 dá −2, como o pacote pede |
| CHECK em banco antigo | Certo. Recriei os três no PostgreSQL 16, vi a gravação falhar, rodei o migrador duas vezes e a gravação passou. Não subi o jar antigo; essa prova é a do autor |
| Editar o cadastro | Edição parcial mantém os dois campos; trocar o tipo em uso dá 409; 101 pontos dá 400 |

## Observações, sem pedido de mudança

- Duplicar uma ficha ativa cria a cópia em rascunho, e o jogador pode escolher desvantagens nela. A original não muda.
- Uma vantagem que exige uma desvantagem continua na ficha depois que a desvantagem sai. É a regra que já vale para requisito perdido.
- Não achei mudança fora do pacote no diff.

## Testes

- Do projeto, classes da entrega e vizinhas: 232, nenhuma falha.
- Minhas sondas: 15, com 9 aprovadas. As 6 falhas são os ajustes 1 (duas), 2, 3 (duas) e 4.
- As correções sugeridas não foram testadas. Não rodei a suíte geral, que é sua.

Não editei a worktree do autor nem commitei. O contêiner que criei foi removido. As sondas estão em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/goniometro-provas-be20c/`.
