/** Cópias na borda. O servidor é sempre consultado: ele confere a permissão e diz qual cópia vale. */
const PACOTE = /^\/api\/v1\/jogos\/\d+\/pacote-regras$/;
const IMAGEM = /^\/api\/v1\/configuracoes\/(racas|itens)\/\d+\/imagem\/arquivo$/;
const TRINTA_DIAS = "public, max-age=2592000";

/** Endereços internos das cópias possíveis deste pedido; vazio = não passa pela borda. */
export function vagas(pedido: Request): string[] {
	const { pathname, searchParams } = new URL(pedido.url);
	if (pedido.method !== "GET" || pedido.headers.has("range")) return [];
	const base = `https://copia.interna${pathname}`;
	if (PACOTE.test(pathname)) return [`${base}?MESTRE`, `${base}?JOGADOR`];
	if (IMAGEM.test(pathname)) return [`${base}?${searchParams.get("tamanho") === "miniatura" ? "MINI" : "INTEIRA"}`];
	return [];
}

export async function comCopia(
	pedido: Request,
	enderecos: string[],
	abrir: () => Promise<Cache>,
	servidor: (pedido: Request) => Promise<Response>,
	depois: (tarefa: Promise<unknown>) => void,
): Promise<Response> {
	const direto = async () => limpar(await servidor(comSelos(pedido, [])), "servidor");
	let cache: Cache;
	let copias: Response[];
	try {
		cache = await abrir();
		copias = (await Promise.all(enderecos.map((e) => cache.match(e)))).filter((c) => c !== undefined);
	} catch (erro) {
		console.error("Cópia da borda indisponível", erro);
		return direto();
	}
	const selos = copias.map((c) => c.headers.get("x-selo") ?? "");
	const resposta = await servidor(comSelos(pedido, selos));
	const selo = resposta.headers.get("x-selo");

	if (resposta.status === 204 && resposta.headers.get("x-copia") === "usar") {
		const copia = copias[selos.indexOf(selo ?? "")];
		if (!copia) return direto();
		const headers = new Headers(resposta.headers);
		// O 204 pode anunciar tamanho zero; o corpo que vai é o da cópia
		headers.delete("content-length");
		levar(["content-type", "content-length"], copia.headers, headers);
		return limpar(new Response(copia.body, { status: 200, headers }), "copia");
	}
	// Só o que o servidor marcou, inteiro e com êxito
	const vaga = selo && enderecos.find((e) => enderecos.length === 1 || e.endsWith(`?${selo.split("-")[0]}`));
	if (resposta.status === 200 && resposta.headers.get("x-copia") === "guardar" && vaga) {
		const headers = new Headers({ "cache-control": TRINTA_DIAS, "x-selo": selo });
		// Comprimida, o tamanho anunciado não é o do corpo que se guarda
		levar(["content-type", ...(resposta.headers.has("content-encoding") ? [] : ["content-length"])], resposta.headers, headers);
		const inteira = resposta.clone();
		const guardar = async () => {
			const corpo = await inteira.arrayBuffer();
			// Conexão que cai no meio não dá erro aqui: só o tamanho denuncia. Comprimido, a descompressão falha
			if (!resposta.headers.has("content-encoding") && resposta.headers.get("content-length") !== String(corpo.byteLength)) {
				throw new Error("resposta incompleta ou sem tamanho");
			}
			await cache.put(vaga, new Response(corpo, { headers }));
		};
		depois(guardar().catch((erro) => console.error("Cópia não guardada", erro)));
	}
	return limpar(resposta, "servidor");
}

function levar(nomes: string[], de: Headers, para: Headers): void {
	for (const nome of nomes) {
		const valor = de.get(nome);
		if (valor) para.set(nome, valor);
	}
}

function comSelos(pedido: Request, selos: string[]): Request {
	const saida = new Request(pedido);
	// O que o aparelho mandar aqui não vale
	saida.headers.delete("x-copias");
	if (selos.length) saida.headers.set("x-copias", selos.join(","));
	return saida;
}

function limpar(resposta: Response, origem: string): Response {
	const saida = new Response(resposta.body, resposta);
	saida.headers.delete("x-copia");
	saida.headers.set("x-veio-de", origem);
	return saida;
}
