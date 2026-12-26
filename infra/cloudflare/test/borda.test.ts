import { test } from "node:test";
import assert from "node:assert/strict";
import { vagas, comCopia } from "../src/borda.ts";

const BASE = "https://hydroon.com.br";
const PACOTE = "/api/v1/jogos/7/pacote-regras";
const IMAGEM = "/api/v1/configuracoes/racas/3/imagem/arquivo";

/** Cache em memória com o que o Worker usa. */
function cacheFalso(falha: { abrir?: boolean; match?: boolean; put?: boolean } = {}) {
	const guardado = new Map<string, { headers: [string, string][]; corpo: Promise<string> }>();
	const cache = {
		async match(chave: string) {
			if (falha.match) throw new Error("match");
			const c = guardado.get(chave);
			return c && new Response(await c.corpo, { headers: c.headers });
		},
		async put(chave: string, resposta: Response) {
			if (falha.put) throw new Error("put");
			guardado.set(chave, { headers: [...resposta.headers], corpo: resposta.text() });
		},
	} as unknown as Cache;
	return {
		guardado,
		abrir: async () => {
			if (falha.abrir) throw new Error("abrir");
			return cache;
		},
		tudo: async () => (await Promise.all([...guardado].map(async ([k, v]) => `${k} ${v.headers} ${await v.corpo}`))).join("\n"),
	};
}

/** Servidor de mentira com o contrato do BE-63: confere o cookie ANTES de olhar X-Copias. */
function servidorFalso() {
	const estado = {
		versao: 5,
		papeis: { mestre: "MESTRE", ana: "JOGADOR", bia: "JOGADOR", caio: "JOGADOR" } as Record<string, string>,
		segredos: {} as Record<string, string>,
		guardarPorEngano: false,
		falhando: 0,
		pedidos: [] as Request[],
	};
	const servidor = async (pedido: Request): Promise<Response> => {
		estado.pedidos.push(pedido);
		if (estado.falhando) return new Response(estado.falhando === 204 ? null : "caiu", { status: estado.falhando });
		const quem = /SESSIONID=([a-z]+)/.exec(pedido.headers.get("cookie") ?? "")?.[1];
		if (!quem) return new Response("entre", { status: 401 });
		const papel = estado.papeis[quem];
		if (!papel) return new Response("fora do jogo", { status: 403 });
		const imagem = new URL(pedido.url).pathname.includes("/imagem/");
		const tamanho = new URL(pedido.url).searchParams.get("tamanho") ?? "inteira";
		const segredo = estado.segredos[quem];
		const grupo = segredo && !imagem ? "PESSOAL" : papel;
		const selo = imagem ? `img${estado.versao}${tamanho}` : `${grupo}-${estado.versao}-${segredo ?? "comum"}`;
		const corpo = imagem
			? `imagem ${tamanho} v${estado.versao}`
			: `regras v${estado.versao} de ${papel}${segredo ? ` com SEGREDO-${segredo}` : ""}`;
		const headers = new Headers({
			"x-selo": selo,
			"cache-control": imagem ? "max-age=31536000, private, immutable" : "no-store",
			"set-cookie": `SESSIONID=${quem}; Path=/`,
		});
		if ((pedido.headers.get("x-copias") ?? "").split(",").includes(selo) && grupo !== "PESSOAL") {
			headers.set("x-copia", "usar");
			return new Response(null, { status: 204, headers });
		}
		if (grupo !== "PESSOAL" || estado.guardarPorEngano) headers.set("x-copia", "guardar");
		headers.set("content-type", imagem ? "image/webp" : "application/json");
		headers.set("content-length", String(corpo.length));
		return new Response(corpo, { headers });
	};
	return { estado, servidor };
}

