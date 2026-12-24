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
