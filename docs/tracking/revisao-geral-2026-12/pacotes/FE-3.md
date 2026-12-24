# PACOTE FE-3 · Serviços e contratos da ficha
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe3 (branch fix/fe-contratos, com node_modules, criada sobre a integração do FE-1, que está na revisão final). Depende de: FE-1.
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

Contrato de dano (PUT /fichas/{id}/vida), decidido: vidaAtual e essenciaAtual opcionais; ausente = não mexe no que está gravado. vidaAtual PRESENTE = valor final, sem desconto por cima. vidaAtual AUSENTE = gravada menos a soma de (danoNovo - danoGravado) dos membros enviados, entre 0 e a vida total. Membro não enviado não muda. A resposta traz os valores finais. estado-combate: cada membro ganha perdido = vida > 0 e danoRecebido >= vida.
No front: ao registrar dano em membro, mandar só esse membro, sem vidaAtual; dano geral manda só vidaAtual; desfazer manda os dois valores anteriores; a tela sempre adota os números da resposta.

Contrato das vantagens: achados/CONTRATO-BE2.md.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `ficha.visibilidade` no título do painel `npc-visibilidade`.

Do FE-1: trocar o isMestre() antigo por ContextService.ehMestreAtivo() em ficha-business.service.ts e features/jogador/services/ficha-management-facade.service.ts (entra neste pacote).

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- `config-loader.service` é o único ponto que carrega as regras do jogo (`carregar(jogoId)`): o FE-20 troca a fonte sem tocar nas telas.
- `previewFicha` aceita `{}` (snapshot do FE-21).

## Revisão 3a do Âncora: decisões e roteiro do QA
Decisão: NPC "visível para todos" só aparece na lista; os números continuam liberados por jogador (GAP-05 e spec 009 T1). Nada muda no back.
Roteiro (390x844, 360x800, 1440; claro e escuro):
a. NPC com 2 jogadores liberados: ligar o global, salvar, reabrir: os 2 continuam marcados. Entrar como um deles: o NPC está na lista e a ficha abre.
b. Ligar e desligar o global sem salvar: a seleção não muda e o Salvar fica desabilitado.
c. Liberar 1, trocar por outro, remover todos; conferir com a conta de cada jogador.
d. Rede lenta: Salvar travado com o motivo. Rede cortada: "Tentar novamente" funciona e nada é gravado.
e. Jogo sem jogador aprovado: explica e leva ao jogo. Jogador que saiu do jogo não impede salvar.
f. Conceder XP: soma, sobe de nível, sem erro 400 e um aviso só.
g. Mestre no jogo A e jogador no B: abrir por link a ficha do B com o A ativo, e o inverso; conferir os botões.
h. Depois do FE-4A: trocar de jogo rápido (A, B, A) e conferir membros e níveis; abrir 6 fichas em um minuto sem 429.
