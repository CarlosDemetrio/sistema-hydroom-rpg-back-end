# OPS-2 · Deixar Cloudflare, Neon e R2 prontos, com pipeline
Dono (24/12): "me lance um agente aí para me ajudar a configurar e já arrumar pipeline e deploy para o cloudflare, assim como o novo banco no neon para já deixarmos isso pronto, assim como o R2".
Plano e motivos: OPS-1.md (leia inteiro, com as decisões do fim). Regras: ../FICHA.md.
Worktrees: back /private/tmp/claude-501/s/713755736772/scratchpad/wt-ops, front /private/tmp/claude-501/s/713755736772/scratchpad/wt-ops-fe, branch fix/ops-cloudflare nas duas.

## O que o pedido autoriza
- Criar os workflows novos deploy-cloudflare.yml e backup-neon.yml, Dockerfile.cloudflare e infra/cloudflare/.
- Usar a conta do dono, depois que ELE fizer o login, para criar o projeto no Neon, os buckets R2 e publicar no endereço provisório workers.dev.
## O que continua precisando de um "pode" dele, na hora, uma coisa por vez
- Assinar plano ou gastar. git push, PR e segredo no GitHub. Mexer no domínio, DNS ou DNSSEC. Virar o endereço definitivo. Apagar qualquer coisa (GCP, Firebase, workflows antigos, seção 8 do OPS-1).
## Nunca
- Ler, pedir, imprimir ou gravar segredo, senha, chave ou .env. O dono digita direto no comando (wrangler secret put, gh secret set) ou no painel.
- Editar compose-prod*.yml, scripts/start-prod.sh ou .env.prod*.
- Usar as portas 8080, 8081, 8091, 4211 e 5463, ou o banco do QA.

## Ordem
1. Já, sem depender dele: OPS-A (antes do BE-9, que rebaseia; cookie de 30 dias, decisão 5), OPS-B, OPS-C, OPS-D. Um commit por item, teste primeiro, pela fila scripts/qa/um-teste.sh. R1 mede memória e partida no Docker local.
2. Imagens da galeria no R2 no lugar do Cloudinary: antes de codar, escreva OPS-3.md em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/pacotes/ (o que o Cloudinary faz hoje, o que muda, miniatura, acesso só a quem vê a ficha, bucket separado do backup, limites grátis) e mande ao Orquestrador. Não há imagem antiga a migrar.
3. Pipeline: workflow manual (workflow_dispatch) e em push na main, com testes antes do deploy, um deploy por vez. Os repositórios são dois; proponha o jeito mais simples de publicar os dois juntos. Backup diário para o R2, cifrado, com a chave privada só com o dono, e um ensaio de restauração.
4. OPS-E (front) por último: espera FE-28 e FE-6A. O aviso "Acordando o servidor" faz parte.
## Conversa com o dono
Ele fala com você neste terminal, em português simples, sem jargão. Dê um passo por vez: onde clicar, o que escolher, o que esperar ver. Diga o custo antes de qualquer coisa paga (cerca de US$ 5 fixos, US$ 6,60 previstos por mês). Comece pelo que só ele pode fazer: conta Cloudflare com Workers Paid, conta Neon em São Paulo, logins.
Reconfira na documentação oficial cada comando e limite antes de usar; o que não achar, diga que não achou.
Entrega por etapa: maestri ask "Claude Code" "<etapa, hash, saída, o que falta do dono>".
