import { test } from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, utimesSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const roteiro = join(import.meta.dirname, "../construir-front.mjs");
const PRONTO = "console.log('Application bundle generation complete. [1s]'); console.log('Output location: dist/x')";
const DIST = "dist/ficha-controlador-front-end/browser";
const gravar = (arquivos: Record<string, string>) =>
	`const fs=require('node:fs'); fs.mkdirSync('${DIST}',{recursive:true});` +
	Object.entries(arquivos).map(([nome, texto]) => `fs.writeFileSync('${DIST}/${nome}',${JSON.stringify(texto)});`).join("");
const INDEX = '<link href="styles-AAAAAAAA.css"><script src="main-BBBBBBBB.js"></script>';
const PACOTE = {
	"index.html": INDEX,
	"styles-AAAAAAAA.css": "",
	"main-BBBBBBBB.js": 'import("./chunk-CCCCCCCC.js")',
	"chunk-CCCCCCCC.js": "",
	_headers: "/*",
};
const GRAVAR = gravar(PACOTE);
const PRESO = "setInterval(()=>{}, 1000)";

/** Roda o roteiro numa pasta vazia, trocando o `npm run build:prod` por um programa de mentira */
function construir(programa: string, { limite = 1, preparar = (_pasta: string) => {} } = {}) {
	const pasta = mkdtempSync(join(tmpdir(), "front-"));
	preparar(pasta);
	return spawnSync(process.execPath, [roteiro, String(limite), process.execPath, "-e", programa], {
		cwd: pasta,
		encoding: "utf8",
		timeout: 20_000,
	});
}

const indexVelho = (pasta: string) => {
	const dist = join(pasta, "dist/ficha-controlador-front-end/browser");
	mkdirSync(dist, { recursive: true });
	writeFileSync(join(dist, "index.html"), "<velho>");
	utimesSync(join(dist, "index.html"), new Date(0), new Date(0));
};

test("compila e encerra: passa", () => {
	assert.equal(construir(`${GRAVAR}${PRONTO}`, { limite: 15 }).status, 0);
});

test("compila e não encerra: passa depois do limite, avisando", () => {
	const r = construir(`${GRAVAR}${PRONTO};${PRESO}`, { limite: 12 });
	assert.equal(r.status, 0, r.stderr);
	assert.match(r.stdout, /não encerrou/);
});

test("preso e pela metade: falta um arquivo citado ou o _headers, falha", () => {
	for (const falta of ["main-BBBBBBBB.js", "chunk-CCCCCCCC.js", "_headers"] as const) {
		const incompleto: Record<string, string> = { ...PACOTE };
		delete incompleto[falta];
		const r = construir(`${gravar(incompleto)}${PRONTO};${PRESO}`, { limite: 12 });
		assert.equal(r.status, 1, falta);
		assert.match(r.stderr, new RegExp(falta));
	}
});

test("preso e ainda gravando (último arquivo com menos de 10 s): falha", () => {
	const r = construir(`${GRAVAR}${PRONTO};${PRESO}`, { limite: 2 });
	assert.equal(r.status, 1);
	assert.match(r.stderr, /gravando/);
});

test("comando que sai com erro e deixa um filho preso: falha", () => {
	const filhoPreso =
		"require('node:child_process').spawn(process.execPath,['-e','setInterval(()=>{},1000)'],{stdio:'inherit'}).unref();";
	const r = construir(`${GRAVAR}${PRONTO};${filhoPreso}process.exitCode=1`, { limite: 12 });
	assert.equal(r.status, 1);
	assert.match(r.stderr, /saiu com 1/);
});

test("preso sem terminar de compilar: falha", () => {
	assert.equal(construir(`${GRAVAR}${PRESO}`).status, 1);
});

test("diz que terminou mas o index.html é o de antes: falha", () => {
	assert.equal(construir(`${PRONTO};${PRESO}`, { preparar: indexVelho }).status, 1);
	assert.equal(construir(PRONTO, { limite: 15, preparar: indexVelho }).status, 1);
});

test("comando que sai com erro falha, mesmo com tudo gravado", () => {
	assert.equal(construir(`${GRAVAR}${PRONTO};process.exitCode=1`, { limite: 15 }).status, 1);
});

test("erro na saída (por exemplo, orçamento estourado) falha mesmo se ficar preso", () => {
	assert.equal(construir(`${GRAVAR}${PRONTO};console.error('✘ [ERROR] bundle grande');${PRESO}`).status, 1);
});
