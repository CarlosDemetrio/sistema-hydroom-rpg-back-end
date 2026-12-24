export const PORTA = 8081;
const INATIVIDADE_MS = 15 * 60 * 1000;
/**
 * Por imagem (a conta por mês está no PUBLICAR.md). CPU só é cobrada quando usada; memória e disco
 * são cobrados pelo reservado enquanto o servidor está ligado.
 */
const TAMANHOS = {
	jvm: { vcpu: 1, memoryMib: 2048, diskMb: 4000 },
	// usou 131 MiB depois da fumaça; a fumaça, na máquina, roda com este mesmo limite (PUBLICAR.md)
	nativa: { vcpu: 1, memoryMib: 512, diskMb: 2000 },
};
type Tamanho = (typeof TAMANHOS)["jvm"];

/** IMAGEM só existe na publicação da nativa (config-nativa.sh) */
export function tamanhoDe(imagem: string | undefined): Tamanho {
	return imagem === "nativa" ? TAMANHOS.nativa : TAMANHOS.jvm;
}
/** Prazo para o servidor antigo terminar o que está fazendo */
const ESPERA_PARA_SAIR_MS = 8000;

/** Parte de ctx.container que usamos: https://developers.cloudflare.com/containers/api/durable-object-container/ */
export interface Container {
	readonly running: boolean;
	readonly images: Record<string, string>;
	inspect(): Promise<{ image: string; labels: Record<string, string> } | null>;
	signal(numero: number): void;
	monitor(): Promise<unknown>;
	destroy(): Promise<void>;
	start(opcoes: {
		image: string;
		instance: Tamanho;
		enableInternet: boolean;
		env: Record<string, string>;
		labels: Record<string, string>;
	}): void;
	setInactivityTimeout(ms: number): Promise<void>;
}

/** Resumo das variáveis, guardado no rótulo do container para saber se mudaram */
export async function marcaDe(variaveis: Record<string, string>): Promise<string> {
	const texto = JSON.stringify(Object.entries(variaveis).sort(([a], [b]) => (a < b ? -1 : 1)));
	const resumo = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(texto));
	return Array.from(new Uint8Array(resumo).slice(0, 16), (b) => b.toString(16).padStart(2, "0")).join("");
}

export async function ligar(
	container: Container,
	variaveis: Record<string, string>,
	{ esperaMs = ESPERA_PARA_SAIR_MS, inatividadeMs = INATIVIDADE_MS, tamanho = TAMANHOS.jvm } = {},
): Promise<void> {
	const marca = await marcaDe(variaveis);
	if (container.running) {
		// Nesta política, publicar ou trocar segredo não reinicia o container. Imagem vazia = ainda ligando.
		const atual = await container.inspect();
		if (atual?.image && (atual.image !== container.images.base || atual.labels.marca !== marca)) {
			await desligar(container, esperaMs);
		}
	}
	if (!container.running) {
		container.start({
			image: container.images.base,
			instance: tamanho,
			enableInternet: true,
			env: variaveis,
			labels: { marca },
		});
	}
	await container.setInactivityTimeout(inatividadeMs);
}

/** Pede para sair (SIGTERM) e só derruba se não sair no prazo, para não cortar gravação no meio */
async function desligar(container: Container, esperaMs: number): Promise<void> {
	container.signal(15);
	let prazo: ReturnType<typeof setTimeout> | undefined;
	await Promise.race([
		container.monitor().catch(() => {}),
		new Promise<void>((resolve) => (prazo = setTimeout(resolve, esperaMs))),
	]);
	clearTimeout(prazo!);
	if (container.running) await container.destroy();
}

/**
 * Só a falha na partida convida a repetir (503). Depois que o pedido foi entregue não se sabe se
 * ele gravou: 502 sem Retry-After, para ninguém repetir.
 */
export async function atender(subir: () => Promise<void>, encaminhar: () => Promise<Response>): Promise<Response> {
	try {
		await subir();
	} catch (erro) {
		console.error("Servidor não subiu", erro);
		return new Response("Servidor acordando", { status: 503, headers: { "retry-after": "5" } });
	}
	try {
		return await encaminhar();
	} catch (erro) {
		console.error("Servidor caiu durante o pedido", erro);
		return new Response("O servidor não respondeu. Confira antes de repetir.", { status: 502 });
	}
}

export async function esperarPronto(
	container: { readonly running: boolean },
	porta: { fetch(url: string, init?: RequestInit): Promise<Response> },
	{ limiteMs = 120_000, pausaMs = 200 } = {},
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

export function variaveisDoContainer(ambiente: object, origemDoPedido: string): Record<string, string> {
	const valores = ambiente as Record<string, unknown>;
	const saida: Record<string, string> = {};
	for (const nome of SEGREDOS) {
		const valor = valores[nome];
		if (typeof valor === "string" && valor) saida[nome] = valor;
	}
	// PUBLIC_URL vem do wrangler.jsonc; o endereço do pedido só vale no wrangler dev sem ela
	const publico = (valores.PUBLIC_URL as string) || origemDoPedido;
	saida.FRONTEND_URL = publico;
	saida.BACKEND_URL = publico;
	saida.CORS_ALLOWED_ORIGINS = publico;
	return saida;
}
