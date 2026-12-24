# Bainha · FE-4A, ficha nova: defeitos do teste de tela, revisão da parte 2 e cores

Ramo fix/fe-ficha-casca, worktree wt-fe4a, HEAD 1873c80. Sem push. Instância própria na 4231, já derrubada.
Commits: 310ece7 (defeitos + revisão), b2f1857 (cores), cb481a3 (merge da fix/revisao-geral), 1873c80 (desfaz troca no roteador).
Merge: 1 conflito em app.routes.ts (dois imports de guarda), ficaram os dois.

## Teste de tela (QA-FE-4A)
| Item | Feito | Prova |
|---|---|---|
| ALTA 1 branco no fim | sanfona fechada corta o excedente (styles.css, vale para todas) | página 3894 -> 2145 px, texto acaba em 1938 |
| ALTA 2 Voltar no Diário | beforeunload; a guarda f5d53a3 já cobre o Voltar dentro do app | ver abaixo |
| Comprar vantagem quebrando | barra de ações empilha se não couber | 390 px, uma linha |
| Aviso de saldo duplicado | fica só o de cima (com o botão) | teste; saldo negativo SIMULADO |
| "Ajustar pontos" como subida de nível | título "Ajustar pontos de X"; passo único sem número | print (3 passos) e teste (1 passo) |
| Visibilidade: dois títulos, "?" com foco, Salvar solto | um título com o "?"; rodapé (já vinha de bf9fea4); a >=992 px sai o item do menu, o painel já está ao lado | prints |
| "Rascunho." | "Rascunho: falta concluir a criação do personagem."; jogador vendo NPC não vê | print Mestre; lado do jogador só no código (o NPC 55 não está mais liberado para ele) |
| Mochila "Sua" | "A mochila está vazia." | print |
| "Anotações" repetido | título só para leitor de tela | print |
| Deitado | NÃO MUDEI: o print do QA é o layout de computador; com toque o topo já é o compacto e a Vida aparece na primeira tela | print com toque 844x390 |

### Voltar do Diário, reproduzido (URL antes -> depois)
- Pela lista: /jogador/fichas/61?aba=diario -> pergunta "Descartar?" (URL /jogador/fichas enquanto pergunta); "Continuar" volta a ?aba=diario com o texto.
- Entrada anterior por carga completa (o caso do QA): ?aba=diario -> ?aba=sessao, aba Sessão, texto sumido. Agora o navegador pergunta antes (recusando, fica tudo).

## Revisão da parte 2 (4 itens)
1. Sessão caída: somenteResumo não muda sem usuário (teste; não derrubei sessão na tela).
2. Os 6 links abrem o jogo da ficha como Mestre (teste do serviço e da prospecção).
3. Visibilidade salvando: sem X, "Fechar" desligado, Escape segurado (tela, salvamento simulado). O ajuste proposto para Escape não bastava: o PrimeNG só lê closeOnEscape ao abrir.
4. beforeunload: feito (teste e tela).

## Cores (FE-51, "Arremate")
--p-red-* trocados por --app-perda; vida/essência na faixa por --app-faixa-vida/essencia (novos em escama.ts; a fix/fe-tema-cores também mexe nesse arquivo); Cancelar das confirmações da ficha com contorno. NPC e M8 já estavam resolvidos.

## Checks
- vitest dos tocados e vizinhos, numa execução, depois do merge: 22 arquivos, 435/435. Suíte geral não rodada.
- tsc app: 0 erros. eslint dos tocados antes do merge: 0 erros.
- jev-decide gate: COMPLETE conf=0.84 scope_creep=0.92 security=0.14 (antes de reverter o roteador). Abaixo de 0,90: pede revisão de código.
- Nada gravado no servidor (salvamentos simulados).

## Sugestões (não fiz)
- canceledNavigationResolution 'computed' no roteador: hoje, depois de "Continuar escrevendo", o Voltar perde a entrada anterior do histórico. Testei e funciona.
- Mochila: "Você está carregando mais que o limite" também fala com o Mestre como se fosse o dono.
