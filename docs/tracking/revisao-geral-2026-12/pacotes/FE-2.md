# PACOTE FE-2 · Base das telas de configuração e tema
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe2 (branch fix/fe-config-base). Depende de: nada.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

CFG = features/mestre/pages/config/configs. Detalhe, linha e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-MESTRE.md.

Arquivos do pacote e seus specs (não toque em outros): shared/components/base-config/*, shared/components/{page-header,empty-state}/*, src/styles.css.

Itens: FM-01, FM-02, FM-04, FM-05, FM-06 (recarregar e fechar o dialog quando currentGameId mudar), FM-13 e FM-54 (suporte a customCell), FM-15, FM-16, FM-40 (conferir quais tokens --p-* existem de verdade), FM-44 (empty-state aceita pi-x e pi pi-x), FM-48, QA-08 (contraste de secondary e abas no tema escuro; aria-label nos botões de ícone). Rodar também os specs das telas que estendem a base, um por vez.
Em todos os arquivos do pacote: classes Tailwind viram PrimeFlex; sem toast duplicado; textos com acento; excluir mostra a mensagem 409 do back; estado vazio diz o que falta, para que serve e leva até lá; erro de carga oferece Tentar novamente e nunca parece lista vazia.

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
page-header ganha subtitle e [acoes]; empty-state (caminho certo: shared/components/empty-state.component.ts) ganha actionLabel e (action); padrão de dialog com #footer (QA-14).
