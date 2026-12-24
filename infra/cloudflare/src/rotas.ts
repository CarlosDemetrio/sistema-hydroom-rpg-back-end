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
