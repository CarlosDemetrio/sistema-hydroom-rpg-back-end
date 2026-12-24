/** A tela de entrada lê isto para ligar o servidor antes de ir ao Google */
export const SAUDE = "/api/public/health";

/** Os dois passos do Google; nenhum outro caminho de login chega ao servidor */
export const LOGIN = ["/oauth2/authorization/google", "/login/oauth2/code/google"];

export type Rota = "tela" | "api" | "sem-sessao" | "nao-existe";

export function decidirRota(pedido: Request): Rota {
	const { pathname } = new URL(pedido.url);
	if (pathname.startsWith("/oauth2/authorization/") || pathname.startsWith("/login/oauth2/")) {
		return LOGIN.includes(pathname) && pedido.method === "GET" ? "api" : "nao-existe";
	}
	if (!pathname.startsWith("/api/")) return "tela";
	// Da rota pública o site só usa a saúde; e o app é do mesmo endereço, então não há consulta OPTIONS
	if (pathname === SAUDE && pedido.method === "GET") return "api";
	if (pathname.startsWith("/api/public/") || pedido.method === "OPTIONS") return "nao-existe";
	// Aba deslogada não acorda o servidor. Cookie inventado é barrado no porteiro (passe.ts)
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
