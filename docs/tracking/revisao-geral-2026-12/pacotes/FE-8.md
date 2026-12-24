# PACOTE FE-8 · Listas do jogador
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe8 (branch fix/fe-listas, com node_modules, criada sobre a integração do FE-1, que está na revisão final). Depende de: FE-1 e BE-1.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): features/jogador/pages/{fichas-list,jogos-disponiveis,habilidades}/*.

Itens: J55 a J57, J59, J58 (lista de GET /jogos/publicos com botão Pedir para entrar).
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
Seção 4.6 e FX-11.

Habilidades: o jogador só consulta; criar, editar e excluir somem para ele (D-F4).

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-10 (P0): cartões em `grid` + `col-12 md:col-6 lg:col-4`, botões `[fluid]="true"`.
- MB-12: botão "Continuar" visível no rascunho, sem depender da etiqueta com tooltip.
- MB-11, 13, 14: status vindo da lista quando houver; busca em `w-full sm:w-auto`; habilidades em cartões.


## Desenho (Analista - Nanquim)
Leia [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir das seções acima, vale o desenho.
- Partes 4.2 (jogos) e 4.3 (lista de fichas), com estados, textos e toques. Habilidades: regras visuais da TELAS parte 0.
- Teste primeiro: "Pedir para entrar" vira "Aguardando o Mestre" sem recarregar; tocar na linha da ficha abre a ficha; rascunho mostra "Continuar".

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `jogador.jogos` (título de Jogos), `habilidades.tela` (título de Habilidades do jogador). Lista de fichas sem "?".

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20: listas releem em `fichas`, `participantes` e `jogo` (pedido aprovado aparece sozinho).

## Roteiro do QA (revisão 3a do Cerne; 390x844, 360x800, 1440; claro e escuro; sem rolagem lateral; toque de 44 px)
a) Usuário sem jogo: Jogos explica os dois blocos; Pedir para entrar vira Aguardando na hora; recarregar mantém.
b) Tocar duas vezes rápido; cancelar (Voltar e Sim); pedir de novo.
c) Mestre recusa: "Pedido recusado" e Pedir de novo. Aprova com a aba aberta e volta o foco: Entrar. Bane: sem botão. Aprovar e então tocar Cancelar no cartão velho.
d) Aprovado sem ficha, com e sem NPC visível: há convite para criar; voltar do navegador de fichas para jogos.
e) Rascunho: Continuar; ficha pronta: tocar a linha, menu Editar; morta e abandonada no fim, sem menu.
f) NPC com e sem acesso: tocar os dois.
g) Trocar de jogo no topo em fichas e habilidades com rede lenta; sem conexão e API com 500: erro com Tentar novamente, não vazio.
h) 10+ jogos abertos e 10+ fichas com nomes de 60 caracteres: busca; o rodapé "Nova ficha" não cobre a última linha.
i) Habilidades: jogador só lê; descrição longa quebra; botão de ajuda abre.
