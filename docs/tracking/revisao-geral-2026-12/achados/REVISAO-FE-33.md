# Bisel · 3a · FE-33 aparência na tela (fix/fe-juncao-3..941e555) · APROVADO

## Conferido
- **Concluir:** as regras da tela batem com as do servidor (fc49db6e, lido no código): altura, idade, olhos e cabelo, mais valor fora da raça sem exceção; só em rascunho e nunca em NPC. Os textos de fora da faixa são os mesmos.
- **No navegador (build real, API simulada), 360 e 390** em escama claro, runa escuro e animus claro: vazia → "Falta em Quem é: altura, idade, olhos, cabelo"; fora da raça → "altura, olhos"; nos dois, Concluir volta ao passo 1 com foco na altura, visível, sem chamar o servidor. Com exceção e NPC, conclui sem cobrar. Campos com 44 px ou mais, sem rolagem lateral.
- **Partida do rascunho:** idade digitada volta e a altura mudada no servidor fica; depois de gravar e mudar de novo, a partida acompanha; criar com o PUT da aparência falhando não perde o que foi digitado.
- **Troca de raça e exceção do Mestre (código e testes):** trocar derruba a exceção na tela e no que está salvo; "desfazer" a devolve; quem não é Mestre perde a exceção ao mudar campo limitado, e o servidor decide.

## Observações (não bloqueiam)
- Mestre que troca a raça e volta à original antes de gravar perde a exceção já dada: a tela a derruba na primeira troca e o PUT vai com `false`. Basta marcar de novo. (Pelo código, não reproduzido.)
- Publicar junto com o back: sem `/aparencia`, criar/editar cai em "Não foi possível abrir" (já dito na entrega).

## Checks
Fila: ficha-form, ficha-detail, ficha-quem-e, aparencia e racas-config = 18 arquivos, 384 verdes (com 3 sondas minhas). ng build ok. Não rodei suíte toda nem lint; não vi a tela do Mestre nem a ficha no navegador (a autora viu) e não testei aparelho real. Worktree intocada.
