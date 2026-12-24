import { test } from "node:test";
import assert from "node:assert/strict";
import { Permanencia } from "../src/permanencia.ts";
import { ehUsoDeJogo } from "../src/rotas.ts";

const MIN = 60_000;
const ACAO = "/api/v1/fichas/7/sessao/acoes";
const LISTA = "/api/v1/jogos";

function mesa(guardado = new Map<string, number>()) {
	let agora = 1_000_000;
	const prazos: number[] = [];
	const guarda = {
		get: async (chave: string) => guardado.get(chave),
		put: async (chave: string, valor: number) => void guardado.set(chave, valor),
	};
	const container = { setInactivityTimeout: async (ms: number) => void prazos.push(ms) };
	const permanencia = new Permanencia(guarda, () => agora);
	return {
		permanencia,
		guardado,
		prazos,
		pedir: (caminho: string, status = 200) => permanencia.registrar(container, caminho, status),
		passar: (minutos: number) => (agora += minutos * MIN),
		ultimo: () => prazos.at(-1),
	};
}

test("ação de jogo segura 3 h", async () => {
	const m = mesa();
	await m.pedir(ACAO);
	assert.equal(m.ultimo(), 180 * MIN);
});

test("pedido comum depois não encurta o prazo do jogo", async () => {
	const m = mesa();
	await m.pedir(ACAO);
	m.passar(60);
	await m.pedir(LISTA);
	assert.equal(m.ultimo(), 120 * MIN);
});

test("sem jogo, 15 min", async () => {
	const m = mesa();
	await m.pedir(LISTA);
	assert.equal(m.ultimo(), 15 * MIN);
	assert.equal(m.permanencia.ms(), 15 * MIN);
});

test("401, 403 e erro do servidor não estendem, mas repõem o tempo que falta", async () => {
	// cada pedido recomeça a contagem com o último valor definido
	const m = mesa();
	await m.pedir(ACAO);
	m.passar(60);
	for (const status of [401, 403, 502, 503]) await m.pedir(ACAO, status);
	assert.deepEqual(m.prazos.slice(1), [120 * MIN, 120 * MIN, 120 * MIN, 120 * MIN]);
});

test("quem só foi acordado por 401 volta a dormir em 2 min", async () => {
	const m = mesa();
	await m.pedir(ACAO, 401);
	assert.equal(m.ultimo(), 2 * MIN);
});

test("sem login não estende: saúde pública, entrada com o Google e quem sou eu", async () => {
	const m = mesa();
	await m.pedir("/api/public/health");
	await m.pedir("/oauth2/authorization/google", 302);
	await m.pedir("/login/oauth2/code/google", 302);
	await m.pedir("/api/v1/usuarios/me");
	assert.deepEqual(m.prazos, [2 * MIN, 2 * MIN, 2 * MIN, 2 * MIN]);
	await m.pedir(ACAO);
	m.passar(60);
	await m.pedir("/api/public/health");
	assert.equal(m.ultimo(), 120 * MIN);
});

test("jogo só conta com 2xx", async () => {
	const m = mesa();
	await m.pedir(ACAO, 404);
	assert.equal(m.ultimo(), 15 * MIN);
});

test("o prazo do jogo sobrevive ao reinício do objeto", async () => {
	const antes = mesa();
	await antes.pedir(ACAO);
	const depois = mesa(antes.guardado);
	await depois.permanencia.carregar();
	assert.equal(depois.permanencia.ms(), 180 * MIN);
});

test("o que é uso de jogo", () => {
	for (const caminho of [
		ACAO,
		"/api/v1/fichas/7/estado-combate",
		"/api/v1/fichas/7/vida",
		"/api/v1/fichas/7/essencia/gastar",
		"/api/v1/fichas/7/xp",
		"/api/v1/fichas/7/prospeccao/usar",
		"/api/v1/fichas/7/resetar-estado",
		"/api/v1/jogos/3/dashboard",
		"/api/v1/jogos/3/prospeccao/pendentes",
		"/api/v1/jogos/3/eventos",
	]) assert.ok(ehUsoDeJogo(caminho), caminho);
	for (const caminho of ["/", LISTA, "/api/v1/jogos/3/fichas", "/api/v1/fichas/7", "/api/v1/fichas/7/vantagens", "/api/v1/jogos/3/config/export", "/api/v1/usuarios/me"]) {
		assert.ok(!ehUsoDeJogo(caminho), caminho);
	}
});

// Simulações da revisão: o container para "último pedido + último prazo definido"
for (const [nome, primeiro, minutos, deveParar] of [
	["depois de um jogo", ACAO, 170, 180],
	["depois de uso comum", LISTA, 14, 16],
] as const) {
	test(`403 a cada minuto ${nome} não estica o prazo`, async () => {
		const m = mesa();
		await m.pedir(primeiro);
		for (let i = 0; i < minutos; i++) {
			m.passar(1);
			await m.pedir(ACAO, 403);
		}
		assert.equal(minutos + m.ultimo()! / MIN, deveParar);
	});
}
