# PACOTE FE-7 · Equipamentos, anotações e galeria
Worktree: a criar pelo Orquestrador (branch fix/fe-itens-notas). Depende de: FE-3.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): stores/ficha-equipamentos.store.ts, JD/components/{ficha-equipamentos-tab,ficha-anotacoes-tab,anotacao-card,ficha-galeria-tab,imagem-card}/**, shared/pipes/markdown.pipe.ts.

Itens: J43, J44 (front), J46, J47, J48 (output inventarioAlterado) a J51, J71, J79, J82.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
core/services/api/ficha-item.service.ts entra no pacote: CT-08 (URL que falha publicada).
