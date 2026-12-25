# PACOTE OPS-11 · Encaminhar os endereços da IA no Worker
Modelo: Sonnet. Revisão: Opus. Depende de: nada para construir. **Publicar só depois** do servidor com BE-71 no ar, e só quando o dono pedir.

Objetivo: `https://hydroon.com.br/mcp` e os endereços OAuth chegam ao servidor; o resto fica igual.
Não mudar: `/api/*` sem cookie continua recusado na borda; `/oauth2/callback` e `/ia/*` continuam sendo telas; publicação só manual.
Repo, branch e worktree: `ficha-controlador`, pasta `infra/cloudflare`; worktree nova a partir da ponta indicada.

Hoje (`src/rotas.ts`):
```ts
if (pathname.startsWith("/oauth2/authorization/") || pathname.startsWith("/login/oauth2/")) return "api";
if (!pathname.startsWith("/api/")) return "tela";
```
Mudanças:
- `src/rotas.ts:decidirRota` → "api", sem exigir cookie, para **igualdade exata**: `/mcp`, `/oauth2/authorize`, `/oauth2/token`, `/oauth2/register`, `/oauth2/revoke`, `/.well-known/oauth-authorization-server`, `/.well-known/oauth-protected-resource`, `/.well-known/oauth-protected-resource/mcp`. Uma lista só, em constante. Antes da regra de tela.
- `wrangler.jsonc:run_worker_first` → os mesmos caminhos. Sem isso, o site responde com a página inicial.
- `src/worker.ts`: conferir que `Authorization`, `WWW-Authenticate`, `Mcp-*`, corpo de POST e redirecionamentos passam intactos; que nada disso é guardado em cache (inclusive na cópia do OPS-10); e que `/mcp` não conta como "uso de jogo".
- `PUBLICAR.md`: ordem (servidor primeiro) e conferência no painel da Cloudflare: a proteção contra robôs não pode desafiar estes caminhos, porque as IAs chegam de servidores. Exceção só para eles. Quem mexe no painel é o dono.
- Conferir no servidor próprio se o proxy tem limite por IP que derrube IAs; só relatar.

Teste a escrever primeiro: `test/rotas.test.ts` — dado cada caminho da lista, sem cookie, então "api"; e `/mcpx`, `/mcp/x`, `/oauth2/callback`, `/oauth2/authorizex`, `/.well-known/outro`, `/ia/autorizar`, `/ia/propostas/1` continuam "tela". Um teste compara a lista do código com `run_worker_first`.
Comandos: `cd infra/cloudflare && npm test`
Depois de publicado: `curl -i -X POST https://hydroon.com.br/mcp` responde 401 com `WWW-Authenticate`, não HTML.

Se algo não bater com o pacote: PARE e reporte. Não improvise.
Pronto quando: testes verdes + jev gate COMPLETE ≥ 0,90. Testes só das classes afetadas, um comando por vez, pela fila `scripts/qa/um-teste.sh`.
Entrega: hash + `diff --stat` + saída dos comandos + veredito do gate. Commit semântico em português, sem coautoria de IA. Sem push.
