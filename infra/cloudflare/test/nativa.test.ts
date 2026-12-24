import { test } from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { readFileSync, rmSync } from "node:fs";
import { join } from "node:path";

const pasta = join(import.meta.dirname, "..");
const ler = (nome: string) => readFileSync(join(pasta, nome), "utf8");

test("a configuração da nativa só troca a imagem e marca o tamanho", () => {
	const r = spawnSync("sh", ["config-nativa.sh"], { cwd: pasta, encoding: "utf8" });
	assert.equal(r.status, 0, r.stderr);
	const nativa = ler("wrangler.nativa.jsonc");
	rmSync(join(pasta, "wrangler.nativa.jsonc"));
	const desfeita = nativa.replace('"./Dockerfile.nativa"', '"../../Dockerfile.cloudflare"').replace('"IMAGEM": "nativa", ', "");
	assert.equal(desfeita, ler("wrangler.jsonc"));
	assert.match(nativa, /"dockerfile": "\.\/Dockerfile\.nativa"/);
	assert.match(nativa, /"IMAGEM": "nativa"/);
});

test("a imagem publicada parte da que passou na fumaça e liga o perfil de produção", () => {
	const linhas = ler("Dockerfile.nativa").split("\n").filter((l) => l && !l.startsWith("#"));
	assert.deepEqual(linhas, ["FROM api:nativa", "ENV SPRING_PROFILES_ACTIVE=prod PORT=8081"]);
});

test("a esteira publica a nativa já aprovada, pelo hash, sem compilar nem testar; o padrão é a JVM", () => {
	const esteira = ler("../../.github/workflows/deploy-cloudflare.yml");
	assert.match(esteira, /imagem:\n(.*\n){1,3} +default: jvm\n/);
	const ordem = ["gh run download", "sha256sum --check", 'diff --quiet "$commit" HEAD -- src pom.xml Dockerfile.native', "docker load", "npm run publicar:nativa"].map((t) => esteira.indexOf(t));
	assert.ok(ordem.every((i) => i >= 0), String(ordem));
	assert.deepEqual([...ordem].sort((a, b) => a - b), ordem);
	const comandos = esteira.replace(/#.*$/gm, "");
	assert.doesNotMatch(comandos, /docker build|-f Dockerfile|fumaca|npm test|npm run (tipos|lint)|mvnw|\n {2}push:|schedule:/);
});
