# PACOTE FE-3 · Serviços e contratos da ficha
Worktree: a criar pelo Orquestrador (branch fix/fe-contratos). Depende de: FE-1.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): core/services/api/{fichas-api,ficha-visibilidade.api}.service.ts, core/services/business/ficha-business.service.ts, core/stores/config.store.ts, core/models/{ficha,anotacao}.model.ts, core/models/dtos/ficha.dto.ts, novo core/services/business/config-loader.service.ts, JD/components/npc-visibilidade/*.

Itens: J02, J03, J06 (carregador do ConfigStore), J25 (uso de ehMestreAtivo), J40, campos de J46.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
atualizarStatus em fichas-api.service.ts (CT-22).

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-39: tradução de classes em `npc-visibilidade`; lista e botões em coluna no celular, "Salvar visibilidade" com `[fluid]="true"`.

## Acréscimos do desenho (achados/TELAS.md)
Todos em arquivos que já são deste pacote. Teste primeiro no service.
- `core/models/anotacao.model.ts`: `CriarAnotacaoDto` ganha `visivelParaTodos?: boolean` e `pastaPaiId?: number` (o back já aceita; hoje "Compartilhar" é ignorado na criação).
- `core/models/dtos/ficha.dto.ts`: `NpcCreateDto` ganha `descricao?: string` e `visivelGlobalmente?: boolean` (o back já aceita).
- `core/models/ficha.model.ts`: tipo `FichaPreview` (espelho de `dto/response/FichaPreviewResponse.java`) e `VantagemDisponivel { vantagemConfigId; nivelAtual; nivelMaximo; custoProximoNivel: number | null; podeComprar; motivos: string[] }`.
- `core/services/api/fichas-api.service.ts`: `previewFicha` tipado (`{ atributoBase?: Record<number, number>; aptidaoBase?: Record<number, number> }`, chaves = `FichaAtributo.id` e `FichaAptidao.id`, devolve `FichaPreview`) e `listarVantagensDisponiveis(fichaId)` → `GET /fichas/{id}/vantagens/disponiveis` (BE-2).
