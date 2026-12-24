import { readFileSync } from "node:fs";
import { join } from "node:path";
import { test } from "node:test";
import assert from "node:assert/strict";
import { COOKIE, LOGINS_POR_DIA, LOGINS_POR_IP, Portaria, emitirPasse, passeAte, porteiro, receber } from "../src/passe.ts";

const SEGREDO = "segredo-de-teste";
const DIA = 24 * 60 * 60_000;
const AGORA = Date.UTC(2026, 0, 10, 15);
const LOGIN = "/oauth2/authorization/google";
const DADOS = "/api/v1/jogos";

const pedido = (caminho: string, cookie = "", method = "GET", ip = "") =>
	new Request(`https://ficha.example${caminho}`, {
		method,
		headers: { ...(cookie && { cookie }), ...(ip && { "cf-connecting-ip": ip }) },
	});

let aparelhos = 0;
/** Um IP diferente a cada chamada, para o teto por IP não entrar onde não é o assunto */
const outroIp = () => `198.51.${Math.floor(++aparelhos / 250)}.${aparelhos % 250}`;

const passe = async (agora = AGORA, segredo = SEGREDO) => `${COOKIE}=${await emitirPasse(segredo, agora)}`;

function casa({ segredo = SEGREDO as string | undefined, guardado = new Map<string, any>() } = {}) {
	const estado = { dormindo: true, acordadas: 0, status: 200, agora: AGORA };
	const portaria = new Portaria(
		{ get: async (c) => guardado.get(c), put: async (c, v) => void guardado.set(c, v) },
		() => estado.agora,
	);
	const pedir = (caminho: string, cookie = "", method = "GET", ip = outroIp()) =>
		porteiro(pedido(caminho, cookie, method, ip), {
			segredo,
			portaria,
			agora: () => estado.agora,
			dormindo: () => estado.dormindo,
			encaminhar: async () => {
				if (estado.dormindo) estado.acordadas++;
				return new Response("ok", { status: estado.status, headers: { "set-cookie": "SESSIONID=s" } });
			},
		});
	return { estado, portaria, pedir, guardado };
}

const passeNovo = (r: Response) => r.headers.getSetCookie().find((c) => c.startsWith(`${COOKIE}=`));

test("cookie inventado não acorda o servidor", async () => {
	const c = casa();
	for (const cookie of ["SESSIONID=x", `SESSIONID=x; ${COOKIE}=v1.99999999999999.abc`, `SESSIONID=x; ${COOKIE}=%%%`]) {
		assert.equal((await c.pedir(DADOS, cookie)).status, 401, cookie);
	}
	assert.equal(c.estado.acordadas, 0);
});

test("passe válido vale 30 dias e acorda o servidor", async () => {
	const c = casa();
	assert.equal(await passeAte(await passe(), SEGREDO, AGORA), AGORA + 30 * DIA);
	assert.equal((await c.pedir(DADOS, `SESSIONID=s; ${await passe()}`)).status, 200);
	assert.equal(c.estado.acordadas, 1);
});

test("passe vencido, adulterado ou de outro segredo não vale", async () => {
	const bom = await passe();
	const [nome, versao, ate, assinatura] = [COOKIE, ...bom.slice(COOKIE.length + 1).split(".")];
	for (const ruim of [
		await passe(AGORA - 31 * DIA),
		await passe(AGORA, "outro"),
		`${nome}=${versao}.${Number(ate) + DIA}.${assinatura}`,
		`${nome}=${versao}.${ate}.${assinatura.slice(0, -2)}`,
		`x${bom}`,
	]) {
		assert.equal(await passeAte(ruim, SEGREDO, AGORA), 0, ruim);
	}
});

test("2xx de conta aprovada grava o passe, sem perder os cookies do servidor", async () => {
	const c = casa();
	c.estado.dormindo = false;
	const r = await c.pedir(DADOS, "SESSIONID=s");
	const novo = passeNovo(r)!;
	for (const parte of ["Path=/", "Max-Age=2592000", "HttpOnly", "Secure", "SameSite=Lax"]) assert.ok(novo.includes(parte), parte);
	assert.ok(await passeAte(novo.split(";")[0], SEGREDO, AGORA));
	assert.ok(r.headers.getSetCookie().includes("SESSIONID=s"));
	assert.equal(await r.text(), "ok");
});