function mesa(falha: Parameters<typeof cacheFalso>[0] = {}) {
	const c = cacheFalso(falha);
	const s = servidorFalso();
	async function pedir(quem: string | null, caminho = PACOTE, headers: Record<string, string> = {}) {
		const pedido = new Request(BASE + caminho, { headers: { ...(quem ? { cookie: `SESSIONID=${quem}` } : {}), ...headers } });
		const tarefas: Promise<unknown>[] = [];
		const r = await comCopia(pedido, vagas(pedido), c.abrir, s.servidor, (t) => tarefas.push(t));
		await Promise.all(tarefas);
		return { status: r.status, corpo: await r.text(), h: r.headers, origem: r.headers.get("x-veio-de") };
	}
	return { ...c, ...s, pedir };
}

test("segunda pessoa do mesmo grupo recebe a cópia, e o servidor foi consultado nas duas", async () => {
	const m = mesa();
	assert.equal((await m.pedir("ana")).origem, "servidor");
	const bia = await m.pedir("bia");
	assert.deepEqual([bia.status, bia.origem, bia.corpo], [200, "copia", "regras v5 de JOGADOR"]);
	assert.equal(bia.h.get("cache-control"), "no-store");
	assert.equal(bia.h.get("x-copia"), null);
	assert.equal(m.estado.pedidos.length, 2);
});

test("sem permissão a cópia nunca sai: sem cookie, de fora, removido e servidor em erro", async () => {
	const m = mesa();
	for (const caminho of [PACOTE, IMAGEM]) {
		await m.pedir("mestre", caminho);
		await m.pedir("ana", caminho);
		delete m.estado.papeis.bia;
		const casos = [await m.pedir(null, caminho), await m.pedir("estranho", caminho), await m.pedir("bia", caminho)];
		assert.deepEqual(casos.map((r) => r.status), [401, 403, 403]);
		for (const r of casos) {
			assert.equal(r.origem, "servidor");
			assert.doesNotMatch(r.corpo, /regras|imagem/);
		}
		for (const status of [401, 403, 404, 500, 502, 204]) {
			m.estado.falhando = status;
			const r = await m.pedir("ana", caminho);
			assert.equal(r.status, status);
			assert.doesNotMatch(r.corpo, /regras v|imagem /);
		}
		m.estado.falhando = 0;
		m.estado.papeis.bia = "JOGADOR";
	}
});

test("com a cópia do Mestre quente o Jogador recebe a dele, e X-Copias do aparelho é apagado", async () => {
	const m = mesa();
	// cache vazio: nada do aparelho chega ao servidor
	await m.pedir("ana", IMAGEM, { "x-copias": "FORJADO" });
	assert.equal(m.estado.pedidos.at(-1)!.headers.get("x-copias"), null);
	await m.pedir("mestre");
	const ana = await m.pedir("ana", PACOTE, { "x-copias": "FORJADO" });
	assert.equal(ana.corpo, "regras v5 de JOGADOR");
	// só vai o selo da cópia que o próprio Worker tem
	assert.equal(m.estado.pedidos.at(-1)!.headers.get("x-copias"), "MESTRE-5-comum");
});

test("segredo por jogador: nada PESSOAL é guardado, mesmo se o servidor mandar guardar por engano", async () => {
	for (const engano of [false, true]) {
		const m = mesa();
		m.estado.guardarPorEngano = engano;
		m.estado.segredos = { ana: "X", caio: "Y" };
		for (let volta = 0; volta < 2; volta++) {
			assert.match((await m.pedir("ana")).corpo, /SEGREDO-X/);
			assert.doesNotMatch((await m.pedir("bia")).corpo, /SEGREDO/);
			const caio = (await m.pedir("caio")).corpo;
			assert.match(caio, /SEGREDO-Y/);
			assert.doesNotMatch(caio, /SEGREDO-X/);
		}
		assert.doesNotMatch(await m.tudo(), /PESSOAL|SEGREDO/);
		m.estado.segredos = { bia: "Y" };
		assert.match((await m.pedir("bia")).corpo, /SEGREDO-Y/);
		const ana = await m.pedir("ana");
		assert.deepEqual([ana.origem, ana.corpo], ["copia", "regras v5 de JOGADOR"]);
	}
});

