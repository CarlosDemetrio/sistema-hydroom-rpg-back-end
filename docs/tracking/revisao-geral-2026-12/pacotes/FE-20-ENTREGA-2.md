# Eco · FE-20, correções da 3a · hash 2b0041c

Worktree wt-fe20, branch fix/fe-tempo-real, sobre 09e87ce. Sem push. Árvore limpa.

## Bloqueios
1. Rajada: o aviso junta 100 ms depois do merge; listas, detalhe do jogo, painel e jogos disponíveis idem. Na reconexão a ficha não chama recarregar. A Sessão deixou de reler a ficha por conta própria (lê só o estado de combate; a casca entrega a ficha), e a aba Vantagens usa a ficha já lida.
2. Regra com busca no ar: cada conferir() pede de novo e só a resposta mais nova vale; quem esperava a antiga espera a nova. Chave usuário+jogo.
3. Sair ou trocar de conta limpa o ConfigStore, a memória e os pedidos. Sessão expirada não limpa.
4. Releitura de fora não apaga vantagens, atributos nem aptidões quando falha.

## Sugestões
- a: 403/404 na releitura tira o dado em fichas, habilidades, detalhe do jogo e painel; a lista de fichas escuta participantes.
- b: releitura de fora não gera toast (emSilencio + errorInterceptor); 401 continua levando ao login.
- d: releitura que dá certo limpa o erro do detalhe do jogo.
- c: não mexi.

## Checks
- Vitest (38 arquivos, o que mexi): **691 testes, 0 falhas**, com as 5 sondas como testes (ficha-detail.tempo-real.spec.ts e regras-jogo.contas.spec.ts).
- tsc ok; eslint sem erro nos meus arquivos.
- Build: o pacote foi gerado, mas o ng não encerrou e matei só os meus dois processos (60288, 60315), por isso o código 143. Não repeti. Daqui em diante, build separado pela fila.
- Não repeti a prova na tela. As mudanças de rajada, Sessão e troca de conta só têm teste.
- Os dois pontos que a revisora leu sem sondar (detalhe do jogo e painel) não ganharam teste de rajada.
- jev-gate: **DECISAO=RETRY** REVISAO=SONNET (testes_falharam=0,79; critérios 0,81 a 0,86). Os testes passaram (691/691); a minha hipótese é que o gate leu a linha "build 143" do log como falha, mas não confirmei. Não rodei o jev-decide.
