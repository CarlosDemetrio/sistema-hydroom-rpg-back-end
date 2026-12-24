import { test } from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { mkdirSync, mkdtempSync, utimesSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

const roteiro = join(import.meta.dirname, "../construir-front.mjs");
const PRONTO = "console.log('Application bundle generation complete. [1s]'); console.log('Output location: dist/x')";
const GRAVAR =
	"const fs=require('node:fs'); fs.mkdirSync('dist/ficha-controlador-front-end/browser',{recursive:true});" +
	"fs.writeFileSync('dist/ficha-controlador-front-end/browser/index.html','<html>');";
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
	const r = construir(`${GRAVAR}${PRONTO};${PRESO}`);
	assert.equal(r.status, 0);
	assert.match(r.stdout, /não encerrou/);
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
