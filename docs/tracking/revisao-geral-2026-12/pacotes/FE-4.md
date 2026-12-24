# PACOTE FE-4 · Detalhe da ficha e level-up
Worktree: a criar pelo Orquestrador (branch fix/fe-ficha). Depende de: FE-3, FE-5A e FE-5B.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): JD/ficha-detail.component.ts, JD/components/{ficha-header,ficha-resumo-tab,ficha-atributos-tab,ficha-aptidoes-tab,ficha-vantagens-tab,level-up-dialog}/*.

Itens: J04, J06 (chamada ao abrir), J26, J28, J30 a J37, J41, J42, J64 (comparar base + nível + adicionados, como o back; ver CT-42 abaixo), J71 (vantagem), J72, J77, J78. Ligar os outputs estadoAlterado e inventarioAlterado de FE-6 e FE-7.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
FX-13 (comprar vantagem na aba, reusando step-vantagens), FX-19, FX-20, seção 4.8. Depende também do FE-5 e do BE-2.

## Acréscimos do contrato (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/CONTRATO.md)
- **CT-42, teto de atributo no level-up** (`level-up-atributos-step.component.ts`, `podeAdicionar`, `todosNoLimite` e a barra). O back valida `base + nivel`, e o level-up grava os pontos em `nivel`. Comparar com o teto do nível a soma abaixo; raça, vantagem e itens (`outros`, `total`) ficam fora:
  ```ts
  const valor = a.base + a.nivel + (this.pontosAdicionados()[a.atributoAbreviacao] ?? 0);
  ```
  Teste primeiro: teto 10, base 6, nível 3, então aceita 1 ponto e trava o segundo; com `outros` 5, o resultado é o mesmo.
- **CT-46, jogador vendo NPC liberado: só o Resumo** (DP-2, `ficha-detail.component.ts`). Quando a ficha é NPC e quem vê não é o Mestre do jogo, renderizar só a aba Resumo e pedir só `GET /fichas/{id}` e `GET /fichas/{id}/resumo`. Não pedir atributos, vantagens, itens, anotações, galeria, prospecção nem estado de combate. No Resumo, os atributos vêm de `resumo.atributosTotais` (sigla e total, sem ímpeto).
  Teste primeiro: dado NPC e jogador, quando abre, então existe uma aba e só essas duas chamadas; dado NPC e Mestre, então todas as abas.
- **CT-45, quanto falta para o próximo nível** (DP-1, `ficha-resumo-tab.component.ts`, junto do J31). O personagem nasce no nível 1 com 0 XP; o back não muda. O próximo nível é o menor `nivel` maior que o atual, pois a sequência pode ter lacunas. Mostrar "Faltam X XP para o nível N", com `X = proximo.xpNecessaria - resumo.xp`. Na barra, a base é a XP do nível atual; no nível 1, onde todos nascem, é sempre 0, para a barra não recuar ao passar de 1.000 XP:
  ```ts
  const base = resumo.nivel > 1 ? (nivelAtual?.xpNecessaria ?? 0) : 0;
  ```
  Sem níveis configurados: "Este jogo ainda não tem níveis configurados", nunca barra cheia nem "nível máximo".
  Teste primeiro: tabela padrão, nível 1 e 0 XP, então "Faltam 3.000 XP para o nível 2" e barra em 0%; com 1.500 XP, 50%.

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-31 (P0): `<p-tabs [lazy]="true">` e conteúdo de cada `p-tabpanel` em `<ng-template #content>`. Sem o `ng-template`, o filho é criado mesmo com `lazy`.
  Teste primeiro: dada a ficha recém-aberta, então anotações, inventário, galeria, prospecção e sessão não existem no DOM nem pedem dados; ao tocar na aba, passam a existir.
- MB-30 (P0): Sessão primeiro (ficha ativa), com a prospecção dentro dela; Vantagens em 3º.
- MB-32: `@defer` por aba (menos `FichaVantagensTabComponent`, usado em `viewChild`).
- MB-33 a MB-38: tradução de classes (P0), cabeçalho compacto com `p-menu [popup]="true"`, atributos e aptidões em cartões, motivo de botão desabilitado em texto, botões do level-up no `#footer`.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-45 (P1):** cabeçalho da ficha com botão de voltar, etiquetas de nível e status no tamanho do texto, rótulo "NPC" visível (depende do `isNpc` do BE-2), Vida e Essência separadas do número e com barra. "Nenhum atributo distribuído" só quando todos forem zero de fato.
- **QA-66 (P2):** ao duplicar, o aviso diz que a cópia nasce como rascunho. O status não muda.
- **QA-86 (P0):** no diálogo de subir de nível, um atributo por linha (todos alcançáveis), pontos disponíveis visíveis em cada passo, passos numerados 1, 2, 3, limite igual ao `limitadorAtributo` do nível (nunca "/999"), Cancelar e Próximo sempre à vista em 1440 e 390.
- **QA-55 (P1):** um único toast por erro.

## Desenho (Analista - Croqui)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md. Onde ele divergir das seções acima, vale o desenho.
- Parte 3 (subir de nível) inteira, com os aceites de 3.3; diálogo pelo modelo da parte 5.
- Usar `app-distribuidor-pontos`, `app-barra-saldo` (FE-5A) e `step-vantagens` (FE-5B) sem editá-los.
- **Faixa de rascunho** (`JD/ficha-detail.component.ts`, TELAS 4.2): NPC com `status === 'RASCUNHO'` visto pelo Mestre mostra, acima das abas, `p-message severity="warn"` "Rascunho." com o botão "Continuar no assistente", que abre `/mestre/fichas/{id}/edit`. NPC criado completo nasce Ativo (D-T1) e não mostra a faixa.
  Teste primeiro: dado NPC em rascunho e Mestre, então a faixa aparece e o botão navega; dado NPC ativo, então não aparece.
- `step-vantagens`: entradas `fichaId`, `jogoId`, `pontosDisponiveis`; saída `pontosAtualizados` (ver FE-5B).

## Desenho (Analista - Nanquim)
FE-4A → casca (por último), FE-4B, FE-4C. Ordem e donos em TELAS-2 parte 8. FE-4 não se constrói direto: este arquivo guarda as regras comuns e o detalhe dos itens.
Tela: [achados/TELAS-2.md](../achados/TELAS-2.md), partes 1 a 3.
