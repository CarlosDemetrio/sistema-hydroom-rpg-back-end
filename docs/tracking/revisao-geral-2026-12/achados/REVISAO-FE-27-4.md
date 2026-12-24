# Bisel · 3a · FE-27 parte 3, reconferência (e51be6b) · AJUSTES (um)

## Ajustar: criar com descrição quebra a guarda · ficha-wizard.component.ts, `guardarNaAba` (`passo1Partida`) e `pedidoPasso1`
Na criação, o `fichaId` passa a existir antes de `passo1Salvo` (que só é preenchido no `map`, depois do `updateFicha` da descrição). Nesse intervalo o efeito faz `JSON.parse('')`.
- Provado: criar com descrição → `SyntaxError: Unexpected end of JSON input` e nada guardado (a entrada "nova" já foi apagada). Se o `updateFicha` falha (500; vale para 401 ou recarga), continua sem nada: a descrição se perde. É o caso da QA-FE-27, e em 797568a ficava guardada.
- Pedido: no `switchMap` de `pedidoPasso1`, antes de `fichaId.set`, registrar o que o servidor já tem: `this.passo1Salvo = JSON.stringify({ ...enviado, descricao: '' })`. Só proteger o `JSON.parse` não basta: sem partida, a volta fica com o servidor e a descrição some do mesmo jeito.
- Teste: criar com descrição, `updateFicha` falhando, remontar com o id → a descrição volta.

## Os 4 itens e a sugestão: resolvidos
1. Passo 1: PUT sai com presença 2 e a descrição do outro aparelho, mais o nome digitado. Atributos: 6 (meu) e 4 (servidor).
2. Abrir a ficha 7 não apaga o rascunho "nova".
3. `passo1` sem nome ou com nome nulo: a tela abre.
4. Regra `scroll-padding-top: 52px` presente; é a mesma que zerou na minha réplica (0 de 19). A medição no app (0 de 38) é da autora.
Sugestão: raça 99 volta vazia, fica no passo 1 e não cria.

## Os dois casos pedidos
- Gravar e continuar mudando: a partida acompanha, em atributos (6, depois muda para 7) e no passo 1 ("Um" → "Dois").
- Dois personagens novos seguidos: criado o 1º, a entrada some; o 2º abre em branco, sem aviso, e guarda o próprio.

## Checks
Cópia de e51be6b, fila, uma execução: ficha-form, auth.service, shared/layout e rascunho = 16 arquivos, 278 verdes (com as minhas sondas). be6520f, commitado durante a reconferência, só mexe em specs; não rodei esses testes. Suíte toda, build e lint não rodados.
