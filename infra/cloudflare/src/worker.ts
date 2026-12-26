import { DurableObject } from "cloudflare:workers";
import { comCopia, vagas } from "./borda.ts";
import { PORTA, atender, esperarPronto, ligar, variaveisDoContainer } from "./container.ts";
import { Permanencia } from "./permanencia.ts";
import { decidirRota, pedidoParaOContainer, pedidoParaOServidor, responderTela } from "./rotas.ts";

interface Env {
	ASSETS: Fetcher;
	API: DurableObjectNamespace<Api>;
	PUBLIC_URL?: string;
	/** Servidor próprio. Vazio: a API volta a rodar no container daqui. */
	ORIGEM_API?: string;
}

/** Um só, de nome fixo: o tempo real e o limite de requisições vivem na memória do servidor. */
export class Api extends DurableObject<Env> {
	private partida: Promise<void> | undefined;
	private pronto = false;
	private permanencia: Permanencia;

	constructor(ctx: DurableObjectState, env: Env) {
		super(ctx, env);
		this.permanencia = new Permanencia({
			get: (chave) => ctx.storage.get<number>(chave),
			put: (chave, valor) => ctx.storage.put(chave, valor),
		});
		void ctx.blockConcurrencyWhile(async () => {
			await this.permanencia.carregar();
			// Depois de uma publicação o tempo de inatividade precisa ser definido de novo
			if (ctx.container?.running) await ctx.container.setInactivityTimeout(this.permanencia.ms());
		});
	}

	async fetch(pedido: Request): Promise<Response> {
		const container = this.ctx.container!;
		const resposta = await atender(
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
		await this.permanencia
			.registrar(container, new URL(pedido.url).pathname, resposta.status)
			.catch((erro) => console.error("Prazo de inatividade não definido", erro));
		return resposta;
	}

	private async subir(origem: string): Promise<void> {
		const container = this.ctx.container!;
		await ligar(container, variaveisDoContainer(this.env, origem), { inatividadeMs: this.permanencia.ms() });
		await esperarPronto(container, container.getTcpPort(PORTA));
		this.pronto = true;
	}
}

export default {
	async fetch(pedido: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
		switch (decidirRota(pedido)) {
			case "tela":
				return responderTela(pedido, env.ASSETS);
			case "nao-existe":
				return new Response(null, { status: 404, headers: { "cache-control": "no-store" } });
			case "sem-sessao":
				return new Response(null, { status: 401, headers: { "cache-control": "no-store" } });
			case "api":
				if (env.ORIGEM_API) {
					const servidor = (p: Request) => fetch(pedidoParaOServidor(p, env.ORIGEM_API!));
					const enderecos = vagas(pedido);
					if (!enderecos.length) return servidor(pedido);
					return comCopia(pedido, enderecos, () => caches.open("copias"), servidor, (t) => ctx.waitUntil(t));
				}
				// locationHint é melhor esforço: aproxima do banco em São Paulo
				return env.API.getByName("api", { locationHint: "sam" }).fetch(pedido);
		}
	},
} satisfies ExportedHandler<Env>;
