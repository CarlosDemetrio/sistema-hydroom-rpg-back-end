> **Prioridade do dono (25/12).** Começa já, em paralelo com o BE-63, na branch `fix/ops-borda`: o contrato (`X-Selo`, `X-Copias`, `X-Copia`) está fixado no BE-63. Construir e testar com servidor de mentira; a prova com o servidor de verdade vem quando o BE-63 entregar. Nada é publicado sem o ok do dono.

# PACOTE OPS-10 · Cópia na borda da Cloudflare, com a permissão antes

Objetivo: o Worker entrega o pacote de regras e as imagens de raça e item de uma cópia próxima, só depois de o servidor confirmar que a pessoa pode ver aquilo.

Repo, branch e worktree: servidor, pasta `infra/cloudflare`, na branch do BE-63 já aprovado. Sem o BE-63, nada muda: sem `X-Copia`, o Worker só repassa.

**Não mudar**
- `run_worker_first`, rotas, container, `ORIGEM_API`, `_headers` e a publicação manual.
- **Não ligar** o "Workers Cache" (`"cache": {"enabled": true}`): ele responde sem executar o Worker, o que pularia a permissão, e passa a cobrar pedidos de arquivos estáticos.
- Nada de regra de cache no painel, KV, R2 ou outro produto.

## Como funciona
1. Chega GET do pacote ou de `/configuracoes/(racas|itens)/{id}/imagem/arquivo`. O Worker pega as cópias que tem e manda os selos em `X-Copias`.
2. **O servidor sempre é consultado**, com o cookie da pessoa. Ele confere participação e papel.
3. 204 + `X-Copia: usar`: o Worker entrega a cópia do selo devolvido.
4. 200 + `X-Copia: guardar`: entrega e guarda.
5. Qualquer outra resposta passa direto e não é guardada: 204 comum, 401, 403, 404, 5xx.

**Segredo por jogador.** O pacote de quem tem algum Insólitus vem com selo `PESSOAL-…` e **nunca é guardado na borda**, por duas travas: o servidor não manda `guardar` e o Worker só tem lugar para `MESTRE` e `JOGADOR`. Fica nas camadas do servidor e do aparelho. Quem recebe o primeiro segredo sai da cópia comum no pedido seguinte; quem perde o último volta a ela.

É uma ida só ao servidor. Quem saiu do jogo recebe 403 no pedido seguinte, mesmo com a cópia quente.

- A cópia leva só `content-type`, `content-length`, `x-selo` e `cache-control`. `Set-Cookie` nunca entra nela, e o da resposta segue para a pessoa certa.
- Os cabeçalhos entregues são os da resposta **desta** pessoa, vindos do servidor. O pacote sai `no-store`; a imagem, `private, immutable`.
- Fora da borda: fichas, imagens de ficha, `/usuarios/me`, eventos, login, gravações e pedidos com `Range`.
- Invalidação: pelo selo. Versão nova troca o selo e a cópia nova ocupa o lugar da velha. Os 30 dias só limpam o que ninguém usa.
- Cache fora do ar: vai direto ao servidor.

## Mudanças
- **`src/borda.ts`** (novo): código abaixo. Foi executado no `wrangler dev` 4.177.0 com servidor falso: com e sem compressão, papéis, pessoa retirada, versão nova, camada desligada e segredos diferentes por jogador.
- **`src/worker.ts`**, caso `"api"` com `ORIGEM_API`:
```ts
const servidor = (p: Request) => fetch(pedidoParaOServidor(p, env.ORIGEM_API!));
const enderecos = vagas(pedido);
if (!enderecos.length) return servidor(pedido);
return comCopia(pedido, enderecos, () => caches.open("copias"), servidor, (t) => ctx.waitUntil(t));
```
  O `fetch` do Worker passa a receber `ctx`.
- Mesmo arquivo, `"sem-sessao"`: `new Response(null, { status: 401, headers: { "cache-control": "no-store" } })`. Hoje sai sem cabeçalho.
- **`PUBLICAR.md`**: as três variáveis de desligar (BE-63, item 7); depois de restaurar o banco, reiniciar o servidor.

```ts
/** Cópias na borda. O servidor é sempre consultado: ele confere a permissão e diz qual cópia vale. */
const PACOTE = /^\/api\/v1\/jogos\/\d+\/pacote-regras$/;
const IMAGEM = /^\/api\/v1\/configuracoes\/(racas|itens)\/\d+\/imagem\/arquivo$/;
const TRINTA_DIAS = "public, max-age=2592000";

/** Endereços internos das cópias possíveis deste pedido; vazio = não passa pela borda. */
export function vagas(pedido: Request): string[] {
	const { pathname, searchParams } = new URL(pedido.url);
	if (pedido.method !== "GET" || pedido.headers.has("range")) return [];
	const base = `https://copia.interna${pathname}`;
	if (PACOTE.test(pathname)) return [`${base}?MESTRE`, `${base}?JOGADOR`];
	if (IMAGEM.test(pathname)) return [`${base}?${searchParams.get("tamanho") === "miniatura" ? "MINI" : "INTEIRA"}`];
	return [];
}

