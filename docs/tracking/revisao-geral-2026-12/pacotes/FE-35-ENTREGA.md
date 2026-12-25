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
