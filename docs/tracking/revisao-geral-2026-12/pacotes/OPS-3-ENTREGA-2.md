# OPS-3 · ajustes dos dois pareceres (Moldura)

| Parte | Worktree · branch | Hash |
|---|---|---|
| Servidor | wt-ops3 · fix/be-imagens-r2 | **fb91df99** |
| Tela | wt-fe-img · fix/fe-imagens-r2 | **86e4ae1** (sobre 762e516) |

Sem push. Publicar os dois juntos.

## Servidor (REVISAO-OPS-3)
- 1: arquivo apagado só depois do commit. 2: rota do arquivo fora do open-in-view e R2 aberto fora da transação (0 conexões ativas ao abrir e ao mandar os bytes). 3: endereço inválido vira "sem configuração". 4: qualquer erro do SDK vira o 502 nosso; o log leva só o tipo ou o status HTTP. 5: ficha excluída dá 404.
- a: envio desfeito apaga o que subiu; título > 200 é 400 antes de subir (antes era 409). b: fluxo fecha em qualquer erro. c: como estava.
- Tabela **`imagens_da_ficha`**, índices `idx_imagem_da_ficha_*` (nome de índice é único no esquema do PostgreSQL). Nada no código, scripts ou infra citava a antiga pelo nome, só a spec 010. **Não é preciso mexer no banco**: o `DROP COLUMN` da entrega anterior está cancelado.

Checks (uma execução na fila): H2 **70/70**. PostgreSQL 18 descartável: o código antigo (dffd96e6) criou `ficha_imagens` com `url_cloudinary` e `public_id` NOT NULL; o novo, no mesmo banco, passou **29/29**, criou `imagens_da_ficha` com pkey e os 2 índices, e a antiga ficou parada e vazia. Container removido.
`jev-gate`: **RETRY**, REVISAO=OPUS. Os 7 critérios com prova (0,66 a 0,97); o RETRY vem de `testes_falharam=0.53`, que os logs não confirmam (0 falhas nas duas execuções).

Continuam valendo para publicar: `SPRING_PROFILES_ACTIVE=prod` e as quatro `R2_*` chegando ao container; nada testado contra o R2 real.

## Tela (REVISAO-OPS-3-TELA)
- 1: cancelar durante a redução não envia (e o comentário que dizia o contrário saiu).
- 2: erro só no diálogo; com o diálogo fechado, um toast (nenhum extra no 401). Usei a `emSilencio` do 2b0041c: `leitura-calada.ts`, o spec dela e as mesmas linhas do `error.interceptor`, idênticos.
- 3: miniatura com 480 px no lado menor, sem aumentar. Acrescentei um teto de 1600 no lado maior, para imagem muito comprida.
- Limites: acima de 40 MB recusa na escolha; acima de 10 MB depois da redução não envia e avisa.

Checks: vitest **154/154** (8 arquivos), build exit 0, lint 0 erros (3 avisos de função vazia). `jev-gate`: PRONTO, REVISAO=SONNET, escopo=0,57.

## Para juntar as branches
- `fix/fe-sem-acesso` trata o 403 **antes** do `if (skip)`: depois da junção, um 403 de chamada silenciosa (envio ou releitura) volta a gerar toast. Quem juntar precisa decidir; o ajuste seria o `calada` entrar também nesse bloco.
