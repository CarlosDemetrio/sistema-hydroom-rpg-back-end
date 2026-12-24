import { DurableObject } from "cloudflare:workers";
import { PORTA, atender, esperarPronto, ligar, variaveisDoContainer } from "./container.ts";
import { arquivoSumido, decidirRota, pedidoParaOContainer } from "./rotas.ts";

interface Env {
	ASSETS: Fetcher;
	API: DurableObjectNamespace<Api>;
	PUBLIC_URL?: string;
}

/** Um só, de nome fixo: o tempo real e o limite de requisições vivem na memória do servidor. */
export class Api extends DurableObject<Env> {
	private partida: Promise<void> | undefined;
	private pronto = false;

	constructor(ctx: DurableObjectState, env: Env) {
		super(ctx, env);
		if (ctx.container?.running) {
			// Depois de uma publicação o tempo de inatividade precisa ser definido de novo
			void ctx.blockConcurrencyWhile(() => ctx.container!.setInactivityTimeout(15 * 60 * 1000));
		}
	}

	async fetch(pedido: Request): Promise<Response> {
		const container = this.ctx.container!;
		return atender(
			async () => {
				if (this.pronto && container.running) return;
				this.pronto = false;
				this.partida ??= this.subir(new URL(pedido.url).origin).finally(() => (this.partida = undefined));
				await this.partida;
			},
			async () => {
				try {
					return await container.getTcpPort(PORTA).fetch(pedidoParaOContainer(pedido) as unknown as Request);
				} catch (erro) {
					this.pronto = false;
					throw erro;
				}
			},
		);
	}

	private async subir(origem: string): Promise<void> {
		const container = this.ctx.container!;
		await ligar(container, variaveisDoContainer(this.env, origem));
		await esperarPronto(container, container.getTcpPort(PORTA));
		this.pronto = true;
	}
}

export default {
	async fetch(pedido: Request, env: Env): Promise<Response> {
		switch (decidirRota(pedido)) {
			case "tela":
				return arquivoSumido(pedido, await env.ASSETS.fetch(pedido));
			case "sem-sessao":
				return new Response(null, { status: 401 });
			case "api":
				// locationHint é melhor esforço: aproxima do banco em São Paulo
				return env.API.getByName("api", { locationHint: "sam" }).fetch(pedido);
		}
	},
} satisfies ExportedHandler<Env>;
