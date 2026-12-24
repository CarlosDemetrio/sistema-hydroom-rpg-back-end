# Candelabro · 3a do tempo real (BE-9 parte C) · fix/be-tempo-real 1b13417

**AJUSTES: 2 obrigatórios.** Canal, destinatários e merge aprovados. Não integre antes do ajuste 1.

## Ajustes
1. **Nível e vida ficam desencontrados quando duas gravações se cruzam**: service/FichaService.java:929 (completarSubRegistros) e :664 (concederXp).
   O recálculo trava a linha, mas segue com a ficha lida antes da trava. O Mestre dá XP e a ficha vai ao nível 5; o jogador salvava atributos (ou equipava um item) no mesmo instante: ficou nível 5 com vida total 1, e o certo era 5. Só se corrige no próximo recálculo.
   Antes do @DynamicUpdate o nível também voltava (perdia o XP, mas ficava coerente). O @DynamicUpdate está certo e deve ficar; falta reler depois da trava.
   Mesma origem, já existia antes do ramo: dois XP ao mesmo tempo, 10 + 5 = **5**. A entrega B diz que PUT /xp soma sobre o valor atual; com duas gravações juntas, não soma.
   Correção testada: refresh(ficha) logo após findByIdParaAlterar em completarSubRegistros, e concederXp começando por findByIdParaAlterar.
2. **Dono avisado de anotação que não vê**: service/FichaAnotacaoService.java:322.
   visivelAoDono conta visivelParaTodos, mas a listagem do jogador só usa visivelParaJogador. Anotação do Mestre com visivelParaTodos=true e visivelParaJogador=false: o dono recebe "O Mestre mexeu nas anotações" e a lista dele vem vazia. Tirar essa linha.

Correção: /private/tmp/claude-501/s/672105836574/scratchpad/correcao-sugerida.diff (o campo em3a é nome provisório meu). Testes: /private/tmp/claude-501/s/672105836574/scratchpad/Ataque3aTest.java.txt.
Incluir na branch os casos de sobreposição e o da anotação.

## O que ataquei e passou
| Ataque | Resultado |
|---|---|
| Participante banido, pendente, rejeitado ou removido; banido do sistema | não recebe ficha; os destinatários são refeitos a cada evento. Evento de jogo conferido só nos três primeiros |
| NPC oculto: XP, vida e anotação marcada visível | só o Mestre |
| NPC liberado a um jogador | recebe sem texto; banido depois, para de receber |
| Transação desfeita, atributo recusado, sem permissão, nome repetido | nenhum evento; versão das regras não soma |
| 150 canais com queda brusca | 0 conexões de banco em uso; todos removidos em 24 s, no pulso seguinte |
| Aparelho que não lê, 8000 eventos | pior espera do outro: 9 ms |
| Vida atual (PUT /vida) | igual à regra antiga nos casos rodados; vida em branco vale zero |
| Merge 524e377 | os 7 services e o application.properties só somam os dois lados; nenhuma checagem do BE-25 nem do BE-24A saiu. ForaDoJogo 12/12, PartesDoJogo 15/15 |

Escopo além do pacote: itens 2 a 5 corretos; item 1 correto, com o ajuste 1.

## Testes (cópia minha, pela fila)
- 1b13417, 1ª execução: 33 casos, 2 falhas (nível velho e dois XP).
- 1b13417, com as transações realmente concorrentes: 8 casos, 4 falhas (atributos, recálculo, dois XP, anotação).
- Com a correção: 7 classes, 116 casos, 0 falhas.
- **Não rodei:** suíte geral, PostgreSQL (tudo em H2), Cloudflare Tunnel de verdade, o encerramento aos 55 min e a reconexão do navegador. O pulso de 25 s e o limite de 55 min eu só li no código.

## Sugestões (não bloqueiam)
- Não há teto de canais por pessoa: 150 aceitos de uma conta só. Com o servidor sempre ligado, um front reabrindo em laço acumula até 55 min. Um teto (por exemplo 10, fechando o mais antigo) resolve.
- Sair da conta não fecha o canal no servidor; o FE-20 precisa fechar.
- Subir de nível pode conceder vantagem, e só sai ficha/ficha. O FE-20 deve recarregar também as vantagens nesse evento.
