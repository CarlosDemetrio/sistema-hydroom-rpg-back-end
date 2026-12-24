# Rodada 18 — 2026-04-16 (PM/Scrum Orchestrator — Sessao 22)

> Branch: `main`
> Sessao: 22 (Sprint 4 — pacote UX final + Dashboard + FichaStatus)
> Backend: **+ endpoints de status e delete NPC** (testes pendentes de auditoria)
> Frontend: varias entregas UX consolidadas em multiplos commits

---

## Resumo

Sessao de entrega pesada em frontend, com varios pacotes de UX e correcoes, alem de dois ajustes estruturais no backend (FichaStatus com novos valores + endpoint PUT /fichas/{id}/status + DELETE /fichas/{id} restrito a NPC).

Todas as entregas listadas foram commitadas na sessao.

---

## Entregas Frontend (FE)

### FE-0 — Spec 024 T1 (UX-TIPO-VANTAGEM) — CONCLUIDO
- `tipoVantagem` (VANTAGEM | INSOLITUS) no form de VantagemConfig
- Checkbox "Insolitus" + coluna "Tipo" na tabela
- DTOs (request/response) atualizados para transportar `tipoVantagem`
- Alinha com Spec 024 T1 (PM R17 ja havia registrado a conclusao — R18 consolida com DTOs)

### FE-0.1 — Dashboard Mestre (GAP-DASH-01 consolidado)
- Nova tela `/mestre/dashboard` com `JogoDashboard` (cards de fichas ativas, pendentes, NPCs etc.)
- Rota registrada + link na sidebar
- Consolida a entrega iniciada na R17 (reforca cards com foco operacional do Mestre)

### FE-0.2 — Migracao BaseConfig (itens + raridades)
- `ItensConfigComponent` migrado para `BaseConfigComponent`
- `RaridadesItemConfigComponent` migrado para `BaseConfigComponent`
- Conclui oficialmente a fila UX-BASE-COMP (habilidades, tipos-item, itens, raridades — todas migradas)

### FE-1 — Quick Wins
- Remove botoes **Exportar** / **Importar** do `ConfigLayoutComponent`
- Remove coluna **Data Criacao** do `JogosListComponent`
- Remove `setTimeout` do `JogoFormComponent`
- Exclui `ConfigComponent` (codigo morto)

### FE-2 — Fixes
- **FE-ROUTE-BUG**: corrige rota do botao Editar em `ficha-detail` (`/fichas/:id/editar` -> `/jogador/fichas/:id/edit`)
- **FE-CONSOLE-LOG**: remove `console.log` do `AuthService`
- **UX-PROFILE-NOME**: adiciona edicao de nome em `ProfileComponent` via `PUT /api/v1/usuarios/me`

### FE-3 — Back Buttons (UX-BACK-BUTTON)
- `PageHeaderComponent` com `backRoute` aplicado em **12 telas de config + dashboard**
- Navegacao consistente de volta para telas pai

### FE-4 — NPC
- **NPC-DELETE**: botao de exclusao com `ConfirmDialog` em `NpcsComponent`
- **NPC-BACK**: botao voltar em `NpcsComponent`

### FE-5 — Type Fixes
- `TagSeverity`, `Partial<Record>` no level-up
- `ProgressBar [color]`
- Correcoes de `import`

---

## Entregas Backend (BE)

### BE-1 — FichaStatus — valores novos
- Adicionados: **ATIVA**, **MORTA**, **ABANDONADA**
- `COMPLETA` marcado `@Deprecated` (transicao gradual)
- Alinha com decisao PO INCONS-02 (fichas nao sao deletadas, apenas mudam de status)

### BE-2 — PUT /fichas/{id}/status
- Novo endpoint para o Mestre alterar status da ficha
- Novo DTO `AtualizarStatusFichaRequest`
- Complementa decisao PO INCONS-02

