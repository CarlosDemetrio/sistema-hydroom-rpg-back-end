# OPS-3 · Imagens da galeria no R2, no lugar do Cloudinary

Ops - Estaleiro, 24/12. Nada codado. Código lido em `fix/ops-cloudflare` (base 723f8df); limites lidos na documentação em 24/12. Não há imagem antiga a migrar.

## Hoje (Cloudinary)
- `FichaImagemController`: `GET/POST/PUT/DELETE /api/v1/fichas/{fichaId}/imagens`. `CloudinaryUploadService` envia (JPEG, PNG, WebP, GIF, até 10 MB) para a pasta `rpg-fichas/{jogo}/fichas/{ficha}` e apaga; falha no envio vira 502, falha ao apagar só vai para o log.
- `FichaImagem` guarda `urlCloudinary` e `publicId`. Até 20 por ficha, um AVATAR.
- Acesso à lista: Mestre do jogo vê tudo; jogador só a própria ficha, nunca NPC. **Mas o endereço da imagem é público**: quem tiver o link vê.
- Miniatura: não existe. O front (`imagem-card`, `ficha-galeria-tab`) mostra o arquivo original.
- `Jogo.imagemUrl` e a foto do usuário são links de fora e não mudam.

## Proposta
**Sem chave do R2.** O container chama `http://imagens.r2/<chave>`; o Durable Object intercepta esse nome (`ctx.container.interceptOutboundHttp`) e um `WorkerEntrypoint` usa o binding do R2 para `PUT`, `GET` e `DELETE` ([API](https://developers.cloudflare.com/containers/api/durable-object-container/#interceptoutboundhttp)). Nenhum segredo para o dono digitar, nenhuma biblioteca S3, e o nome não existe fora do container. Precisa ser registrado a cada partida do container. **Só se prova no ambiente** (ou `wrangler dev` com Docker).

**Back**
- Interface `ArmazenamentoImagens` (guardar, abrir, apagar) com duas implementações: R2 por HTTP (perfil `prod`) e pasta local (dev e testes). Sai `CloudinaryConfig`, `CloudinaryUploadService`, a dependência `cloudinary-http5`, as propriedades e as linhas do `NativeHintsRegistrar`.
- `GET /api/v1/fichas/{fichaId}/imagens/{id}/arquivo?tamanho=miniatura|original`, com a mesma `verificarAcesso` da lista. `Cache-Control: private`, `X-Content-Type-Options: nosniff`.
- Tipo conferido pelos primeiros bytes do arquivo, não pelo `Content-Type` enviado (agora o arquivo sai pelo nosso domínio).
- `FichaImagem`: `urlCloudinary` → `url` (o caminho acima), `publicId` → chave interna, fora da resposta; novo `urlMiniatura`. Como o banco novo começa vazio, renomear não exige nada.

**Miniatura: feita no celular, antes do envio** (recomendado). O front reduz a imagem para até 1600 px e gera a miniatura de 320 px (canvas), e envia os dois arquivos. O Java não lê WebP sem biblioteca extra, e o envio fica menor em rede móvel. GIF animado vai como está, com miniatura do primeiro quadro. Alternativa: Cloudflare Images (5.000 transformações únicas grátis por mês), mais uma peça para configurar.

**Front**: trocar `urlCloudinary` por `url`/`urlMiniatura` (mesma origem, o cookie vai junto). Entra junto com a OPS-E, depois de FE-28 e FE-6A. **Back e front sobem juntos** (contrato muda).

**Buckets, separados**
| Bucket | Para quê | Quem acessa | Ciclo de vida |
|---|---|---|---|
| `ficha-imagens` | galeria | só o Worker (binding); sem domínio público, sem `r2.dev` | nenhum |
| `ficha-copias` | cópia diária cifrada | só a esteira de backup | apagar após 60 dias |

## Limites grátis do R2 ([preços](https://developers.cloudflare.com/r2/pricing/))
10 GB-mês, 1 milhão de escritas/listagens e 10 milhões de leituras por mês; saída grátis; apagar é grátis. Com ~0,4 MB por imagem já reduzida, cabem uns 25 mil arquivos. Passou do grátis, cobra. O R2 precisa ser ativado no painel da conta (passo do dono).

## Custo de container
Ver imagem passa pelo Java, que já está ligado enquanto alguém usa o sistema. Sem custo novo relevante (estimativa, não medido).

## Não muda
Quem pode ver, enviar e apagar; limite de 20; regra do AVATAR; tipos e 10 MB; textos de erro.

## Decisão para o Orquestrador
1. Acesso: hoje o link é público; a proposta fecha. Vale a regra atual da lista (jogador não vê imagem de NPC). Se o jogador deve ver o retrato de NPC em algum lugar, hoje isso não passa por esta API: confirmar que não há essa tela.
2. Miniatura no celular (recomendado) ou Cloudflare Images.
3. Apagar imagem continua apagando o arquivo (o registro fica com soft delete), como hoje.

## Pacotes, um commit cada, teste primeiro
- A (back): interface, pasta local, endpoint de arquivo, sai o Cloudinary.
- B (Worker): binding `IMAGENS`, entrypoint e interceptação.
- C (front): redução, miniatura e novos campos.

## Decidido pelo Orquestrador (24/12)
1. Acesso fechado, com a regra atual da lista. Conferido no código: nenhuma tela mostra retrato de NPC a jogador hoje. A regra antiga do dono permite nome, título e imagem do NPC revelado; se essa tela vier, libera-se só o AVATAR do NPC revelado.
2. Miniatura no celular.
3. Apagar continua apagando o arquivo.
Pode construir A e B depois da OPS-D; C com a OPS-E.

Correção (24/12, Cicerone): a conta do dono já passa dos 10 GB grátis do R2 com outros projetos; as imagens e cópias do ficha pagam desde o primeiro GB (US$ 0,015 por GB no mês, centavos).

## Passagem (Estaleiro, 24/12)

### Rascunho da parte A (back)
Branch `wip/ops-3-imagens` (um commit "wip", sobre `613abb1`; era o stash da `wt-ops`). Não integrado nem revisado. Rebasear sobre `fix/revisao-geral` antes de continuar.

- Feito: `service/imagens/` (`ArmazenamentoImagens`, `ImagensEmPasta` fora de prod, `ImagensNoR2` em prod, `ArquivoDeImagem` com tipo pelos primeiros bytes); `FichaImagem` com `chave` e `chaveMiniatura`; resposta com `url` e `urlMiniatura`; `GET /api/v1/fichas/{id}/imagens/{imagemId}/arquivo?tamanho=miniatura`; envio aceita `miniatura`; max-request-size 12MB; Cloudinary removido (pom, propriedades, hints, teste antigo).
- Testes `FichaImagemServiceIntegrationTest`, `ImagensNoR2Test` e `MultipartLimiteTest` passaram antes de guardar (28). Suíte inteira não rodada com ele.
- Banco já existente: as colunas antigas `url_cloudinary` e `public_id` (NOT NULL) ficam na tabela `ficha_imagens` e o envio falha até `ALTER TABLE ficha_imagens DROP COLUMN url_cloudinary, DROP COLUMN public_id` (apagar as linhas antes, pois `chave` é NOT NULL). Não rodar no banco do QA sem pedir.

### Falta a parte B (Worker)
`WorkerEntrypoint` (ex.: `ArmazemImagens`) com PUT/GET/DELETE sobre o binding R2 `IMAGENS` (bucket `ficha-imagens`); no Durable Object, `container.interceptOutboundHttp("imagens.r2", this.ctx.exports.ArmazemImagens)` a cada start; teste com bucket falso primeiro; tirar `CLOUDINARY_*` da lista de segredos em `container.ts`. A parte C é do front.

### Medição de memória (item 5 da Aldrava), pendente
Roteiro em `/private/tmp/claude-501/s/233658794379/scratchpad/carga.sh` e `carga.mjs` (pasta temporária: some ao reiniciar o Mac). Uso: `scripts/qa/um-teste.sh bash carga.sh 2g 150 20`.
Se sumiu, refazer assim: postgres:18-alpine e a imagem amd64 numa rede Docker, `--memory 2g --cpus 1`; login pelo `scripts/qa/google-falso.mjs` (porta própria, URIs do provedor passadas por argumento, escopo profile,email); promover o Mestre por SQL (quem entra é Jogador); 20 pedidos em paralelo criando jogo e fichas, PUT em atributos, resumo e listas; limites de requisição altos; pico por `/sys/fs/cgroup/memory.peak` e `docker stats`; depois `copiar.sh`, decifrar e `restaurar.sh` comparando contagens.
Já medido só parado: cerca de 510 MiB em 2 GiB (amd64 emulado). O ensaio curto deu 403 ao criar o jogo (faltava promover; já corrigido no roteiro, não rodado de novo).

## Mudança de 24/12, 20:02 (vale sobre o texto acima)
O dono reafirmou: imagens no R2, sem Cloudinary. O back saiu do container da Cloudflare e vai para o servidor próprio (Coolify); não existe mais o Worker no meio para guardar arquivo.
1. **A parte B (Worker) acabou.** O Java fala direto com o R2 pela API compatível com S3, com chave própria: `R2_ENDPOINT`, `R2_IMAGENS_BUCKET`, `R2_IMAGENS_CHAVE`, `R2_IMAGENS_SEGREDO`, digitadas pelo dono no Coolify (token só deste balde, ler e gravar). Usar o SDK oficial da AWS para S3 (só o módulo s3 com cliente HTTP leve), com prazo e novas tentativas curtas. Assinatura escrita à mão não.
2. Sem as quatro variáveis em `prod`, o sistema sobe normalmente e só o envio responde 503 "Envio de imagens ainda não configurado"; o resto não é afetado.
3. O arquivo continua saindo pelo nosso endereço, com a regra de acesso da lista, inclusive quem saiu do jogo (BE-25). A leitura é em fluxo, sem carregar a imagem inteira na memória. `Cache-Control: private, max-age` longo, porque a chave nunca muda de conteúdo.
4. Banco novo começa vazio: nada a migrar. Jogo excluído ou duplicado: dizer na entrega o que acontece com as imagens hoje e com a mudança.
5. Base: `fix/revisao-geral` de hoje; aproveitar `2642bc0` (dois conflitos: FichaImagemService e application.properties). Avisar o tempo real como hoje.
Testes: servidor S3 falso local ou dublê do cliente; nunca o R2 de verdade nem chave real. A parte C (tela) segue como está escrita e publica junto.
