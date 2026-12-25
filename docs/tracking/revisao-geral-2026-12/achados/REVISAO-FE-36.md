# Mocho · FE-36 condições na tela (248b41d..9a7e93e) · AJUSTAR

Quatro ajustes impedem integrar, todos pequenos. O `acaoId` está certo.
Prova: testes meus em cópia do código, um spec por vez. Sem navegador.

## Impede integrar

**1. Condição retirada fica na tela sem prazo, não "até 30 s".**
`ficha-sessao-tab.component.ts`, `mudarCondicao`: `fila.ler()` não faz nada se já há leitura ou envio em andamento, e a resposta velha repõe a condição. Com o canal ao vivo ligado, o relógio de 30 s não lê, e o aviso da própria pessoa é ignorado.
Provado: 10 minutos depois, nenhuma leitura nova e "Envenenado" ainda na tela. Ao aplicar é o mesmo caminho: a condição não aparece, a pessoa toca de novo e a que acumula soma duas vezes.
Correção: garantir uma leitura começada depois da resposta. O pacote proíbe mexer em `fila-sessao.service.ts`; ou a aba espera a fila ficar livre e lê, ou você libera a mudança na fila.

**2. O Mestre não consegue retirar condição de personagem morto.**
Mesmo arquivo: o botão exige `c.podeRemover && !somenteLeitura()`. Em ficha morta o servidor manda `podeEditar: false`, então o botão some mesmo com `podeRemover: true`. O ajuste do servidor (9a70a7ba) fica sem uso, e excluir a condição segue preso.
Correção: usar só `c.podeRemover`.

**3. Fechar a tela de dano apaga os avisos dos outros.**
`painel-condicoes.component.ts`, `fecharRodada`: em "Dano em Aria", o X fecha a rodada inteira; Esc e o voltar do celular chamam o mesmo fechamento. O aviso de Bruno some, e o servidor não o repete.
Provado com o X: Bruno tinha 4 de dano, de uma condição que já saiu; não sobra onde consultar.
Correção: com `ferido` aberto, fechar volta à lista. Na lista com dano por aplicar, perguntar antes de fechar.

**4. Trocar −5 por −3 no efeito grava +3.**
`condicoes-config.component.ts`, `(onInput)` do valor do efeito: com o número selecionado, o "−" sozinho vira nulo, o campo é limpo e o "3" entra positivo. A penalidade vira bônus, sem erro.
Provado: `-5` → tecla `-` → vazio → tecla `3` → `3`. Com o campo já vazio o problema não ocorre, pela leitura do código.
Correção: ignorar o "−" sozinho no `onInput`.

## Vale corrigir na mesma rodada

- **Recusa antiga vira "Não entrou" no dano novo** (`situacaoDoDano`). A fila guarda recusas até o "Entendi" da Sessão. Provado: com "Item acabou." pendente, o dano recém-enviado mostra "Não entrou. Item acabou.", o que convida a aplicar em dobro. Olhar só a recusa desta ação.
- **Reenvio diz o que não sabe.** Se o primeiro envio chegou, a tela afirma "Nenhuma condição saiu e não há dano a aplicar" e só depois ressalva. No reenvio com listas vazias, mostrar só a ressalva.
- **Vida do painel fica velha até 30 s** depois de "Dano aplicado" ou de aplicar condição: só as condições são relidas. Reler também as linhas afetadas.
- **Parte desligada com a gaveta da Sessão aberta:** a gaveta fica aberta e vazia. Fechar junto com a parte.
- **Troca de jogo com a rodada em falha:** o diálogo sobrevive e "Tentar de novo" manda as fichas do jogo 10 para o jogo 11. O servidor não altera nada, mas responde vazio e a tela diz que a rodada passou. Difícil de alcançar, porque o diálogo cobre o seletor. Limpar ao mudar `jogoId`.
- **Sem tempo limite** em aplicar, retirar, lote e rodada: numa rede presa o diálogo não fecha enquanto o navegador não desiste. A fila da Sessão usa 15 s.

## Conferido e certo

- Provado no meu teste: salvar condição sem mexer manda todos os campos iguais.
- Pelo código e pelos testes da entrega, que não rodei de novo:
  - o reenvio repete o `acaoId`, o toque seguinte cria outro, e o toque duplo é barrado;
  - o dano só sai com confirmação e vai para a ficha certa, pela fila, com id próprio;
  - o lote diz quem não recebeu e por quê, e mantém essas fichas marcadas;
  - o jogador só vê o que o servidor libera;
  - o cadastro não oferece "Descartar" durante o envio, e o erro mantém o que foi escrito;
  - leitura atrasada das condições no painel é descartada, inclusive na troca de jogo;
  - condição não entra na fila de vida; sem rede mostra o erro e não repete sozinha;
  - quadrado de 12 px com o nome em texto; botões com 44 px no celular pela regra global.
- Textos de ajuda: dentro do pedido.

## Não conferi

Contraste e telas em 390, 360 e 1440: valem as medidas da entrega. Falta olhar 768 px com alguém selecionado, condição em rodadas e moedas: são quatro botões ao lado do título, sem quebra de linha.

Testes e saída: /private/tmp/claude-501/s/540292723424/scratchpad/provas/ (worktree da entrega intacta).

## Decisões do Orquestrador (25/12, 06:12)
Entram os 4 e os 6 de "vale corrigir". `fila-sessao.service.ts` liberado para o item 1: a leitura pedida depois de uma gravação sempre começa depois dela, mesmo com outra em andamento.
Também:
- "A vida deste jogo está em 0. Avise o Mestre" aparece quando uma condição ou outro efeito temporário zerou a vida máxima. Nesse caso o texto diz a causa, sem culpar a configuração.
- 768 px com alguém selecionado, condição em rodadas e moedas: os quatro botões têm de caber sem estourar.