### BE-3 — DELETE /fichas/{id} restrito a NPC
- Endpoint `excluirNpc` restaurado
- Permite delete **apenas** quando `isNpc=true`
- Fichas de jogador continuam nao podendo ser deletadas (somente mudanca de status)

---

## Backlog Sprint 4 — Estado Apos R18

### P1 — TODOS ENTREGUES (confirmado)

- Spec 024 T1 (UX-TIPO-VANTAGEM) — CONCLUIDO (DTOs consolidados R18)
- Spec 024 T2 (UX-NIVEL-MIN-PREREQ) — CONCLUIDO (via Spec 023 FE)

### P2 — Estado apos R18

| ID | Tipo | Descricao | Status |
|----|------|-----------|--------|
| GAP-DASH-01 | FE | Dashboard do Mestre (JogoDashboard) | **CONCLUIDO** (R17 + consolidacao R18) |
| UX-BASE-COMP (raridades) | FE | Migrar para BaseConfigComponent | **CONCLUIDO** (R17 + consolidacao R18) |
| UX-BASE-COMP (itens) | FE | Migrar para BaseConfigComponent | **CONCLUIDO** (R17 + consolidacao R18) |
| UX-PREREQ-EMPTY | FE | Estado vazio aba pre-requisitos | **CONCLUIDO** (via Spec 023 FE) |
| GAP-EXPRT-01 | FE | Interface Export/Import config | **CANCELADO** — botoes removidos (FE-1 QuickWin) |
| AUDIT-BE-FE | Auditoria | Auditar demais endpoints sem tela | [PENDENTE] (baixa prioridade) |

### Extras entregues (fora do backlog formal, mas alinhados)

- Quick Wins (remocao export/import, data criacao, setTimeout, dead code)
- Correcoes de rota e `console.log`
- Edicao de nome em Profile (UX-PROFILE-NOME)
- Back buttons em 12 telas (UX-BACK-BUTTON)
- NPC delete + back
- Type fixes (TagSeverity, ProgressBar, imports)
- Backend: FichaStatus MORTA/ABANDONADA + endpoint PUT /status + DELETE NPC

---

## Atualizacoes de Tracking

| Documento | Mudancas |
|-----------|----------|
| `HANDOFF-SESSAO.md` | Header rev sessao 22 / rodada 18; entregas R18 adicionadas; proxima sessao atualizada |
| `MASTER.md` | rev.22; Sprint 4 fechado; FichaStatus novos valores registrados; GAP-EXPRT-01 cancelado |
| `PM.md` | rev.22; backlog P2 atualizado (GAP-EXPRT-01 cancelado); Sprint 4 tabela com R18 |
| `docs/tracking/rodadas/RODADA-18.md` | Este arquivo (novo) |

---

## Proxima Rodada — Foco Recomendado

Sprint 4 **encerrado na pratica**. Opcoes:

1. **Auditoria de testes backend** — validar que os novos endpoints (PUT /status, DELETE NPC) tem cobertura de testes; se faltar, abrir tarefa dedicada
2. **AUDIT-BE-FE (P2)** — auditar endpoints backend sem tela correspondente; decidir se entram no pos-MVP
3. **Fechamento v0.0.1-RC** — com Sprint 4 concluido, avaliar se o backlog funcional (Specs 005-024) esta pronto para tag de versao
4. **Novo ciclo** — PO prioriza proximos epicos (ex: modo sessao real, XP em lote, galeria multimedia)

---

## Observacoes

- **GAP-EXPRT-01** sai do backlog: FE removeu os botoes (BE nunca teve endpoint). Decisao pragmatica — se voltar no futuro, exige Spec nova com backend.
- Auditar contagem de testes backend apos as mudancas em FichaStatus (novos enums podem quebrar testes de workflow ficha completa — alinhar com BE).
- Rodada 17 havia deixado Spec 024 T1 como CONCLUIDO; a R18 consolida com DTO update, entao a task permanece CONCLUIDO (sem regressao).

---

*Rodada 18 — PM/Scrum Orchestrator — 2026-04-16*
