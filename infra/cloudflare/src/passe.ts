/**
 * Robô não gasta o servidor (OPS-6). O passe é um cookie assinado pelo Worker para quem o servidor
 * já atendeu como conta aprovada. Ele não dá acesso a nada: só permite acordar o servidor à vontade.
 */
import { LOGIN, SAUDE, decidirRota, responderTela } from "./rotas.ts";

export const COOKIE = "__Host-passe";
/** Vezes por dia, somando todo mundo, que alguém sem passe acorda o servidor para entrar */
export const LOGINS_POR_DIA = 20;
/** Teto de um mesmo IP dentro do dia. Com o servidor ligado nada conta: uma mesa no mesmo Wi-Fi gasta 1 ou 2 */
export const LOGINS_POR_IP = 6;

const DIA_MS = 24 * 60 * 60_000;
const VALIDADE_MS = 30 * DIA_MS;
const ATRIBUTOS = "Path=/; HttpOnly; Secure; SameSite=Lax";
const CHAVE = "acordadasSemPasse";

const texto = new TextEncoder();

function chave(segredo: string) {
	return crypto.subtle.importKey("raw", texto.encode(segredo), { name: "HMAC", hash: "SHA-256" }, false, [
		"sign",
		"verify",
	]);
}

export async function emitirPasse(segredo: string, agora = Date.now()): Promise<string> {
	const corpo = `v1.${agora + VALIDADE_MS}`;
	const assinatura = await crypto.subtle.sign("HMAC", await chave(segredo), texto.encode(corpo));
	return `${corpo}.${btoa(String.fromCharCode(...new Uint8Array(assinatura)))}`;
}

/** Até quando vale o passe deste cabeçalho; 0 se não há passe válido */
export async function passeAte(cookies: string, segredo: string, agora = Date.now()): Promise<number> {
	const valor = cookies.split(";").map((c) => c.trim()).find((c) => c.startsWith(`${COOKIE}=`));
	const partes = /^(v1\.(\d+))\.([A-Za-z0-9+/]{43}=)$/.exec(valor?.slice(COOKIE.length + 1) ?? "");
	if (!partes) return 0;
	const [, corpo, ate, assinatura] = partes;
	const bytes = Uint8Array.from(atob(assinatura), (c) => c.charCodeAt(0));
	const confere = await crypto.subtle.verify("HMAC", await chave(segredo), bytes, texto.encode(corpo));
	return confere && Number(ate) > agora ? Number(ate) : 0;
}

export interface Contagem {
	dia: string;
	total: number;
	porIp: Record<string, number>;
}

/** No IPv6 um aparelho troca de endereço à vontade dentro da própria rede (/64) */
function redeDe(ip: string): string {
	if (!ip.includes(":")) return ip;
	const [antes, depois] = ip.split("::").map((lado) => lado.split(":").filter(Boolean));
	const zeros = depois ? Array(8 - antes.length - depois.length).fill("0") : [];
	return [...antes, ...zeros, ...(depois ?? [])].slice(0, 4).map((g) => parseInt(g, 16).toString(16)).join(":");
}

interface Guarda {
	get(chave: string): Promise<Contagem | undefined>;
	put(chave: string, valor: Contagem): Promise<unknown>;
}

/** Conta as vezes que o servidor foi acordado sem passe. Vive no Durable Object. */
export class Portaria {
	private guarda: Guarda;
	private relogio: () => number;
	private contagem: Contagem = { dia: "", total: 0, porIp: {} };

	constructor(guarda: Guarda, relogio: () => number = Date.now) {
		this.guarda = guarda;
		this.relogio = relogio;
	}

	async carregar(): Promise<void> {
		this.contagem = (await this.guarda.get(CHAVE)) ?? this.contagem;
	}

	/** Sem await, para dois pedidos ao mesmo tempo não contarem como um */
	deixarAcordar(ip: string): boolean {
		// dia no horário de Brasília
		const dia = new Date(this.relogio() - 3 * 60 * 60_000).toISOString().slice(0, 10);
		if (this.contagem.dia !== dia) this.contagem = { dia, total: 0, porIp: {} };
		const { total, porIp } = this.contagem;
		const rede = redeDe(ip);
		if (total >= LOGINS_POR_DIA || (porIp[rede] ?? 0) >= LOGINS_POR_IP) return false;
		this.contagem = { dia, total: total + 1, porIp: { ...porIp, [rede]: (porIp[rede] ?? 0) + 1 } };
		void this.guarda.put(CHAVE, this.contagem);
		return true;
	}
}

const ehLogin = (caminho: string) => LOGIN.includes(caminho);

