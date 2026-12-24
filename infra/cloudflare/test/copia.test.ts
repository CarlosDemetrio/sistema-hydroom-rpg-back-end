import { test } from "node:test";
import assert from "node:assert/strict";
import { spawnSync } from "node:child_process";
import { chmodSync, existsSync, mkdtempSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";

test("cópia sem tabelas falha dizendo o motivo e não gera arquivo", () => {
	const pasta = mkdtempSync(join(tmpdir(), "copia-"));
	// docker falso: o pg_dump devolve algo, o pg_restore --list não lista tabela nenhuma
	writeFileSync(join(pasta, "docker"), '#!/bin/sh\ncase "$*" in *pg_dump*) echo dados ;; *) cat >/dev/null ;; esac\n');
	chmodSync(join(pasta, "docker"), 0o755);
	const saida = join(pasta, "copia.age");

	// ambiente mínimo: só o que o script usa
	const r = spawnSync("bash", [join(import.meta.dirname, "../../../scripts/backup/copiar.sh"), saida], {
		env: { PATH: `${pasta}:/usr/bin:/bin`, PGURL: "postgresql://falso", AGE_RECIPIENT: "falso" },
		encoding: "utf8",
	});

	assert.notEqual(r.status, 0);
	assert.match(r.stderr, /cópia sem tabelas/);
	assert.equal(existsSync(saida), false);
});
