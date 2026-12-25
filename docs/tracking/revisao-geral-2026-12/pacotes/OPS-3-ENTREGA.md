# OPS-3 A · imagens no R2 pela API S3 (Moldura)

Worktree `/private/tmp/claude-501/s/713755736772/scratchpad/wt-ops3`, branch `fix/be-imagens-r2`. Sem push.
- `bfd48cfb` feat(imagens): rascunho 2642bc0 trazido (conflitos resolvidos) e refeito para S3
- `95241a83` merge de `fix/revisao-geral` (dffd96e6, com BE-33 e BE-34), sem conflito
- Diff contra a base: 29 arquivos, +803 -343 (inclui testes)

## Checks
`um-teste.sh ./mvnw -B test -Dtest='ImagensNoR2Test,FichaImagemServiceIntegrationTest,ArquivoDeImagemMvcTest,MultipartLimiteTest,ForaDoJogoIntegrationTest,LigacaoEventosTest'`
depois do merge: **Tests run: 57, Failures: 0, Errors: 0, Skipped: 0 · BUILD SUCCESS**. Suíte geral não rodada (é sua).
`dependency:tree`: só s3 + url-connection-client 2.61.7; sem Apache e sem Netty.

Gates:
- `jev-gate`: `DECISAO=PRONTO REVISAO=OPUS RISCOS=area_sensivel` (escopo 0,34; critérios 0,69 a 0,96). Deu RETRY antes, por falta da lista de critérios e depois por falta de prova do tempo real no log.
- `jev-decide gate`: `VERIFY_MORE conf=0.79 scope_creep=0.64 security=0.47`. **Não chegou a COMPLETE ≥ 0,90.** Recebeu só resumo curto e diff --stat; reli o stat e não achei excesso para reverter.
- `jev-decide classify` no início: `ESCALATE conf=0.69`. Segui sem subir de modelo; vale revisão Opus.

## Antes de publicar (ações suas ou do dono)
1. O servidor precisa rodar com `SPRING_PROFILES_ACTIVE=prod`. Sem isso as imagens vão para uma pasta temporária do container e se perdem.
2. `docker-compose.prod.yml` repassa variável por variável e **não repassa as `R2_*`** (ainda cita CLOUDINARY_URL). Se o Coolify usa esse arquivo, incluir as quatro; se constrói por Dockerfile, basta digitar no painel. Não sei qual dos dois é e não mexi.
3. Banco que já existia: `ficha_imagens` mantém `url_cloudinary` e `public_id` NOT NULL e o envio falha. Apagar as linhas e `ALTER TABLE ficha_imagens DROP COLUMN url_cloudinary, DROP COLUMN public_id`. Banco novo: nada.
4. Back e tela sobem juntos.
5. Nada foi testado contra o R2 real (só S3 falso local). Fazer um envio, abrir e apagar depois de configurar.

## Variáveis (Coolify)
| Nome | Formato |
|---|---|
| `R2_ENDPOINT` | URL com esquema, `https://<id-da-conta>.r2.cloudflarestorage.com`, **sem** o nome do balde no fim |
| `R2_IMAGENS_BUCKET` | só o nome do balde (ex.: `ficha-imagens`) |
| `R2_IMAGENS_CHAVE` | Access Key ID do token S3 do R2 |
| `R2_IMAGENS_SEGREDO` | Secret Access Key do mesmo token |

Token só desse balde, ler e gravar. Faltando qualquer uma, ou endpoint sem `http(s)://`: o sistema sobe e o envio dá 503.

## Contrato para a tela
Base `/api/v1/fichas/{fichaId}/imagens`, sessão por cookie.

`FichaImagemResponse`:
```json
{
  "id": 7, "fichaId": 3,
  "url": "/api/v1/fichas/3/imagens/7/arquivo",
  "urlMiniatura": "/api/v1/fichas/3/imagens/7/arquivo?tamanho=miniatura",
  "titulo": "Retrato", "tipoImagem": "AVATAR", "ordemExibicao": 0,
  "dataCriacao": "2026-12-24T20:00:00", "dataUltimaAtualizacao": "2026-12-24T20:00:00"
}
```
- Saem `urlCloudinary` e `publicId`.
- `url` e `urlMiniatura` são caminhos relativos que já começam em `/api/v1`: não prefixar de novo. `urlMiniatura` vem sempre; sem miniatura enviada, devolve o original.
- `GET` base → lista (200). `PUT /{id}` JSON `{titulo?, ordemExibicao?}` → 200. `DELETE /{id}` → 204.
- `POST` base, `multipart/form-data` → 201: `arquivo` (obrigatório), `miniatura` (opcional, **nome exato**), `tipoImagem` = `AVATAR|GALERIA`, `titulo` (opcional). JPEG, PNG, WebP ou GIF pelo conteúdo; 10 MB por arquivo, 12 MB o pedido.
- `GET /{id}/arquivo[?tamanho=miniatura]` → bytes, `Content-Type` real, `Content-Length`, `Cache-Control: max-age=31536000, private, immutable`, `nosniff`.
- Erros (`{timestamp,status,message,path}`): 400 tipo ou tamanho do arquivo; 403 sem acesso; 404; 413 "A imagem é grande demais. O limite é 10 MB."; 422 limite de 20; 502 "Não foi possível enviar/abrir a imagem agora. Tente de novo mais tarde."; 503 "Envio de imagens ainda não configurado".

## Jogo excluído ou duplicado
- **Excluído:** hoje é soft delete do jogo e das participações; fichas, registros de imagem e arquivos ficam. Ninguém abre mais (sem participação). Com a mudança é igual: os arquivos ficam no balde, ocupando espaço.
- **Duplicado:** só copia configurações; nenhuma ficha nem imagem. Ficha duplicada também não leva imagens. Sem mudança.

## Escolhas e limites
- Cliente conforme o exemplo oficial do R2 para Java: região `auto`, path-style, sem envio em blocos. As somas de verificação extras em `WHEN_REQUIRED` são precaução minha; a doc não fala delas.
- Prazos: conexão 3 s, leitura 10 s, tentativa 15 s, total 40 s, até 3 tentativas.
- Quem já abriu uma imagem pode revê-la do cache do próprio aparelho depois de sair do jogo (efeito do cache longo pedido).
- Sugestões, sem código: apagar do balde os arquivos de jogo excluído; chamar o R2 fora da transação do banco (hoje segura uma conexão durante a rede); limpar `CLOUDINARY_*` em `infra/` (cloudflare, gcp, oci) e no compose de produção.
