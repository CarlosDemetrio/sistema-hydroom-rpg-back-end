import { test } from "node:test";
import assert from "node:assert/strict";
import { atender, esperarPronto, ligar, marcaDe, tamanhoDe, variaveisDoContainer } from "../src/container.ts";

function falso(estado: { running: boolean; image?: string; marca?: string; obedece?: boolean }) {
	const chamadas: string[] = [];
	let opcoes: any;
	const c = {
		images: { base: "img-nova" },
		get running() {
			return estado.running;
		},
		inspect: async () =>
			estado.running ? { image: estado.image ?? "", labels: { marca: estado.marca ?? "" } } : null,
		signal: (n: number) => {
			chamadas.push(`sinal ${n}`);
			if (estado.obedece) estado.running = false;
		},
		monitor: () => (estado.running ? new Promise<void>(() => {}) : Promise.resolve()),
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
		labels: { marca: await marcaDe({ A: "1" }) },
		image: "img-nova",
		instance: { vcpu: 1, memoryMib: 2048, diskMb: 4000 },
		enableInternet: true,
		env: { A: "1" },
	});
});

test("publicação nova: pede para a imagem antiga sair e liga a nova", async () => {
	const f = falso({ running: true, image: "img-antiga", obedece: true });
	await ligar(f.c, {}, { esperaMs: 20 });
	assert.deepEqual(f.chamadas, ["sinal 15", "start", "inatividade 900000"]);
});

test("se não sair sozinho no prazo, é derrubado", async () => {
	const f = falso({ running: true, image: "img-antiga" });
	await ligar(f.c, {}, { esperaMs: 20 });
	assert.deepEqual(f.chamadas, ["sinal 15", "destroy", "start", "inatividade 900000"]);
});

test("segredo ou endereço trocado reinicia o container que estava ligado", async () => {
	const f = falso({ running: true, image: "img-nova", marca: await marcaDe({ URL: "antigo" }), obedece: true });
	await ligar(f.c, { URL: "novo" }, { esperaMs: 20 });
	assert.deepEqual(f.chamadas, ["sinal 15", "start", "inatividade 900000"]);
});

test("com a imagem e os segredos certos, ou ainda ligando (imagem vazia), não é derrubado", async () => {
	for (const image of ["img-nova", ""]) {
		const f = falso({ running: true, image, marca: image ? await marcaDe({ A: "1" }) : "" });
		await ligar(f.c, { A: "1" });
		assert.deepEqual(f.chamadas, ["inatividade 900000"], `imagem "${image}"`);
	}
});

test("a marca não depende da ordem, muda com o valor e cabe no rótulo", async () => {
	const marca = await marcaDe({ A: "1", B: "2" });
	assert.equal(marca, await marcaDe({ B: "2", A: "1" }));
	assert.notEqual(marca, await marcaDe({ A: "1", B: "3" }));
	assert.ok(marca.length <= 64);
});

test("falha na partida: 503 com Retry-After, e o pedido não é entregue", async () => {
	let entregas = 0;
	const r = await atender(
		async () => { throw new Error("não subiu"); },
		async () => { entregas++; return new Response(); },
	);
	assert.equal(r.status, 503);
	assert.equal(r.headers.get("retry-after"), "5");
	assert.equal(entregas, 0);
});

test("falha depois de entregar o pedido: 502 sem Retry-After, para ninguém repetir a gravação", async () => {
	const r = await atender(async () => {}, async () => { throw new Error("caiu no meio"); });
	assert.equal(r.status, 502);
	assert.equal(r.headers.get("retry-after"), null);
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

test("liga com o prazo de inatividade que receber", async () => {
	const f = falso({ running: false });
	await ligar(f.c, {}, { inatividadeMs: 120_000 });
	assert.deepEqual(f.chamadas.at(-1), "inatividade 120000");
});

test("a nativa liga menor; sem a marca, ou com marca desconhecida, vale o tamanho da JVM", async () => {
	const jvm = { vcpu: 1, memoryMib: 2048, diskMb: 4000 };
	assert.deepEqual(tamanhoDe(undefined), jvm);
	assert.deepEqual(tamanhoDe("jvm"), jvm);
	assert.deepEqual(tamanhoDe("outra"), jvm);
	const f = falso({ running: false });
	await ligar(f.c, {}, { tamanho: tamanhoDe("nativa") });
	assert.deepEqual(f.opcoes().instance, { vcpu: 1, memoryMib: 512, diskMb: 2000 });
});

test("a imagem JVM não sabe do tamanho: a marca de imagem não vai para o servidor", () => {
	assert.equal(variaveisDoContainer({ IMAGEM: "nativa" }, "https://x.example").IMAGEM, undefined);
});

test("partida curta (a nativa leva 1 a 3 s): o pedido é liberado logo que o servidor responde", async () => {
	const inicio = Date.now();
	const porta = { fetch: async () => new Response("", { status: Date.now() - inicio >= 1050 ? 200 : 503 }) };
	await esperarPronto({ running: true }, porta);
	const demora = Date.now() - inicio;
	// perguntando a cada 500 ms seriam 1500 ms
	assert.ok(demora < 1400, `${demora} ms`);
});
