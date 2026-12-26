import assert from "node:assert/strict";
import { registerHooks } from "node:module";
import { test } from "node:test";

// "cloudflare:workers" só existe dentro da Cloudflare: aqui basta a classe de base
registerHooks({
	resolve: (nome, contexto, proximo) =>
		nome === "cloudflare:workers"
			? { url: "data:text/javascript,export class DurableObject {}", shortCircuit: true }
			: proximo(nome, contexto),
});
const { default: worker } = await import("../src/worker.ts");

const env = { ORIGEM_API: "https://api.example", ASSETS: { fetch: async () => new Response("<html>") } };
const chamar = (pedido: Request) => worker.fetch(pedido as never, env as never, { waitUntil() {} } as never);

test("401 do /mcp chega com o WWW-Authenticate inteiro, o corpo e o status", async (t) => {
	const desafio = 'Bearer resource_metadata="https://ficha.example/.well-known/oauth-protected-resource/mcp", error="invalid_token"';
	const servidor = t.mock.method(globalThis, "fetch", async () =>
		new Response('{"error":"invalid_token"}', { status: 401, headers: { "www-authenticate": desafio } }),
	);
	const r = await chamar(new Request("https://ficha.example/mcp", { method: "POST", body: "{}" }));
	assert.equal(servidor.mock.callCount(), 1);
	assert.equal(r.status, 401);
	assert.equal(r.headers.get("www-authenticate"), desafio);
	assert.equal(await r.text(), '{"error":"invalid_token"}');
});

test("openid-configuration responde 404 aqui mesmo, sem tela e sem ir ao servidor", async (t) => {
	const servidor = t.mock.method(globalThis, "fetch", async () => new Response("nao devia"));
	const r = await chamar(new Request("https://ficha.example/.well-known/openid-configuration"));
	assert.equal(r.status, 404);
	assert.equal(await r.text(), "");
	assert.equal(servidor.mock.callCount(), 0);
});