test("Set-Cookie de uma pessoa não entra na cópia nem chega a outra; a cópia leva só quatro cabeçalhos", async () => {
	const m = mesa();
	await m.pedir("ana");
	for (const { headers } of m.guardado.values()) {
		assert.deepEqual(headers.map(([n]) => n).sort(), ["cache-control", "content-length", "content-type", "x-selo"]);
	}
	const bia = await m.pedir("bia");
	assert.equal(bia.origem, "copia");
	assert.equal(bia.h.get("set-cookie"), "SESSIONID=bia; Path=/");
});

test("versão nova: a cópia velha, mesmo guardada depois, não é entregue", async () => {
	const m = mesa();
	await m.pedir("ana");
	const velha = new Map(m.guardado);
	m.estado.versao = 6;
	await m.pedir("bia");
	for (const [k, v] of velha) m.guardado.set(k, v);
	assert.equal((await m.pedir("ana")).corpo, "regras v6 de JOGADOR");
});

test("cache fora do ar em cada operação: a resposta certa do servidor chega", async () => {
	for (const falha of [{ abrir: true }, { match: true }, { put: true }]) {
		const m = mesa(falha);
		await m.pedir("ana");
		const bia = await m.pedir("bia");
		assert.deepEqual([bia.status, bia.corpo], [200, "regras v5 de JOGADOR"], JSON.stringify(falha));
	}
});

test("204 usar sem a cópia correspondente: pede de novo sem selos", async () => {
	const m = mesa();
	await m.pedir("ana");
	let vezes = 0;
	const pedido = new Request(BASE + PACOTE, { headers: { cookie: "SESSIONID=bia" } });
	const r = await comCopia(pedido, vagas(pedido), m.abrir, async (p) => {
		if (++vezes === 1) return new Response(null, { status: 204, headers: { "x-copia": "usar", "x-selo": "outro" } });
		assert.equal(p.headers.get("x-copias"), null);
		return m.servidor(p);
	}, () => {});
	assert.deepEqual([r.status, await r.text(), vezes], [200, "regras v5 de JOGADOR", 2]);
});

test("servidor caído não apaga a cópia: na volta, com o mesmo selo, ela é usada", async () => {
	const m = mesa();
	await m.pedir("ana");
	m.estado.falhando = 502;
	assert.equal((await m.pedir("bia")).status, 502);
	m.estado.falhando = 0;
	assert.equal((await m.pedir("bia")).origem, "copia");
});

test("só guarda 200 marcado com guardar", async () => {
	for (const [status, marca] of [[200, null], [206, "guardar"], [404, "guardar"], [500, "guardar"], [204, "guardar"]] as const) {
		const m = mesa();
		const headers: Record<string, string> = { "x-selo": "JOGADOR-1-a", ...(marca ? { "x-copia": marca } : {}) };
		const pedido = new Request(BASE + PACOTE, { headers: { cookie: "SESSIONID=ana" } });
		await comCopia(pedido, vagas(pedido), m.abrir, async () => new Response(status === 204 ? null : "x", { status, headers }), () => {});
		assert.equal(m.guardado.size, 0, `${status} ${marca}`);
	}
});

test("o que fica fora da borda não tem vaga", () => {
	const fora = [
		["/api/v1/usuarios/me"], ["/api/v1/fichas/1"], ["/mcp"], ["/mcp", "POST"], ["/oauth2/token", "POST"], ["/.well-known/oauth-protected-resource/mcp"], ["/api/v1/fichas/1/imagens/2/arquivo"], ["/api/v1/eventos"],
		["/api/v1/jogos/7/eventos"], ["/oauth2/authorization/google"], ["/api/v1/configuracoes/itens"],
		[PACOTE, "POST"], [IMAGEM, "DELETE"], [IMAGEM, "HEAD"], [PACOTE, "GET", "bytes=0-1"], [IMAGEM, "GET", "bytes=0-1"],
	];
	for (const [caminho, method = "GET", range] of fora) {
		const p = new Request(BASE + caminho, { method, headers: range ? { range } : {} });
		assert.deepEqual(vagas(p), [], `${method} ${caminho}`);
	}
});

