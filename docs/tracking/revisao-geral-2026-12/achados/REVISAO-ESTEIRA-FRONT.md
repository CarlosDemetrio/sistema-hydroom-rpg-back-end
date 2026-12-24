# 3a · fix/esteira-front · 31ac847 e a23aa38

**AJUSTES.** Dois pontos no build (31ac847), a corrigir antes de publicar, e uma troca simples no Worker (a23aa38), que você pediu se fosse simples. O 404 em si está certo.

## 1. Médio: a esteira pode publicar o front pela metade
`infra/cloudflare/construir-front.mjs:46-49`

O roteiro entende "Output location" como sinal de que terminou. O Angular imprime essa linha **antes** de gravar os arquivos (`@angular/build/src/builders/application/index.js:183`; a gravação vem logo depois). Se o build travar ou o prazo vencer durante a gravação, basta o `index.html` novo existir para passar.

Provado com um build de mentira que imprime as duas linhas, grava só o `index.html` e fica preso: o roteiro saiu com **0**. O `main-*.js` citado no `index.html` não existia.

É pouco provável, porque a gravação costuma ser rápida. Mas o resultado seria um site quebrado, e só acontece no caso para o qual o roteiro foi feito.

**Pedido:** quando o prazo estourar, aceitar só se:
- todo `main-/chunk-/styles-*.js|css` citado no `index.html` e nos `.js` existir na pasta;
- o `_headers` existir (sem ele somem o cache longo e os cabeçalhos de segurança);
- o arquivo gravado mais recente tiver pelo menos 10 s, para não pegar arquivo cortado.

A primeira conferência funciona no build real: 103 arquivos citados, 103 presentes. Teste a escrever: o caso acima tem de falhar. O teste "compila e não encerra: passa" precisará de um pacote de mentira completo e de limite maior.

## 2. Menor: código de erro perdido quando sobra processo preso
`construir-front.mjs:45`

Se o comando sai com 1 mas deixa um filho vivo, o `close` só chega no prazo. Aí `estourou` é verdadeiro e o código 1 é ignorado. Provado: comando com saída 1 e filho preso, o roteiro saiu com **0**.

**Pedido:** ignorar o código só quando ele for `null` por causa do prazo:
`if (codigo !== 0 && !(estourou && codigo === null))`, com um teste desse caso.

## 3. Simples, então peço: arquivo que existe não precisa passar pelo Worker
`wrangler.jsonc:15-17`, `src/worker.ts:56`

- `not_found_handling`: `"none"`
- `run_worker_first`: volta a `["/api/*", "/oauth2/authorization/*", "/login/oauth2/*"]`
- no caso "tela", buscar a raiz: `env.ASSETS.fetch(new Request(new URL("/", pedido.url), pedido))`, ainda dentro de `arquivoSumido`

Assim a Cloudflare entrega direto o que existe, e o Worker só recebe a API, tela aberta por endereço direto e arquivo sumido. Medi as duas formas no `wrangler dev`, com o front compilado e sem o container: nos caminhos que testei em ambas, **as respostas foram iguais**. Na alternativa, `/`, `main`, `chunk` e `favicon` não acionaram o Worker.

Para umas 5 pessoas o custo é irrelevante. Se isto atrasar a publicação, pode vir depois: **não bloqueia**.

## Suas perguntas
| Pergunta | Resposta |
|---|---|
| Publica build velho? | Não. O runner parte de um checkout novo, `dist` está fora do git e o `index.html` precisa ser desta compilação. |
| Pela metade? | Sim, item 1. |
| Com erro? | Erro de compilação não passa: o Angular escreve "failed" e não chega a "Output location". Resta o item 2. |
| Tela passa a dar 404? | Nenhuma. As rotas de `app.routes.ts` não têm ponto, e os parâmetros são `:id`. `/jogos/1.5`, `/jogos/joao.silva` e `/login?next=/a.js` devolvem a tela. Só dá 404 endereço terminado em extensão de arquivo, como `/jogos/x.json`, que não é rota. |
| Hash com cache longo? | Sim: `max-age=31536000, immutable` em `main` e `chunk`, mesmo passando pelo Worker. |
| `index.html` sem cache? | Sim: `max-age=0, must-revalidate`. O aparelho guarda, mas confere a cada uso. |
| Arquivo sumido? | 404 com `no-store` em js, css e media, mesmo quando o aparelho manda a etiqueta do index. |

A documentação da Cloudflare não diz se o `_headers` vale para o que o Worker busca em `ASSETS`. No `wrangler dev` vale. Confira uma vez no ar: `curl -sI https://hydroon.com.br/<main-*.js>` deve mostrar `immutable`. Com o item 3, esses arquivos nem passam pelo Worker.

## O que não rodei
- Os testes do Worker e o `npm run tipos` destes commits: ficaram na fila do `um-teste.sh` e não esperei. Precisam passar depois dos ajustes.
- O `ng build` real. A ordem de gravação vem da leitura do código do Angular instalado no front.
- Nada na conta da Cloudflare. Nenhum arquivo do projeto foi editado.

## Para liberar
Corrigir 1 e 2, com os dois testes, e rodar os testes do Worker. O item 3 vai junto se couber. Revejo só essa diferença.
