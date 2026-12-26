export type Rota = "tela" | "api" | "sem-sessao" | "nao-existe";

/** Endereços da IA (MCP e OAuth): vão ao servidor sem cookie, só por igualdade exata. A mesma lista está no wrangler.jsonc. */
export const CAMINHOS_DA_IA: readonly string[] = [
	"/mcp",
	"/oauth2/authorize",
	"/oauth2/token",
	"/oauth2/register",
	"/oauth2/revoke",
	"/.well-known/oauth-authorization-server",
	"/.well-known/oauth-protected-resource",
	"/.well-known/oauth-protected-resource/mcp",
];

export function decidirRota(pedido: Request): Rota {
	const { pathname } = new URL(pedido.url);
	if (pathname.startsWith("/oauth2/authorization/") || pathname.startsWith("/login/oauth2/")) return "api";
	if (CAMINHOS_DA_IA.includes(pathname)) return "api";
	// Não há OpenID aqui: a tela em HTML no lugar confundiria o cliente de IA
	if (pathname === "/.well-known/openid-configuration") return "nao-existe";
	if (!pathname.startsWith("/api/")) return "tela";
	// Robô e aba deslogada não acordam o servidor
	if (pathname.startsWith("/api/public/")) return "api";
	return /(^|;\s*)SESSIONID=/.test(pedido.headers.get("cookie") ?? "") ? "api" : "sem-sessao";
}

/** O que o aparelho diz sobre a própria origem não vale: o limite por endereço depende disso. */
function apagarOrigemDeFora(headers: Headers): void {
	for (const nome of [...headers.keys()]) {
		if (DE_ORIGEM.includes(nome) || nome.startsWith("x-forwarded-")) headers.delete(nome);
	}
}

const DE_ORIGEM = ["forwarded", "x-real-ip", "true-client-ip", "x-original-url"];

/** O container fala http; o endereço verdadeiro vai nos cabeçalhos, que o Spring já respeita. */
export function pedidoParaOContainer(pedido: Request) {
	const origem = new URL(pedido.url);
	const destino = new URL(pedido.url);
	destino.protocol = "http:";
	const saida = new Request(destino, new Request(pedido, { redirect: "manual" }));
	apagarOrigemDeFora(saida.headers);
	// O limite de requisições usa este valor
	const ip = pedido.headers.get("cf-connecting-ip");
	if (ip) saida.headers.set("x-forwarded-for", ip);
	saida.headers.set("x-forwarded-proto", origem.protocol.replace(":", ""));
	saida.headers.set("x-forwarded-host", origem.host);
	return saida;
}

/** Mesmo pedido, no endereço do servidor próprio. Lá a porta de entrada refaz os cabeçalhos de origem. */
export function pedidoParaOServidor(pedido: Request, origem: string): Request {
	const { pathname, search } = new URL(pedido.url);
	// por cima da origem: um caminho começando com // não pode trocar o destino
	const destino = new URL(origem);
	destino.pathname = pathname;
	destino.search = search;
	const saida: Request = new Request(destino, new Request(pedido, { redirect: "manual" }));
	apagarOrigemDeFora(saida.headers);
	// O servidor lê daqui o endereço de quem chamou: só vale o que a Cloudflare informou
	const ip = pedido.headers.get("cf-connecting-ip");
	if (ip) saida.headers.set("x-real-ip", ip);
	return saida;
}

const ARQUIVO = /^\/media\/|\.(js|mjs|css|map|json|woff2?|ttf|otf|eot|png|jpe?g|gif|webp|svg|ico|txt|webmanifest)$/i;

/**
 * O site devolve o index.html para o que não existe, o que serve às rotas de tela. Para um arquivo
 * (um pedaço da versão anterior, por exemplo) isso faria o aparelho guardar HTML no lugar dele.
 */
export function arquivoSumido(pedido: Request, resposta: Response): Response {
	if (!ARQUIVO.test(new URL(pedido.url).pathname)) return resposta;
	// 304 sem tipo: o aparelho mandou a etiqueta do index.html
	if (resposta.status !== 304 && !(resposta.headers.get("content-type") ?? "").includes("text/html")) return resposta;
	return new Response("Arquivo não encontrado", { status: 404, headers: { "cache-control": "no-store" } });
}

/**
 * Só chega aqui o que não é arquivo do site (os que existem a Cloudflare entrega direto): tela aberta
 * pelo endereço, que recebe o index.html da raiz, ou arquivo que sumiu.
 */
export async function responderTela(
	pedido: Request,
	assets: { fetch(pedido: Request): Promise<Response> },
): Promise<Response> {
	return arquivoSumido(pedido, await assets.fetch(new Request(new URL("/", pedido.url), pedido)));
}

/**
 * O que mostra que há uma mesa jogando (a lista mora só aqui). Abrir o site, listas e configuração
 * não contam; arquivo estático nem chega ao servidor.
 */
const JOGO = /^\/api\/v1\/(fichas\/\d+\/(sessao|estado-combate|vida|essencia|xp|prospeccao|resetar-estado)|jogos\/\d+\/(dashboard|prospeccao|eventos))(\/|$)/;

export function ehUsoDeJogo(caminho: string): boolean {
	return JOGO.test(caminho);
}
