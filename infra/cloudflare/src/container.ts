export const PORTA = 8081;
const INATIVIDADE_MS = 15 * 60 * 1000;
const TAMANHO = { vcpu: 1, memoryMib: 2048, diskMb: 4000 };

/** Parte de ctx.container que usamos: https://developers.cloudflare.com/containers/api/durable-object-container/ */
export interface Container {
	readonly running: boolean;
	readonly images: Record<string, string>;
	inspect(): Promise<{ image: string } | null>;
	destroy(): Promise<void>;
	start(opcoes: {
		image: string;
		instance: typeof TAMANHO;
		enableInternet: boolean;
		env: Record<string, string>;
	}): void;
	setInactivityTimeout(ms: number): Promise<void>;
}

export async function ligar(container: Container, env: Record<string, string>): Promise<void> {
	if (container.running) {
		// Nesta política, publicar não reinicia o container. Imagem vazia = ainda ligando.
		const atual = (await container.inspect())?.image;
		if (atual && atual !== container.images.base) await container.destroy();
	}
	if (!container.running) {
		container.start({ image: container.images.base, instance: TAMANHO, enableInternet: true, env });
	}
	await container.setInactivityTimeout(INATIVIDADE_MS);
}

export async function esperarPronto(
	container: { readonly running: boolean },
	porta: { fetch(url: string, init?: RequestInit): Promise<Response> },
	{ limiteMs = 120_000, pausaMs = 500 } = {},
): Promise<void> {
	const fim = Date.now() + limiteMs;
	while (Date.now() < fim) {
		try {
			// liveness não consulta o banco
			const resposta = await porta.fetch("http://container/actuator/health/liveness", {
				signal: AbortSignal.timeout(2000),
			});
			await resposta.body?.cancel();
			if (resposta.ok) return;
		} catch {
			// porta ainda fechada
		}
		if (!container.running) throw new Error("o servidor parou durante a partida");
		await new Promise((resolve) => setTimeout(resolve, pausaMs));
	}
	throw new Error("o servidor passou do limite de partida");
}

const SEGREDOS = [
	"SPRING_DATASOURCE_URL",
	"DB_USERNAME",
	"DB_PASSWORD",
	"GOOGLE_CLIENT_ID",
	"GOOGLE_CLIENT_SECRET",
	"CLOUDINARY_CLOUD_NAME",
	"CLOUDINARY_API_KEY",
	"CLOUDINARY_API_SECRET",
	"APP_ADMIN_SEEDEMAILS",
];

export function variaveisDoContainer(env: object, origemDoPedido: string): Record<string, string> {
	const valores = env as Record<string, unknown>;
	const saida: Record<string, string> = {};
	for (const nome of SEGREDOS) {
		const valor = valores[nome];
		if (typeof valor === "string" && valor) saida[nome] = valor;
	}
	// Sem PUBLIC_URL (ensaio em workers.dev), vale o endereço por onde o pedido chegou
	const publico = (valores.PUBLIC_URL as string) || origemDoPedido;
	saida.FRONTEND_URL = publico;
	saida.BACKEND_URL = publico;
	saida.CORS_ALLOWED_ORIGINS = publico;
	return saida;
}
