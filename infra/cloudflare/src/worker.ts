import { DurableObject } from "cloudflare:workers";
import { PORTA, atender, esperarPronto, ligar, variaveisDoContainer } from "./container.ts";
import { Portaria, porteiro, receber } from "./passe.ts";
import { Permanencia } from "./permanencia.ts";
import { pedidoParaOContainer } from "./rotas.ts";

interface Env {
	ASSETS: Fetcher;
	API: DurableObjectNamespace<Api>;
	PUBLIC_URL?: string;
	/** Segredo que assina o passe; sem ele não há passe nem limite de acordar */
	PASSE_SEGREDO?: string;
	LIMITE_API?: RateLimit;
	LIMITE_LOGIN?: RateLimit;
}

/** Um só, de nome fixo: o tempo real e o limite de requisições vivem na memória do servidor. */
export class Api extends DurableObject<Env> {
	private partida: Promise<void> | undefined;
	private pronto = false;
	private permanencia: Permanencia;
	private portaria: Portaria;

	constructor(ctx: DurableObjectState, env: Env) {
		super(ctx, env);
		this.permanencia = new Permanencia({
			get: (chave) => ctx.storage.get<number>(chave),
			put: (chave, valor) => ctx.storage.put(chave, valor),
		});
		this.portaria = new Portaria({
			get: (chave) => ctx.storage.get<{ dia: string; total: number }>(chave),
			put: (chave, valor) => ctx.storage.put(chave, valor),
		});
		if (!env.PASSE_SEGREDO) console.warn("PASSE_SEGREDO não cadastrado: sem passe e sem limite para acordar");
		void ctx.blockConcurrencyWhile(async () => {
			await this.permanencia.carregar();
			await this.portaria.carregar();
			// Depois de uma publicação o tempo de inatividade precisa ser definido de novo
			if (ctx.container?.running) await ctx.container.setInactivityTimeout(this.permanencia.ms());
		});
	}

	async fetch(pedido: Request): Promise<Response> {
		return porteiro(pedido, {
			segredo: this.env.PASSE_SEGREDO,
			portaria: this.portaria,
			dormindo: () => !this.ctx.container!.running && !this.partida,
			encaminhar: () => this.encaminhar(pedido),
		});
	}

	private async encaminhar(pedido: Request): Promise<Response> {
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
	async fetch(pedido: Request, env: Env): Promise<Response> {
		return receber(pedido, {
			assets: env.ASSETS,
			limiteApi: env.LIMITE_API,
			limiteLogin: env.LIMITE_LOGIN,
			// locationHint é melhor esforço: aproxima do banco em São Paulo
			servidor: (p) => env.API.getByName("api", { locationHint: "sam" }).fetch(p),
		});
	},
} satisfies ExportedHandler<Env>;
