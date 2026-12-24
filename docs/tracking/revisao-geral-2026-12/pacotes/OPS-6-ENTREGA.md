# Ops - Muralha · OPS-6, parte de código (mudanças 1 a 5)

Branch fix/ops-passe, commit a0fc203 (worktree wt-passe). Sem push, nada publicado, nada mexido na conta.

## Feito
1. Passe `__Host-passe` (HMAC, 30 dias, renovado 1x por dia): só em 2xx de /api/v1/*, fora /usuarios/me e /auth/* (os únicos 2xx de conta pendente). Sair apaga.
2. Servidor desligado e sem passe: só a entrada acorda, 20x/dia (contagem no Durable Object, dia de Brasília), depois "Tente mais tarde"; /api sem passe: 401 sem acordar. Ligado: ninguém precisa de passe.
3. /api/public/* e OPTIONS em /api: 404 no Worker (OPTIONS sem login daria 200 e ganharia passe).
4. Limite por IP: 600 pedidos e 60 entradas por minuto; falha do limitador deixa passar.
5. 401/403 não estendem: já estava em permanencia.ts, sem mudança; 11/11.
Arquivos: src/passe.ts (novo), worker.ts, rotas.ts, wrangler.jsonc (bloco `ratelimits`), PUBLICAR.md, README.md, testes. Não toquei container.ts, permanencia.ts nem a esteira.

## Checks
node --test: passe 16/16, rotas 10/10, permanencia 11/11 (um por vez, pelo um-teste.sh). container.test não rodado (arquivo não mexido). tsc ok; wrangler types aceitou a configuração. Não rodei ensaio (Docker) nem o Worker de verdade.
jev-decide gate: COMPLETE conf=0.84 scope_creep=0.39 security=0.24 (abaixo de 0,90: pede revisão do diff).

## Dono
Cadastrar o segredo (PUBLICAR.md, "Robô não gasta o servidor"):
`openssl rand -base64 48 | npx wrangler secret put PASSE_SEGREDO` em infra/cloudflare.
Sem ele: site igual a antes, sem passe e sem limite de acordar; o limite por IP vale mesmo assim.

## Riscos aceitos (documentados)
- Robô pode gastar as 20 entradas do dia: quem está sem passe não entra com o servidor desligado, até um aparelho com passe o acordar.
- Sem passe e servidor desligado, sessão válida vê a tela de entrada (vale para todos na primeira publicação com o segredo, até o primeiro uso).
- Conta banida depois de ganhar o passe ainda acorda o servidor até vencer ou trocar o segredo.

## Achado fora do pacote (não mudei) — decidir antes da primeira mesa
O back limita POR IP em 10 entradas/min (caminhos com login/oauth2) e 100 pedidos/min no resto (application.properties; prod não sobrescreve). Cada entrada usa 2. Uma mesa de 10 celulares no mesmo Wi-Fi pode ser barrada pelo back, mesmo com o Worker folgado. Sugestão: pacote de BE para folgar os dois.
