# Ops - Muralha · OPS-6 parado (dono: servidor próprio com Coolify)

Branch fix/ops-passe, sem push:
- a0fc203 passe e limite de acordar
- 8a6b530 saúde pública volta a responder (passe 20/20, rotas 10/10, permanencia 11/11, tsc ok)
- 6f7c38b **wip** (itens 2 e 3 do parecer e nota do item 4): **sem verificação**, testes e tipos não rodaram neste estado (parei a rodada).

Não há o que revisar nem integrar para o servidor próprio. Parei a continuação; o passe, o limite de acordar e o "servidor desligado" deixam de existir.

## O que serve fora do Worker (requisitos para o proxy do Coolify)
1. **Rotas para o back:** só `/api/*`, `/oauth2/authorization/*` e `/login/oauth2/*`. `/oauth2/callback` e `/login` são telas do front. Todo o resto é front, com index.html para rota de tela.
2. **Não expor o back inteiro:** `/actuator/*` não passava pelo Worker. No back, `/actuator/health` é público; com o proxy mandando tudo para o back ele ficaria aberto. (Swagger está desligado em prod.)
3. **Arquivo sumido é 404 sem cache**, nunca index.html (.js, .css, /media/, imagens...): `arquivoSumido` em infra/cloudflare/src/rotas.ts.
4. **Cabeçalhos:** `public/_headers` do front é da Cloudflare e o proxy não o lê. Copiar: CSP, X-Frame-Options, nosniff, HSTS, Referrer-Policy, Permissions-Policy; `immutable` de 1 ano só em *.js, *.css e /media/*; index.html sem cache longo.
5. **IP do visitante:** o back limita por IP e usa o primeiro valor de X-Forwarded-For. O proxy precisa sobrescrever o que o aparelho mandar (o Worker fazia isso). Se houver Cloudflare ou outro proxy na frente, o IP real precisa ser repassado, senão todos contam como um. Não conferi o padrão do Coolify.
6. **Variáveis do back:** as mesmas (banco, Google, Cloudinary, APP_ADMIN_SEEDEMAILS), FRONTEND_URL, BACKEND_URL e CORS_ALLOWED_ORIGINS com o endereço público; porta 8081; HTTPS com X-Forwarded-Proto e Host.

## Achado que continua valendo (e pesa mais agora)
O back limita por IP em **10/min em login/oauth2** (cada entrada usa 2) e **100/min** no resto. Dez celulares no mesmo Wi-Fi são barrados. O parecer diz que a Builder BE - Cancela já está com isso.

## Para o FE-53 (Postigo)
Sem servidor desligado, o "Ligando o servidor" e o 429 de "muitas tentativas hoje" não têm mais origem. O 429 que sobra é o do back, de 1 minuto: a mensagem "tente amanhã" estaria errada. `/api/public/health` continua sendo chamada pelo front e precisa responder.

## Robôs no servidor próprio
A proteção daqui era de custo por uso. Em servidor próprio o que resta decidir é limite por IP no proxy (folgado: a mesa conta como um IP; usei 600/min e 60 entradas/min) e, no IPv6, contar por /64.
