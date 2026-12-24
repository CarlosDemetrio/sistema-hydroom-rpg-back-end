# OPS-2 · Andamento (Ops - Cicerone)

## 24/12
- Regra do dono: toda esteira é manual. Nada publica por push nem automaticamente. Avisado ao Estaleiro.
- Cloudflare: conta já tem Workers Paid (informado pelo dono).
- Neon: projeto `ficha-controlador` criado (organização Vetrine, plano grátis), São Paulo, Postgres 18, banco `neondb`, compute fixo em 0,25 CU, dorme após 5 min.
- R2: buckets `ficha-imagens` e `ficha-copias` criados, privados, classe Standard, local automático (leste da América do Norte).

## Pendente
- Feito (ok do dono, repassado pelo Orquestrador): regra `apagar-copias-60-dias` só em `ficha-copias`, sem prefixo, "Delete objects after 60 day(s)", ativa; relida no painel. A regra padrão de envio incompleto segue como estava. O ok não vale para segredos, publicação nem domínio.
- Segredos, primeira publicação (espera o código do Estaleiro), domínio por último.
- Domínio: não mexer no registro.br ainda. DNSSEC precisa ser desligado antes de trocar os servidores de nome.

## Custo
- A conta R2 já passa dos 10 GB grátis (cerca de 820 GB de outros projetos): cada GB do ficha é cobrado (US$ 0,015/GB-mês hoje).

## 24/12 · chave das cópias
- Dono gerou a chave clássica do age em `~/ficha-copia-classica.key` (a privada fica só com ele). A `~/ficha-copia.key` é pós-quântica e não será usada.
- Próximo: variável `BACKUP_AGE_RECIPIENT` (chave pública) no repositório do back.
- 24/12, no GitHub do back: variável `BACKUP_AGE_RECIPIENT`; segredos `BACKUP_DATABASE_URL`, `CLOUDFLARE_ACCOUNT_ID`, `CLOUDFLARE_API_TOKEN` (token `ficha-esteira`, modelo Edit Cloudflare Workers, vale até 24/12/2027).
- Faltam: `FRONT_REPO_TOKEN` e os segredos do Worker (banco, Google, administrador).
- Lembrete no Todoist do dono para refazer o token `ficha-esteira`: 10/12/2027 (vence 24/12/2027).
- Estaleiro tirou o `FRONT_REPO_TOKEN` (front é público). Nada aparece no GitHub até o push (precisa do ok do dono). O token só se prova na primeira publicação.
- Próximo: login do Google para o endereço provisório https://ficha.demetrio7500.workers.dev
- 24/12 15:17, domínio (ok do dono): `hydroon.com.br` cadastrado na Cloudflare (Free); no registro.br os servidores viraram carter.ns.cloudflare.com e nelci.ns.cloudflare.com, sem DNSSEC. Em transição, cerca de 2 h segundo o painel. Antes: d/e.sec.dns.br.
- Registros importados: A do apex para o Firebase (199.36.158.100, com proxy), CNAME `api` para ghs.googlehosted.com, 3 TXT. Nada apagado. Na publicação: trocar o A pelo custom domain do Worker.
- Registro do domínio vence em 06/04/2027.
- 24/12, dono: sem endereço provisório; publicar direto em https://hydroon.com.br.

## Publicação direta em hydroon.com.br (REVISAO-OPS, item 7)

**Só publicar se:** revisão e suíte verdes (aviso do Orquestrador); zona ativa na Cloudflare; DS vazio no registro.br. Push, troca do registro A e publicação: um ok do dono para cada, na hora.

**Registro que muda (valor atual, lido em 24/12 em carter.ns.cloudflare.com)**
| Nome | Tipo | Valor | Proxy no painel |
|---|---|---|---|
| `hydroon.com.br` | A | `199.36.158.100` (Firebase) | ligado (importado assim); no registro.br não havia proxy |

**Não mudam:** `api` CNAME `ghs.googlehosted.com`; TXT `google-site-verification=vgZuDIQ1Ob2Dte_nF0S09FDpRYxt5zzZhMeyqLQGNXA` e `hosting-site=hydroon-rpg-2bedc`; `www` não existe. (A importação contou 3 TXT; conferir o terceiro no painel antes do dia.)

**Voltar ao Firebase se a publicação falhar** (não desligar o Firebase Hosting antes de o novo estar aprovado)
1. Cloudflare > Workers & Pages > `ficha` > Settings > Domains & Routes: remover `hydroon.com.br`.
2. Cloudflare > hydroon.com.br > DNS > Records > Add record: tipo `A`, nome `@`, IPv4 `199.36.158.100`, **DNS only** (nuvem cinza).
3. Não rodar a esteira de novo com `routes` no `wrangler.jsonc` enquanto o problema não for corrigido.
4. Conferir que `https://hydroon.com.br` abre a tela antiga (pode levar alguns minutos). Só a tela volta: o back antigo está desligado.

**Google:** retorno `https://hydroon.com.br/login/oauth2/code/google` já cadastrado no cliente `hydroon-rpg` (visto no console em 24/12). App em modo de teste: só entram os usuários de teste.

**Estado em 24/12:** DS vazio no registro.br; NS ainda `d/e.sec.dns.br` (em transição).
- Token `ficha-esteira` (visto na revisão antes de criar): `Workers Containers Write`, `Workers Scripts Write`, `Workers R2 Storage Write` na conta e `Workers Routes Write` em "All zones in account". Criado antes de a zona entrar; o escopo é "todas as zonas da conta". Só se prova na publicação.
- Segredos do Worker: 6 nomes listados. Retorno do Google para hydroon.com.br: visto no console.
- Depois de publicar: restaurar uma cópia ANTES de o grupo criar fichas para valer.
- Ao publicar: medir a partida real na Cloudflare (container parado) e mandar à Ops - Fagulha (plano em OPS-4.md; os 23 s locais são emulados).