test("conta pendente ou banida, login e recusa não ganham passe", async () => {
	const c = casa();
	c.estado.dormindo = false;
	// a conta pendente recebe 200 só em "quem sou eu" e ao sair
	for (const caminho of ["/api/v1/usuarios/me", "/api/v1/auth/me", LOGIN, "/login/oauth2/code/google"]) {
		assert.equal(passeNovo(await c.pedir(caminho, "SESSIONID=s")), undefined, caminho);
	}
	for (const status of [302, 401, 403, 404, 502]) {
		c.estado.status = status;
		assert.equal(passeNovo(await c.pedir(DADOS, "SESSIONID=s")), undefined, String(status));
	}
});

test("o passe é renovado uma vez por dia, não a cada pedido", async () => {
	const c = casa();
	c.estado.dormindo = false;
	const cookie = `SESSIONID=s; ${await passe()}`;
	assert.equal(passeNovo(await c.pedir(DADOS, cookie)), undefined);
	c.estado.agora += 2 * DIA;
	assert.ok(passeNovo(await c.pedir(DADOS, cookie)));
});

test(`a ${LOGINS_POR_DIA + 1}ª entrada sem passe no dia não acorda; no dia seguinte volta`, async () => {
	const c = casa();
	for (let i = 0; i < LOGINS_POR_DIA; i++) assert.equal((await c.pedir(LOGIN)).status, 200);
	const r = await c.pedir(LOGIN);
	assert.equal(r.status, 429);
	assert.match(r.headers.get("content-type")!, /text\/html/);
	assert.match(await r.text(), /Tente mais tarde/);
	assert.equal(c.estado.acordadas, LOGINS_POR_DIA);
	c.estado.agora += DIA;
	assert.equal((await c.pedir(LOGIN)).status, 200);
});

test("a contagem sobrevive ao reinício do objeto", async () => {
	const antes = casa();
	for (let i = 0; i < LOGINS_POR_DIA; i++) await antes.pedir(LOGIN);
	const depois = casa({ guardado: antes.guardado });
	await depois.portaria.carregar();
	assert.equal((await depois.pedir(LOGIN)).status, 429);
});

test("dono com passe entra mesmo com o limite estourado", async () => {
	const c = casa();
	for (let i = 0; i <= LOGINS_POR_DIA; i++) await c.pedir(LOGIN);
	const cookie = `SESSIONID=s; ${await passe()}`;
	assert.equal((await c.pedir(LOGIN, cookie)).status, 200);
	assert.equal((await c.pedir(DADOS, cookie)).status, 200);
});

test("servidor acordado não pede passe nem gasta a contagem: ninguém é barrado no meio da sessão", async () => {
	const c = casa();
	c.estado.dormindo = false;
	for (let i = 0; i < 100; i++) {
		assert.equal((await c.pedir(LOGIN)).status, 200);
		assert.equal((await c.pedir(DADOS, "SESSIONID=s")).status, 200);
	}
});

test("sem o segredo cadastrado nada é barrado nem carimbado", async () => {
	const c = casa({ segredo: "" });
	for (let i = 0; i <= LOGINS_POR_DIA; i++) assert.equal((await c.pedir(LOGIN)).status, 200);
	const r = await c.pedir(DADOS, "SESSIONID=s");
	assert.equal(r.status, 200);
	assert.equal(passeNovo(r), undefined);
});

function limitador(limite: number) {
	const vezes = new Map<string, number>();
	return {
		limit: async ({ key }: { key: string }) => {
			vezes.set(key, (vezes.get(key) ?? 0) + 1);
			return { success: vezes.get(key)! <= limite };
		},
	};
}

function borda(limites: { api?: any; login?: any } = {}) {
	let noServidor = 0;
	const pedir = (caminho: string, cookie = "SESSIONID=s", method = "GET", ip = "203.0.113.7") => {
		const p = pedido(caminho, cookie, method);
		p.headers.set("cf-connecting-ip", ip);
		return receber(p, {
			assets: { fetch: async () => new Response("<html>", { headers: { "content-type": "text/html" } }) },
			limiteApi: limites.api,
			limiteLogin: limites.login,
			servidor: async () => (noServidor++, new Response("ok")),
		});
	};
	return { pedir, noServidor: () => noServidor };
}

