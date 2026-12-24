# OPS-3 C · tela (Moldura)

Worktree `wt-fe-img`, branch `fix/fe-imagens-r2`, commit **`762e516`**. Sem push. Publicar junto com o back.

## Feito
- Foto reduzida a até 1600 px e miniatura de 320 px no aparelho; GIF vai como está; sem conseguir reduzir, envia o original.
- Lista usa `urlMiniatura`; abrir usa `url` (usados como vêm, já começam em /api/v1); `imagem-url.ts` (Cloudinary) apagado.
- Diálogo mostra a mensagem do servidor (503, 422, 413, sem conexão) + "A foto continua aqui."; imagem que não abre vira aviso. O aviso global (toast) continua como antes, então a mensagem aparece nos dois lugares.
- Seletor de tipo com 44 px no toque (botões e campos já tinham pelo styles.css).

## Checks (pela fila)
- vitest, 5 arquivos da galeria e services: **101 passed**; `npm run build` exit 0; lint 0 erros (1 aviso que já existia).
- Chrome real sem janela: JPEG com EXIF orientação 6 (sensor 2400x1200) sai em pé, 800x1600 e miniatura 160x320.
- `jev-gate`: PRONTO, REVISAO=SONNET, RISCOS=nenhum. `jev-decide gate`: COMPLETE conf=0.81 (abaixo de 0,90: vale revisão do diff).

## Para o 3b (não vi na tela)
390 px, claro e escuro, envio pelo celular (inclusive HEIC no iPhone e Safari, que devolve PNG no lugar de WebP).

## Sugestão, sem código
O aviso "A imagem passa de 10 MB" continua valendo na escolha, antes da redução. Com a redução, dava para aceitar fotos maiores e conferir os 10 MB depois.
