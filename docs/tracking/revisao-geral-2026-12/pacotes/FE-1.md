# PACOTE FE-1 · Sessão, jogo atual e navegação
Objetivo: um único jogo atual em todo o sistema; F5 e link direto funcionam; o papel vem do jogo, não do cadastro global.
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe1 (branch fix/fe-sessao).
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

Arquivos do pacote: app.routes.ts, app.html, guards/*, interceptors/error.interceptor.ts, services/auth.service.ts, core/services/context.service.ts, core/services/current-game.service.ts, core/services/api/{jogo-contexto-api,admin-api,jogos-api}.service.ts, core/models/jogo.model.ts, core/services/business/{jogo,participante}-business.service.ts, shared/layout/*, shared/components/header/*, features/dashboard/*, pages/{not-found,unauthorized}, src/setup-tests.ts e os specs deles. Não toque em outros.

1. QA-02 Fonte única. CurrentGameService guarda o jogo atual (localStorage). ContextService passa a DERIVAR o contexto: jogo atual + papel preferido (sessionStorage) + modo admin. selectGame em qualquer lugar muda o contexto; switchContext muda os dois. Nunca podem divergir.
2. Papel sem jogo: sem nenhum jogo, activeRole usa o papel global do usuário (user.role), para o Mestre criar o primeiro jogo e o Jogador abrir /jogador/jogos. Ignorar em contextOptions participações que não sejam APROVADO.
3. QA-01 authGuard num nível acima de roleGuard, adminGuard e currentGameGuard em mestre/config e admin (guards do mesmo array rodam em paralelo).
4. J13 currentGameGuard em jogador/fichas/nova, criar, :id/edit e mestre/fichas/:id/edit. J14/FM-22: sem jogo, redirecionar conforme o papel; tratar erro.
5. J76 jogador/fichas/nova redireciona para jogador/fichas/criar.
6. QA-04/CT-11 UserInfo igual ao UsuarioResponse (nome, imagemUrl, id numérico); trocar os usos de name/picture.
7. J25 AuthService.isMestre() passa a considerar o papel no jogo atual. Atenção à dependência circular com ContextService: se precisar, exponha isMestre no ContextService e mantenha em AuthService só o global, listando na entrega quem ainda usa o antigo fora deste pacote.
8. QA-03 Depois de criar, editar ou excluir jogo, recarregar /usuarios/me; jogo criado vira o atual.
9. CT-13/FM-28/J27 Paths com /participantes em entrar-como-jogador e sair-como-jogador; no erro, avisar e parar, sem repetição.
10. CT-15/CT-16 Interceptor: 404 e 400 usam a mensagem do corpo; 400 com errors lista as mensagens dos campos; 403 só mostra a mensagem, sem navegar.
11. QA-05 Toast no topo direito, fundo opaco, sem as classes de largura.
12. FM-20 Ir para Home leva a /dashboard. FM-21 Participantes leva ao detalhe do jogo atual. FM-23/FM-24 contagem de pendentes em estado próprio, menu montado mesmo se a busca falhar. FM-25 Jogador tem menu no desktop. FM-26 drawer fecha ao navegar. FM-27 login não sobrescreve o destino salvo. QA-09 o nome do jogo aparece uma vez só no topo.
13. CT-12 filtro admin envia o parâmetro tipo.
14. Specs: current-game.service (localStorage indefinido no Node 26: polyfill em setup-tests.ts) e header (Maximum call stack; ache a causa) verdes.

## Adendo (relatório FE-JOGADOR.md, mesmos arquivos + app.config.ts)
15. J08 (P0) Jogador comum nunca fica com jogo selecionado: carregar a lista de jogos para todo usuário autenticado (hoje só se isMestre), currentGameGuard em jogador/fichas e filhas, seletor também para jogador com mais de um jogo.
16. J05 (P0) registerLocaleData(localePt, 'pt-BR') e LOCALE_ID pt-BR em app.config.ts.
17. J62 (só a parte global) translation em português no providePrimeNG (emptyMessage, emptyFilterMessage, accept, reject etc.).
18. J25: `ehMestreAtivo` fica no ContextService, não no AuthService. Vale sobre o item 7.
19. J75 SKIP_ERROR_INTERCEPTOR em meuStatus. J81 conferir no relatório.
20. J07 Nos arquivos do pacote, trocar classes Tailwind (flex-col, items-center, justify-between, grid-cols-*, truncate, w-56...) pelas do PrimeFlex.

21. config-layout e config-sidebar entram neste pacote: FM-29, FM-82 e botão para voltar ao app (ver achados/FE-MESTRE.md, seção 4, fluxo 2).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
22. features/mestre/mestre-layout.component.ts entra aqui: vira só router-outlet, com um menu único por papel (seção 4.1). Também 4.2, 4.4 e FX-01, 02, 03, 04, 06, 07, 10, 24 a 27; remover a rota órfã mestre/fichas/criar-npc.
