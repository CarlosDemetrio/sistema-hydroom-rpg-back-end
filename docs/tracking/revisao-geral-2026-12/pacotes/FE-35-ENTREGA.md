# FE-35 · histórico de XP, motivo e correção (branch fix/fe-historico-xp, sem push)

Commits sobre 4b76911: b905305 histórico, motivo e correção · 1253515 nível só na prévia quando muda · 2e5f07f XP mudado por fora pede nova simulação.
13 arquivos, +938 −13. Precisa do back BE-18A (fix/be-historico-xp) no ar.

## Checks
- vermelho antes: 7 falhas + componente inexistente
- vitest 170/170 (9 specs, com voltar-fecha.cobertura) · tsc app ok · ng build ok · eslint 0 erros (8 avisos antigos de função vazia)
- jev-decide gate COMPLETE 0,92 (a 1ª passada deu 0,67; revisei o diff e saíram os 2 últimos commits)
- jev-gate (na 1ª passada, antes dos 2 últimos commits): DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum
- navegador com back real (jar do wt-be-xp): 360/390/1440, claro e escuro, Mestre e jogador; toque duplo gravou 1 vez; fechar durante o envio não oferece Descartar; jogador sem botões; sem rolagem lateral; botões >=44 px no celular. A prova na tela rodou antes do 2e5f07f.
- prints: entregas/carretel-prints/

## Para o Orquestrador
1. Chave de ajuda nova `ficha.xpHistorico`: falta entrar no docs/AJUDA.md do back (não mexi fora da worktree).
2. Inputs a mais no componente: `recarregar` (tempo real), além dos três do pacote.
3. NPC liberado visto por jogador não mostra o bloco (o back responde só ao Mestre).
4. Aviso de não salvo nos diálogos de XP só quando há motivo escrito; só com o número, fecha como antes.

## Sugestões (não fiz)
- "Quantidade de XP" na ficha abre com 0 preenchido: digitar 5000 com o cursor antes do zero vira 50000 (vi no teste automático).
- No iPhone o teclado numérico não tem menos: na correção usei teclado de texto.

## Revisão do Orquestrador (25/12, 05:17)
APROVADO 2e5f07f. Entra também o campo de XP que abre com 0 (5000 virava 50000).

jev-decide gate: COMPLETE 0,77 (abaixo de 0,90); revisei o diff de produção (3 arquivos, +15 −8), sem excesso de escopo.

# FE-35 · número selecionado ao focar (branch fix/fe-historico-xp, sem push)

Commit d5c8256 · 5 arquivos, +172 −23. Um ouvinte só: src/app/shared/selecionar-numero.ts, ligado em app.ts.

## Vale para
input do p-inputnumber / p-input-number, input type=number e inputmode numeric/decimal (é o caso do dinheiro, que não é p-inputnumber). Só leitura e desligado ficam de fora.

## Comportamento
- Ganhou foco: tudo selecionado.
- Segundo toque: cursor no ponto tocado. O Chrome, sozinho, mantém a seleção no toque (testei 4 formas em página vazia), por isso o ouvinte posiciona.
- Mais e menos no toque: somam sem deixar o campo focado. No mouse o foco continua como antes, sem selecionar.
- selecionarTudo da Sorte saiu.

## Checks
Vermelho antes · 35/35 (ouvinte, app.spec, aptidões, voltar-fecha.cobertura) · tsc ok · build ok · eslint 0 erros.
jev-decide gate COMPLETE 0,67 (abaixo de 0,90): revisei o diff, sem excesso.

## Navegador (Chromium, 390 com toque; mouse a 1440)
Dinheiro (painel e ficha) abre com 1: tocar e digitar 5 dá 5 · segundo toque põe o cursor · +/− somam sem focar · texto comum intacto · 0 erros de página. Log e prints em entregas/carretel-prints/ (f1 a f3).

## Limites
- Não testei em aparelho real: o teclado em si não aparece no navegador de teste (conferi que o campo não fica focado).
- Navegador sem caretPositionFromPoint (iPhone antigo): o segundo toque leva o cursor ao fim.
- O distribuidor de pontos mantém o select próprio (junto da lógica de excesso); não conflita.

APROVADO d5c8256 (25/12, 05:26). Conferir em celular real: teclado ao tocar em mais e menos.