/** Os limites publicados */
function publicado(nome: string): number {
	const texto = readFileSync(join(import.meta.dirname, "../wrangler.jsonc"), "utf8");
	const achado = texto.match(new RegExp(`"name": "${nome}", "namespace_id": "\\d+", "simple": \\{ "limit": (\\d+), "period": 60 \\}`));
	assert.ok(achado, nome);
	return Number(achado[1]);
}

test("mesa com 10 celulares no mesmo IP não é barrada", async () => {
	const b = borda({ api: limitador(publicado("LIMITE_API")), login: limitador(publicado("LIMITE_LOGIN")) });
	for (let celular = 0; celular < 10; celular++) {
		// todos entram no mesmo minuto, um deles duas vezes, abrem a ficha e atualizam duas vezes
		for (let i = 0; i < 2; i++) {
			assert.equal((await b.pedir(LOGIN)).status, 200);
			assert.equal((await b.pedir("/login/oauth2/code/google")).status, 200);
		}
		for (let i = 0; i < 40; i++) assert.equal((await b.pedir(DADOS)).status, 200);
	}
});

test("acima do limite por IP o pedido não chega ao servidor, e outro IP segue", async () => {
	const b = borda({ api: limitador(2), login: limitador(1) });
	await b.pedir(DADOS);
	await b.pedir(DADOS);
	const r = await b.pedir(DADOS);
	assert.equal(r.status, 429);
	assert.equal(r.headers.get("retry-after"), "60");
	await b.pedir(LOGIN);
	assert.equal((await b.pedir(LOGIN)).status, 429);
	assert.equal(b.noServidor(), 3);
	assert.equal((await b.pedir(DADOS, "SESSIONID=s", "GET", "198.51.100.1")).status, 200);
});

test("limitador ausente ou com defeito não tranca ninguém", async () => {
	assert.equal((await borda().pedir(DADOS)).status, 200);
	const quebrado = { limit: async () => { throw new Error("fora"); } };
	assert.equal((await borda({ api: quebrado }).pedir(DADOS)).status, 200);
});

test("o que não precisa do servidor não chega nele", async () => {
	const b = borda();
	assert.equal((await b.pedir("/api/public/outra")).status, 404);
	assert.equal((await b.pedir(DADOS, "SESSIONID=s", "OPTIONS")).status, 404);
	assert.equal((await b.pedir(DADOS, "")).status, 401);
	assert.equal((await b.pedir("/jogos")).status, 200);
	assert.equal(b.noServidor(), 0);
});

test("sair apaga o passe, mesmo sem sessão", async () => {
	const b = borda();
	for (const cookie of ["SESSIONID=s", ""]) {
		const r = await b.pedir("/api/v1/auth/logout", cookie, "POST");
		assert.match(passeNovo(r)!, /^__Host-passe=;.*Max-Age=0/);
	}
	assert.equal(passeNovo(await b.pedir(DADOS)), undefined);
});

/** Borda e porteiro ligados um no outro, como no Worker publicado */
function site() {
	const c = casa();
	const pedir = (caminho: string, cookie = "", method = "GET", ip = outroIp()) =>
		receber(pedido(caminho, cookie, method, ip), {
			assets: { fetch: async () => new Response("<html>") },
			servidor: async (p) => {
				const ip = p.headers.get("cf-connecting-ip")!;
				const r = await c.pedir(new URL(p.url).pathname, p.headers.get("cookie") ?? "", "GET", ip);
				// a partir daqui o servidor está ligado
				if (r.ok) c.estado.dormindo = false;
				return r;
			},
		});
	const contadas = () => c.guardado.get("acordadasSemPasse")?.total ?? 0;
	return { ...c, pedir, contadas };
}

const SAUDE = "/api/public/health";

test("entrar com o servidor desligado: a saúde liga, conta uma vez e a ida ao Google não conta de novo", async () => {
	const s = site();
	const r = await s.pedir(SAUDE);
	assert.equal(r.status, 200);
	assert.equal(passeNovo(r), undefined);
	assert.equal((await s.pedir(LOGIN)).status, 200);
	assert.equal((await s.pedir("/login/oauth2/code/google?code=x")).status, 200);
	assert.equal(s.estado.acordadas, 1);
	assert.equal(s.contadas(), 1);
});

