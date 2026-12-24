import { test } from "node:test";
import assert from "node:assert/strict";
import { decidirRota, pedidoParaOContainer } from "../src/rotas.ts";

const pedido = (caminho: string, headers: Record<string, string> = {}) =>
	new Request(`https://ficha.example${caminho}`, { headers });

test("tela do Angular vem dos arquivos, inclusive /login e /oauth2/callback", () => {
	for (const caminho of ["/", "/jogos", "/login", "/oauth2/callback", "/actuator/health", "/swagger-ui.html", "/apix"]) {
		assert.equal(decidirRota(pedido(caminho)), "tela", caminho);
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
