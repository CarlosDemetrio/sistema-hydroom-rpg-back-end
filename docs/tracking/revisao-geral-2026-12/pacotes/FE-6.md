# PACOTE FE-6 · Sessão e prospecção
Worktree: a criar pelo Orquestrador (branch fix/fe-sessao-jogo). Depende de: FE-3 e BE-1.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): JD/components/{ficha-sessao-tab,prospeccao}/*, core/services/api/prospeccao.api.service.ts.

Itens: J06 (na aba), J38 (output estadoAlterado), J39, J45 (usa GET /fichas/{id}/prospeccao do BE-1).
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
Botões de vida e essência com toque de 44px; membro sem configuração explicado.

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-40 (P0): `catchError(() => EMPTY)` dentro do `switchMap`; hoje um erro de rede mata o polling.
  Teste primeiro: dado um erro na 1ª leitura, quando passam mais 30 s, então há nova leitura.
- MB-41: parar com `document.visibilityState === 'hidden'` e ler na hora ao voltar (`visibilitychange`, sem dependência).
  Teste primeiro: aba oculta por 90 s não faz chamada; ao voltar, faz uma imediata.
- MB-42: o mesmo ciclo relê `getEstadoCombate` quando não há edição pendente.
- MB-43 (P0): vida e essência em coluna, `p-inputnumber` em largura total, "Salvar estado" fixo no rodapé quando houver alteração.
- MB-44 (P0) e MB-45: histórico em cartões no celular; nunca `hidden sm:table-cell` (a classe não existe e a coluna some sempre).

## Achados do QA
Detalhe em ../achados/QA.md. Teste primeiro.
- **QA-63 (P1):** "Resetar (Mestre)" na aba Sessão (`ficha-sessao-tab.component.ts:400`) chama a API direto. Pedir confirmação. Aceite: cancelar não chama `resetarEstado`; confirmar chama uma vez.

## Desenho (Analista - Nanquim)
Dividido em FE-6A (sessão) e FE-6B (prospecção). Este arquivo não se constrói direto; o botão "Salvar estado" fixo (MB-43) foi substituído por salvar sozinho.
Tela: [achados/TELAS-2.md](../achados/TELAS-2.md), partes 1 a 3.
