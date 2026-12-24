import { test } from "node:test";
import assert from "node:assert/strict";
import { esperarPronto, ligar, variaveisDoContainer } from "../src/container.ts";

function falso(estado: { running: boolean; image?: string }) {
	const chamadas: string[] = [];
	let opcoes: any;
	const c = {
		images: { base: "img-nova" },
		get running() {
			return estado.running;
		},
		inspect: async () => (estado.running ? { image: estado.image ?? "", labels: {} } : null),
		destroy: async () => {
			chamadas.push("destroy");
			estado.running = false;
		},
		start: (o: any) => {
			chamadas.push("start");
			opcoes = o;
			estado.running = true;
		},
		setInactivityTimeout: async (ms: number) => void chamadas.push(`inatividade ${ms}`),
	};
	return { c, chamadas, opcoes: () => opcoes };
}

test("parado: liga com o tamanho combinado, internet e 15 minutos de sobra", async () => {
	const f = falso({ running: false });
	await ligar(f.c, { A: "1" });
	assert.deepEqual(f.chamadas, ["start", "inatividade 900000"]);
	assert.deepEqual(f.opcoes(), {
		image: "img-nova",
		instance: { vcpu: 1, memoryMib: 2048, diskMb: 4000 },
		enableInternet: true,
		env: { A: "1" },
	});
});

test("publicação nova: derruba a imagem antiga e liga a nova", async () => {
	const f = falso({ running: true, image: "img-antiga" });
	await ligar(f.c, {});
	assert.deepEqual(f.chamadas, ["destroy", "start", "inatividade 900000"]);
});

test("ligado com a imagem certa, ou ainda ligando (imagem vazia), não é derrubado", async () => {
	for (const image of ["img-nova", ""]) {
		const f = falso({ running: true, image });
		await ligar(f.c, {});
		assert.deepEqual(f.chamadas, ["inatividade 900000"], `imagem "${image}"`);
	}
});

test("espera o servidor responder antes de liberar", async () => {
	const respostas = [null, 503, 200];
	let vezes = 0;
	const porta = {
		fetch: async () => {
			const r = respostas[vezes++];
			if (r === null) throw new Error("recusado");
			return new Response("", { status: r });
		},
	};
	await esperarPronto({ running: true }, porta, { limiteMs: 5000, pausaMs: 1 });
	assert.equal(vezes, 3);
});

test("desiste se o servidor cair ou passar do limite", async () => {
	const porta = { fetch: async () => new Response("", { status: 503 }) };
	await assert.rejects(esperarPronto({ running: false }, porta, { limiteMs: 5000, pausaMs: 1 }), /parou/);
	await assert.rejects(esperarPronto({ running: true }, porta, { limiteMs: 20, pausaMs: 5 }), /limite/);
});

test("o servidor recebe os segredos e o endereço público; o que não existe fica de fora", () => {
	const env = variaveisDoContainer({ DB_USERNAME: "u", GOOGLE_CLIENT_ID: "g", PUBLIC_URL: "", OUTRA: "x" }, "https://ficha.example");
	assert.deepEqual(env, {
		DB_USERNAME: "u",
		GOOGLE_CLIENT_ID: "g",
		FRONTEND_URL: "https://ficha.example",
		BACKEND_URL: "https://ficha.example",
		CORS_ALLOWED_ORIGINS: "https://ficha.example",
	});
	assert.equal(variaveisDoContainer({ PUBLIC_URL: "https://hydroon.com.br" }, "https://outro").FRONTEND_URL, "https://hydroon.com.br");
});
