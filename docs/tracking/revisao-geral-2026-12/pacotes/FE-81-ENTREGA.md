# FE-81 · duplicar jogo (Ampola)

Branch `fix/fe-duplicar` (wt-fe-form), sobre `2cb8142`. Sem push. Árvore limpa. Patch do FE-77 descartado.

## Commits
- `52e8130` a resposta da duplicação é `{ jogoId, nome }`; o modelo da tela esperava `id` (só o lado da tela mudou)
- `7515e4d` "Mais" > "Duplicar jogo": nome sugerido "<nome> (cópia)", um POST só, abre a cópia; erro no diálogo;
  sem resposta, avisa que o jogo pode ter sido criado, oferece "Meus jogos" e não repete

`diff --stat`: 8 arquivos, +249 / -13.
Junto, necessário para abrir a cópia: a tela do jogo agora recarrega quando o endereço troca de jogo, e a ida
só acontece depois que o diálogo fecha (o "voltar" do diálogo cancelava a navegação; achado no navegador).

## Checks (estado commitado)
- vermelho antes: 9 falhas em 60
- vitest (detalhe, business, api, voltar-fecha.cobertura): 91/91 · tsc 0 · ng build 0
- `jev-gate`: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum · `jev-decide gate`: COMPLETE conf=0.99

## Navegador (qa-59.jar, 390 e 1440)
- toque duplo: 1 POST; abre a cópia; seletor do topo e "Meus jogos" já a mostram; "voltar" retorna ao original
- "voltar" do celular com o diálogo aberto só fecha o diálogo
- sem rede (pedido abortado pelo teste): 1 envio, aviso e botão "Ir para Meus jogos" (claro e escuro)
- cópia comparada pela API: condições, dificuldades de NPC, moedas e regras iguais (vida=AGI incluída);
  NPC da origem não foi
- a 390 sem rolagem lateral e toque >= 44; a 1440 os controles têm 40 px (padrão do PrimeNG)
- Prints: `entregas/ampola-prints-fe81/` (01 diálogo, 02 sem rede, 03 jogo novo, 04 seletor, 05 lista, 06 recusa)

## Para o Orquestrador
- **O servidor aceita nome repetido** (201). A mensagem do servidor aparece no diálogo, mas só pude mostrar isso
  com um 409 simulado no teste. Barrar nome igual seria mudança no back, se o dono quiser.
- Aviso do outro builder (jogo "FE82" no meu banco): o banco `ampola-pg` e os meus servidores já foram derrubados.
