import { readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import assert from "node:assert/strict";
import { CAMINHOS_DA_IA, decidirRota, pedidoParaOContainer, pedidoParaOServidor, arquivoSumido, responderTela } from "../src/rotas.ts";

const pedido = (caminho: string, headers: Record<string, string> = {}) =>
	new Request(`https://ficha.example${caminho}`, { headers });

test("tela do Angular vem dos arquivos, inclusive /login e /oauth2/callback", () => {
	for (const caminho of ["/", "/jogos", "/login", "/oauth2/callback", "/actuator/health", "/swagger-ui.html", "/apix"]) {
		assert.equal(decidirRota(pedido(caminho)), "tela", caminho);
	}
});

test("do actuator nada é repassado ao servidor, nem com cookie nem com o caminho disfarçado", () => {
	const caminhos = ["/actuator/prometheus", "/actuator/metrics", "/api/../actuator/prometheus", "/api/%2e%2e/actuator/prometheus"];
	for (const caminho of caminhos) {
		assert.equal(decidirRota(pedido(caminho, { cookie: "SESSIONID=abc" })), "tela", caminho);
	}
});

test("API sem cookie de sessão é recusada sem acordar o servidor", () => {
	assert.equal(decidirRota(pedido("/api/v1/usuarios/me")), "sem-sessao");
	assert.equal(decidirRota(pedido("/api/v1/usuarios/me", { cookie: "XSESSIONID=1; a=2" })), "sem-sessao");
});

test("API com cookie, rota pública e login do Google vão para o servidor", () => {
	assert.equal(decidirRota(pedido("/api/v1/jogos", { cookie: "a=1; SESSIONID=abc" })), "api");
	assert.equal(decidirRota(pedido("/api/public/health")), "api");
	assert.equal(decidirRota(pedido("/oauth2/authorization/google")), "api");
	assert.equal(decidirRota(pedido("/login/oauth2/code/google?code=x&state=y")), "api");
});

test("cabeçalhos de origem são os da Cloudflare, nunca os enviados pelo aparelho", () => {
	const saida = pedidoParaOContainer(
		pedido("/api/v1/jogos", {
			"cf-connecting-ip": "203.0.113.7",
			"x-forwarded-for": "1.1.1.1",
			"x-forwarded-host": "invasor.example",
			"x-forwarded-prefix": "/x",
			forwarded: "for=1.1.1.1;host=invasor.example",
			cookie: "SESSIONID=abc",
		}),
	);
	assert.equal(saida.url, "http://ficha.example/api/v1/jogos");
	assert.equal(saida.headers.get("x-forwarded-for"), "203.0.113.7");
	assert.equal(saida.headers.get("x-forwarded-proto"), "https");
	assert.equal(saida.headers.get("x-forwarded-host"), "ficha.example");
	assert.equal(saida.headers.get("x-forwarded-prefix"), null);
	assert.equal(saida.headers.get("forwarded"), null);
	assert.equal(saida.headers.get("cookie"), "SESSIONID=abc");
});

test("redirecionamento do login volta para o navegador, sem ser seguido pelo Worker", () => {
	assert.equal(pedidoParaOContainer(pedido("/oauth2/authorization/google")).redirect, "manual");
});

test("arquivo que não existe responde 404 sem guardar, nunca o index.html", () => {
	const index = () => new Response("<html>", { headers: { "content-type": "text/html; charset=utf-8" } });
	for (const caminho of ["/chunk-ABC.js", "/styles-X.css", "/media/x.woff2", "/media/sem-extensao", "/fontes/a.TTF", "/favicon.ico", "/img/a.webp", "/main.js.map"]) {
		const r = arquivoSumido(new Request(`https://hydroon.com.br${caminho}`), index());
		assert.equal(r.status, 404, caminho);
		assert.equal(r.headers.get("cache-control"), "no-store", caminho);
	}
});

test("rota de tela recebe o index.html e arquivo que existe passa como veio", () => {
	const index = new Response("<html>", { headers: { "content-type": "text/html" } });
	for (const caminho of ["/", "/jogos", "/jogos/1/fichas/2", "/index.html"]) {
		assert.equal(arquivoSumido(new Request(`https://hydroon.com.br${caminho}`), index), index, caminho);
	}
	const js = new Response("x", { headers: { "content-type": "text/javascript" } });
	assert.equal(arquivoSumido(new Request("https://hydroon.com.br/main-1.js"), js), js);
});

test("tela aberta por endereço direto vem da raiz; arquivo sumido dá 404", async () => {
	const buscados: string[] = [];
	const assets = {
		fetch: async (pedido: Request) => {
			buscados.push(new URL(pedido.url).pathname);
			return new Response("<html>", { headers: { "content-type": "text/html" } });
		},
	};
	assert.equal((await responderTela(new Request("https://hydroon.com.br/jogos/1?a=b"), assets)).status, 200);
	assert.equal((await responderTela(new Request("https://hydroon.com.br/chunk-SUMIU.js"), assets)).status, 404);
	assert.deepEqual(buscados, ["/", "/"]);
});

test("etiqueta do index não transforma arquivo sumido em 304", () => {
	const r = arquivoSumido(new Request("https://hydroon.com.br/main-x.js"), new Response(null, { status: 304 }));
	assert.equal(r.status, 404);
});

test("o que existe é entregue direto pela Cloudflare, sem passar pelo Worker", () => {
	const texto = readFileSync(join(import.meta.dirname, "../wrangler.jsonc"), "utf8");
	assert.match(texto, /"not_found_handling": "none"/);
	assert.match(texto, /"run_worker_first": \[/);
});

test("repasse ao servidor próprio mantém caminho, busca e cookie, sem seguir redirecionamento nem trocar de destino", () => {
	const saida = pedidoParaOServidor(pedido("/login/oauth2/code/google?code=x&state=y", { cookie: "SESSIONID=abc" }), "https://api.example");
	assert.equal(saida.url, "https://api.example/login/oauth2/code/google?code=x&state=y");
	assert.equal(saida.headers.get("cookie"), "SESSIONID=abc");
	assert.equal(saida.redirect, "manual");
	assert.equal(new URL(pedidoParaOServidor(pedido("//invasor.example/api"), "https://api.example").url).host, "api.example");
});

const DA_IA = [
	"/mcp", "/oauth2/authorize", "/oauth2/token", "/oauth2/register", "/oauth2/revoke",
	"/.well-known/oauth-authorization-server", "/.well-known/oauth-protected-resource", "/.well-known/oauth-protected-resource/mcp",
];

test("endereços da IA vão ao servidor sem cookie de sessão", () => {
	for (const caminho of DA_IA) {
		assert.equal(decidirRota(pedido(caminho)), "api", caminho);
		assert.equal(decidirRota(pedido(`${caminho}?a=1`)), "api", caminho);
	}
});

test("só a igualdade exata: vizinhos e telas continuam telas, e /api sem cookie continua recusado", () => {
	for (const caminho of ["/mcpx", "/mcp/x", "/mcp/", "/MCP", "/oauth2/callback", "/oauth2/authorizex", "/.well-known/outro", "/ia/autorizar", "/ia/propostas/1"]) {
		assert.equal(decidirRota(pedido(caminho)), "tela", caminho);
	}
	assert.equal(decidirRota(pedido("/api/v1/ia/conexoes")), "sem-sessao");
});

test("a lista do código é a mesma que o wrangler manda ao Worker", () => {
	const texto = readFileSync(join(import.meta.dirname, "../wrangler.jsonc"), "utf8").replace(/^\s*\/\/.*$/gm, "");
	const primeiro: string[] = JSON.parse(texto).assets.run_worker_first;
	assert.deepEqual(primeiro, ["/api/*", "/oauth2/authorization/*", "/login/oauth2/*", ...CAMINHOS_DA_IA]);
	assert.deepEqual([...CAMINHOS_DA_IA], DA_IA);
});

test("repasse ao servidor próprio apaga o endereço de origem que veio de fora", () => {
	const saida = pedidoParaOServidor(
		pedido("/mcp", { "x-forwarded-for": "203.0.113.7", forwarded: "for=203.0.113.8", "x-forwarded-host": "outro", "x-forwarded-proto": "http", "x-real-ip": "203.0.113.9", "true-client-ip": "203.0.113.10", "x-original-url": "/outro" }),
		"https://api.example",
	);
	for (const nome of ["x-forwarded-for", "forwarded", "x-forwarded-host", "x-forwarded-proto", "x-real-ip", "true-client-ip", "x-original-url"]) {
		assert.equal(saida.headers.get(nome), null, nome);
	}
});

test("repasse leva a chave da IA, os cabeçalhos Mcp- e o corpo do POST como vieram", async () => {
	const entrada = new Request("https://ficha.example/mcp", {
		method: "POST",
		headers: { authorization: "Bearer teste", "mcp-session-id": "s1", "mcp-protocol-version": "2025-06-18", "content-type": "application/json" },
		body: '{"jsonrpc":"2.0"}',
	});
	const saida = pedidoParaOServidor(entrada, "https://api.example");
	assert.equal(saida.url, "https://api.example/mcp");
	assert.equal(saida.redirect, "manual");
	assert.equal(saida.headers.get("authorization"), "Bearer teste");
	assert.equal(saida.headers.get("mcp-session-id"), "s1");
	assert.equal(saida.headers.get("mcp-protocol-version"), "2025-06-18");
	assert.equal(await saida.text(), '{"jsonrpc":"2.0"}');
});

test("repasse ao servidor próprio leva em x-real-ip o endereço que a Cloudflare informou, por cima do que veio de fora", () => {
	const saida = pedidoParaOServidor(
		pedido("/api/v1/jogos", { "cf-connecting-ip": "203.0.113.7", "x-real-ip": "203.0.113.9", "x-forwarded-for": "203.0.113.10" }),
		"https://api.example",
	);
	assert.equal(saida.headers.get("x-real-ip"), "203.0.113.7");
	assert.equal(saida.headers.get("x-forwarded-for"), null);
});

test("repasse ao servidor próprio sem o endereço da Cloudflare fica sem x-real-ip", () => {
	const saida = pedidoParaOServidor(pedido("/api/v1/jogos", { "x-real-ip": "203.0.113.9" }), "https://api.example");
	assert.equal(saida.headers.get("x-real-ip"), null);
});
