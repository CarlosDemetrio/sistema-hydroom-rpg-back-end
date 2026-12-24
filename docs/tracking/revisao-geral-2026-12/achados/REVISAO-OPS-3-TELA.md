# Bisel · 3a · imagens na tela, OPS-3 C (762e516 contra 0453a4e) · AJUSTES

`galeria` = src/app/features/jogador/pages/ficha-detail/components/ficha-galeria-tab/

## Ajustar

### 1. "Cancelar" durante a redução envia a foto assim mesmo · galeria/ficha-galeria-tab.component.ts:402
Antes o pedido saía no toque; agora há uma espera (segundos numa foto grande) em que nada foi enviado, e fechar o diálogo não impede o envio. Provado: escolher, Enviar, Cancelar → `adicionarImagem` chamado 1 vez. Quem cancelou vê a foto aparecer na ficha; reabrindo para "tentar de novo", vai em dobro.
Pedido: logo depois do `await`, `if (abertura !== this.abertura) return;`, com teste. O comentário das linhas 398 a 401 diz o contrário; trocar.

### 2. Erro aparece duas vezes, e no 413 os textos se contradizem · mesmo arquivo + src/app/interceptors/error.interceptor.ts:39-43
Provado com o interceptor real: 503 vai ao toast com o mesmo texto do diálogo; 413 sem corpo mostra no toast "Erro 413: ..." e no diálogo "A imagem é grande demais".
Como tirar: **não** usar `SKIP_ERROR_INTERCEPTOR`, que também desliga o 401 (ida ao login). Criar um token só do aviso (ex.: `SEM_AVISO_DE_ERRO`), ligado em `adicionarImagem` (fichas-api.service.ts): o interceptor continua tratando conta pendente e 401, e nos demais status só não chama o toast. O diálogo fica como o único lugar. Atenção: com o diálogo já fechado, `mensagemDeEnvio` é ignorada (`abertura !==`), então nesse caso chamar o toast no componente.

## Conferido, sem ajuste
- Orientação: `<img>` + canvas respeitam o EXIF (evidência do autor no Chrome). Não testei em Safari.
- Transparência: PNG e WebP saem em WebP, ou PNG no Safari, com a extensão pelo tipo devolvido. Não aumenta imagem menor (`Math.min(1, ...)`). GIF vai como está.
- Endereços temporários: liberados na falha do decode, no `finally`, ao trocar, fechar e destruir.
- Sem conseguir reduzir: envia o original.
- HEIC: o `p-fileupload` recusa o tipo sem mostrar aviso, mas o componente pega o arquivo bruto e o aceita (provado). A prévia fica quebrada e, ao enviar, o servidor responde "Tipo de arquivo não permitido: image/heic. Tipos aceitos: JPEG, PNG, WebP, GIF" no diálogo. É claro o bastante. No iPhone o esperado é chegar já em JPEG (3b).
- Erro não perde a foto escolhida; envio em dobro no mesmo diálogo está travado (`uploading` antes do `await`).
- Lista usa `urlMiniatura`, abrir usa `url`, relativos a /api/v1 como o resto do app.

## Sugestões (não bloqueiam; decisão do Orquestrador)
- **Miniatura borrada no celular, vale olhar no 3b.** Os 320 px são do lado MAIOR e o cartão recorta em quadrado (`cover`): retrato 1:2 vira 160x320, esticado para ~170 px de CSS (~500 px físicos em tela 3x). Antes o Cloudinary entregava 400x400 preenchido. Pôr 320 (ou 480) no lado MENOR resolve (preparar-imagem.ts).
- Foto de 48 MP: acima de 10 MB é recusada na escolha, antes de reduzir (o autor já apontou). Abaixo disso, o original é decodificado na prévia e de novo no preparo; não medi memória em aparelho.
- WebP animado ou APNG acima de 1600 px perde a animação (só GIF está protegido).
- Texto alternativo de imagem sem título é sempre "Imagem do personagem" (já era assim).

## Checks
Fila, uma execução, em cópia minha: galeria, imagem-card, fichas-api e ficha-business = 6 arquivos, 104 verdes (com as sondas, que imprimem o resultado). Não rodei suíte toda, build, lint nem vi a tela (390 px e claro/escuro ficam para o 3b). Worktree do autor intocada.