test("miniatura e inteira não se misturam", async () => {
	const m = mesa();
	await m.pedir("ana", `${IMAGEM}?tamanho=miniatura`);
	assert.equal((await m.pedir("bia", IMAGEM)).corpo, "imagem inteira v5");
	assert.equal((await m.pedir("caio", `${IMAGEM}?tamanho=miniatura`)).corpo, "imagem miniatura v5");
	assert.equal(m.guardado.size, 2);
});

test("resposta comprimida não leva content-length para a cópia, nem o do 204 vai na entrega", async () => {
	const m = mesa();
	const pedido = new Request(BASE + PACOTE, { headers: { cookie: "SESSIONID=ana" } });
	const tarefas: Promise<unknown>[] = [];
	await comCopia(pedido, vagas(pedido), m.abrir, async () => new Response("texto inteiro", {
		headers: { "x-selo": "JOGADOR-1-a", "x-copia": "guardar", "content-encoding": "gzip", "content-length": "3" },
	}), (t) => tarefas.push(t));
	await Promise.all(tarefas);
	assert.ok(![...m.guardado.values()][0].headers.some(([n]) => n === "content-length"));
	const r = await comCopia(pedido, vagas(pedido), m.abrir, async () => new Response(null, {
		status: 204, headers: { "x-selo": "JOGADOR-1-a", "x-copia": "usar", "content-length": "0" },
	}), () => {});
	assert.equal(r.headers.get("content-length"), null);
	assert.equal(await r.text(), "texto inteiro");
});

test("camadas desligadas no servidor: sem X-Copia nada é guardado nem usado; X-Aparelho chega nas duas origens", async () => {
	const m = mesa();
	await m.pedir("ana");
	// CACHE_CLOUDFLARE=false: o servidor ignora X-Copias e não manda X-Copia, mesmo com cópia quente
	const desligada = async () => new Response("do servidor", { headers: { "x-selo": "JOGADOR-5-comum" } });
	const pedido = new Request(BASE + PACOTE, { headers: { cookie: "SESSIONID=bia" } });
	const antes = await m.tudo();
	const r = await comCopia(pedido, vagas(pedido), m.abrir, desligada, () => {});
	assert.deepEqual([await r.text(), r.headers.get("x-veio-de")], ["do servidor", "servidor"]);
	assert.equal(await m.tudo(), antes);
	// CACHE_APARELHO=false: o aviso é da resposta desta pessoa, também quando o corpo vem da cópia
	const usar = async () => new Response(null, {
		status: 204, headers: { "x-selo": "JOGADOR-5-comum", "x-copia": "usar", "x-aparelho": "nao-guardar" },
	});
	const c = await comCopia(pedido, vagas(pedido), m.abrir, usar, () => {});
	assert.deepEqual([c.headers.get("x-veio-de"), c.headers.get("x-aparelho")], ["copia", "nao-guardar"]);
});

test("resposta cortada no meio ou sem tamanho não vira cópia", async () => {
	for (const tamanho of ["200", null]) {
		const c = cacheFalso();
		const tarefas: Promise<unknown>[] = [];
		const pedido = new Request(BASE + PACOTE);
		const headers = new Headers({ "x-selo": "JOGADOR-5-comum", "x-copia": "guardar" });
		if (tamanho) headers.set("content-length", tamanho);
		const servidor = async () => new Response("so metade", { headers });
		const r = await comCopia(pedido, vagas(pedido), c.abrir, servidor, (t) => tarefas.push(t));
		await Promise.all(tarefas);
		assert.equal(await r.text(), "so metade");
		assert.equal(c.guardado.size, 0);
	}
});
