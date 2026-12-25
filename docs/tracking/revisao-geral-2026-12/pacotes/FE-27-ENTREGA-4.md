# Cadarço · ajustes da 3a da parte 3 · wt-fe27, fix/fe-wizard-passos, HEAD e51be6b, sem push

**Para quem já trouxe 797568a:** vêm 6 commits (19b8207..e51be6b); `apagarRascunho()` agora pede a tela (`{jogo, npc, fichaId}`) e há `apagarRascunhos()` para apagar tudo; `styles.css` ganhou um `scroll-padding-top` só no passo de vantagens; nada mais muda de assinatura.

## Commits
19b8207 (item 1) · 2fa75f4 (item 2) · 05ea991 (item 3) · 6c9f7d2 (item 4) · e51be6b (sugestão). O 19b8207 leva também os testes dos itens seguintes: eles só passam a partir do e51be6b.

## Feito
1. O guardado leva o valor de partida; só o que a pessoa mudou volta, campo a campo e ponto a ponto. No mesmo campo vale o servidor e o aviso diz "mas algo mudou no servidor".
2. Uma entrada por jogo, NPC e ficha. Criar a ficha apaga a entrada "nova".
3. `passo1` sem nome em texto é descartado e apagado.
4. O `scroll-margin-top` sugerido não bastou (o Chrome não rola campo meio visível); com `scroll-padding-top`: 1 de 38 antes, 0 de 38 depois, no app.
5. Raça, classe, gênero, índole e presença recuperados que o jogo não tem mais voltam vazios.

## Checks
7 testes vermelhos antes. Depois: 16 arquivos, 264/264; tsc e ng build sem erro; eslint 0 erros, 2 avisos. O item 4 não tem teste automático, só a medição no navegador. Suíte geral não rodada.

## Fora
"Avançar" do navegador depois de concluir (sugestão do revisor): não mexi nem testei.