/** 2xx aqui só sai para conta aprovada: a pendente também recebe 200 em "quem sou eu" e ao sair */
const provaAprovacao = (caminho: string, status: number) =>
	status >= 200 &&
	status < 300 &&
	caminho.startsWith("/api/v1/") &&
	caminho !== "/api/v1/usuarios/me" &&
	!caminho.startsWith("/api/v1/auth/");

function comCookie(resposta: Response, cookie: string): Response {
	const saida = new Response(resposta.body, resposta);
	saida.headers.append("set-cookie", cookie);
	return saida;
}

const TENTE_MAIS_TARDE = `<!doctype html><html lang="pt-BR"><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1"><title>Tente mais tarde</title>
<body style="font-family:system-ui,sans-serif;text-align:center;padding:3rem 1rem">
<h1>Tente mais tarde</h1><p>O site recebeu muitas tentativas de entrada hoje.</p></body></html>`;

interface Porta {
	/** Sem o segredo cadastrado não há passe nem limite: o site funciona como antes */
	segredo: string | undefined;
	portaria: Portaria;
	dormindo(): boolean;
	encaminhar(): Promise<Response>;
	agora?: () => number;
}

/** No Durable Object: decide se o pedido pode acordar o servidor e carimba o passe na volta */
export async function porteiro(pedido: Request, porta: Porta): Promise<Response> {
	const { segredo } = porta;
	if (!segredo) return porta.encaminhar();
	const agora = porta.agora?.() ?? Date.now();
	const { pathname } = new URL(pedido.url);
	const ate = await passeAte(pedido.headers.get("cookie") ?? "", segredo, agora);
	// Daqui até encaminhar não pode haver await: é ele que marca a partida como iniciada
	if (!ate && porta.dormindo()) {
		// a saúde é o primeiro passo da entrada: liga aqui e a ida ao Google já o encontra ligado
		if (!ehLogin(pathname) && pathname !== SAUDE) return new Response(null, { status: 401 });
		if (!porta.portaria.deixarAcordar(pedido.headers.get("cf-connecting-ip") ?? "sem-ip")) {
			return new Response(TENTE_MAIS_TARDE, {
				status: 429,
				headers: { "content-type": "text/html; charset=utf-8", "cache-control": "no-store", "retry-after": "3600" },
			});
		}
	}
	const resposta = await porta.encaminhar();
	// renova no máximo uma vez por dia
	if (!provaAprovacao(pathname, resposta.status) || ate > agora + VALIDADE_MS - DIA_MS) return resposta;
	const passe = await emitirPasse(segredo, agora);
	return comCookie(resposta, `${COOKIE}=${passe}; Max-Age=${VALIDADE_MS / 1000}; ${ATRIBUTOS}`);
}

interface Limitador {
	limit(opcoes: { key: string }): Promise<{ success: boolean }>;
}

interface Borda {
	assets: { fetch(pedido: Request): Promise<Response> };
	limiteApi?: Limitador;
	limiteLogin?: Limitador;
	servidor(pedido: Request): Promise<Response>;
}

/** Falha do limitador não pode trancar o site */
async function passouDoLimite(limitador: Limitador | undefined, pedido: Request): Promise<boolean> {
	if (!limitador) return false;
	try {
		return !(await limitador.limit({ key: pedido.headers.get("cf-connecting-ip") ?? "sem-ip" })).success;
	} catch (erro) {
		console.error("Limite por IP indisponível", erro);
		return false;
	}
}

async function atenderNaBorda(pedido: Request, borda: Borda): Promise<Response> {
	switch (decidirRota(pedido)) {
		case "tela":
			return responderTela(pedido, borda.assets);
		case "nao-existe":
			return new Response(null, { status: 404 });
		case "sem-sessao":
			return new Response(null, { status: 401 });
		case "api": {
			const limitador = ehLogin(new URL(pedido.url).pathname) ? borda.limiteLogin : borda.limiteApi;
			if (await passouDoLimite(limitador, pedido)) {
				return new Response("Muitos pedidos. Espere um minuto.", {
					status: 429,
					headers: { "content-type": "text/plain; charset=utf-8", "retry-after": "60" },
				});
			}
			return borda.servidor(pedido);
		}
	}
}

/** No Worker: tudo o que entra */
export async function receber(pedido: Request, borda: Borda): Promise<Response> {
	const resposta = await atenderNaBorda(pedido, borda);
	if (new URL(pedido.url).pathname !== "/api/v1/auth/logout") return resposta;
	return comCookie(resposta, `${COOKIE}=; Max-Age=0; ${ATRIBUTOS}`);
}
