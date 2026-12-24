# PACOTE FE-4 · Detalhe da ficha e level-up
Worktree: a criar pelo Orquestrador (branch fix/fe-ficha). Depende de: FE-3.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): JD/ficha-detail.component.ts, JD/components/{ficha-header,ficha-resumo-tab,ficha-atributos-tab,ficha-aptidoes-tab,ficha-vantagens-tab,level-up-dialog}/*.

Itens: J04, J06 (chamada ao abrir), J26, J28, J30 a J37, J41, J42, J64 (comparar o valor base, como o back), J71 (vantagem), J72, J77, J78. Ligar os outputs estadoAlterado e inventarioAlterado de FE-6 e FE-7.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
FX-13 (comprar vantagem na aba, reusando step-vantagens), FX-19, FX-20, seção 4.8. Depende também do FE-5 e do BE-2.
