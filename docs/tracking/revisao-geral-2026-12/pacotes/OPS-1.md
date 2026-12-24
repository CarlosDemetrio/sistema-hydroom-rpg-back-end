# OPS-1 · Hospedagem na Cloudflare + Neon (plano)

Analista - Nimbo · 24/12/2026 · só análise: nada foi criado, publicado, executado ou medido. Limites e preços lidos nas páginas oficiais em **24/12/2026** (links no fim). O que não achei está como **não confirmado**.

Decisões do dono já incorporadas: o sistema começa do zero (sem migrar dados, sem dois ambientes, sem compatibilidade com banco antigo); no Google ele já desligou tudo e só resta a tela no Firebase Hosting; há um domínio e o DNS vai para a Cloudflare; a volta atrás é republicar a versão anterior.

## 0. O essencial

- **Cloudflare Containers não existe no plano grátis.** Exige Workers Paid: **US$ 5/mês** ([preços](https://developers.cloudflare.com/containers/pricing/)). Telas, DNS, certificado e Neon são grátis.
- Custo estimado: **US$ 6,60/mês** no uso previsto; até ~US$ 20 se uma aba ficar aberta o mês inteiro.
- **DNSSEC está ligado no `hydroon.com.br`** (há registro DS, consulta DNS de 24/12). Trocar os servidores de nome sem desligá-lo antes derruba o domínio (passo 5.3).
- A forma de iniciar o container que a Cloudflare recomenda hoje (`durable_object`) está em **beta**; a antiga (`default`) está **descontinuada** ([políticas](https://developers.cloudflare.com/containers/configuration/scheduling-policy/)). Usar a nova.

## 1. Desenho

```
https://hydroon.com.br
        │
   Worker (ficha)
   ├─ arquivos do Angular (Static Assets; não roda código, grátis)
   └─ /api/*  /oauth2/authorization/*  /login/oauth2/*   → Durable Object "api" (um só, nome fixo)
                                               └─ Container Java 8081 ──5432/TLS──> Neon (São Paulo)
                                                                        └──> Google, Cloudinary
```

| Caminho | Quem atende |
|---|---|
| `/api/*`, `/oauth2/authorization/*`, `/login/oauth2/*` | Worker → container (`run_worker_first`) |
| qualquer outro, inclusive `/login` e `/oauth2/callback` | tela Angular (`not_found_handling: single-page-application`) |
| `/actuator/*`, Swagger | **não** são expostos |

Atenção: `/oauth2/callback` é rota do Angular (`app.routes.ts:107`) e cairia num padrão `/oauth2/*`. Por isso usar `run_worker_first` com `"/api/*", "/oauth2/authorization/*", "/login/oauth2/*"`. `/login` é tela; só `/login/oauth2/*` é do back. O logout já é `/api/v1/auth/logout`.

Um endereço só significa: cookie `SESSIONID` de primeira parte, `SameSite=Lax`, sem CORS na prática, sem subdomínio `api.`.

**Um container só.** O Durable Object de nome fixo garante uma instância, que o canal de tempo real e o limite de requisições (em memória) exigem.

**Região.** Neon em `aws-sa-east-1` (São Paulo), disponível ([regiões](https://neon.com/docs/manage/regions)). Na política `durable_object` **não há como fixar a região do container** ([placement](https://developers.cloudflare.com/containers/concepts/placement/)): a Cloudflare escolhe pela origem do pedido. Dá para sugerir `locationHint: "sam"` ao Durable Object (melhor esforço), mas isso não garante o container. Latência container↔Neon: medir (R3).

### Login do Google

Com `server.forward-headers-strategy=framework` (já existe) e o Worker repassando `X-Forwarded-Proto: https` e `X-Forwarded-Host`, o `{baseUrl}` atual gera sozinho a URL de retorno. No console do Google, no cliente OAuth:

| Campo | Valor |
|---|---|
| URI de redirecionamento (definitivo) | `https://hydroon.com.br/login/oauth2/code/google` |
| URI de redirecionamento (provisório) | `https://ficha.<subdominio-da-conta>.workers.dev/login/oauth2/code/google` |
| Tela de consentimento | domínio autorizado `hydroon.com.br`; página inicial `https://hydroon.com.br` |
| Remover depois da virada | as URIs com `api.hydroon.com.br` e a provisória |

- Mudam só essas URIs: o ID e o segredo do cliente são os mesmos.
- O cliente OAuth vive num projeto do Google Cloud. **Confirmar que "desligar tudo" não apagou o projeto**; se apagou, criar cliente novo.
- Tela de consentimento em "Teste" limita a 100 usuários de teste cadastrados; o app só pede nome e e-mail, então o vencimento de 7 dias não se aplica ([ajuda](https://support.google.com/cloud/answer/15549945)). Se o Google exigir o domínio `workers.dev` autorizado para o provisório: **não confirmado**, testar.

### Tempo real: manter SSE

WebSocket e respostas em fluxo passam pelo Worker até o container ([exemplo WebSocket](https://developers.cloudflare.com/containers/examples/websocket/)). Recomendo **SSE**, como já aprovado: os motivos do TEMPO-REAL continuam e ficam mais simples na mesma origem.

O que muda no `TEMPO-REAL.md`:

| Item | Passa a ser |
|---|---|
| Cookie e CORS (tabela a) | mesma origem: `EventSource('/api/v1/eventos')`, sem `withCredentials` |
| Linha 3 (Cloud Run 60 s) | sai. Mas o canal pode cair a cada publicação, e a documentação diz que uma operação pendente segura o Durable Object por **até 15 min** ([ciclo de vida](https://developers.cloudflare.com/durable-objects/concepts/durable-object-lifecycle/)). Se isso corta o SSE repassado: **não confirmado**. A reconexão já prevista cobre; testar (R2) |
| Linha 4 (max-instances) | resolvido pelo Durable Object de nome único |
| Linha 5 (min-instances) | canal aberto mantém o container acordado e cobrado; o fechamento após 30 s de tela oculta passa a ser **obrigatório**. A sessão agora fica no banco |
| Linha 10 (proxy) | o Worker devolve a resposta do container sem ler o corpo |
| "Itens 3 e 4 … deploy-gcp.yml" e decisão 2 | sem efeito |
| Novo | comentário e `pulso` de 25 s **não podem consultar o banco**, senão o Neon nunca dorme |

Alternativa para depois, se o custo incomodar: WebSocket com hibernação no próprio Durable Object deixaria o container dormir com celulares conectados. Exige reescrever o canal; a economia máxima é de poucos dólares.

## 2. Código: pacotes

Perfil `prod` é reaproveitado (nada antigo precisa continuar funcionando). `dev` e os testes em H2 não mudam, salvo onde indicado. `ddl-auto=update`, sem Flyway. Os `application*.properties` usam fim de linha **CR**: preservar. `application.properties` também é alterado pelo BE-9: fazer OPS **depois** do BE-9. Testes sempre por `scripts/qa/um-teste.sh`, um por vez.

### OPS-A · Sessão no banco (back)
- `pom.xml`: `org.springframework.boot:spring-boot-starter-session-jdbc` (cobre também os testes, com H2).
- `application.properties`: apagar `spring.session.store-type=none`.
- `application-prod.properties`:
  ```properties
  server.servlet.session.timeout=12h
  spring.session.jdbc.initialize-schema=always
  spring.session.jdbc.cleanup-cron=0 0 * * * *
  ```
  O padrão da limpeza é **a cada minuto**, o que impediria o Neon de dormir.
- O BE-9 já tira o `maximumSessions(1)` e o `max-age` do cookie. Se não tiver saído, tirar aqui.
- Teste primeiro: `SessaoJdbcIntegrationTest`, H2, sem `@Transactional`: salvar no `SessionRepository` um contexto com `OAuth2AuthenticationToken`/`DefaultOAuth2User`, ler de volta, conferir e-mail e papéis; uma requisição com o cookie da sessão em `/api/v1/usuarios/me` responde 200.
- Sem cookie `max-age`, fechar o navegador encerra o login. Se o dono quiser "lembrar de mim", é decisão dele (sugestão, não incluído).

### OPS-B · Pool, SSL e proxy (back, só `application-prod.properties`)
Trocar o bloco do Hikari:
```properties
spring.datasource.hikari.maximum-pool-size=3
spring.datasource.hikari.minimum-idle=0
spring.datasource.hikari.idle-timeout=120000
spring.datasource.hikari.keepalive-time=0
spring.datasource.hikari.max-lifetime=600000
spring.datasource.hikari.connection-timeout=15000
```
`keepalive-time=0` importa: o Hikari 7.0.2 usa 2 min por padrão (lido no fonte, `HikariConfig.java:55`), o que pode manter o Neon ativo. E o `minimum-idle=1` atual segura uma conexão para sempre, por isso vai a 0.

- SSL, pela variável `SPRING_DATASOURCE_URL`: `jdbc:postgresql://<host-direto>.sa-east-1.aws.neon.tech/<banco>?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` ([pgjdbc](https://jdbc.postgresql.org/documentation/ssl/), [Neon](https://neon.com/docs/connect/connect-securely)). Sem a `sslfactory`, o driver procura um `root.crt` que não existe na imagem.
- Usar o endereço **direto** (sem `-pooler`): uma instância, pool de 3, e `ddl-auto` sem surpresa. O pooler é PgBouncer em modo transação ([pooling](https://neon.com/docs/connect/connection-pooling)) e não traz ganho aqui.
- Neon dormindo: acorda em "algumas centenas de ms" ([scale to zero](https://neon.com/docs/introduction/scale-to-zero)); após 7 dias parado, um pouco mais ([ciclo do compute](https://neon.com/docs/introduction/compute-lifecycle)). Os 15 s de espera cobrem.
- Cabeçalhos: `forward-headers-strategy=framework` já está. `FRONTEND_URL`, `BACKEND_URL` e `CORS_ALLOWED_ORIGINS` = `https://hydroon.com.br`.
- `logging.structured.format.console=ecs` pode ficar.
- Verificação: os testes de sessão e `SecurityConfig` existentes; a parte Neon só se prova no ambiente (R3).

### OPS-C · Imagem e memória (back)
Novo `Dockerfile.cloudflare`:
```dockerfile
FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B -q
COPY src ./src
RUN mvn clean package -DskipTests -q

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN groupadd -r appuser && useradd -r -g appuser appuser
COPY --from=build /app/target/*.jar app.jar
USER appuser
ENV SPRING_PROFILES_ACTIVE=prod PORT=8081
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8081
ENTRYPOINT ["java","-jar","app.jar"]
```
- A imagem final precisa ser `linux/amd64` ([FAQ e requisitos](https://developers.cloudflare.com/containers/get-started/)). O build do Maven roda na arquitetura do Mac (o jar não depende dela), o que evita compilar emulado.
- Não reaproveitar o `Dockerfile.jvm-cloudrun`: ele pede `-Xmx1536m` e ZGC.
- Tamanho proposto: **1 vCPU, 2048 MiB, disco 4000 MB** (tamanho sob medida). Memória e disco são cobrados pelo reservado; CPU só pelo usado, então 1 vCPU acelera a partida quase sem custo. Se a conta recusar essa combinação, usar `standard-1` (½ vCPU, 4 GiB).
- Se a partida passar de ~30 s: testar o cache AOT do Java 25 / CDS. Só depois de medir. Imagem nativa (GraalVM): não recomendada, nunca foi testada.

### OPS-D · Worker e configuração (novo `infra/cloudflare/`)
`wrangler.jsonc`, `src/worker.ts`, `package.json`, seguindo o exemplo oficial [telas estáticas + container](https://developers.cloudflare.com/containers/examples/container-backend/):
- `assets.directory` = `dist/ficha-controlador-front-end/browser` do front; `binding: ASSETS`; `not_found_handling`; `run_worker_first` da seção 1.
- `containers[0].scheduling_policy = "durable_object"`, imagem `Dockerfile.cloudflare`; Durable Object `Api` com `storage: sqlite`.
- Domínio: `routes: [{pattern:"hydroon.com.br", custom_domain:true}]`, só na virada.

Regras do Worker:
1. `/api/*` **sem cookie `SESSIONID`** (menos `/api/public/*`) → responde 401 ali mesmo. Robô e aba deslogada não acordam o container.
2. Sobrescrever `X-Forwarded-For` com `CF-Connecting-IP` (o `RateLimitFilter` usa o primeiro valor), e definir `X-Forwarded-Proto` e `X-Forwarded-Host`.
3. Encaminhar ao Durable Object `getByName("api", {locationHint:"sam"})`.

Regras do Durable Object ([API](https://developers.cloudflare.com/containers/api/durable-object-container/)):
```ts
const c = this.ctx.container;
if (c.running && (await c.inspect())?.image !== c.images.base) await c.destroy(); // publicação nova
if (!c.running) c.start({ image: c.images.base,
  instance: { vcpu: 1, memoryMib: 2048, diskMb: 4000 },
  enableInternet: true,            // Neon 5432, Google, Cloudinary
  env: { /* segredos e URLs */ } });
await c.setInactivityTimeout(15 * 60 * 1000);
// aguardar GET /actuator/health/liveness em c.getTcpPort(8081), até 120 s; senão 503 + Retry-After
return c.getTcpPort(8081).fetch(/* mesma requisição, http */);
```
Esboço: a assinatura exata (opções de `start`, `inspect`) deve ser conferida na API na hora de escrever. Na política nova, publicar imagem **não** reinicia o container sozinho, daí a primeira linha.

**Segredos** (`wrangler secret put`, nunca no repositório; passados ao container pelo `env`, [exemplo](https://developers.cloudflare.com/containers/examples/env-vars-and-secrets/)): `SPRING_DATASOURCE_URL`, `DB_USERNAME`, `DB_PASSWORD`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`. Não secretos: `FRONTEND_URL`, `BACKEND_URL`, `CORS_ALLOWED_ORIGINS`, `APP_ADMIN_SEEDEMAILS`.

### OPS-E · Front (depois dos pacotes FE em andamento)
- `src/environments/environment.prod.ts`: `apiUrl: '/api/v1'`, `backendUrl: ''` (hoje monta `api.<host>`, que deixa de existir).
- Novo `public/_headers` ([headers](https://developers.cloudflare.com/workers/static-assets/headers/)) com os cabeçalhos do `firebase.json`, com `connect-src 'self' https://accounts.google.com` e `form-action 'self' https://accounts.google.com` (sem `api.hydroon.com.br`), e o mesmo cache (`index.html` sem cache; arquivos com hash por 1 ano).
- **Enquanto o back acorda** (a partida da JVM é desconhecida; o container em si sobe em 1–3 s, mais o tempo do programa):
  - chamada a `/usuarios/me` sem resposta em 2 s: tela "Acordando o servidor. Pode levar até um minuto.", com indicador; 502/503/504 ou queda: tentar de novo em 2, 5, 10, 20 s, sem toast de erro; depois de 2 min, botão "Tentar de novo".
  - a tela de login chama `GET /api/public/health` ao abrir (acorda antes do clique). O botão do Google só navega depois que ela responder; até lá mostra o mesmo aviso. Sem isso, o celular fica em tela branca.
  - gravação que encontre 503 não se perde: segue a fila de vida e essência já prevista (FE-6A); o resto mostra erro e mantém o formulário.
- Teste primeiro (Vitest, um arquivo): 503 seguido de 200 → aviso aparece e some, sem toast.

### OPS-F · Cópia de segurança (seção 4)

## 3. Consumo e custo

**Premissas:** 5 pessoas, 4 noites de 4 h = 16 h/semana ≈ 70 h/mês; mais 15 min de sobra por sessão e preparo do Mestre → **85 h/mês** de container ligado. CPU média 0,12 vCPU (suposição, **não medida**). Uma instância.

| Recurso (tamanho 1 vCPU / 2 GiB / 4 GB) | Uso | Incluído no plano | Cobrado |
|---|---|---|---|
| Memória | 170 GiB-h | 25 GiB-h | US$ 1,31 |
| Disco | 340 GB-h | 200 GB-h | US$ 0,04 |
| CPU | ~10 vCPU-h | 375 vCPU-min | US$ 0,28 |
| Saída de rede | poucos GB | 500 GB (fora de América do Norte e Europa) | 0 |
| Durable Object | ~39 mil GB-s | 400 mil GB-s | 0 |
| Requisições ao Worker | milhares | 10 milhões | 0 |
| Telas estáticas | — | ilimitado | 0 |
| **Workers Paid** | | | US$ 5,00 |
| **Total** | | | **≈ US$ 6,60/mês** (sem impostos/IOF) |

| Cenário | basic (¼, 1 GiB) | **2 GiB** | standard-1 (4 GiB) |
|---|---|---|---|
| 85 h | 5,86 | **6,62** | 8,24 |
| 160 h | 7,26 | 8,70 | 11,74 |
| 730 h (sempre ligado) | 13,16 | 19,73 | 33,60 |

Taxas: memória US$ 0,0000025/GiB-s, CPU US$ 0,000020/vCPU-s, disco US$ 0,00000007/GB-s. `basic` é barato, mas ¼ de vCPU tende a partida muito lenta.

**Neon (grátis):** 100 CU-h/mês por projeto, 1 GB, 5 GB de saída, dorme após 5 min (fixo) ([planos](https://neon.com/docs/introduction/plans)). Fixar o compute em **0,25 CU mín. e máx.** (o grátis pode escalar até 2 CU e gastar 8×). A 0,25 CU: 85 h = **~21 CU-h**; 400 h esgotam o mês. Banco sempre ativo (730 h = 182 CU-h) seria suspenso perto do dia 16.

**Passando do limite**

| Onde | O que acontece |
|---|---|
| Neon, horas | compute suspenso até o mês seguinte ou upgrade: o sistema para |
| Neon, 1 GB | gravações que precisam de espaço falham |
| Neon, 5 GB de saída | compute suspenso (HTTP 402) até o mês seguinte |
| Cloudflare | **não corta: cobra o excedente.** O "spending limit" cobre requisições e CPU de Workers, **não** Durable Objects; se cobre Containers: **não confirmado** ([spend management](https://developers.cloudflare.com/workers/platform/spend-management/)). Ligar alerta por e-mail e olhar o painel na 1ª semana |

**O que mantém acordado sem ninguém usando**

| Causa | Acorda | Defesa |
|---|---|---|
| Aba aberta e visível (computador ligado a noite toda) com SSE | container | fechar após 30 s oculta (TEMPO-REAL); **e** fechar após 2 h sem toque (sugestão: decisão do dono) |
| Celular com a ficha e a tela acesa | container | idem; com a tela apagada o canal fecha |
| Limpeza de sessão a cada minuto | Neon | cron de hora em hora (OPS-A) |
| Hikari `keepalive` e `minimum-idle` | Neon | OPS-B |
| Monitor externo de disponibilidade, `/actuator/health` (consulta o banco) | os dois | não usar monitor |
| Robôs no domínio público | container | 401 no Worker (OPS-D); o que restar em `/oauth2/authorization/*` acorda por 15 min |
| Consulta periódica nas telas (polling) | os dois | não achei nenhuma no front; não criar |

Só o SSE aberto acorda o container, **não** o Neon (o canal não consulta o banco).

## 4. Cópia de segurança diária

O Neon grátis só volta **6 horas** (até 1 GB de histórico) e não agenda snapshot. A cópia tem de sair dele.

Proposta: GitHub Actions diário → `pg_dump` → cifrado → Cloudflare R2.
- Arquivo novo `.github/workflows/backup-neon.yml` (criar exige o ok do dono). Gatilho `schedule` (só roda na branch principal) e `workflow_dispatch`.
- Passos: cliente PostgreSQL **na mesma versão do Neon** (18 é o padrão de projeto novo, [versões](https://neon.com/docs/postgres/postgres-version-support)); `pg_dump -Fc` pelo endereço direto; cifrar com `age` (chave pública no repositório, **privada só com o dono**); enviar ao bucket privado; regra de ciclo de vida apagando após 60 dias; falhar se o arquivo vier vazio.
- Limites: R2 grátis 10 GB-mês e 1 milhão de escritas ([R2](https://developers.cloudflare.com/r2/pricing/)); Actions em repositório privado no plano Free: 2.000 min/mês e 500 MB de artefato ([GitHub](https://docs.github.com/en/billing/concepts/product-billing/github-actions)). Uso: ~60 min/mês. Em repositório público o agendamento é desligado após 60 dias sem atividade.
- Cada cópia acorda o Neon por ~5 min: irrelevante.
- As imagens ficam no Cloudinary e **não** entram na cópia.

Restaurar (ensaiar uma vez antes de usar o sistema de verdade):
1. Baixar o arquivo do R2 e decifrar: `age -d -i chave.txt copia.dump.age > copia.dump`.
2. No Neon, criar um banco **vazio** (ou branch nova).
3. `pg_restore --no-owner --no-acl -d "<url direta do banco vazio>" copia.dump`.
4. Conferir contagem de jogos, fichas e usuários.
5. Trocar o segredo `SPRING_DATASOURCE_URL` e reiniciar o container.

## 5. Passo a passo

Banco novo, sem migração. **Dono** = só o dono pode. **Agente** = com o ok dele para publicar.

### 5.1 Antes (dono)
1. Conta Cloudflare, cartão, plano **Workers Paid**, alerta de gasto.
2. Conta Neon; projeto em **São Paulo**, compute 0,25 CU.
3. Confirmar o domínio (`hydroon.com.br`; ver nota em 5.3) e que o cliente OAuth do Google ainda existe.
4. `! npx wrangler login` no terminal; digitar os segredos com `wrangler secret put` (o agente não lê nem digita).

### 5.2 Código (agente)
OPS-A → B → C → D → E, com a revisão normal. Depois o teste local (R1).

### 5.3 Domínio para a Cloudflare (pode ser feito já; não muda o site)
Estado visto em 24/12 por consulta DNS (servidores atuais `d.sec.dns.br` e `e.sec.dns.br`, do Registro.br):

| Nome | Registro | O que fazer |
|---|---|---|
| `hydroon.com.br` | A `199.36.158.100` (Firebase) | copiar, **só DNS** (nuvem cinza) |
| `hydroon.com.br` | TXT `hosting-site=hydroon-rpg-2bedc` | copiar (sai com o Firebase) |
| `hydroon.com.br` | TXT `google-site-verification=…` | copiar e manter |
| `api.hydroon.com.br` | CNAME `ghs.googlehosted.com` | não copiar (o Cloud Run foi desligado) |
| `hydroon.com.br` | DS (DNSSEC **ligado**) | remover antes da troca |
| MX | nenhum visto | não há e-mail nesse domínio; **o dono confirma** |

Os documentos antigos também citam `hydrooon.com.br` (três "o"); não vi registros nele. O `.firebaserc` aponta para o projeto `ficha-controlador-rpg`, mas o TXT do domínio diz `hydroon-rpg-2bedc`: olhar **os dois** no console do Firebase.

1. (Dono) No painel do Registro.br, anotar todos os registros existentes, inclusive os que a consulta não mostra (DKIM, SPF, subdomínios).
2. (Dono) Desligar o **DNSSEC** no Registro.br (remover o DS) e esperar o DS sumir (`dig DS hydroon.com.br` vazio) e o TTL dele passar.
3. (Dono) Na Cloudflare, adicionar o domínio (Free); **conferir a lista importada** com a anotação (a varredura não acha tudo, [guia](https://developers.cloudflare.com/dns/zone-setups/full-setup/setup/)).
4. (Dono) No Registro.br, trocar os servidores de nome pelos dois que a Cloudflare indicar. Esperar o domínio ficar "Active".
5. (Agente) Conferir `dig NS`, `dig A` e que o site atual responde como antes.
6. (Dono) Depois de ativo, pode religar o DNSSEC pela Cloudflare.

**Certificado:** automático e grátis (Universal SSL), de 15 min a 24 h após a ativação ([SSL](https://developers.cloudflare.com/ssl/edge-certificates/universal-ssl/enable-universal-ssl/)). O Custom Domain do Worker cria o registro e o certificado do nome ([custom domains](https://developers.cloudflare.com/workers/configuration/routing/custom-domains/)). Nada para comprar ou renovar.

### 5.4 Ensaio no endereço provisório (`ficha.<subdominio>.workers.dev`)
1. (Dono) Adicionar a URI provisória no Google.
2. (Agente) `ng build` pela fila, `wrangler deploy` **sem** `routes`, com `FRONTEND_URL`/`BACKEND_URL`/CORS = endereço provisório. Exige Docker ligado ([deploy](https://developers.cloudflare.com/containers/guides/deploy/)).
3. (Dono) Entrar uma vez com o Google. (Agente) Reiniciar o container: o `AdminSeedRunner` só promove quem já existe, na partida.
4. (Agente/QA) Conferir R2 a R6, cópia **e** restauração.

A Cloudflare não recomenda `workers.dev` para produção ([aviso](https://developers.cloudflare.com/workers/configuration/routing/workers-dev/)): usar só no ensaio.

### 5.5 Virar, conferir, desligar
1. (Dono) Adicionar a URI definitiva no Google (antes de virar).
2. (Agente) Trocar as três URLs para `https://hydroon.com.br` e incluir `routes` com `custom_domain`.
3. (Dono/agente) Apagar o registro A do apex na Cloudflare e publicar em seguida (o Custom Domain cria o dele; com registro no nome ele pode recusar). Poucos minutos sem site: aceitável, ninguém usa ainda.
4. (Agente) Conferir: certificado válido, telas, `/jogos` recarregado, login completo no celular e computador, ficha criada, imagem enviada, tempo real entre dois aparelhos, partida depois de 20 min parado. Se quiser `www`, redirecionar para o apex (hoje não existe).
5. Se algo falhar: recolocar o A do Firebase (volta só a tela antiga) e corrigir.
6. **Só depois** (dono): desligar o Firebase Hosting (`firebase hosting:disable` ou console), remover o domínio personalizado nele, apagar o TXT `hosting-site`, remover as URIs antigas e a provisória no Google, e desligar a rota `workers.dev`.

### Volta atrás de uma versão
Publicar de novo o commit anterior: `git checkout <tag> && wrangler deploy` (refaz a imagem). Marcar tag em cada publicação. `wrangler rollback` volta o código do Worker, mas se volta a imagem do container é **não confirmado**, e ele é bloqueado após mudança de classe de Durable Object ([rollbacks](https://developers.cloudflare.com/workers/versions-and-deployments/rollbacks/)). Com `ddl-auto=update` colunas novas ficam no banco; coluna nova obrigatória sem valor padrão quebraria a versão antiga.

## 6. Riscos e o que testar antes

| # | Risco | Como testar | Passa se |
|---|---|---|---|
| R1 | Java não cabe ou parte devagar em container pequeno | local, abaixo | sem OOM; pico < 1,5 GiB |
| R2 | SSE cortado ou segurado pelo Worker/Durable Object (limite de 15 min); canal não fechado quando o celular some | no provisório: dois aparelhos, 45 min; tela apagada; publicar durante o uso | evento em < 3 s; reconecta sozinho; emissores não se acumulam no log |
| R3 | Porta 5432 ou TLS até o Neon; latência container↔São Paulo | no provisório: partir e medir o tempo de 3 telas | conecta com `verify-full`; tela em < 1 s acordado |
| R4 | Partida fria total (container + JVM + Neon) | parar 20 min e abrir no celular | < 60 s, com o aviso na tela |
| R5 | URL de retorno sai com `http` ou host interno | login no provisório | entra |
| R6 | Neon ou container não dormem | 1 h sem uso: painel dos dois | os dois parados |
| R7 | Beta da política `durable_object` mudar | fixar a versão do `wrangler`; reler a documentação antes de publicar | — |
| R8 | Publicação derruba sessão em uso | não publicar em noite de jogo; a sessão no banco mantém o login | — |
| R9 | Mudança de classe em sessão salva invalida logins após publicar | publicar e recarregar logado | no máximo pede login de novo |

**R1, medição local** (Postgres descartável `rpg-qa-postgres`, um database próprio; um processo por vez):
```bash
scripts/qa/um-teste.sh docker build -f Dockerfile.cloudflare --platform linux/amd64 -t ficha:cf .
MAX_SEG=600 scripts/qa/um-teste.sh docker run --rm --platform linux/amd64 \
  --memory=2g --memory-swap=2g --cpus=1 -p 8099:8081 --network <rede-do-qa> \
  -e SPRING_DATASOURCE_URL=... -e DB_USERNAME=... -e DB_PASSWORD=... \
  -e GOOGLE_CLIENT_ID=falso -e GOOGLE_CLIENT_SECRET=falso ficha:cf
```
(valores só do banco descartável). Medir `Started … in X seconds`, `docker stats` parado e durante o uso; repetir com `--memory=1g`. O Mac é arm64: em `linux/amd64` roda **emulado**, então a memória é aproveitável e o **tempo não**. Rodar também sem `--platform` (arm64 nativo) dá um piso de tempo. O número que vale é o da Cloudflare (R4). Este roteiro não foi executado.

## 7. Decisões que faltam do dono
1. Aceita **US$ 5/mês de base (≈ US$ 6,60 previsto)**, já que não há plano grátis para o container?
2. O endereço é `hydroon.com.br` (e não `hydrooon.com.br`)? Há e-mail nele?
3. Fechar o canal de tempo real após 2 h sem toque, mesmo com a tela visível?
4. Cópia: GitHub Actions + R2, com uma chave guardada por ele (criar o workflow exige o ok)?
5. Login: tudo bem pedir de novo ao fechar o navegador?

## 8. Limpeza para aprovar (nada foi apagado nem editado)

Os quatro workflows são só manuais (`workflow_dispatch`): parados não fazem nada.

**Back (`ficha-controlador`)**
- `.github/workflows/deploy-gcp.yml` (Cloud Run) e `deploy.yml` (OCI)
- `infra/gcp/`, `infra/oci/`, revisar `infra/README.md`
- `docs/deploy/DEPLOY-BACKEND.md`, `DEPLOY-GCP-BACKEND.md`, `DEPLOY-OCI.md`
- `Dockerfile.native`, `Dockerfile.jvm-cloudrun`, `docker-compose.prod.yml`
- GraalVM: perfil `native` e `native.maven.plugin.version` no `pom.xml`, `config/NativeConfig.java`, `config/NativeHintsRegistrar.java`, `src/main/resources/META-INF/native-image/` (tirar as classes exige rodar os testes)
- `.dockerignore`: linhas dos Dockerfiles removidos
- **Manter** `Dockerfile` e `compose.yaml` (ambiente local)

**Front**
- `firebase.json`, `.firebaserc` (depois de desligar o Firebase e criar o `_headers`)
- `.github/workflows/deploy-firebase.yml`, `deploy.yml` (OCI)
- `docs/DEPLOY-FIREBASE-DNS.md`, revisar `docs/DEPLOY-FRONTEND.md`
- `nginx.conf` e o estágio `production` do `Dockerfile` (manter o `development`)

**GitHub (dono):** apagar os segredos `GCP_SA_KEY`, `GCP_PROJECT_ID`, `FIREBASE_SERVICE_ACCOUNT` e os do OCI.

**Console do Google (dono).** Ele informa que já desligou; vale conferir o que costuma cobrar mesmo "desligado":
- [ ] Compute Engine: VM `e2-micro`, **discos**, snapshots e **IP estático reservado** (`rpg-db-ip`)
- [ ] Cloud Run `rpg-api`; Artifact Registry (imagens guardadas)
- [ ] Secret Manager (segredos `rpg-*`), Cloud Scheduler, buckets do Cloud Storage
- [ ] Faturamento → relatórios: custo zero nos próximos dias
- [ ] Firebase Hosting (só no passo 5.5.6)
- [ ] Projetos `ficha-controlador-rpg`, `hydroon-rpg*`: descobrir **qual tem o cliente OAuth** e **não apagar esse**. Para garantia total de não cobrança, desvincular a conta de faturamento dele (o login OAuth não depende de faturamento: **não confirmado** em documento; testar o login depois).

## Fontes (lidas em 24/12/2026)
Cloudflare: [preços de Containers](https://developers.cloudflare.com/containers/pricing/) · [limites](https://developers.cloudflare.com/containers/platform-details/limits/) · [ciclo de vida](https://developers.cloudflare.com/containers/platform-details/architecture/) · [políticas](https://developers.cloudflare.com/containers/configuration/scheduling-policy/) · [saída de rede](https://developers.cloudflare.com/containers/platform-details/outbound-traffic/) · [Workers](https://developers.cloudflare.com/workers/platform/pricing/) · [Durable Objects](https://developers.cloudflare.com/durable-objects/platform/pricing/) · [R2](https://developers.cloudflare.com/r2/pricing/)
Neon: [planos](https://neon.com/docs/introduction/plans) · [scale to zero](https://neon.com/docs/introduction/scale-to-zero) · [regiões](https://neon.com/docs/manage/regions)
Os demais links estão junto de cada afirmação.

## Decisões do Orquestrador (24/12)
1. US$ 5 por mês de base: o dono decidiu a migração já sabendo da estimativa de US$ 5 a 7.
2. Domínio hydroon.com.br: é o que hoje aponta para o Firebase; sem MX, logo sem e-mail a preservar. Reconferir no dia da troca.
3. Canal de tempo real fecha após 2 h sem toque e volta sozinho ao tocar na tela.
4. Cópia diária por GitHub Actions para o R2; a chave é criada e guardada pelo dono. Workflow novo só com o ok dele.
5. NÃO pedir login ao fechar o navegador: o jogador usa celular e fecharia o app toda hora. Sessão guardada no banco e cookie de 30 dias. Entra na OPS-A.
6. Limpeza da seção 8: só depois da troca e com o ok do dono.
Ordem: OPS-A depois do BE-9; o resto depois das correções.
