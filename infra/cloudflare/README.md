# Hospedagem: Cloudflare + Neon

Um endereço só: o Worker entrega as telas e repassa `/api/*`, `/oauth2/authorization/*` e `/login/oauth2/*` para o container Java. Banco no Neon (PostgreSQL 18, São Paulo).

```bash
npm ci && npm test && npm run tipos      # testes do Worker
FRONT_DIR=<pasta do front já compilado> npm run site && npm run ensaio   # confere sem publicar (precisa do Docker)
```

Publicar: só pela esteira **Publicar na Cloudflare** (botão no GitHub). Nada publica sozinho.

## O que o dono digita (nunca no repositório)

Segredos do Worker, um por vez, com `npx wrangler secret put NOME` nesta pasta:

| Nome | O que é |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<endereço direto, sem -pooler>/neondb?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` |
| `DB_USERNAME`, `DB_PASSWORD` | usuário e senha do Neon |
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | login do Google |
| `APP_ADMIN_SEEDEMAILS` | e-mails que viram administrador |
| `PASSE_SEGREDO` | texto aleatório longo que assina o passe (ver PUBLICAR.md); o container não o recebe |

Trocar um segredo reinicia o servidor no próximo pedido.

**Administrador:** o e-mail configurado em `APP_ADMIN_SEEDEMAILS`, confirmado pelo Google, já entra como administrador no primeiro login. As demais contas ficam aguardando a aprovação dele.

No repositório do back, em *Settings → Secrets and variables → Actions*:

| Tipo | Nome | Para quê |
|---|---|---|
| Segredo | `CLOUDFLARE_API_TOKEN`, `CLOUDFLARE_ACCOUNT_ID` | publicar e guardar a cópia |
| Segredo | `BACKUP_DATABASE_URL` | endereço `postgresql://…` direto do Neon |
| Variável | `BACKUP_AGE_RECIPIENT` | chave **pública** do age (a privada fica só com o dono) |
| Variável | `COPIA_DIARIA` | `true` para a cópia diária, junto com o agendamento em `backup-neon.yml` |

## Endereço

A publicação vai direto para `https://hydroon.com.br` (não há endereço provisório). Antes da primeira:

1. No Cloudflare, o registro `A` antigo de `hydroon.com.br` (Firebase) precisa ser apagado; o *Custom Domain* cria o dele.
2. No Google, a URI de redirecionamento `https://hydroon.com.br/login/oauth2/code/google` precisa existir.

## Restaurar uma cópia

1. Baixar de `ficha-copias/neon/` e decifrar no seu computador: `age -d -i <sua chave> ficha-….dump.age > copia.dump`
2. Criar um banco **vazio** no Neon.
3. `PGURL='<endereço direto do banco vazio>' scripts/backup/restaurar.sh copia.dump`
4. Conferir jogos, fichas e usuários; trocar o segredo `SPRING_DATASOURCE_URL`.
