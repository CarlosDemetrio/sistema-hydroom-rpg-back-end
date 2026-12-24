// Compila o front com prazo. O `ng build` às vezes gera tudo e não encerra (o esbuild fica vivo);
// sem isto a esteira ficaria parada até o limite do job e não publicaria.
// Uso, na pasta do front: node construir-front.mjs [segundos] [comando...]
import { spawn } from "node:child_process";
import { statSync } from "node:fs";

const [segundos = "300", ...pedido] = process.argv.slice(2);
const [comando, ...argumentos] = pedido.length ? pedido : ["npm", "run", "build:prod"];
const INDEX = "dist/ficha-controlador-front-end/browser/index.html";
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

filho.on("close", (codigo) => {
	clearTimeout(prazo);
	encerrarGrupo();

	const faltas = [];
	if (!estourou && codigo !== 0) faltas.push(`o comando saiu com ${codigo}`);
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
