# FE-73 · entregue · fix/fe-ajustes-p4 · 30db3aa..6e13170 (sem push)

Commits
- 4c70f70 fix(rede): leitura sem resposta desiste em 15 s; entrada ganha "Tentar novamente"
- f2becb3 fix(rede): navegar não espera a releitura dos jogos quando o jogo já está carregado
- 3cf72cc fix(avisos): aviso não repete a tela que já oferece tentar de novo
- 22003df fix(criacao): dois toques andam um passo só
- 5264cb9 fix(altura): Tab e "1.72" posto de uma vez
- 1d84f65 fix(ficha): título em duas linhas no celular
- bb7c5b2 fix(mochila): desgaste com resposta perdida
- 6e13170 fix(jogos): "Atualizar" sem resposta oferece tentar de novo

diff: 21 arquivos, +405 −29

Verificação
- 9 specs tocados: 9 arquivos, 384 testes, exit 0
- tsc -p tsconfig.app.json: exit 0 · ng build: exit 0
- tsc -p tsconfig.spec.json: exit 2, erros em specs que não toquei
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum

Prova a 390 (Chromium headless, jar qa-p4, portas 4277/8177/8178/5477, tudo derrubado)
- ficha: 503 16,4 s · mudo 17,4 s · sem aviso por cima; lento 5 s abre em 6,4 s
- Minhas fichas pelo menu: 503 16,5 s · mudo 17,4 s
- entrada muda: botão em 15,4 s, toque volta a entrar
- "Atualizar" de Jogos mudo: 16,5 s
- Diário com 503: erro na tela, nenhum aviso
- Próximo e Voltar com dois toques: um passo
- altura: Tab e "1.72" de uma vez = 1,72 m
- título longo: 2 linhas
- item 7: só por teste, não na tela

Causa dos 30 s (item 2): a guarda lia os jogos (15 s) e só depois a tela lia os dados (mais 15 s). Agora, com o jogo já carregado, a guarda espera 1 s e segue; a releitura continua.

Para o revisor / dono
1. Item 3 vale para LEITURAS. Gravação que falha ainda avisa no mesmo lugar e pode cobrir Voltar ou Vida por alguns segundos.
2. O aviso de leitura sem servidor sai 1,5 s depois, e não sai se há um "Tentar novamente"/"Tentar de novo" visível na tela.
3. Leitura viva mas acima de 16 s agora é cortada.
4. Guarda: se o jogo foi excluído e a releitura passar de 1 s, a tela abre e a seleção é limpa depois; a explicação em Jogos pode não aparecer.
5. Textos novos: "Não foi possível atualizar os jogos." e "A resposta não chegou, mas a durabilidade mudou: agora é N. Não repita."
6. Toque duplo: janela de 400 ms depois da troca de passo.
7. Falhas minhas de processo: rodei a suíte INTEIRA uma vez (lista saiu vazia por engano): 3654 passaram e 1 falhou, calculo-ficha.casos, que não acha o JSON do backend a partir desta worktree. O teste do "Atualizar" não foi visto vermelho antes; os de colar altura já passavam (o caso real era o valor posto de uma vez, coberto por teste próprio).

## Revisão do Orquestrador (25/12, 03:36)
Aprovado com um ajuste: a exportação do jogo (GET config/export) não pode ser cortada em 16 s.
