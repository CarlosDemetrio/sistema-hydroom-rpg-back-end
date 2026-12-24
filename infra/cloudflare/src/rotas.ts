export type Rota = "tela" | "api" | "sem-sessao";

export function decidirRota(pedido: Request): Rota {
	const { pathname } = new URL(pedido.url);
	if (pathname.startsWith("/oauth2/authorization/") || pathname.startsWith("/login/oauth2/")) return "api";
	if (!pathname.startsWith("/api/")) return "tela";
	// Robô e aba deslogada não acordam o servidor
	if (pathname.startsWith("/api/public/")) return "api";
	return /(^|;\s*)SESSIONID=/.test(pedido.headers.get("cookie") ?? "") ? "api" : "sem-sessao";
}

/** O container fala http; o endereço verdadeiro vai nos cabeçalhos, que o Spring já respeita. */
export function pedidoParaOContainer(pedido: Request) {
	const origem = new URL(pedido.url);
	const destino = new URL(pedido.url);
	destino.protocol = "http:";
	const saida = new Request(destino, new Request(pedido, { redirect: "manual" }));
	for (const nome of [...saida.headers.keys()]) {
		if (nome === "forwarded" || nome.startsWith("x-forwarded-")) saida.headers.delete(nome);
	}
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
	return new Request(destino, new Request(pedido, { redirect: "manual" }));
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