export async function comCopia(
	pedido: Request,
	enderecos: string[],
	abrir: () => Promise<Cache>,
	servidor: (pedido: Request) => Promise<Response>,
	depois: (tarefa: Promise<unknown>) => void,
): Promise<Response> {
	const direto = async () => limpar(await servidor(comSelos(pedido, [])), "servidor");
	let cache: Cache;
	let copias: Response[];
	try {
		cache = await abrir();
		copias = (await Promise.all(enderecos.map((e) => cache.match(e)))).filter((c) => c !== undefined);
	} catch (erro) {
		console.error("Cópia da borda indisponível", erro);
		return direto();
	}
	const selos = copias.map((c) => c.headers.get("x-selo") ?? "");
	const resposta = await servidor(comSelos(pedido, selos));
	const selo = resposta.headers.get("x-selo");

	if (resposta.status === 204 && resposta.headers.get("x-copia") === "usar") {
		const copia = copias[selos.indexOf(selo ?? "")];
		if (!copia) return direto();
		const headers = new Headers(resposta.headers);
		levar(["content-type", "content-length"], copia.headers, headers);
		return limpar(new Response(copia.body, { status: 200, headers }), "copia");
	}
	// Só o que o servidor marcou, inteiro e com êxito
	const vaga = selo && enderecos.find((e) => enderecos.length === 1 || e.endsWith(`?${selo.split("-")[0]}`));
	if (resposta.status === 200 && resposta.headers.get("x-copia") === "guardar" && vaga) {
		const headers = new Headers({ "cache-control": TRINTA_DIAS, "x-selo": selo });
		// Comprimida, o tamanho anunciado não é o do corpo que se guarda
		levar(["content-type", ...(resposta.headers.has("content-encoding") ? [] : ["content-length"])], resposta.headers, headers);
		const guardada = new Response(resposta.clone().body, { headers });
		depois(cache.put(vaga, guardada).catch((erro) => console.error("Cópia não guardada", erro)));
	}
	return limpar(resposta, "servidor");
}

function levar(nomes: string[], de: Headers, para: Headers): void {
	for (const nome of nomes) {
		const valor = de.get(nome);
		if (valor) para.set(nome, valor);
	}
}

function comSelos(pedido: Request, selos: string[]): Request {
	const saida = new Request(pedido);
	// O que o aparelho mandar aqui não vale
	saida.headers.delete("x-copias");
	if (selos.length) saida.headers.set("x-copias", selos.join(","));
	return saida;
}

function limpar(resposta: Response, origem: string): Response {
	const saida = new Response(resposta.body, resposta);
	saida.headers.delete("x-copia");
	saida.headers.set("x-veio-de", origem);
	return saida;
}
```

`x-veio-de` (`copia` ou `servidor`) fica na resposta: é como o QA mede.

## Testes a escrever primeiro
`test/borda.test.ts` (`node --test`), com `Cache` falso em memória e servidor falso que confere o cookie. O nome `copia.test.ts` já é do backup.

| Nº da exigência | Caso que quebra |
|---|---|
| 2 | Resposta da versão 5 guardada **depois** da 6: quem pede recebe a 6, porque o servidor não aceita o selo 5 |
| 4 | Cópia do Mestre quente e Jogador pede: recebe a dele. De fora, sem cookie, removido: 403/401 e corpo do servidor, nunca da cópia. `X-Copias` forjado pelo aparelho é apagado |
| 4, segredo por jogador | A (segredo X), B (nenhum) e C (segredo Y), duas rodadas: nada `PESSOAL` no cache, **mesmo se o servidor mandar `guardar` por engano**. Concedido Y a B: deixa de receber a cópia comum. Revogado X de A: recebe a comum |
| 4 | `Set-Cookie` de uma pessoa nunca chega a outra e não está na cópia guardada |
| 8 | `caches.open`, `match` e `put` falhando, um de cada vez: resposta certa do servidor |
| 8 | 204 `usar` sem a cópia correspondente: pede de novo sem selos |
| 10 | Servidor 502: repassa, não guarda e a cópia continua. Volta com o mesmo selo: usa a cópia |

Mais: não guarda 200 sem `X-Copia: guardar`, 206, 4xx nem 5xx; `Range`, POST, `/usuarios/me`, fichas, imagem de ficha e eventos têm `vagas` vazias; resposta comprimida não leva `content-length` para a cópia; miniatura e inteira não se misturam; 401 do Worker com `no-store`.

## Rodada final do QA (os três pacotes juntos)
`wrangler dev --local` com o site construído, `ORIGEM_API` no servidor de QA e banco temporário. Usar uma configuração local fora do repositório, sem o bloco `containers`, e apagar `.wrangler` antes de cada rodada: a cópia local sobrevive entre execuções. Com `curl`, usar `--compressed`.

1. Os 10 testes da exigência, com três sessões (Mestre e **dois** Jogadores), em 390 px. No 4: conceder um Insólitus a um só, com tudo quente; o outro não encontra o nome na tela, nas respostas nem no `localStorage`. Revogar e conferir de novo. No 8, parar o Worker e abrir direto no servidor. No 10, reiniciar o servidor com a tela aberta.
2. Conferir pelo Worker **cada linha** da tabela de cabeçalhos da entrega, com `curl -D -`.
3. Desligar uma camada por vez pelas variáveis e repetir os testes 1 e 4.
4. Medir antes e depois: pacote inteiro, 204, abertura da configuração (número de pedidos e tempo) e primeira abertura de imagem por uma segunda pessoa.

## Verificação (um comando por vez, sempre por `scripts/qa/um-teste.sh`)
Em `infra/cloudflare`: `npm test`, depois `npm run tipos`, depois `npm run ensaio`.

Pronto quando: comandos verdes, jev gate COMPLETE ≥ 0,90, revisão **Opus** e rodada final do QA aprovadas.
Se algo não bater com o pacote: PARE e reporte. Não improvise.
Entrega: hash + diff --stat + saída dos comandos + veredito do gate. **Não publicar**: publicação é manual e do dono. Sem push e sem coautoria no commit.
