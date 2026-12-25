# Rosácea · pacotes antigos: o que ainda falta
Só leitura de código (servidor a168b2e7, telas b781a89). Nada rodado, nada commitado. "Existe" = lido no código, não testado na tela.
Pacotes novos em docs/tracking/revisao-geral-2026-12/pacotes/. J = src/main/java/br/com/hydroom/rpg/fichacontrolador, A = src/app.

## Ordem (por valor na mesa)
1. FE-75 dano, cura e essência pelo painel
2. BE-55 requisito conta pontos de nível; bônus com `base`; sigla acentuada
3. BE-56 + FE-76 custo de vantagem total ou por nível
4. BE-57 + FE-77 efeito por fórmula em vantagem (hoje grava e não faz nada)
5. BE-58 + FE-78 dificuldades de NPC (campo vazio em todo jogo)
6. BE-59 + FE-79 atributos de vida, essência e carga escolhidos pelo Mestre
7. FE-80 miúdos
8. FE-81 duplicar jogo

Sequência por arquivo: BE-55 antes do BE-57; BE-56 antes do BE-59; FE-76 antes do FE-79. BE-56/57/58/59 publicam com a tela par.

## Tabela
| Item | Situação | Onde / destino |
|---|---|---|
| BE-6.1 regras do jogo (tela e tabela) | existe | J/model/RegrasJogo.java:22; J/controller/RegrasJogoController.java:25 |
| BE-6.1 papéis de vida, essência, carga | falta | sigla fixa J/service/FichaCalculationService.java:450, CargaService.java:80 → BE-59 |
| BE-6.1 multiplicador de carga | sem sentido | carga vem da fórmula do atributo (BE-23) |
| BE-6.2 custo base | cortado | sem coluna; J/service/FichaVantagemService.java:154 passa 0, mas a tela só mostra `custo_base` em fórmula que já o usa; nenhuma padrão usa |
| BE-6.3 modo de custo | falta | A/core/calculo/calculo-ficha.ts:11 já aceita → BE-56, FE-76 |
| BE-6.4 fórmula em vantagem | falta | FichaCalculationService.java:1012 → BE-57, FE-77 |
| BE-6.5 `base` em bônus | falta | BonusConfiguracaoService.java:111 → BE-55 |
| BE-6.6 quem cria jogo vira Mestre | sem sentido | o admin escolhe o papel ao aprovar (BE-35); UsuarioAdminService.java:94 |
| BE-6.7 diagnóstico e pronto-para-fichas | cortado | jogo nasce pronto; menu já conta e marca o obrigatório (A/features/mestre/pages/config/config-sidebar.component.ts:97); o aviso de papel vai no FE-79 |
| BE-6.8 duplicar/exportar levam regras | existe para o que há | ConfigExportImportService.java:394, 841; campos novos nos BE-56/59 |
| QA-27/29/55 fórmula inválida, texto em português | existe | FormulaEvaluatorService.java:150, 187 |
| Dano em membro configurável | existe | RegrasJogo.java:45; model/enums/ParteDoJogo.java:11 |
| Sigla acentuada | falta | FormulaEvaluatorService.java:138 → BE-55 |
| Requisito de atributo com pontos de nível | falta | FichaVantagemService.java:645 → BE-55 |
| Parcelas dos bônus na ficha | existe | J/service/OrigensCalculo.java (BE-13) |
| Banido perde a sessão e vê o motivo | existe | J/filter/RefreshAuthoritiesFilter.java; SecurityConfig.java:162 |
| nomeMestre em GET /jogos (R16) | cortado | falta em dto/response/JogoResumoResponse; só some o nome num cartão após recarregar |
| BE-8.1 dificuldades padrão | falta | sem provider → BE-58 |
| BE-8.2 excluir atributo usado em dificuldade | falta (bloqueia) | UsoConfiguracaoService.java:92 → BE-58 |
| BE-8.3 NPC sem saldo | existe | FichaService.java:896, 1011 |
| BE-8.4 completar com o padrão | cortado | jogo novo já vem pronto (pergunta 3) |
| QA-71 reordenar 5 listas | cortado | ordem se edita no número |
| FE-15.1 tela Regras | existe em parte | A/app.routes.ts:31; falta custo (FE-76) e papéis (FE-79) |
| FE-15.2/3 painel de avisos, pronto-para-fichas | cortado | idem BE-6.7 |
| FE-15.4 custo base; selo narrativo | custo base cortado; selo falta | FE-77 |
| FE-15.5 home "Criar meu jogo" | sem sentido | idem BE-6.6 |
| FE-15.6 toast de fichas recalculadas | falta | FE-80.5 |
| FE-16 dificuldades de NPC | falta | sem rota; A/features/mestre/pages/npcs/npcs.component.ts:352 → FE-78 |
| FE-17.1 valores sugeridos | existe em parte | ordem em A/shared/components/config-dialogo/config-simples.base.ts:117; resto cortado |
| FE-17.2/3 vários níveis e faixas | cortado | jogo já vem com a tabela |
| FE-17.4 tela de dificuldades | = FE-16 | FE-78 |
| FE-17.5 duplicar jogo | falta a tela | A/core/services/api/jogos-api.service.ts:120 → FE-81 |
| FE-17.6 completar com o padrão | cortado | idem BE-8.4 |
| Salvar e criar outro | existe | config-simples.base.ts:125; classes, raças, vantagens |
| Base única dos diálogos; `nivel` no bônus | existe | shared/components/config-dialogo/; bonus-config.component.ts:262 |
| Toast sem perder o 401 | existe | A/interceptors/error.interceptor.ts:77 |
| Texto técnico em aviso | falta (lido, não reproduzido) | error.interceptor.ts:110 → FE-80.1 |
| Rota órfã criar-npc | existe (saiu) | A/app.routes.ts |
| min-h-3rem sem efeito | falta | FE-80.8 |
| FE-17 sobras: foco no Esc, X do aviso 44 px, cabeçalhos 28 px, erros com 500 em NPCs, admin sem Editar, "0 jogadores", passada geral de padrões | não conferidas; cortadas | miudeza ou já coberta pelo teste na tela |
| FE-25 2ª: toque duplo, R34, R35, rótulo de Categorias, itens desligados | falta | FE-80 |
| FE-25 2ª: ordem em Raridades | existe | raridades-item-config.component.ts:326 |
| FE-25 2ª: aviso de XP fora de ordem (R45) | existe o bastante | niveis-config.component.ts:80 marca na lista |
| FE-25 2ª: Itens e Tipos no modelo comum, rodapé, R48, "Mais opções" 41 px, aviso em Usuários | cortado / não conferido | visual |
| FE-46 painel na Escama, R44 | existe | dashboard-mestre.component.ts:657, 727, 736, 1156 |
| FE-46 dano ou cura no painel | falta | só "XP" em :460 → FE-75 |
| FE-46 aviso ao sair no meio do XP | existe no diálogo | dashboard-mestre.component.ts:1170 |
| FE-47 jogo e participantes, XP e dano | sem sentido | XP já é no painel; dano entra no FE-75 |
| FE-55 ajuda sem parte desligada; vantagem avisa; criação sem aptidões | existe | ajuda.textos.ts:159 (`{aptidao|…}`); vantagens-config.component.ts:1362; ficha-wizard.component.ts:752 |
| FE-55 itens | falta | FE-80.6 |
| FE-59 menu no "Continuar aqui", segundo voltar no Diário | existe | shared/layout/main-layout.component.ts:92; ficha-anotacoes-tab.component.ts:651 |
| FE-59 versão nova empilha histórico | cortado | core/services/versao-nova.service.ts:9; caso raro |
| FE-61 miúdos do celular | existe | integrado (REGISTRO, junção 6); não reconferi no código |

## Perguntas ao dono
1. Vantagem de fórmula fixa com vários níveis (ex.: "4", até 10) hoje cobra só o nível 1; os outros saem de graça. Jogo novo nasce cobrando por nível? Recomendo sim nos jogos novos, total nos que já existem. O BE-56 sai com "total" até você responder; mudar o padrão é uma linha.
2. Dificuldades de NPC nascem com os números sugeridos em PADROES.md (sem fonte no glossário)? Recomendo sim; você revê junto com os outros valores.
3. Há jogo criado antes destas levas que você queira manter? Se sim, vale um "completar com o padrão"; recomendo não fazer e criar o jogo de novo.
