# Bisel · 3a · criação com partes desligadas (2f88cfb, 3f556e5, 23269fd) · APROVADO

## Junção com fix/revisao-geral (33cf8e6, que já tem 50b5d51)
Sem conflito (árvore e686d1a, em cópia minha). `tsc -p tsconfig.app.json` sem erro. Testes das áreas tocadas passam na árvore junta. A correção de "criar com descrição" continua valendo (gravação falha → a descrição volta).

## Conferido
- **Numeração e passos:** o número no endereço é fixo e a posição na tela muda. Próximo vai de 2 para 4; o menu, o progresso e a Revisão não citam o passo.
- **Voltar do navegador (Router real):** 4 → 2 → 1 → lista, e avançar volta a 1 e 2. Igual quando o Mestre desliga com a pessoa no passo 3 (vai para o 4 e o histórico atravessa o 3).
- **Rascunho do passo desligado:** recarregar desligado mantém os pontos e a partida na aba, abre no 4 com um aviso; religado, o 3 volta com o marcado. Religar na Revisão também repõe.
- **Concluir desligado:** conclui, nenhum PUT de aptidões, guardado apagado.

## Observações (não bloqueiam)
- Concluir desligado descarta pontos de aptidão marcados e não gravados (limite já declarado na entrega).
- Ao recarregar com a parte desligada aparece "Recuperamos o que você tinha preenchido" mesmo quando o recuperado está no passo que sumiu.

## Checks
Fila: ficha-form, guards, regras, rascunho, leitura-calada, interceptors, auth.service e shared/layout = 26 arquivos, 394 verdes e 1 sonda minha quebrada (ela respondia pedido cancelado). Corrigida, o arquivo dela passou sozinho: 13/13. Suíte toda, ng build, lint e tela não rodados. Worktree do autor intocada.
