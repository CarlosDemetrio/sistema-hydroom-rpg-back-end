// Compila o front com prazo. O `ng build` às vezes gera tudo e não encerra (o esbuild fica vivo);
// sem isto a esteira ficaria parada até o limite do job e não publicaria.
// Uso, na pasta do front: node construir-front.mjs [segundos] [comando...]
import { spawn } from "node:child_process";
import { existsSync, readFileSync, readdirSync, statSync } from "node:fs";

const [segundos = "300", ...pedido] = process.argv.slice(2);
const [comando, ...argumentos] = pedido.length ? pedido : ["npm", "run", "build:prod"];
const DIST = "dist/ficha-controlador-front-end/browser";
const INDEX = `${DIST}/index.html`;
// nomes com o hash que o Angular põe
const CITADO = /(?:main|chunk|styles)-[A-Z0-9]{8}\.(?:js|css)/g;
const PARADO_HA_MS = 10_000;
const inicio = Date.now();

// grupo próprio, para encerrar junto o que o comando tiver aberto
const filho = spawn(comando, argumentos, { detached: true, stdio: ["ignore", "pipe", "pipe"] });
let saida = "";
for (const [origem, destino] of [[filho.stdout, process.stdout], [filho.stderr, process.stderr]]) {
	origem.on("data", (parte) => {
		saida += parte;
		destino.write(parte);
	});
}

const encerrarGrupo = () => {
	try {
		process.kill(-filho.pid, "SIGKILL");
	} catch {
		// já saiu
	}
};

let estourou = false;
const prazo = setTimeout(() => {
	estourou = true;
	encerrarGrupo();
}, Number(segundos) * 1000);

filho.on("error", (erro) => {
	console.error(`não foi possível rodar ${comando}: ${erro.message}`);
	process.exit(1);
});

/**
 * O Angular escreve "Output location" ANTES de gravar os arquivos. Se o processo foi encerrado à
 * força, a pasta pode estar pela metade.
 */
function oQueFalta() {
	if (!existsSync(DIST)) return [`${DIST} não existe`];
	const faltas = [];
	const nomes = readdirSync(DIST);
	const citados = new Set();
	for (const nome of nomes.filter((n) => n === "index.html" || n.endsWith(".js"))) {
		for (const [citado] of readFileSync(`${DIST}/${nome}`, "utf8").matchAll(CITADO)) citados.add(citado);
	}
	const ausentes = [...citados].filter((citado) => !nomes.includes(citado));
	if (ausentes.length) faltas.push(`arquivos citados que não existem: ${ausentes.slice(0, 5).join(", ")}`);
	// sem ele o site perde o cache longo e os cabeçalhos de segurança
	if (!nomes.includes("_headers")) faltas.push("_headers não existe");
	const ultima = Math.max(...nomes.map((nome) => statSync(`${DIST}/${nome}`).mtimeMs));
	if (Date.now() - ultima < PARADO_HA_MS) faltas.push("ainda estava gravando quando o prazo acabou");
	return faltas;
}

filho.on("close", (codigo) => {
	clearTimeout(prazo);
	encerrarGrupo();

	const faltas = [];
	// código null é o nosso SIGKILL; um erro do próprio comando vale mesmo que um filho o tenha segurado
	if (codigo !== 0 && !(estourou && codigo === null)) faltas.push(`o comando saiu com ${codigo}`);
	if (estourou) faltas.push(...oQueFalta());
	if (!/generation complete/.test(saida) || !/Output location/.test(saida)) faltas.push("a compilação não terminou");
	if (saida.includes("[ERROR]")) faltas.push("há erro na saída");
	// 2 s de folga para sistemas de arquivo que arredondam o horário
	if (!(statSync(INDEX, { throwIfNoEntry: false })?.mtimeMs >= inicio - 2000)) faltas.push(`${INDEX} não é desta compilação`);

	if (faltas.length) {
		console.error(`\nFront NÃO compilado: ${faltas.join("; ")}.`);
		process.exit(1);
	}
	if (estourou) console.log(`\nAviso: o build gerou tudo e não encerrou em ${segundos} s; processo encerrado.`);
});
