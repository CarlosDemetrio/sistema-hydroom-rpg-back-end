# OPS-2 · Andamento (Ops - Cicerone)

## 24/12
- Regra do dono: toda esteira é manual. Nada publica por push nem automaticamente. Avisado ao Estaleiro.
- Cloudflare: conta já tem Workers Paid (informado pelo dono).
- Neon: projeto `ficha-controlador` criado (organização Vetrine, plano grátis), São Paulo, Postgres 18, banco `neondb`, compute fixo em 0,25 CU, dorme após 5 min.
- R2: buckets `ficha-imagens` e `ficha-copias` criados, privados, classe Standard, local automático (leste da América do Norte).

## Pendente
- Regra em `ficha-copias` que apaga cópias após 60 dias: aguarda o "pode" do dono.
- Segredos, primeira publicação (espera o código do Estaleiro), domínio por último.
- Domínio: não mexer no registro.br ainda. DNSSEC precisa ser desligado antes de trocar os servidores de nome.

## Custo
- A conta R2 já passa dos 10 GB grátis (cerca de 820 GB de outros projetos): cada GB do ficha é cobrado (US$ 0,015/GB-mês hoje).
