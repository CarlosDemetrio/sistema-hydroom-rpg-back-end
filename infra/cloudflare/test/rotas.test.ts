import { readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import assert from "node:assert/strict";
import { decidirRota, pedidoParaOContainer, pedidoParaOServidor, arquivoSumido, responderTela } from "../src/rotas.ts";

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
	assert.match(texto, /"run_worker_first": \["\/api\/\*", "\/oauth2\/authorization\/\*", "\/login\/oauth2\/\*"\]/);
});

test("repasse ao servidor próprio mantém caminho, busca e cookie, sem seguir redirecionamento nem trocar de destino", () => {
	const saida = pedidoParaOServidor(pedido("/login/oauth2/code/google?code=x&state=y", { cookie: "SESSIONID=abc" }), "https://api.example");
	assert.equal(saida.url, "https://api.example/login/oauth2/code/google?code=x&state=y");
	assert.equal(saida.headers.get("cookie"), "SESSIONID=abc");
	assert.equal(saida.redirect, "manual");
	assert.equal(new URL(pedidoParaOServidor(pedido("//invasor.example/api"), "https://api.example").url).host, "api.example");
});
