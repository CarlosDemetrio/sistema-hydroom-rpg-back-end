/** Por quanto tempo o servidor fica ligado depois do último pedido que valeu (OPS-5). */
import { ehUsoDeJogo } from "./rotas.ts";

const MINUTO = 60_000;
/** Acordado só por quem não pôde entrar */
const SEM_USO_MS = 2 * MINUTO;
const USO_MS = 15 * MINUTO;
/** Numa mesa é comum todos ficarem com a tela apagada por muito tempo */
const JOGO_MS = 180 * MINUTO;
const CHAVE = "seguraAte";

interface Guarda {
	get(chave: string): Promise<number | undefined>;
	put(chave: string, valor: number): Promise<unknown>;
}

/** Só estende o uso de quem entrou: saúde pública, login e "quem sou eu" não contam */
function estende(caminho: string, status: number): boolean {
	if (status === 401 || status === 403 || status >= 500) return false;
	return caminho.startsWith("/api/v1/") && caminho !== "/api/v1/usuarios/me";
}

export class Permanencia {
	private guarda: Guarda;
	private relogio: () => number;
	/** Até quando segurar. Só cresce: um pedido comum nunca encurta o prazo de um jogo. */
	private ate = 0;
	private gravado = 0;

	constructor(guarda: Guarda, relogio: () => number = Date.now) {
		this.guarda = guarda;
		this.relogio = relogio;
	}

	/** O objeto pode reiniciar no meio do jogo: o prazo vem do storage */
	async carregar(): Promise<void> {
		this.ate = this.gravado = (await this.guarda.get(CHAVE)) ?? 0;
	}

	/** Valor para o setInactivityTimeout agora */
	ms(): number {
		return Math.max(SEM_USO_MS, this.ate - this.relogio());
	}

	async registrar(
		container: { setInactivityTimeout(ms: number): Promise<unknown> },
		caminho: string,
		status: number,
	): Promise<void> {
		if (estende(caminho, status)) {
			const jogo = status >= 200 && status < 300 && ehUsoDeJogo(caminho);
			this.ate = Math.max(this.ate, this.relogio() + (jogo ? JOGO_MS : USO_MS));
			// uma escrita por minuto basta
			if (this.ate - this.gravado > MINUTO) {
				this.gravado = this.ate;
				await this.guarda.put(CHAVE, this.ate);
			}
		}
		// Sempre: cada pedido recomeça a contagem com o último valor definido
		await container.setInactivityTimeout(this.ms());
	}
}