test("com o servidor ligado a saúde passa sem gastar o limite", async () => {
	const s = site();
	s.estado.dormindo = false;
	for (let i = 0; i <= LOGINS_POR_DIA; i++) assert.equal((await s.pedir(SAUDE)).status, 200);
	assert.equal(s.contadas(), 0);
});

test("limite do dia estourado: a saúde responde 429 sem ligar; quem tem passe liga", async () => {
	const s = site();
	for (let i = 0; i < LOGINS_POR_DIA; i++) {
		s.estado.dormindo = true;
		await s.pedir(LOGIN);
	}
	s.estado.dormindo = true;
	const acordadas = s.estado.acordadas;
	const r = await s.pedir(SAUDE);
	assert.equal(r.status, 429);
	assert.equal(s.estado.acordadas, acordadas);
	assert.equal((await s.pedir(SAUDE, `${await passe()}`)).status, 200);
	assert.equal(s.estado.acordadas, acordadas + 1);
});

test("o resto da rota pública continua fechado", async () => {
	const s = site();
	for (const [caminho, method] of [["/api/public/outra", "GET"], [`${SAUDE}/x`, "GET"], [SAUDE, "POST"], [SAUDE, "OPTIONS"]]) {
		assert.equal((await s.pedir(caminho, "", method)).status, 404, `${method} ${caminho}`);
	}
	assert.equal(s.estado.acordadas, 0);
});

const MESA = "203.0.113.7";

test("um IP só não gasta o dia: passa do teto dele e os outros seguem entrando", async () => {
	const c = casa();
	for (let i = 0; i < LOGINS_POR_IP; i++) assert.equal((await c.pedir(LOGIN, "", "GET", MESA)).status, 200);
	for (let i = 0; i < LOGINS_POR_DIA; i++) assert.equal((await c.pedir(LOGIN, "", "GET", MESA)).status, 429);
	assert.equal(c.estado.acordadas, LOGINS_POR_IP);
	// as recusadas não contaram no dia
	for (let i = LOGINS_POR_IP; i < LOGINS_POR_DIA; i++) assert.equal((await c.pedir(LOGIN)).status, 200);
	c.estado.agora += DIA;
	assert.equal((await c.pedir(LOGIN, "", "GET", MESA)).status, 200);
});

test("no IPv6 o teto vale para a rede do aparelho, não para cada endereço", async () => {
	const c = casa();
	const enderecos = ["2001:db8:1:2::1", "2001:db8:1:2:aaaa:bbbb:cccc:1", "2001:0db8:0001:0002:0:0:0:9"];
	for (let i = 0; i < LOGINS_POR_IP; i++) await c.pedir(LOGIN, "", "GET", enderecos[i % 3]);
	assert.equal((await c.pedir(LOGIN, "", "GET", "2001:db8:1:2::ffff")).status, 429);
	assert.equal((await c.pedir(LOGIN, "", "GET", "2001:db8:1:3::1")).status, 200);
	assert.equal((await c.pedir(LOGIN, "", "GET", "2001:db8::1")).status, 200);
});

test("dez celulares no mesmo Wi-Fi entram, e só quem liga o servidor conta", async () => {
	const s = site();
	for (let celular = 0; celular < 10; celular++) {
		for (const caminho of [SAUDE, LOGIN, "/login/oauth2/code/google?code=x"]) {
			assert.equal((await s.pedir(caminho, "", "GET", MESA)).status, 200, `${celular} ${caminho}`);
		}
	}
	assert.equal(s.contadas(), 1);
});

test("do Google só os dois caminhos exatos, e só GET, chegam ao servidor", async () => {
	const s = site();
	for (const [caminho, method] of [
		["/oauth2/authorization/x", "GET"],
		["/oauth2/authorization/google/x", "GET"],
		["/login/oauth2/code/x", "GET"],
		["/login/oauth2/", "GET"],
		[LOGIN, "POST"],
		[LOGIN, "HEAD"],
		["/login/oauth2/code/google", "POST"],
	]) {
		assert.equal((await s.pedir(caminho, "", method)).status, 404, `${method} ${caminho}`);
	}
	assert.equal(s.estado.acordadas, 0);
	assert.equal(s.contadas(), 0);
});
