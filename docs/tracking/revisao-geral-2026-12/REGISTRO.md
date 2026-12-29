# Registro da revisão geral

Orquestrador: Claude Code (Maestro). Branch nos dois repositórios: `fix/revisao-geral`. Sem push.

## Ambiente de teste
- Back: `./mvnw -q package -DskipTests && scripts/qa/subir-backend.sh` (8091, Postgres descartável `rpg-qa-postgres` em 5463)
- Google falso: `node scripts/qa/google-falso.mjs` (8099; mestre, jogador, jogador2, admin)
- Front: `node node_modules/@angular/cli/bin/ng.js serve --configuration qa` (4211)
- Papel MESTRE só existe via banco: `update usuarios set role='MESTRE' where email='mestre@qa.local.test'`

## Etapas
| Frente | Agente | Relatório | Estado |
|---|---|---|---|
| Front mestre, shared, PrimeNG | Analista - Prisma (dispensado) | achados/FE-MESTRE.md | entregue: 5 P0, 39 P1, 22 P2 |
| Front jogador, core | Analista - Bússola (dispensado) | achados/FE-JOGADOR.md | entregue: 7 P0, 51 P1, 13 P2 |
| Celular (telas do jogador primeiro) | Analista - Bolso (dispensado) | achados/MOBILE.md | entregue |
| Cobertura: cada achado do QA tem pacote dono | Analista - Trama | achados/COBERTURA.md | em andamento |
| Desenho das telas a refazer (criação de personagem, anotação, subir de nível, NPC) | Analista - Croqui | achados/TELAS.md | entregue: desenho de 4 telas e do modelo de diálogo; FE-5 dividido; decisões D-T1 a D-T3 |
| Desenho: ficha e sessão no celular, listas do jogador, painel e configuração do Mestre | Analista - Nanquim | achados/TELAS-2.md | em andamento |
| Ajuda para Mestre e jogador: desenho, textos e pacote FE-19 | Analista - Guia | achados/AJUDA.md | pronto; dúvidas ao dono: renascimento, glória, sorte, unidade do ímpeto |
| Regras no aparelho e tempo real: desenho, contrato e pacotes | Analista - Pulso | achados/TEMPO-REAL.md | pronto (f39f728) |
| Back | Analista - Granito (dispensado) | achados/BE.md | entregue: 10 P0 (9 reproduzidos), 35 P1, 4 P2 |
| Contrato front x back | Analista - Ponte (dispensado) | achados/CONTRATO.md | entregue: 19 P0, 24 P1, 3 P2 |
| Passeio nas telas | QA - Vigia | achados/QA.md | em andamento |
| Fluxo e UI/UX (prioridade do dono) | Analista - Trilha (dispensado) | achados/FLUXO-UX.md | entregue |
| Padrões de fábrica | Analista - Molde (dispensado) | achados/PADROES.md | entregue |

## Já feito
- Trabalho da Spec 027 que estava sem commit preservado nos dois repositórios.
- node_modules (1118 arquivos) fora do versionamento do back.
- Front voltou a compilar (severity "warning" não existe no PrimeNG 21).
- Proxy de dev não captura mais a rota /login do Angular.

## Construção
| Pacote | Agente | Branch | Estado |
|---|---|---|---|
| CVE (Angular 21.2.28, Boot 4.0.11, PrimeNG fixo em 21.1.1) | Orquestrador | fix/cves | integrado no back (923 testes, 0 falhas); front verde fora as 26 falhas antigas |
| FE-1 sessão, papéis e navegação | Bilro e Fecho; 3a Quilha (Opus) aprovado | fix/fe-sessao-integra | integrado (7fcaaea); 3b feito: passa, com R6, R7, R11 e R12 no FE-19 E, e R9 e R10 no BE-6 |
| P0 menu trava o app no celular (R5 do QA-3B) | Fecho; causa conferida pelo Orquestrador | fix/fe-menu-trava | integrado (a46dcf5); QA repete o R5 |
| FE-19 E achados do QA no FE-1 | Fecho; 3a Revisor - Âncora (Opus) | fix/fe-guia | integrado (2eac8ae; 3a aprovada); 3b na fila do QA; 3b passou |
| FE-19 B e D guia de primeiros passos, sinal ruim, voltar do celular e gavetas | Fecho; 3a Cerne aprovado | fix/fe-guia | integrado (05461a3); 3b passou, com sobras em QA-3B.md (R13 a R16) |
| FE-2 base de configuração e tema | Builder FE - Urdume (dispensado) | fix/fe-config-base | 3a aprovado, integrado (0bc880f); 3b com o Vigia; 3b: 2 ajustes (R1, R2) com o Cinzel no FE-19 |
| FE-4 a FE-8 | a recrutar | ver pacotes | aguardando FE-3 e BE-1 (FE-4 também FE-5A e FE-5B) |
| FE-5B vantagens da criação de personagem | Alvorada; ajustes Corrimão; 3a Cerne | fix/fe-wizard | 3a aprovada, com o FE-5A (6cfd044); integra com o FE-5D |
| FE-4C vantagens e subir de nível na ficha | Timão e Cerne (encerrados); 3a APROVADO | fix/fe-ficha-vantagens | integrado (d3ccfaf), 3b PASSOU; R39 a R41 no FE-4A |
| FE-6A aba Sessão: salva sozinha, dano por membro, barra fixa | Alvorada; 3a Revisor - Âncora (Opus) | fix/fe-sessao-jogo | revisado: 4 graves; desenho novo com ação aplicada no servidor (BE-10), pacotes prontos; ajuste espera o BE-10 |
| BE-10 vida e essência por ação, uma vez só | Builder BE - Faísca; 3a Revisor - Âncora (Opus) | fix/be-acoes-sessao | integrado (091b7b6), 3a Âncora aprovada; 3b com o FE-6A |
| FE-7A mochila | Builder FE - Alvorada; 3a Revisor - Bruma | fix/fe-mochila | integrado (09b5dba; 3a aprovada); 3b na fila do QA |
| FE-7B diário | Builder FE - Pena | fix/fe-diario | em andamento |
| FE-14 painel da sessão do Mestre | Builder FE - Atalaia | fix/fe-painel-mestre | em andamento |
| FE-5C quem é e revisão | Semente; 3a Revisor - Cerne | fix/fe-wizard-identificacao | revisado; ajustes no FE-5D |
| FE-5D montagem da criação de personagem, com barra fixa | Builder FE - Semente; 3a Revisor - Quilate (Opus) | fix/fe-wizard-casca | 3a pediu ajustes (2 altos): achados/REVISAO-FE-5D.md |
| TST testes e lint leves | Builder - Pluma (dispensado) | fix/testes-fe, fix/testes-be | 3a aprovado, integrado nos dois repos; suíte completa só no fim |
| BE-7 campos opcionais e upload grande | Builder BE - Fole | fix/be-campos-opcionais | 3a aprovado, integrado (8c14c56); falta 3b |
| BE-4 fórmulas, dados padrão, imagem, visibilidade | Builder BE - Fole | fix/be-formulas | 3a aprovado, integrado (498160a); falta 3b na tela |
| FE-19 ajuda e primeiros passos (parte central) | Cinzel; 3a Malha, ajustes conferidos | fix/fe-ajuda | integrado (7ead971), com R1 e R2 do QA; FE-19 B espera o FE-1 |
| FE-22 ações fixas no celular (pedido do dono) | Corrimão; 3a Revisor - Bruma | fix/fe-barra-acoes | integrado (6a7c12b; 3a aprovada); 3b passou (falta aparelho real) |
| FE-23 identidade visual: Cereja, decidida pelo Orquestrador (dono pode trocar) | desenho Pigmento (Opus); Builder FE - Encaixe | fix/fe-fundo | primeira leva integrada (b53ed32); faltam itens 4 e 5 |
| FE-24 fundo neutro, fonte dos botões e listas (R26 a R28, dono) | A: Builder FE - Encaixe; B: desenho Pigmento (Opus) pronto, Encaixe constrói depois do FE-23 | fix/fe-fundo | em andamento, prioridade |
| FE-26 um topo só no app, tema e perfil na configuração (dono) | Builder FE - Alvorada | fix/fe-topo-unico | em andamento |
| BE-11 mesma conta em vários aparelhos (dono) | Builder BE - Faísca | fix/be-varios-logins | integrado (d5f450c); falta subir no ambiente quando o dono terminar |
| FE-27 desenho da criação de personagem (dono) | desenho Analista - Pigmento (Opus); Builder FE - Semente | fix/fe-wizard-casca | direção Escama aplicada; os seis passos desenhados e liberados; em construção com a Semente; faltam desenhar "Ainda não", "Minhas" e a ficha |
| FE-28 PrimeNG no padrão dele (decisão do dono) | Builder FE - Encaixe com Analista - Pigmento | fix/fe-fundo | direção Escama aprovada; em construção |
| FE-40 temas à escolha: Escama, Runa e Animus (dono) | Builder FE - Verniz | fix/fe-temas, sobre fix/fe-tema-cores | em construção ([pacote](pacotes/FE-40.md)) |
| BE-12 textos das vantagens, itens e dados padrão; subpasta recriada (dono) | Builder BE - Bornal; 3a Revisor - Candeia | fix/be-textos-padrao (wt-be12) | APROVADO, integrado; suíte geral pendente |
| BE-13 origem de cada número da ficha (dono) | Bornal; 3a Âncora (encerrada) APROVADO | fix/be-origem-bonus | integrado (74b2c62); sugestão: jsonPath das origens no teste de contrato, vai no BE-24A |
| BE-14 kit inicial da classe e da raça com escolha (dono) | Analista - Baú | | pacotes BE-14A, FE-29 e FE-30 aprovados; construir depois do BE-3 bloco 3, BE-10 e BE-12; BE-14A e FE-29 entram juntos. Depois: BE-15 e F4, F10, F11, F5 |
| BE-15 dinheiro do personagem, moedas configuráveis (dono) | Analista - Baú (encerrada) | | pacotes BE-15A, FE-31 e FE-32 prontos; construir depois do kit |
| BE-17 dado de cada vantagem, ajuste do Mestre e Sorte | Analista - Astrolábio | | BE-17A e FE-34 aprovados, a construir depois de BE-13 e BE-10 |
| BE-18 histórico de XP com correção | Analista - Astrolábio | | BE-18A e FE-35 aprovados, a construir depois do BE-17A |
| BE-19 condições temporárias | Analista - Astrolábio | | BE-19A e FE-36 aprovados, a construir por último da fila do cálculo |
| BE-20 aparência (A), desvantagens (C) e títulos (B) (dono) | Analista - Heráldica (dispensada) | | aprovados: BE-20A+FE-33, BE-20C+FE-37, BE-20B+FE-38; cada par publica junto; A antes do BE-14A, C depois do BE-17A, B depois do C |
| BE-16 gastar item, fórmula e dado em item, item próprio com efeito, requisitos ao equipar | Analista - Astrolábio | | BE-16A, FE-41 e FE-42 aprovados, publicar juntos; depois de BE-14A e BE-20 C, antes do BE-18A |
| FE-3 contratos e serviços da ficha | Builder FE - Rebite | fix/fe-contratos (sobre fix/fe-sessao-integra) | integrado (ffc2f3c; 3a Âncora aprovada); 3b na fila do QA; 3b passou, menos R29 (vai no FE-4A) |
| FE-5A base da criação de personagem | Alvorada; 3a Revisor - Cerne | fix/fe-wizard | revisado; ajuste do distribuidor vai no FE-5D; integra junto com 5B, 5C e 5D |
| FE-4B resumo, atributos e aptidões da ficha | Mosaico; 3a Revisor - Cerne | fix/fe-ficha-aba (sobre fix/fe-contratos) | integrado (95c453d); 3b junto com o FE-4A, que liga [ficha] |
| FE-8 fichas, jogos e habilidades do jogador | Vereda; 3a Cerne e Bruma, últimos 3 pontos conferidos pelo Orquestrador | fix/fe-listas | integrado (6ef5fc8); 3b passou, com sobras em QA-3B.md (R13 a R16) |
| FE-13 telas do Mestre: NPC, jogos, prospecções e admin | Mirante; 3a Cerne (NPC) e Sextante aprovadas | fix/fe-mestre | integrado (856a159); 3b: NPC passou, menos R23 (FE-5D) e R24 (FE-4A); bloco 2 passou, menos R25 (FE-17) |
| FE-18 base do celular, login e perfil | Batente; 3a Cerne, ajustes conferidos pelo Orquestrador | fix/fe-mobile-base | integrado (236cb04); 3b passou, com sobras em QA-3B.md (R13 a R16) |
| FE-9 vantagens e Quem pode ter | Sinete; 3a Verso aprovado | fix/fe-vantagens | integrado (7d0441f); 3b na fila do QA; 3b passou, menos 44 px nos cabeçalhos (FE-17) |
| FE-12A atributos, bônus, aptidões, membros e níveis | Builder FE - Prelo | fix/fe-configs-a | 3a Bruma: ajustes no FE-12C |
| FE-12B2 gêneros, índoles, presenças, dados, habilidades e categorias | Builder FE - Trena | fix/fe-configs-b | 3a Bruma: ajustes no FE-12C |
| FE-12C base única das 13 telas simples e ajustes da revisão | Builder FE - Encaixe | fix/fe-configs (junta FE-12A e FE-12B2) | integrado (cba4a79; 3a aprovada); 3b na fila do QA |
| FE-19C ajuda e desenho 7.2/7.3 em classes, raças e itens | Builder FE - Cinzel | fix/fe-ajuda-config | integrado (e22e1ba; 3a aprovada); 3b na fila do QA; 3b passou |
| BE-9A casos de cálculo | Cadinho; 3a Revisor - Prisco | fix/be-casos-calculo (sobre o BE-2) | 3a aprovado (afde69a), 42 casos; integrar junto com o BE-2; integrar junto com o BE-2 |
| BE-9B canal, sessão e pacote de regras | Builder BE - Sineta | fix/be-tempo-real (wt-be9b) | adiantado: o Mestre muda muita coisa na ficha durante a sessão (dono) |
| BE-9C ligar os eventos | Builder BE - Sineta | fix/be-tempo-real | logo depois do B, nos services de hoje; cada pacote novo (BE-6, 8, 14 a 22) acrescenta a própria linha |
| FE-20 canal e regras no aparelho | a definir | a criar | na fila; depois de FE-1, FE-3 e BE-9B |
| FE-21 cálculos na hora | Compasso; 3a Nível aprovado | fix/fe-calculos | integrado (69243e5) |
| Sobras do FE-1: trocar isMestre() por ContextService.ehMestreAtivo() em ficha-management-facade (FE-3), prospeccao (FE-6B), ficha-detail (FE-4A), ficha-wizard (FE-5D) | nos pacotes citados | - | anotado |
| FE-12B editor de fórmulas | Cinzel; 3a Lente aprovado | fix/fe-formulas | integrado (85d0ecf); 3b pendente com o FE-12 |
| FE-10 classes e raças | Lume; 3a Prisco aprovado | fix/fe-config-classes | integrado (7341259); 3b na fila do QA |
| FE-11 itens, tipos e raridades | Vime; 3a Lente aprovado | fix/fe-config-itens | integrado (6705acc); 3b na fila do QA |
| BE-2 pontos, vantagens e vida | Fole; 3a Quartzo (Opus) aprovado | fix/be-pontos | integrado (89e3c47, com BE-9A afde69a); 3b na fila do QA |
| BE-3 blocos 1 e 2, configuração em uso | Esteio e Alicerce; 3a Revisor - Bruma | fix/be-config-em-uso | integrado (c065ab1; 3a aprovada); 3b passou; R31 (ficha morta mostra pontos disponíveis recalculados) aceito como está |
| BE-3 bloco 3 | Builder BE - Alicerce; 3a Revisor - Esquadro (Opus) | fix/be-config-em-uso | entregue (c065ab1..18bec72), em 3a. Decidido: limitador de atributo só barra quando o valor do atributo aumenta |
| BE-1 contrato | Builder BE - Bigorna | fix/be-contrato | integrado (9233f7e), 3a aprovado; 3b com o Vigia |
| BE-5 duplicar e exportar jogo | Builder BE - Tenaz | fix/be-duplicar-jogo | integrado (f79d261), 3a aprovado; sem tela ainda (FE-17) |

## Decisões tomadas com a carta branca do dono (reversíveis)
- D01: jogador novo encontra jogos numa lista pública e pede entrada; o Mestre aprova.
- J07: classes Tailwind viram PrimeFlex, pacote a pacote.
- Excluir configuração em uso por ficha: bloquear com a contagem de fichas (regra já registrada para classe, estendida às demais).
- Campo "Ativo" das configurações sai das telas: o back nunca o gravou.
- Atributos do NPC preenchidos pela dificuldade passam a ser gravados.
- Dado de prospecção aceita de 1 a 100 faces, como o back.
- Teto de atributo do nível vale para base + nível + pontos adicionados, como o back já valida (raça, vantagem e itens ficam fora).
- Configuração alterada: fichas recalculam sozinhas e o Mestre vê quantas mudaram.
- XP para vários personagens de uma vez no painel da sessão.
- Comprar vantagem depois da criação sempre que houver pontos; quem distribui os pontos é o Jogador (em NPC, o Mestre).

## Ordem
BE-1 > BE-2 > BE-3 > BE-6 > BE-8; BE-5 antes do BE-6; BE-4 antes do BE-8. FE-1 e FE-2 > FE-3, FE-9 a FE-13 > FE-5A > FE-5B e FE-5C (paralelo) > FE-5D > FE-4, FE-6 a FE-8, FE-14; FE-15 > FE-17 por último.
Testes: um processo por vez, pela fila scripts/qa/um-teste.sh.
- D-09: "em uso" conta só ficha com valor distribuído, não o registro zerado que toda ficha tem.
- D-10: vida atual acompanha a total enquanto a ficha é rascunho; depois, não.

## Decisões do desenho (24/12)
- D-T1: NPC criado pelo diálogo com os campos completos nasce Ativo (FE-13).
- D-T2: para o jogador, raça e classe só vêm escolhidas se houver uma única opção; gênero, índole e presença vêm com o primeiro; NPC vem todo preenchido (FE-5C).
- D-T3: só o Mestre desfaz compra de vantagem, como hoje. Confirmado em 24/12; a recusa ao concluir manda pedir ao Mestre ou trocar raça ou classe.

## Regras de jogo (dono liberou em 24/12: aplicar o que fizer sentido, configurável e avisado)
- Vida, essência e carga: o Mestre escolhe o atributo; sem escolha, VIG, SAB e FOR como hoje.
- Custo de vantagem: o jogo escolhe entre total ou por nível; padrão total, como hoje. Custo base passa a existir.
- Dano em membro também sai da vida total (dono: "tira a vida total também, o dano por membro é mais para a ficha perder aquele membro"). Dano igual ou maior que a vida do membro = membro perdido. Nas regras do jogo (BE-6) o Mestre pode desligar esse desconto ou o dano por membro inteiro.
- Vantagem pode ser exclusiva de raça, de classe ou de raça + classe (BE-2, FE-9, FE-5B, FE-4C, BE-6).
- Tempo real por SSE; sessão de 12 h; vários aparelhos ao mesmo tempo; limite geral 600/min (achados/TEMPO-REAL.md). Mudança no deploy-gcp.yml espera o dono.
- O CI do front não baixa o back: os casos de cálculo são conferidos na máquina, na suíte final.
- Ajuda: exemplo com número só aparece quando a tela passa o valor do jogo; as telas devem passar (FE-19).
- Arredondamento: 2 casas e depois inteiro, meio para cima; negativo no meio sobe (-2,5 vira -2), igual nos dois lados.
- Vida máxima que sobe não cura: só em rascunho a vida atual acompanha o total (BE-2, FE-21).
- Pergunta ao dono: vantagem ganha de graça (classe, raça ou Mestre) ao subir de nível cobra o custo cheio, porque nada foi pago. Mantido como está até ele responder.
- Importar jogo aceita custo e efeito customizado como vieram da origem (BE-5).
- Em fórmula de custo, nivel vale o mesmo que nivel_vantagem (BE-2).
- Fórmula customizada calcula quando tem fórmula e alvo; sem isso é efeito narrativo, com selo.
- Quem cria um jogo é o Mestre dele.
- Diagnóstico do jogo avisa o que falta ou está incoerente e leva à tela que resolve.
- Habilidades do jogo: só o Mestre edita; o jogador consulta (FE-8).
- Pacotes: BE-6 (depois de BE-3) e FE-15 (por último, seguido só do FE-17).

## Decisões do contrato (24/12)
- DP-1: personagem nasce no nível 1; a tela mostra quanto XP falta para o 2 (FE-4). A tabela padrão não muda.
- DP-2: jogador com NPC liberado vê só o Resumo (FE-4).
- DP-3: em configuração e na descrição da ficha, texto vazio apaga e nulo mantém. Donos: BE-3 (mappers, `Update*Request` e services de configuração), FE-12 (habilidades), FE-5 (descrição da ficha). As demais telas já enviam vazio: FE-9, FE-10 e FE-11 só não podem converter para nulo. Número opcional fica fora.
- DP-4: referência já excluída aparece como "(excluído)" e não derruba a tela (BE-3). Nada é restaurado.
- DP-5: tela de dificuldades de NPC (FE-16).
- DP-6: atributo de vida, essência e carga escolhido pelo Mestre (BE-6).
- Pacotes novos: BE-7 (campo opcional ausente; independente) e FE-16 (depois de FE-1, FE-2, FE-10, FE-13 e BE-3; antes do FE-15, que mexe na mesma rota e no mesmo menu).
- NPC não valida saldo de pontos nem teto de atributo (BE-2). Assim o FE-13 consegue gravar os atributos da dificuldade em NPC de qualquer nível.

## Fila do QA (3b), quando o ambiente for atualizado
- BE-4: em PostgreSQL, salvar visibilidade de NPC mantendo, tirando e devolvendo jogador; editar Intuição; jogo novo com vantagens iniciais de classe; imagem até 10 MB.
- TST: na suíte final, atenção à ordem entre classes (um H2 só) e aos 77 specs sem deps.inline. Se quebrar, reverter 723e9da (back) ou 25f0506 (front). O deploy do front só passa depois do FE-1 (26 falhas antigas).
- BE-7: enviar foto acima de 10 MB mostra o aviso, não erro genérico; adicionar item sem informar quantidade entra com 1.
- BE-1: tela de usuários do admin sem busca (PostgreSQL); jogador pede entrada e é aprovado; excluir jogo e entrar de novo.
- Publicação: a imagem nativa (GraalVM) não foi testada; a importação lê records por reflexão. Usar o modo JVM até alguém testar.
- FE-11 (itens, tipos e raridades), em 390, 360 e 1440, claro e escuro: cartões sem rolagem lateral; cor, Sim/Não e faixas em raridades; criar item com peso 1,5, efeito e requisito, fechar e reabrir sem perder nada; remover pede confirmação; as 3 abas e o rodapé cabem a 360; jogo sem raridade ou tipo leva à tela certa e a máscara do diálogo não fica presa; excluir em uso mostra o motivo. Limpar Durabilidade ainda não funciona: é do BE-3.
- FE-10 (classes e raças), em 390, 360 e 1440, claro e escuro: criar, salvar, fechar e reabrir classe com bônus, aptidão, pontos, vantagem e equipamento, e raça com bônus negativo, classe permitida, pontos e vantagem; toque real nos botões de menos e mais (44 px); 6 abas sem corte a 1440 e roláveis a 360; "Adicionar Equipamento" por cima do diálogo da classe no celular; nome de grupo longo a 360; trocar de jogo com diálogo aberto; jogo vazio leva à tela certa. Excluir classe em uso ainda não bloqueia: é do BE-3.
- FE-19 e ajustes do FE-2, nas 16 telas de configuração e nos cabeçalhos: criar item que cai na página 2 rola até ele; rótulo "Descrição" inteiro no cartão; buscar no celular mostra "Limpe a busca para reordenar"; títulos sem mudança de layout. O "?" só aparece quando as telas passarem a chave (FE-9, FE-12, FE-19C).
- FE-1, PRIORIDADE, em 390, 360 e 1440, claro e escuro: lista a até k no fim de achados/REVISAO-FE-1.md, principalmente a, b, c, e, f. Mais: "Voltar ao jogo" e "Ver jogos" na administração a 360; conta banida e o botão Sair; expirar a sessão com formulário aberto e entrar de novo; em Classes e Raças, trocar de jogo com o diálogo aberto e rede lenta. Voltar do celular após trocar de jogo e sinal caindo: esperar o FE-19 B.
- FE-18, depois do FE-1: roteiro a até g no fim de pacotes/FE-18.md. Conferir também que telas curtas (login, perfil, lista vazia) não ganharam rolagem. A área segura do iPhone só aparece em simulador ou aparelho: se não houver, registrar como não testado.
- FE-9, depois do FE-1 e do FE-18: roteiro no fim de pacotes/FE-9.md (o passo 5 espera o BE-3).
- FE-19 B e D, depois do FE-18: roteiro no fim de pacotes/FE-19.md. O guia cita "Pedir para entrar", que só aparece quando o FE-8 entrar.
- FE-8, depois do FE-18, PRIORIDADE sobre FE-9 e FE-19: roteiro no fim de pacotes/FE-8.md. Olhar bem, a 390: ao pedir para entrar, a tela rola até o cartão em Meus jogos com "Aguardando".
- BE-2, PRIORIDADE assim que o back novo estiver no ar: roteiro em achados/REVISAO-BE-2.md (com o acréscimo do fim).
- FE-3: roteiro no fim de pacotes/FE-3.md, mais: salvar com rede lenta e conferir os campos travados; jogador liberado sem ficha aparece como "sem ficha neste jogo". A tela de NPC nova ainda não entrou.

## Padrões de tela (dono, 24/12)
"Não precisa disso tudo. Precisa de regras claras e padrões definidos." Um documento só: PADROES-UI.md (Pigmento). Sem portão extra e sem nota por tela: builders seguem, 3a e 3b conferem no passo normal. Telas já integradas são ajustadas ao padrão no acabamento (FE-17).

## Decisão do Orquestrador (24/12): vida e essência por ação, aplicada no servidor
Dano, cura e gasto vão como ação com id próprio; o servidor soma, corta em 0..total, aplica uma vez só e devolve o que valeu. Desfazer é pelo id da ação. Resolve duas abas, resposta perdida, Mestre e jogador ao mesmo tempo, e acaba com a pergunta de conflito ao jogador. BE-10 e ajuste do FE-6A.

## O que foi prometido e falta (24/12)
achados/FALTANTES.md (F1 a F17, Analista - Memória). Proposta feita ao dono: Grupo 1 agora (F1, F2, F3, F4, F6, F8, F10, F11); Grupo 2 depois (F5, F7, F9, F12, F15, F16); fora (F13, F14, F17). Esperando a resposta; nada iniciado.

## DECIDIDO pelo dono (24/12): Cloudflare + Neon grátis
"Realmente irei migrar tudo pra cloudflare + neon. Acredito que o limite grátis do neon já atenda esse sistema. Serão poucos usuários." Plano pronto em pacotes/OPS-1.md, com decisões no fim: cerca de US$ 6,60 por mês, estimado, não medido. A troca é depois das correções. Começa do zero: "o sistema vai reiniciar do zero. não tinha nada do gcloud, foi apenas um teste meu". Sem migração de dados nem compatibilidade com banco antigo. No Google só resta a tela no Firebase Hosting (segundo ele); o resto já foi desligado. O domínio que ele já usa terá o DNS apontado para a Cloudflare; o Firebase só sai do ar depois disso. A pergunta sobre mudar o deploy do Google (--timeout, --max-instances) perde o sentido.

## Ideia do dono (24/12): migrar para Cloudflare, aguardando decisão, só depois das correções
- Recomendação: front em Workers static assets, back em Cloudflare Containers (JVM, linux/amd64), Postgres do PlanetScale pago pela fatura da Cloudflare. Não usar D1: é SQLite, acessado por Worker ou HTTP, sem JDBC documentado, e o back é Hibernate com transações.
- A provar antes: conexão do container ao Postgres na 5432 (a doc diz que outras portas saem direto com enableInternet true), tempo de partida da JVM, SSE pelo Worker, latência container x banco.
- Sessão do login hoje fica na memória: dormir ou reiniciar o container derruba todo mundo. Precisa ir para o banco.
- Banco: o dono achou o PlanetScale caro. Recomendado o Neon grátis, aguardando o ok dele (1 GB, dorme e acorda sozinho); comparados Supabase (pausa após 1 semana, sem backup), Aiven (desliga por inatividade, religar à mão), Prisma Postgres (200 mil comandos SQL/mês), Render (expira em 30 dias).
- Fontes: developers.cloudflare.com/containers (pricing, limits, outbound-traffic), /d1, /hyperdrive; planetscale.com/pricing; neon.com/pricing (lidas em 24/12/2026).

- R17 a R19 adiantados na principal (548b538, cópia de 8023885 do BE-3) e no ar no ambiente do QA em 24/12.

AMBIENTE CONGELADO (24/12): o dono está testando no 4211. Sem merge na fix/revisao-geral do front, sem reiniciar o 8091 e sem login do QA até ele avisar que terminou.

IDENTIDADE (24/12): o dono recusou Cereja e Archivo. Organização da tela de Atributos aceita ("um pouco melhor"). Cor e fonte: esperando a escolha dele entre as opções da Pigmento.

FILA (24/12): o dono autorizou os quatro grupos. A ordem está em FILA.md; substitui a "proposta feita ao dono" da seção O que foi prometido e falta.

IDENTIDADE (24/12): Escama (verde de dragão, cobre, Almendra nos títulos, Source Sans 3 no resto). Runa e Animus viram temas à escolha (FE-40). Dono: "gostei bastante dessa direção".

INTEGRAÇÃO EM ESPERA (24/12): enquanto o dono testa no 4211, o que é aprovado no front entra na branch fix/integracao (wt-integ). Quando ele disser "terminei": fix/revisao-geral avança para ela (ff), e o back sobe com jar novo (BE-11).
Dentro: 9978325 listas no body, 491f9cc Meus Jogos.


NÚMEROS DE PACOTE: FE-31 e FE-32 são do dinheiro; FE-33 é a tela de aparência; FE-39 é imprimir. Próximos livres: FE-34 a FE-38 (Astrolábio: 34 a 36; Heráldica: 37 e 38). Antes de gravar, conferir se o arquivo existe.


ORDEM DO CÁLCULO (back): BE-13 > BE-10 > BE-24A > BE-17A > BE-20 C > BE-16A > BE-22A > BE-18A > BE-19A. BE-14A antes do BE-16A.
PERGUNTA AO DONO, não trava: "reinicia no D3 após D10". Adotado: nível 9 rola 1D10 + 1D3. Outra leitura: volta a 1D3 sozinho.


DECISÕES DE REGRA PARA O DONO CONFERIR, não travam: desvantagem devolve 0 pontos por padrão, configurável; condições padrão com números a ajustar; descansar encerra condição de rodadas; primeiro título recebido já aparece junto do nome.

FE-28 EM DUAS ENTREGAS (24/12, dono cobrou ver o visual): 1) tema Escama, fontes e raiz de 16 px; 2) limpeza e peças comuns.
PERGUNTA AO DONO, em aberto: Habilidades. Dono: "não entendi essa habilidades perdida aqui". Recomendado: sair do menu do jogador e entrar na ficha e na Sessão, com dano e custo de essência; o jogador cria as próprias. Nada muda até a resposta.

DESENHO DA FICHA NA ESCAMA (24/12): pronto e confirmado; notas no fim do FE-4A. BE-22 habilidades do personagem: em planejamento, construção espera o "pode" do dono.
DONO RESPONDEU (24/12): carga passa a 8 kg por ponto de Força, configurável (BE-23); habilidades aprovadas (BE-22).

DESCONGELADO (24/12): dono disse "pode terminar tudo e depois eu testo". Integração volta à fix/revisao-geral (front em 62cf9a4); wt-integ sai. QA liberado.
HABILIDADES: lido como aprovado no "pode terminar tudo"; BE-22 vai para a fila depois do BE-16A.
| OPS-2 Cloudflare, Neon, R2 e pipeline (dono) | Ops - Estaleiro | fix/ops-cloudflare (back e front) | iniciado; conta, cartão, segredos e domínio são do dono |
| BE-23 carga de 8 kg por ponto, pela fórmula do atributo (dono) | Builder BE - Bornal; 3a Revisor - Candeia | fix/be-textos-padrao (wt-be12) | APROVADO, integrado; suíte geral pendente; a ajuda do campo de fórmula vai no FE-17 |
| FE-26 topo único | Alvorada; 3a Lanterna APROVADO | fix/fe-topo-unico | integrado (c8d482d), 3b passou; botão de tema sem nome vai com o FE-28: Esc e foco da gaveta, flash ao escolher jogo de Jogador |
| BE-22 habilidades do personagem (dono) | Analista - Grimório | | BE-22A e FE-43 aprovados, publicar juntos |
| BE-21 mural do grupo e FE-39 imprimir | Analista - Grimório (dispensado) | | aprovados: BE-21A+FE-44 publicam juntos (independe da fila do cálculo); FE-39 por último |
| BE-24 partes do jogo que se ligam e desligam (dono) | Analista - Chaveiro (dispensado) | | aprovados BE-24A e FE-45, publicar juntos; BE-24A logo depois de BE-10 e BE-13; FE-45 depois de FE-4A, FE-6A e FE-27 |

BE-9B/9C e FE-20, ao ligar o tempo real: incluir o evento jogo/mural (BE-21A).
| FE-14 painel do Mestre | Atalaia (encerrada); 3a Lanterna APROVADO | fix/fe-painel-mestre | integrado (896dcdd), 3b PASSOU; R44 no FE-46, R45 na segunda passada do FE-25; dano ou cura e aviso de saída no meio do XP no FE-46 |
| FE-46 painel do Mestre no desenho da Escama | a definir | | depois de FE-28 e FE-14 integrados; ../achados/temas/LEIA.md, "Painel do Mestre"; R44: com resposta perdida dizer "Não deu para confirmar", reler o XP e só então dizer se foi; nunca Erro junto de Sucesso |
| OPS-A a OPS-D sessão no banco, Neon, imagem, Worker, esteiras, banido fora na hora | Ops - Estaleiro; 3a Revisor - Aldrava (Opus) | fix/ops-cloudflare | na main dos dois repos (back 3133899, front 76a1173) por ordem do dono em 24/12; esteiras aparecem no GitHub, só na mão; ajustes 66d49aa 293d6a7 81b55a7 fdd3ba9 613abb1 APROVADOS pela Aldrava; front na main 76d0312 com o endereço certo; publicar espera domínio ativo, segredos e suítes verdes |
| OPS-3 imagens no R2, sem Cloudinary (dono) | Builder BE - Moldura (parte A); parte C na fila, logo depois | fix/be-imagens-r2 | em construção, direto pelo servidor próprio ([pacote](pacotes/OPS-3.md)); chaves do balde: dono, no Coolify |
| OPS-2 contas, Neon (PG 18), R2, domínio | Ops - Cicerone, com o dono | | domínio na Cloudflare, em transição (conferir DS vazio no fim); GitHub com 3 segredos e 1 variável; faltam login Google, segredos do Worker, ok de push e a publicação. DONO: publicação e cópia SEMPRE na mão |
| FE-47 jogo e participantes, dano ou cura e XP no desenho da Escama | a definir | | depois de FE-28, FE-14 e FE-24; ../achados/temas/LEIA.md. "Sobe para o nível N" sai da tabela de níveis do jogo, que a tela já pode ler. Banir não mexe na ficha (JogoParticipanteService.banir) |
| FE-6A Sessão na tela | Cadência; 3a Quilate (encerrado) APROVADO | fix/fe-sessao-jogo | integrado (76a1173) com o back 13dc6b5; 3b PASSOU (sem rede, resposta perdida, 500, sessão expirada, duas abas); R36 no BE-25, R37 e R38 no FE-4A; não testado: NPC visto por jogador, item que dá vida, iPhone |
| BE-10B restauracaoId | Builder BE - Bornal; diff lido pelo Orquestrador | fix/be-restaurado-em | integrado (309179c) |
| FE-7B Diário | Pena (encerrada); 3a Lanterna APROVADO | fix/fe-diario | integrado (f6e56a4), 3b PASSOU; R42 e R43 no FE-49; teclado aberto só em aparelho real |
| FE-28 entrega 1, tema Escama | Builder FE - Encaixe; 3a Revisor - Lanterna, depois de integrar | fix/fe-fundo | integrado (7bfb9eb), 3a Lanterna APROVADO; falta 3b |
| FE-28 entrega 2 | etapa a: Encaixe; b a d: Builder FE - Talha; 3a Revisor - Peneira, depois do FE-25 | fix/fe-fundo | etapa a (9079bd9, b513af1, 1834267) integrada para o dono ver; faltam traço de título, medidor, dez estados, créditos, faixa em Minhas fichas |
| FE-6B prospecção na Sessão | Builder FE - Cadência | fix/fe-prospeccao (wt-fe6b) | em construção; leva junto a sobra de buscar() da fila da Sessão |
| FE-4A ficha nova: cinco abas, barra embaixo, cabeçalho compacto | Builder FE - Cumeeira | fix/fe-ficha-casca (wt-fe4a) | em construção; peças da Escama com o Encaixe; liga a prospecção quando o FE-6B entrar |
| BE-24A partes do jogo que se ligam e desligam | Builder BE - Comporta | fix/be-partes (wt-be24a) | em construção |
| FE-6B prospecção (entrega) | Cadência; 3a Lanterna (encerrada) APROVADO com condição | fix/fe-prospeccao | a Cumeeira traz por merge no FE-4A e passa [isMestre] pelo jogo DA FICHA; conferir na 3b |
| Suíte do back verde | Ops - Estaleiro | fix/testes-banco | 1211 testes, 0 falhas, 2 pulados (d3b728a, aa1bda7); era o teste de concorrência gravando no H2 comum |
| Suíte do front verde | Builder FE - Rastelo | fix/fe-suite | VERDE em 76a1173: 2675 ok, 0 falha de código, 2 todo (assistente e passo de vantagens, cobertos pelo FE-27), 89 s. A esteira pulava os 42 casos de cálculo em silêncio: CASOS_CALCULO no yml, com o Estaleiro |
| OPS-E front: aviso de servidor acordando e _headers | Builder FE - Rastelo | fix/ops-cloudflare do front (wt-ops-fe) | depois do commit do endereço da API |
| FE-5C/FE-27 criação: casca, voltar um passo e saída com aviso | Builder FE - Cadarço; Revisor - Ampulheta | 08f915f | APROVADO ([parecer](achados/REVISAO-FE-27-CASCA-2.md)) e integrado (a608f4b: build ok, suíte 2780 ok); 3b PASSOU ([relato](achados/QA-FE-27.md)); rascunho no aparelho e voltar depois de concluir com a Cadarço |
| FE-27 passos da criação na Escama, NPC, bônus ao vivo e vantagens por categoria | Vitral (encerrada): Atributos entregue (13b8c03), aguarda 3a; Vantagens e demais com Builder FE - Cadarço | fix/fe-wizard-passos (wt-fe27) | em construção |
| OPS-4 primeiro acesso quase instantâneo (dono) | A: Rastelo com a OPS-E; B a D: Ops - Fagulha | fix/ops-partida (wt-partida) | em andamento; não trava a publicação; [pacote](pacotes/OPS-4.md) |
| FE-25 listas da configuração e Minhas fichas (entrega) | Corrimão; 3a Revisor - Peneira | fix/fe-padrao-config | entregue (d9e6aaa, 2cf4724, 386eb8a, 4b8fae3), ajustes entregues (4d2af1c, 568ab21, f67cfee); Corrimão encerrado; 3a APROVADO, integrado (cfab317), build verde, 3b PASSOU; sobras baixas na segunda passada, depois do tema das cores |
| BE-25 quem saiu do jogo não mexe mais na ficha (QA, GRAVE) | Builder BE - Cancela | fix/be-acesso-ficha (wt-be25) | em construção; [pacote](pacotes/BE-25.md) |
| FE-48 instalar no celular (webapp), pedido do dono | Builder FE - Rastelo, depois do OPS-E | a criar | na fila; [pacote](pacotes/FE-48.md); prova final só no site publicado, em Android e iPhone reais |
| FE-49 diário: quem lê a anotação do Mestre (R42, R43 do QA) | Builder FE - Paliçada | fix/fe-diario-topo (wt-fe-diario, sobre 29e0fef) | 1775ac3 APROVADO, suíte 3762 ok, integrado em 4b76911, 3b ok (QA-P5) ([entrega](pacotes/FE-49-56-66-ENTREGA.md)); [pacote](pacotes/FE-49.md) |
| FE-28 etapa a, faixa verde nas telas | Encaixe e Talha | fix/fe-fundo, fix/fe-menu-sobre | integrado (12cf03d, b20fa71), suíte verde, na main b20fa71; 3a feita: média do topo fixo no FE-4A, baixas na etapa b e na criação; 3b rápida feita (R46 e R47 no FE-51) |
| BE-3 bloco 3, ajustes da 3a | Builder BE - Estribo; 3a Revisor - Esquadro | a mesma do bloco 3 (wt-be3) | em construção; [pacote](pacotes/BE-3-AJUSTES.md) |
| BE-26 conta só entra com aprovação do admin (pedido do dono; não segura a publicação) | Builder BE - Porteiro; 3a Revisor - Aldrava | fix/be-aprovacao (wt-be26) | em construção; [pacote](pacotes/BE-26.md) |
| FE-50 tela de espera e aprovação no admin | Builder FE - Postigo | fix/fe-aprovacao (wt-fe50) | em construção; [pacote](pacotes/BE-26.md) |
| OPS-E e OPS-4 A, aviso Acordando e _headers (entrega) | Builder FE - Rastelo; 3a Revisor - Peneira | fix/ops-cloudflare 09637bd, 9ef1668 | 3a AJUSTES: ALTA é o 404 do Worker (segura a publicação), 2 baixas com o Rastelo; repetir gravação em 503 fica (o Worker só dá 503 sem ter entregue); junto: 404 para arquivo inexistente no Worker (Estaleiro) e HSTS; aviso e _headers ainda não vistos em navegador |
| FE-51 cores das etiquetas e contraste (pedido do dono) | Revisor - Aquarela (Opus), aplica Builder FE - Talha | na fix/fe-fundo | revisão pronta e aprovada ([CORES](achados/CORES.md)), aplicação com Talha, Arremate e Rastelo; [pacote](pacotes/FE-51.md); absorve R46 e R47 |
| OPS-5 servidor não dorme no meio do jogo (pedido do dono, antes de publicar) | Ops - Estaleiro; 3a Revisor - Aldrava | a criar | na fila, depois do build que não encerra; [pacote](pacotes/OPS-5.md) |
| BE-27 segredo do Google fora da sessão gravada; vantagem sem tipo dá 409 | Ops - Fagulha, depois do teste nativo; 3a Aldrava | a criar | na fila; [pacote](pacotes/BE-27.md) |

**Canal de entrega (24/12):** agentes não usam mais `maestri ask "Claude Code"`; gravam arquivo em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/`. Motivo: as mensagens cortavam o que o dono digitava.
| FE-4A parte 1, ficha nova: abas, cabeçalho, barra (entrega) | Cumeeira (encerrada); 3a Revisor - Candeia | fix/fe-ficha-casca 2dd8bf7, ce05309, com FE-6B por merge | em 3a; não conferido: jogador vendo NPC liberado; parte 2 com outro builder depois da 3a |
| FE-4A ficha nova, ajustes da 3a, com FE-6B | Builder FE - Arremate; 3a Candeia APROVADO | fix/fe-ficha-casca (7d1b507) | integrado (6b79a9f), fora da primeira publicação ([parecer](achados/REVISAO-FE-4A-AJUSTES.md)); build e suíte verdes (2727); 3b pendente (3b: tema claro, item 5 na tela, prospecção); parte 2 em seguida |
| OPS-6 robô não gasta o servidor (medo do dono) | novo Ops, depois da entrega do Estaleiro (mesmos arquivos); 3a Aldrava | a criar | parte de conta FEITA (regras em local/), falta o valor do aviso de cobrança; código na fila, logo após a primeira publicação; [pacote](pacotes/OPS-6.md) |
| Build que encerra (31ac847) e 404 de arquivo inexistente (a23aa38) | Ops - Estaleiro; 3a Revisor - Aldrava | fix/esteira-front | APROVADO e integrado (ef50a1d, 3f6e1af; [parecer](achados/REVISAO-ESTEIRA-FRONT.md)); exige o _headers da fix/ops-cloudflare no front; OPS-5 vem na mesma branch |

**Repositório público:** estado de contas, domínio e regras de bloqueio ficam em `local/`, fora do git.
| OPS-E front integrado: Acordando o servidor (tarja), _headers, HSTS, ícones da entrada | Builder FE - Rastelo; 3a Peneira, tarja conferida pelo Orquestrador no diff e no print | fix/ops-cloudflare | integrado (ff56170); suíte e build em andamento. Sobra: a rodinha da tarja sai azul (padrão do componente), vai com o tema das cores |
| BE-27 segredo e pedido sem login fora da sessão; vantagem sem tipo | Ops - Fagulha; 3a Revisor - Aldrava | fix/be-sessao-enxuta (1046347) | APROVADO e integrado, fora da primeira publicação ([parecer](achados/REVISAO-BE-27.md)) |
| OPS-5 servidor ligado 3 h depois do uso de jogo | Ops - Estaleiro; 3a Revisor - Aldrava | fix/esteira-front (d129fa0, 7414706) | APROVADO e integrado ([parecer](achados/REVISAO-OPS-5.md)); prova real no ar, itens 1b, 4b e 6 do PUBLICAR.md |
| BE-9 parte B, canal de tempo real e pacote de regras (entrega) | Builder BE - Sineta | fix/be-tempo-real (3f2a3b4, 2cab7ab, e27fd0c, c5fba8b, e0dfa7c) | entregue ([entrega](pacotes/BE-9B-ENTREGA.md)); 3a em Opus depois da publicação; parte C em construção. O canal é /api/v1/eventos: incluir nos caminhos de jogo do Worker (OPS-5) quando entrar |
| BE-28 Jogador não muda o próprio XP; Insólitus | | | na fila, depois do BE-3 e do BE-25; [pacote](pacotes/BE-28.md) |
| BE-3 bloco 3, ajustes: configuração com fichas em uso | Builder BE - Estribo (encerrado); 3a Revisor - Esquadro APROVADO | fix/be-config-em-uso (be4fc7a) | integrado, fora da primeira publicação; suíte geral verde; 3b pendente ([parecer](achados/REVISAO-BE-3-B3.md)) |
| Primeira publicação | Orquestrador; Ops - Balsa | back main b40161d, front main ca84c36 | SINAL DADO; suítes verdes (back 1218, front 2745); NO AR desde 18:32 (execução 51669981347, back 791efbe, front ca84c36): tela e início do login conferidos; login de verdade com o dono; conferências e cópia com o Balsa |
| BE-24A partes do jogo ligadas e desligadas (entrega) | Comporta (encerrado); 3a Garoa APROVADO | fix/be-partes (88d3904) | integrado (d205d6c) ([parecer](achados/REVISAO-BE-24A.md)); suíte geral em andamento; publicar só com a ficha nova |
| FE-45 tela das partes do jogo | Builder FE - Alavanca | fix/fe-partes | em construção, menos a criação de personagem |
| BE-26 aprovação de contas, servidor (entrega) | Porteiro (encerrado); 3a Aldrava APROVADO | fix/be-aprovacao (6fb0d18) | integrado (bcb9dab), fora da primeira publicação ([parecer](achados/REVISAO-BE-26.md)); suíte geral verde; prova em PostgreSQL real e 3b pendentes; só publicar com a FE-50 (9dbb63f) e o banco recriado |
| FE-51 tema das cores e contraste, primeira parte (entrega) | Talha e Aquarela (encerradas) | fix/fe-tema-cores (3dec33c); script chore/qa-contraste a440b2d | cor APROVADA na tela (A1, A3 a A5, A7 a A9; 56 para 25 reprovados); 3a Bitola APROVADO e integrado; medir no 4211. Resto do tema (M1 a M5, M7, M9, M10, B1, B3, B4): builder novo |
| Fundo e estados de tela, etapa b (rascunho) | Talha | fix/fe-fundo (2215539) | rascunho, não integrar: testes de npcs e prospeccao-pendentes falhavam |
AO RENOVAR A COTA (~18:25 de 24/12): 1) Vigia: 3b da ficha nova no 4211 (tema claro, "Ajustar pontos", prospecção, 390 px). 2) Revisor novo: 3a do tema 3dec33c e fim da 3a do BE-24A (parecer parcial). 3) Builder FE novo: resto do tema (passagem em achados/CORES.md) e depois etapa b (2215539).
| FE-48 instalar no celular (entrega) | Rastelo (encerrado) | fix/fe-instalar (fafcf0f) | entregue ([entrega](pacotes/FE-48-ENTREGA.md)), prints vistos e aceitos; junta sem conflito; falta 3a com revisor novo e prova em aparelho real |
| FE-52 versão nova com o site aberto, dois "Voltar" e M6 | builder novo | - | na fila ([pacote](pacotes/FE-52.md)) |
Em 24/12 18:15: Revisor - Bitola (3a do tema, FE-50, FE-48), Revisor - Garoa (fim da 3a do BE-24A), Builder FE - Verniz (resto do tema), QA - Vigia (3b da ficha nova). Aldrava encerrada.
| OPS-4 nativa | Ops - Fagulha; 3a Revisor - Rosca | fix/ops-partida-4 (0400790) | rodada 5: NATIVA 7 DE 7 (1,13 s x 10,96 s; 133 x 375 MiB) ([resultado](pacotes/OPS-4-RODADA-5-RESULTADO.md)); 3a AJUSTES, só na fumaça e nos testes ([parecer](achados/REVISAO-OPS-4.md)); falta prova de TLS (banco, Google), 3a e integrar |
| OPS-7 publicar com a imagem nativa | Ops - Fagulha; 3a Rosca APROVADO para o merge ([parecer](achados/REVISAO-OPS-7.md)) | fix/ops-nativa (3f96f09) | entregue ([entrega](pacotes/OPS-7-ENTREGA.md)); não publicar sem TLS provado e fumaça com 512 MiB (Fagulha) |
| FE-4A parte 2 da ficha (entrega) | Arremate (encerrado); 3a Revisor - Cisma | fix/fe-ficha-casca (f5d53a3, b664eec, 8684700, bf9fea4) | em 3a ([entrega](pacotes/FE-4A-PARTE-2-ENTREGA.md)) |
| OPS-6 robô não gasta o servidor, código | Ops - Muralha | fix/ops-passe | em construção |
REGRA DO DONO (24/12 18:26): nada de teste nem lint na GitHub Actions, minutos contados. deploy-cloudflare.yml só monta e publica (main 791efbe); suíte completa na máquina antes de publicar. 51668769815 falhou num teste de tempo fixo e a 2a tentativa foi cancelada; publicação em curso: 51669981347.
| BE-25 quem saiu do jogo não lê nem grava (entrega) | Cancela; 3a Revisor - Tramela | fix/be-acesso-ficha (fd64ee5, 8f83e66) | em 3a ([entrega](pacotes/BE-25-ENTREGA.md)) |
| FE-4A 3b da ficha nova | QA - Vigia | 4211 | NÃO PASSA: 2 altas (sanfona fechada ocupa 1.900 px; Diário perde texto ao voltar) ([relato](achados/QA-FE-4A.md)); correção Builder FE - Bainha |
| OPS-6 robô não gasta o servidor (entrega) | Ops - Muralha; 3a Revisor - Rosca, depois da nativa | fix/ops-passe (a0fc203) | entregue ([entrega](pacotes/OPS-6-ENTREGA.md)); o dono cadastra PASSE_SEGREDO na publicação dela |
| BE-29 limite por IP do servidor barra mesa no mesmo Wi-Fi (10 entradas e 100 pedidos por minuto) | Builder BE - Cancela, depois do BE-25 | - | na fila; folgar os dois, antes da primeira mesa |
SITE NO AR (24/12 18:38): administrador do dono ajustado no banco, com ok dele. Cópia do banco FALHOU (51671129000): segredo BACKUP_DATABASE_URL gravado com texto errado; dono regrava com a conexão direta do Neon. Partida a frio ainda não medida.
| FE-50 tela da aprovação de contas (3a) | Builder FE - Postigo; Revisor - Bitola | fix/fe-aprovacao (4364c21) | APROVADO ([parecer](achados/REVISAO-FE-50-2.md)); integrado (48d5383, suíte 2818 ok); 3b PASSOU ([relato](achados/QA-FE-50.md)); dono decide quem pode ser Mestre; aviso da tela de Usuários cortado a 390 px entra na FE-25 |
| FE-4A parte 2 (3a) | Builder FE - Bainha; Revisor - Cisma | fix/fe-ficha-casca (bf9fea4) | AJUSTAR, 4 itens ([parecer](achados/REVISAO-FE-4A-PARTE-2.md)) |
| FE-53 aviso "ligando o servidor" ao entrar | front Postigo, depois da FE-50; Worker Ops - Muralha | - | em construção ([pacote](pacotes/FE-53.md)); **trava a integração do OPS-6**, que fechava a rota usada pela entrada |
| BE-25 quem saiu do jogo perde a ficha (3a) | Cancela; Revisor - Tramela (encerrada) | fix/be-acesso-ficha (8f83e66) | APROVADO ([parecer](achados/REVISAO-BE-25.md)) e integrado; suíte 1286, 0 falhas (cfcc31f) |
| OPS-6 (3a) | Muralha; Revisor - Rosca | fix/ops-passe (a0fc203) | NÃO INTEGRAR ([parecer](achados/REVISAO-OPS-6.md)): itens 1 a 3 em correção, junto com FE-53; item 4 aceito (teto de cerca de US$ 13 no mês, com aviso de cobrança) |
| FE-48 instalar no celular e FE-52 versão nova com o site aberto | Builder FE - Soleira; 3a Revisor - Ampulheta | fix/fe-instalar (6a591fd) | 3a 2 AJUSTES: recarga apaga formulário e derruba o app sem sinal ([parecer](achados/REVISAO-FE-52.md)); APROVADO ([parecer 2](achados/REVISAO-FE-52-2.md)); dois retoques de uma linha e integra, em 3a ([entrega](pacotes/FE-52-ENTREGA.md)) |
| OPS-8 site lento: servidor em Newark, banco em São Paulo | - | - | [análise](pacotes/OPS-8.md); substituído pelo OPS-9 |
| BE-29 limite por IP | Cancela; Revisor - Rosca | fix/be-limite-ip (29d4424) | APROVADO e integrado; suíte geral na próxima rodada |
| BE-30 menos idas ao banco por pedido | Analista - Cronômetro | - | em análise |
| OPS-9 back e banco no servidor do dono, via Coolify; telas continuam na Cloudflare (decisão do dono) | Ops - Cais, direto com o dono | - | banco, app ficha-api, túnel e DNS de api.hydroon prontos; repasse do Worker aprovado (8a6fd70, [parecer](achados/REVISAO-OPS-9.md)), publicar só com o servidor respondendo; faltam 2 segredos e chaves da cópia (dono), deploy e virada ([requisitos](pacotes/OPS-9-REQUISITOS.md)) |
| Parados pela mudança: OPS-4 e OPS-7 nativa, OPS-6 passe, FE-53 | encerrados Fagulha, Muralha e Balsa | fix/ops-nativa-final (8870317), fix/ops-passe (6f7c38b), wip | não integrar ([passagem](pacotes/OPS-4-PASSAGEM.md)) |
| FE-27 passos, parte 1: rodapé e menu de passos | Cadarço; Revisor - Ampulheta | fix/fe-wizard-passos (d8edb4b, 51cfd2e) | 3a 1 AJUSTE no menu ([parecer](achados/REVISAO-FE-27-PASSOS.md)) |
| FE-51 cores do tema, segunda parte (entrega) | Verniz; 3a Revisor - Bitola | fix/fe-tema-cores (b2d0dcc) | integrado em 0453a4e ([entrega](pacotes/FE-51-ENTREGA-2.md)); sobras da ficha com a Bainha |
| BE-28 XP só do Mestre; vantagens só para quem participa | Cancela; Revisor - Ferrolho (Opus) | fix/be-xp-jogador (3b38e76) | APROVADO e integrado; suíte 1381 ok ([parecer](achados/REVISAO-BE-28.md)) |
| BE-17A ajuste do Mestre em qualquer número e dado por vantagem (início) | Builder BE - Moenda | fix/be-ajuste-dado | em construção |
| FE-4A defeitos do 3b e ajustes da parte 2 (entrega) | Builder FE - Bainha; Revisor - Cisma | fix/fe-ficha-casca (1873c80) | APROVADO ([parecer](achados/REVISAO-FE-4A-PARTE-2B.md)); integrado (d8a55a2); 3b PASSOU ([relato](achados/QA-FE-4A-2.md)); ([entrega](pacotes/FE-4A-BAINHA-ENTREGA.md)); depois integrar e 3b |
| BE-9 parte C, tempo real | Builder BE - Sineta; Revisor - Candelabro (Opus) | fix/be-tempo-real (5fee350) | suíte 1340 ok; 3a 2 AJUSTES ([parecer](achados/REVISAO-BE-9C.md)): reler depois da trava, anotação que o dono não vê; suíte 1355 ok; APROVADO ([parecer](achados/REVISAO-BE-9C-2.md)) e integrado (suíte geral 1381 ok em ad3be82) |
| BE-31 configuração só para quem é do jogo (achado do Ferrolho) | Builder BE - Cadeado; 3a Revisor - Ferrolho | fix/be-config-acesso | entregue (cd6fcca, 238 testes); 3a APROVADO ([parecer](achados/REVISAO-BE-31.md)) e integrado; suíte 1381 ok ([entrega](pacotes/BE-31-ENTREGA.md)) ([pacote](pacotes/BE-31.md)); entra antes da próxima publicação |
| BE-32 penalidade por excesso de peso, configurável (dono) | - | - | ficha escrita ([ficha](pacotes/BE-32.md)); depois do BE-17A; padrão aguarda o dono; entregue em 37cadee9 ([entrega](pacotes/BE-32-ENTREGA.md)), em 3a com o Goniômetro |
| FE-20 tempo real na tela (início) | Builder FE - Eco | fix/fe-tempo-real, sobre d8a55a2 | em construção ([pacote](pacotes/FE-20.md)) |
| FE-54 voltar do celular fecha o diálogo aberto em vez de sair da tela (achado do Vigia, "Novo NPC"; vale para todo diálogo) | - | - | na fila, depois da criação |
| BE-33 registro citado no corpo é do mesmo jogo | Builder BE - Cadeado | fix/be-config-ids, sobre fix/be-config-acesso | entregue (b48761a, 712 testes), 3a APROVADA ([parecer](achados/REVISAO-BE-33-34.md)), junção em f676093 (fix/be-integracao), integrado (f676093, 1385 testes ok) ([entrega](pacotes/BE-33-ENTREGA.md)) ([pacote](pacotes/BE-33.md)) |
| FE-51 cores, parte 2 (3a) | Builder FE - Verniz; Revisor - Bitola | fix/fe-tema-cores (b2d0dcc) | APROVADO ([parecer](achados/REVISAO-FE-51-2.md)); integrado em 0453a4e|
| FE-45 ligar e desligar partes do jogo (entrega) | Builder FE - Alavanca; Revisor - Bitola | fix/fe-partes (a2d4d5d) | entregue ([entrega](pacotes/FE-45-ENTREGA.md)); atualizada com a versão de trabalho e as cores; 3a 3 AJUSTES ([parecer](achados/REVISAO-FE-45.md)): troca de jogo, duas chaves seguidas, teste |
| FE-55 textos de ajuda não citam parte desligada; efeito gravado de aptidão ou essência desligada avisa; criação sem o passo de aptidões | Cadarço faz a criação; resto na fila | - | na fila |
| FE-56 ficha com o celular deitado: o topo ocupa a tela inteira antes da vida (Vigia, baixa) | Builder FE - Paliçada | fix/fe-diario-topo | 1775ac3 APROVADO, suíte 3762 ok, integrado em 4b76911, 3b ok (QA-P5) ([entrega](pacotes/FE-49-56-66-ENTREGA.md)) |
| FE-57 quem perdeu o acesso entende o que aconteceu; selo de contas aguardando | Builder FE - Guarida | fix/fe-sem-acesso | em construção ([pacote](pacotes/FE-57.md)) |
| FE-27 passos, parte 2: Vantagens por categoria, menu, Próximo, voltar | Builder FE - Cadarço; 3a Revisor - Ampulheta | fix/fe-wizard-passos (b3a8e2d) | APROVADO, integrado em 0453a4e ([parecer](achados/REVISAO-FE-27-VANTAGENS.md)); dado por nível entra quando o BE-17A chegar à tela; ajustes de celular em andamento ([entrega](pacotes/FE-27-ENTREGA-2.md)); conferir o Diário depois de integrar |
| BE-34 Mestre só cria ou passa ficha para quem participa do jogo | Builder BE - Cadeado | fix/be-config-ids | entregue (2c35ce8, 538 testes); 3a APROVADA, integrado (f676093, 1385 testes ok) |
| FE-58 junção na tela (cores, instalar, criação) verde na suíte: contas de vida atual e membro perdido iguais às do servidor; teste do aviso | Builder FE - Alavanca | fix/fe-integracao, sobre ece2264 | acertos entregues (79a5786); suíte em andamento |
| BE-17A ajuste do Mestre em qualquer número e dado por vantagem (entrega) | Moenda (encerrada); junção Builder BE - Roldana | fix/be-ajuste-dado (a2f0f7b) | entregue ([entrega](pacotes/BE-17A-ENTREGA.md)); trazendo tempo real e avisos; depois 3a Opus |
| FE-40 temas à escolha: Escama, Runa e Animus (entrega) | Verniz (encerrada); 3a Revisor - Caleidoscópio | fix/fe-temas (47aeb70) | prints vistos e aceitos pelo Orquestrador; em 3a ([entrega](pacotes/FE-40-ENTREGA.md)); Animus com ação dourada e essência roxa, como no material |
| BE-20A aparência e origem no servidor | Builder BE - Espelho | fix/be-aparencia (wt-be20a) | em construção ([pacote](pacotes/BE-20A.md)); integra junto com o FE-33 |
| FE-59 miúdos do voltar: menu lateral fecha no "Continuar aqui"; Diário trata o segundo voltar; versão nova não empilha histórico | - | - | na fila, baixa ([parecer](achados/REVISAO-JUNCAO-FE.md)) |
| BE-35 + FE-60 aprovar a conta já como Jogador ou Mestre (dono) | Builder FE - Guarida | fix/be-aprovar-papel e fix/fe-sem-acesso | entregue (tela 5db358c, servidor 73ebeb4c, [entrega](pacotes/FE-57-ENTREGA.md)); 3a com a Zênite depois do BE-36 ([pacote](pacotes/FE-60.md)) |
| BE-32 penalidade por excesso de peso: decidido pelo dono (-2 e -5, configurável) | Builder BE - Roldana | sobre o BE-17A | quase pronto em fix/be-peso-penalidade (7e841823), termina com o Contrapeso depois do BE-17A ([passagem](pacotes/BE-32-PASSAGEM.md)) ([pacote](pacotes/BE-32.md)); entregue em 37cadee9 ([entrega](pacotes/BE-32-ENTREGA.md)), 3a 3 AJUSTES ([parecer](achados/REVISAO-BE-32.md)), corrigidos em 8e192447 ([entrega](pacotes/BE-32-ENTREGA-2.md)), diff conferido; integrado em d64cfd40, suíte verde (1488 testes) |
| **Tela integrada em 0453a4e** (24/12, 20:12): cores e contraste, instalar no celular, versão nova, passos da criação até Vantagens | Orquestrador | fix/revisao-geral | build ok, 2943 testes ok em 79a5786 (mesma árvore); 3b com o Vigia |
| **Virada para o servidor próprio** (24/12, 20:13, pedida pelo dono) | Ops - Cais | main 8a6fd70, Worker 020535d2 | no ar: / 200, me 401, login 302. Main já tem o repasse. Voltar: versão ed31ca44 no Worker. Falta: login do dono, imagem, IP por aparelho, cópia do banco |
| FE-45 ajustes da 3a (entrega) | Builder FE - Alavanca; Revisor - Bitola | fix/fe-partes (f512b46) | reconferência ([entrega](pacotes/FE-45-ENTREGA-2.md)) |
| FE-20 tempo real na tela (entrega) | Builder FE - Eco; Revisor - Zênite | fix/fe-tempo-real (09e87ce) | 3a AJUSTES: 4 bloqueiam ([parecer](achados/REVISAO-FE-20.md)), corrigidos em 2b0041c ([entrega](pacotes/FE-20-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-FE-20-2.md)); entra pela junção da Guarida ([entrega](pacotes/FE-20-ENTREGA.md)) |
| OPS-3 A imagens no R2 (entrega) | Builder BE - Moldura; Revisor - Alicate (Opus) | fix/be-imagens-r2 (95241a8) | 3a AJUSTES: 3 bloqueiam ([parecer](achados/REVISAO-OPS-3.md)), corrigidos em fb91df99 ([entrega](pacotes/OPS-3-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-OPS-3-2.md)); integrado em 19c5a818, suíte geral verde ([entrega](pacotes/OPS-3-ENTREGA.md)); parte C (tela) em construção com a Moldura, fix/fe-imagens-r2; publicam juntas |
| FE-45 segunda rodada: configuração não sai da tela e troca de papel sequestrada | Builder FE - Trinco | fix/fe-partes | entregue (f336ba0), APROVADO ([parecer](achados/REVISAO-FE-45-3.md)); integra junto da criação ([entrega](pacotes/FE-45-ENTREGA-3.md)) ([parecer](achados/REVISAO-FE-45-2.md)) |
| Lentidão depois da virada: sobra a travessia até a Europa (~200 ms) e conexão nova (~250 ms) | Ops - Cais | - | medido ([achado](achados/LENTIDAO-POS-VIRADA.md)); falta com login |
| FE-27 passos, parte 3: rascunho não se perde, Vantagens no celular (entrega) | Builder FE - Cadarço; Revisor - Bisel | fix/fe-wizard-passos (797568a) | 3a AJUSTES: 4 ([parecer](achados/REVISAO-FE-27-3.md)), corrigidos em e51be6b ([entrega](pacotes/FE-27-ENTREGA-4.md)), integrado em 33cf8e6; último ajuste em 50b5d51 ([parecer](achados/REVISAO-FE-27-4.md)), com a Cadarço ([entrega](pacotes/FE-27-ENTREGA-3.md)) |
| BE-17A ajuste do Mestre e dado por vantagem (entrega final) | Builder BE - Roldana; Revisor - Goniômetro (Opus) | fix/be-ajuste-dado (9180e275) | 3a AJUSTES: 4 ([parecer](achados/REVISAO-BE-17A.md)), corrigidos em bd8e7896 ([entrega](pacotes/BE-17A-ENTREGA-3.md)), 1 AJUSTE, texto do aviso ([parecer](achados/REVISAO-BE-17A-3.md)), corrigido em 1f91afb7; APROVADO e integrado em b281f6d4, suíte geral verde ([entrega](pacotes/BE-17A-ENTREGA-2.md)) |
| BE-20A aparência no servidor (entrega) | Espelho (encerrado); Revisor - Alicate | fix/be-aparencia (06b856dc) | 3a AJUSTES ([parecer](achados/REVISAO-BE-20A.md)), com a Lançadeira ([entrega](pacotes/BE-20A-ENTREGA.md)); integra só com o FE-33; corrigido em 81c588c7 ([entrega](pacotes/BE-20A-ENTREGA-2.md)), reconferência com a Alicate |
| FE-33 aparência na criação, na ficha e na raça | Builder FE - Camafeu | fix/fe-aparencia (wt-fe33) | em construção ([pacote](pacotes/FE-33.md)) |
| FE-45 na criação: partes desligadas somem do assistente | Builder FE - Trinco | fix/fe-partes-criacao, sobre fix/fe-partes e fix/fe-wizard-passos | em construção |
| BE-36 servidor diz o motivo a quem foi banido + FE-57 item 1 | Builder FE - Guarida | fix/be-aprovar-papel e fix/fe-sem-acesso | entregue (servidor 0f5b492d, tela e2cb9c4, [entrega](pacotes/BE-36-ENTREGA.md)); servidor APROVADO, tela 1 AJUSTE mais a junção com o tempo real ([parecer](achados/REVISAO-ACESSO.md)), corrigidos: servidor b6f951fb, tela com a junção f0dedfc ([entrega](pacotes/ACESSO-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-ACESSO-2.md)); servidor integrado em ccb777eb; tela ajustada em be4ee18, na junção de teste |
| FE-40 três temas (3a) | Revisor - Caleidoscópio | fix/fe-temas (47aeb70) | AJUSTES 1 a 4 corrigidos em 0171942 ([entrega](pacotes/FE-40-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-FE-40-2.md)); integra com os três miúdos de cor; ([parecer](achados/REVISAO-FE-40.md)) |
| BE-30 menos idas ao banco e menos espera por tela | Analista - Cronômetro (encerrado); Builder BE - Lançadeira | fix/be-menos-idas | itens 1, 4 e 5 em construção; 2 e 3 na tela depois do FE-20 ([medição](achados/MEDICAO-TELAS.md), [pacote](pacotes/BE-30.md)) |
| OPS-3 C imagens na tela (entrega) | Builder BE - Moldura; Revisor - Bisel | fix/fe-imagens-r2 (762e516) | 3a 2 AJUSTES ([parecer](achados/REVISAO-OPS-3-TELA.md)), corrigidos em 86e4ae1, APROVADO ([parecer](achados/REVISAO-OPS-3-TELA-2.md)), integrado em 33cf8e6; publica com o servidor ([entrega](pacotes/OPS-3-ENTREGA-TELA.md)); publica com o servidor |
| BE-30-2 e 3 velocidade nas telas: jogos sem repetir, ficha em menos rodadas | Builder FE - Ventoinha | fix/fe-menos-ondas, sobre fix/fe-tempo-real | em construção |
| 3b da junção 0453a4e (cores, instalar, criação, Diário, acesso, configuração) | QA - Vigia | fix/revisao-geral | PASSOU nas 6 frentes; 1 média (FE-54) e 2 baixas de cor (Azulejo) ([relatório](achados/QA-JUNCAO-2.md)) |
| FE-54 + FE-59 voltar do celular fecha só o que está aberto | Builder FE - Dobradiça | fix/fe-voltar-dialogo, sobre fix/fe-wizard-passos | em construção ([pacote](pacotes/FE-54.md)) |
| FE-61 galeria: trocar de foto durante a redução manda a primeira e descarta a segunda (Bisel) | - | - | na fila, miúdo |
| BE-30-1, 4 e 5 menos idas ao banco (entrega) | Builder BE - Lançadeira; Revisor - Alicate | fix/be-menos-idas (49d17740) | 3a 1 AJUSTE, ordem no mesmo nível ([parecer](achados/REVISAO-BE-30.md)), feito em 3102660d; integrado em d063b96f, suíte geral verde ([entrega](pacotes/BE-30-ENTREGA.md)): vantagens 147 para 6 consultas, pacote de regras 199 para 29 |
| FE-45 na criação (entrega) | Builder FE - Trinco; Revisor - Bisel | fix/fe-partes-criacao (23269fd) | APROVADO ([parecer](achados/REVISAO-FE-45-4.md)), aguarda o 3b da criação para integrar ([entrega](pacotes/FE-45-ENTREGA-4.md)) |
| Suíte do front em 33cf8e6 (criação completa e imagens) | Orquestrador | fix/revisao-geral | build ok, 2991 testes, 0 falhas; 3b da criação com o Vigia |
| BE-37 configuração excluída e ainda em uso dá 500 na lista e no pacote de regras (Alicate, provocado direto no banco) | Revisor - Alicate | - | ENCERRADO: a API recusa com 409 ([conferência](achados/BE-37.md)) |
| Junção das telas 5072a92 (fix/fe-juncao-3: tempo real, acesso, partes na criação, temas) | Orquestrador | $S/wt-integ-fe | build ok, 3142 testes: 3140 na suíte e 2 corrigidos em seguida; entra na 4211 após o Vigia e o Caleidoscópio |
| Suíte do servidor em ca7273bf (imagens R2, papéis e conta bloqueada, menos idas, ajuste do Mestre) | Orquestrador | fix/revisao-geral | 1466 testes, 0 falhas, 2 pulados; jar de QA pronto (qa-r3) |
| FE-33 aparência na tela (entrega e fechamento) | Camafeu (encerrado); Builder FE - Pátina | fix/fe-aparencia (04b509d) | código verde, 404 testes; falta juntar com fix/fe-juncao-3 e conferir claro, 360, Mestre, NPC e troca de raça ([entrega](pacotes/FE-33-ENTREGA.md)) |
| BE-20C desvantagens e penalidades no servidor | Builder BE - Estanho | fix/be-desvantagens (wt-be20c) | entregue em bdbcca74 ([entrega](pacotes/BE-20C-ENTREGA.md)), 3a 4 AJUSTES ([parecer](achados/REVISAO-BE-20C.md)) mais 3 miúdos, com o Estanho ([pacote](pacotes/BE-20C.md)); base já com o BE-17A |
| 3b da criação de personagem em 33cf8e6 | QA - Vigia | fix/revisao-geral | PASSOU; sobrou "Mais" em segunda linha e foco no passo 3 ([relatório](achados/QA-CRIACAO.md)), no FE-61 |
| Tempo real, acesso, partes na criação e três temas integrados no front | Orquestrador | fix/revisao-geral (5072a92) | na 4211 com o servidor ca7273bf na 8091; 3b com o Vigia; miúdos de cor (dfd5fa0) APROVADOS ([parecer](achados/REVISAO-FE-40-3.md)) |
| FE-61 miúdos do celular: "Mais" na Revisão, foco sob a faixa, troca de foto na redução | Builder FE - Azulejo | fix/fe-miudos-celular | entregue em 208ce7e ([entrega](pacotes/FE-61-ENTREGA.md)), em 3a com o Bisel |
| BE-20A reconferência | Lançadeira | fix/be-aparencia | APROVADO em fc49db6e, diff conferido; integra JUNTO com o FE-33 (concluir passa a exigir aparência) ([parecer](achados/REVISAO-BE-20A-2.md)) |
| FE-53B penalidade por peso na tela | Builder FE - Balança | fix/fe-peso (wt-peso) | em construção ([ficha](pacotes/BE-32.md)) |
| Segunda publicação (24/12, 22h) | Orquestrador; Ops - Cais | main do back 033ab2f2 (árvore de ca7273bf), main do front 5072a92 | NO AR: servidor 22:05, telas 22:09. Fora: penalidade por peso, aparência, desvantagens, voltar do celular, miúdos |
| Entregas aguardando 3a | FE-54 1edba2d (Dobradiça), FE-53B 51b28a9 (Balança), FE-33 941e555 (Pátina), FE-61 selects 93a8098 (Azulejo), BE-20C f8b1014b (Estanho) | ver pacotes *-ENTREGA* | FE-61 até 208ce7e APROVADO ([parecer](achados/REVISAO-FE-61.md)) |
| BE-20C integrado (d2f81bb5), BE-20A integrado (fc49db6e) | Orquestrador | fix/revisao-geral | aprovados em 3a; publicar BE-20C só com FE-37 |
| FE-34 ajuste do Mestre, Sorte e dado | Builder FE - Cravo | fix/fe-ajuste-dado (wt-ajuste) | entregue em 454134c ([entrega](pacotes/FE-34-ENTREGA.md)), AJUSTES ([parecer](achados/REVISAO-FE-34.md)), corrigido em 03eab01 ([entrega](pacotes/FE-34-ENTREGA-2.md)); APROVADO ([parecer](achados/REVISAO-FE-34-2.md)) ([pacote](pacotes/FE-34.md)) |
| BE-14A kit inicial da classe e da raça | Builder BE - Alforje | fix/be-kit-inicial (wt-kit) | entregue em 38ebb68c ([entrega](pacotes/BE-14A-ENTREGA.md)), APROVADO em b258460c ([parecer](achados/REVISAO-BE-14A-2.md)), integrado; aviso coberto em fd952e50, suíte do servidor verde ([pacote](pacotes/BE-14A.md)); entra junto com FE-29 |
| Suítes da próxima leva | Orquestrador | front fix/fe-juncao-4 163b577: 3196 ok, build ok; back eee2e411: 1537 ok, 2 pulados | telas entram em fix/revisao-geral quando o Vigia terminar |
| 3b tempo real, acesso e temas (5072a92, já no ar) | QA - Vigia | | dados certos; 3 falhas médias e 3 baixas ([relatório](achados/QA-TEMPO-REAL.md)) |
| FE-62 a tela reage sozinha | Builder FE - Vigília | fix/fe-reage-sozinha (wt-reage) | em construção ([ficha](pacotes/FE-62.md)) |
| 3b aparência, origem, desvantagens (163b577 + qa-r4) | QA - Vigia | | testando |
| FE-29 kit inicial na criação | Builder FE - Fivela | fix/fe-kit-inicial (wt-fekit) | entregue em b65917a ([entrega](pacotes/FE-29-ENTREGA-2.md)); APROVADO ([parecer](achados/REVISAO-FE-29.md)), na junção 7; entra junto com BE-14A |
| FE-62 a tela reage sozinha (A, B, D, E, F) | Builder FE - Vigília | bc672cd ([entrega](pacotes/FE-62-ENTREGA.md)) | APROVADO ([parecer](achados/REVISAO-FE-62.md)) |
| BE-38 canal ao vivo: conta bloqueada e espera longa | Builder BE - Boia | fix/be-canal (wt-canal) | item 1 integrado (1ba949ae, [entrega](pacotes/BE-38-ENTREGA.md)); item 2: sem travamento em carga leve, lentidão vira BE-40 ([ficha](pacotes/BE-38.md)) |
| 3b aparência e origem (163b577) | QA - Vigia | | PASSOU ([relatório](achados/QA-APARENCIA.md)); miúdos no FE-63 |
| FE-63 miúdos da aparência | Builder FE - Vigília | fix/fe-aparencia-miudos (wt-reage) | entregue em 1ebf23c ([entrega](pacotes/FE-63-ENTREGA.md)), na junção 6; 3a: aprovado, com o ajuste resolvido no servidor (BE-45) ([parecer](achados/REVISAO-FE-63.md)) |
| Junção 5 na versão de trabalho (38469c0) | Orquestrador | front fix/revisao-geral | 3230 testes, build ok; 3b do peso e do voltar com o Vigia |
| Junção 6 das telas | Orquestrador | fix/fe-juncao-6: selects 93a8098 APROVADO ([parecer](achados/REVISAO-FE-61-2.md)) ; menos idas ao servidor (3ff9792) APROVADO ([parecer](achados/REVISAO-BE-30-2.md)) ; FE-62 e FE-63 juntados em d30a844 | suíte 3270 ok e build ok; não vai para o F antes do Vigia terminar e do 3a do FE-63 |
| FE-37 desvantagens na tela | Builder FE - Amuleto | fix/fe-desvantagens (wt-desv, sobre 454134c) | entregue em ad61d78 ([entrega](pacotes/FE-37-ENTREGA.md)); AJUSTES de texto ([parecer](achados/REVISAO-FE-37.md)), com a Portaló ([pacote](pacotes/FE-37.md)); publica com BE-20C |
| BE-39 NPC visível: só nome e imagem para o Jogador | Builder BE - Alforje | fix/be-npc-visivel (wt-npc) | entregue em 98222229 ([entrega](pacotes/BE-39-ENTREGA.md)); permissão APROVADA ([parecer](achados/REVISAO-BE-39.md)); ajustes no BE-46; publica junto com FE-64 |
| BE-40 mudança de regra em tempo proporcional ao número de fichas | Builder BE - Boia | fix/be-recalculo (wt-canal) | entregue em 0bf74a3a ([entrega](pacotes/BE-40-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-BE-40.md)), integrado ([medidas](achados/BE-38-ESPERA.md)) |
| BE-16A gastar item, fórmula e dado em item, efeito próprio, requisitos | Builder BE - Algibeira | fix/be-itens-uso (wt-itens) | entregue em d5993ba0 ([entrega](pacotes/BE-16A-ENTREGA.md)); AJUSTES ([parecer](achados/REVISAO-BE-16A.md)), corrigido em 78e7b671 na fix/be-total-cortado ([entrega](pacotes/BE-16A-ENTREGA-2.md)); dois ajustes APROVADOS; um achado novo, teto da vida com fórmula de item ([parecer](achados/REVISAO-BE-16A-2.md)), corrigido em 0c4cdc48 ([entrega](pacotes/BE-16A-ENTREGA-3.md)); APROVADO ([parecer](achados/REVISAO-BE-16A-3.md)) e integrado na fix/revisao-geral, suíte 1612 ok; publica com FE-41 e FE-42; publica com FE-41 e FE-42 |
| BE-41 servidor recusa sorte fora de −999 a 999 | Builder BE - Boia | fix/be-sorte-limite (wt-canal) | entregue em 083db756 ([entrega](pacotes/BE-41-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-BE-41.md)), integrado (achado do [parecer do FE-34](achados/REVISAO-FE-34.md)) |
| BE-42 XP e renascimentos editados sem mínimo nem máximo; nível de atributo, dano por membro e XP concedido sem máximo | Builder BE - Soldador | fix/be-limites-xp (wt-limites, sobre o BE-50) | APROVADO em bca46a2e (revisão do Orquestrador, [entrega](pacotes/BE-42-ENTREGA.md)); entra junto com o BE-50; só o Mestre altera (lista na [entrega do BE-41](pacotes/BE-41-ENTREGA.md)) |
| 3b peso, voltar do celular e temas (38469c0) | QA - Vigia | | NÃO PASSOU: A–D ([relatório](achados/QA-PESO-VOLTAR.md)); peso e temas certos no resto; terceira publicação espera o FE-65 |
| FE-65 voltar nos menus e aviso de peso ao vivo | Builder FE - Portaló | fix/fe-voltar-menus (wt-menus) | entregue em 3bd99cf ([entrega](pacotes/FE-65-ENTREGA.md)); AJUSTES: menu de passos da criação ([parecer](achados/REVISAO-FE-65.md)), corrigido em 11fbc49 ([entrega](pacotes/FE-65-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-FE-65-2.md)); toque duplo no passo fica para depois ([ficha](pacotes/FE-65.md)) |
| FE-64 NPC visível só com nome e imagem na tela | Builder FE - Retrós | fix/fe-npc-visivel (wt-npc-fe) | entregue em 6fb9f47 ([entrega](pacotes/FE-64-ENTREGA.md)); 3a: certo no que o jogador vê, um ajuste de espera ([parecer](achados/REVISAO-FE-64.md)), corrigido em 52d573e ([entrega](pacotes/FE-64-ENTREGA-2.md)), APROVADO pelo Orquestrador, na junção 7 |
| BE-43 validador de fórmula aceita "nivel +" (incompleta) nas vantagens | | | feito no BE-50 |
| BE-44 total cortado em zero: conta vazia e bruto no resumo | Builder BE - Boia | fix/be-total-cortado (wt-canal), sobre a fix/be-itens-uso | entregue em 1c44aedb ([entrega](pacotes/BE-44-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-BE-44.md)); entra com o BE-16A ([ficha](pacotes/BE-44.md)) |
| FE-41 usar item, efeito próprio e dado na ficha; FE-42 fórmula e dado no cadastro | Builder FE - Escabelo | fix/fe-itens-uso (wt-fe-itens), sobre a fix/fe-ajuste-dado | FE-41 entregue em b34448b ([entrega](pacotes/FE-41-ENTREGA.md)); FE-42 em f0762bf ([entrega](pacotes/FE-42-ENTREGA.md)); APROVADO com 4 melhorias ([parecer](achados/REVISAO-FE-41.md)), com o Cravelha ([FE-41](pacotes/FE-41.md), [FE-42](pacotes/FE-42.md)); publica com BE-16A |
| FE-66 prévia da distribuição usa vidaBruta e essenciaBruta do resumo | Builder FE - Paliçada | fix/fe-diario-topo | 1775ac3 APROVADO, suíte 3762 ok, integrado em 4b76911, 3b ok (QA-P5) ([entrega](pacotes/FE-49-56-66-ENTREGA.md)) |
| BE-45 liberação do Mestre na aparência não cai por outro campo | Builder BE - Alforje | fix/be-liberacao (wt-kit), sobre 79b847b0 | 0d311bc4 conferido pelo Orquestrador ([entrega](pacotes/BE-45-ENTREGA.md)), integrado; sai com a leva 6 das telas |
| BE-38 e FE-62 na tela: 3b da leva 6 | QA - Vigia | | NÃO PASSOU em 3 pontos ([relatório](achados/QA-LEVA-6.md)); o resto passou |
| FE-67 texto preservado ao perder acesso e vida antiga avisada | Builder FE - Ribalta | fix/fe-texto-preservado (wt-texto), sobre d30a844 | em construção ([ficha](pacotes/FE-67.md)) |
| BE-46 fechamento do NPC visível e ordem do resumo | Builder BE - Almofariz | fix/be-npc-visivel (wt-npc) | em construção ([ficha](pacotes/BE-46.md)) |
| FE-68 efeito da vantagem aparece duas vezes quando há descrição do efeito | Builder FE - Portaló | fix/fe-desvantagens | junto dos ajustes do FE-37 |
| Terceira publicação, servidor | Orquestrador | fix/be-publicacao-3 d6742333 (peso, aparência, liberação, conta bloqueada; sem kit nem desvantagens) | suíte verde; troca de versão provada no PostgreSQL 16 (033ab2f2 para d6742333: 20 leituras, jogo novo, aparência gravada, 0 erro); espera FE-65 e FE-67 |
| Junção 7 das telas | Orquestrador | fix/fe-juncao-7 (wt-ajuste): junção 6, ajuste do Mestre e itens iniciais | 201dffd com desvantagens e NPC, suíte 3405 ok; faltam uso de itens, kit da raça, títulos, dinheiro e a publicação 3 |
| BE-20B títulos no servidor | Builder BE - Betume | fix/be-titulos (wt-titulos, sobre 0c4cdc48) | APROVADO em a458094e ([parecer](achados/REVISAO-BE-20B.md)); publica só com o FE-38 |
| Decisão do dono (25/12) | | | valores padrão ficam como estão (desvantagens devolvem 0, Força 0 sem penalidade de peso); ele revê no dia 26. Prioridade: sistema pronto hoje |
| BE-46 fechamento do NPC visível (entrega) | Almofariz (encerrado); Revisor - Ametista | fix/be-npc-visivel d4926071 | entregue ([entrega](pacotes/BE-46-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-BE-46.md)); integrado na fix/revisao-geral, suíte 1622 (7 falhas do mesmo teste, acertado e verde); publica com o FE-64 |
| BE-15A dinheiro e moedas no servidor | Builder BE - Cofre | fix/be-dinheiro (wt-dinheiro, sobre 0c4cdc48) | entregue em 070f3fcc ([entrega](pacotes/BE-15A-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-BE-15A.md)); ajustes no BE-52 ([pacote](pacotes/BE-15A.md)); telas FE-31 e FE-32 depois |
| BE-47 login de conta nova dá erro 500 no ar: lista de valores do banco não acompanha o código | Builder BE - Soldador | fix/be-listas-banco (wt-listas, sobre d6742333) | listas prontas em 13ca1ed0 ([entrega](pacotes/BE-47-ENTREGA.md)), APROVADO ([parecer](achados/REVISAO-BE-47.md)); na publicação sem pg_dump rodando e conferir o log; erro fora dos controllers em 688ba658 ([entrega](pacotes/BE-47-ENTREGA-2.md)), APROVADO ([parecer](achados/REVISAO-BE-47-ERRO.md)); entra na 3ª publicação ([pacote](pacotes/BE-47.md)); entra na 3ª publicação; banco no ar corrigido à mão às 00:34 com ok do dono (cópia ficha-20261225-033404Z.dump) |
| BE-48 revisão do tratamento de erro no servidor (pedido do dono) | Revisor - Sentinela | só leitura, sobre d6742333 | feita, nada grave ([parecer](achados/REVISAO-BE-48.md)); 3 pontos entram no BE-47, o resto no BE-50 |
| Suíte do servidor com o uso de itens | Orquestrador | fix\/be-integracao 11ab45a8 | 1612 ok, 0 falhas; integra quando sair o parecer do teto (Alidade) |
| FE-67 texto preservado e vida antiga avisada (entrega) | Ribalta (encerrada); Revisor - Ônix | fix/fe-texto-preservado 0bb9dcd | entregue ([entrega](pacotes/FE-67-ENTREGA.md)); AJUSTE: texto aparecia a outra pessoa pelo voltar ([parecer](achados/REVISAO-FE-67.md)), conserto fbc0a9c APROVADO, juntado em 4bfd3c0 ([entrega](pacotes/FE-67-ENTREGA-2.md)); a 3ª publicação |
| BE-49 vida ou essência gravada ou curada durante penalidade temporária perde o que estava acima do total reduzido | | | feito no BE-50; já existia ([parecer](achados/REVISAO-BE-16A-3.md)); com ele, acertar o comentário de RecalculoFichasService |
| BE-50 miúdos de erro e registro: e-mail nos logs, actuator só health, endereço do site obrigatório, IP do limite de pedidos, canal fecha ao sair, mensagens fixas, 400/404 certos, app.jwt.* | Builder BE - Soldador | fix/be-miudos-erro (wt-miudos-be) | entregue em 8f65f2ea ([entrega](pacotes/BE-50-ENTREGA.md)), APROVADO ([parecer](achados/REVISAO-BE-50.md)), entra na junção do BE-52 ([pacote](pacotes/BE-50.md)), com BE-43 e BE-49 ([parecer](achados/REVISAO-BE-48.md)) |
| FE-30 kit inicial no cadastro da raça | Builder FE - Lamparina | fix/fe-kit-raca (wt-kit-raca, sobre 15f293e) | em construção ([pacote](pacotes/FE-30.md)) |
| FE-38 títulos nas telas | Builder FE - Pergaminho | fix/fe-titulos (wt-fe-titulos, sobre a junção 7 201dffd) | em construção ([pacote](pacotes/FE-38.md)) |
| Publicação 3 (telas) | Orquestrador; QA - Vigia | fix/fe-publicacao-3 c59b380, servida na 4211; servidor qa-p3 (13ca1ed0) em banco novo | tsc e build ok, suíte rodando, 3b com o Vigia, reconferências com Alidade e Ônix |
| FE-32 carteira na Mochila e no painel | Builder FE - Tostão | fix/fe-carteira (wt-fe-carteira, sobre dc7a7a8) | entregue em 3203f77 ([entrega](pacotes/FE-32-ENTREGA.md)), ajustes 9696d05 APROVADOS ([parecer](achados/REVISAO-FE-32.md)), na junção da 4ª ([pacote](pacotes/FE-32.md)); FE-31 (moedas do Mestre) começa depois do FE-30 |
| BE-51 aviso ao vivo do título em NPC; vantagem de classe retirada não volta pela cópia | | | na fila ([origem](achados/REVISAO-BE-20B.md)) |
| FE-41 melhorias do uso de itens (entrega) | Cravelha (encerrada); Revisor - Safira | fix/fe-itens-uso 5fa7a27 | entregue ([entrega](pacotes/FE-41-ENTREGA-2.md)); ajustes em 9b17f1a APROVADOS ([parecer](achados/REVISAO-FE-41-2.md)), na junção da 4ª |
| FE-69 código do erro no login; toque duplo no passo não deixa o endereço errado | Builder FE - Linguete | fix/fe-login-codigo (wt-fe-login, sobre 4bfd3c0) | APROVADO, na junção da 4ª e386d37 ([entrega](pacotes/FE-69-70-ENTREGA.md)) |
| **Terceira publicação, servidor** | Orquestrador; Ops - Cais | 688ba658 → main 6c233349 | enviada 25/12 01:16; suíte 1547 ok; prova da troca com conta nova ok; subida com o Cais |
| **Terceira publicação, telas** | QA - Vigia | 4bfd3c0 | 3b APROVADO ([parecer](achados/QA-P3.md)), suíte 3302 ok; espera o Redeploy do servidor, que depende do ok do dono |
| FE-70 altura digitada em centímetros vira metros ("172" = 1,72) | | | APROVADO, na junção da 4ª e386d37 ([entrega](pacotes/FE-69-70-ENTREGA.md)) |
| FE-30 kit da raça (entrega) | Lamparina (encerrada); Revisor - Safira | fix/fe-kit-raca a14b060 | entregue ([entrega](pacotes/FE-30-ENTREGA.md)); APROVADO ([parecer](achados/REVISAO-FE-30.md)), na junção da 4ª publicação |
| FE-31 moedas no lado do Mestre | Builder FE - Erário | fix/fe-moedas-config (wt-fe-moedas) | entregue em 053f611 ([entrega](pacotes/FE-31-ENTREGA.md)), ajustes f9ce836 APROVADOS ([parecer](achados/REVISAO-FE-31.md)), na junção da 4ª ([pacote](pacotes/FE-31.md)) |
| BE-52 junção do servidor da 4ª e ajustes do dinheiro (inclui BE-51) | Builder BE - Mealheiro | fix/be-juncao-4 (wt-be-juncao4) | entregue em 43181124 ([entrega](pacotes/BE-52-ENTREGA.md)), APROVADO ([parecer](achados/REVISAO-BE-52.md)); suíte 1732 ok ([pacote](pacotes/BE-52.md)) |
| FE-38 títulos na tela (revisão) | Revisor - Ágata; Builder FE - Filigrana | fix/fe-titulos-ajustes (wt-fe-titulos2) | APROVADO com 5 ajustes ([parecer](achados/REVISAO-FE-38.md)); ajustes 04f1500 APROVADOS, na junção da 4ª (ee43be3) |
| BE-53 cura que não aparece também se desfaz; e-mail em FichaAparenciaService:223; envio de arquivo com falha nossa é 500; item culpado na importação com fórmula ruim | Builder BE - Gávea | fix/be-sobras-erros (wt-be-sobras) | 367eb362 APROVADO ([entrega](pacotes/BE-53-ENTREGA.md)), para a 5ª, suíte 1746 ok ([pacote](pacotes/BE-53.md), [origem](achados/REVISAO-BE-50.md)) |
| FE-71 erro de rede aparece em segundos, não em 2 minutos (servidor não dorme mais) | Builder FE - Filigrana | fix/fe-espera (wt-fe-espera, sobre ee43be3) | d76c28e APROVADO, na junção da 4ª ([entrega](pacotes/FE-71-ENTREGA.md)); códigos do túnel em cf7fc26, junto |
| BE-54 travas de moeda em ordem de id; impasse no banco responde 409 | Builder BE - Mealheiro | fix/be-juncao-4 | entregue em 6a92151c ([entrega](pacotes/BE-54-ENTREGA.md)), lido por mim, suíte 1737 ok, integrado |
| QA-P4 teste funcional da 4ª publicação ([roteiro](achados/ROTEIRO-P4.md)) | QA - Vigia | banco ficha_p3, servidor 6a92151c | telas 39e3879 (suíte 3675 ok), NADA IMPEDE PUBLICAR ([resultado](achados/QA-P4.md)); repescagem com telas 29e0fef também aprovada; servidor na main do GitHub em be56c566, esperando o Redeploy (3ª e 4ª juntas) |
| FE-72 tela conta a cura guardada: continua no desfazer | Builder BE - Gávea | fix/fe-cura-guardada (wt-fe-cura, sobre 39e3879) | 30db3aa APROVADO ([entrega](pacotes/FE-72-ENTREGA.md)), na mesma publicação (29e0fef), suíte 3707 ok |
| FE-73 ajustes do teste da 4ª: servidor mudo, prazo de 15 s, dois toques em Próximo, altura com Tab, título longo ([pacote](pacotes/FE-73.md)) | Builder FE - Molhe | fix/fe-ajustes-p4 (wt-fe-p4, sobre 30db3aa) | 29e0fef APROVADO, suíte 3707 ok ([entrega](pacotes/FE-73-ENTREGA.md)) |
| BE-21A mural do grupo, servidor ([pacote](pacotes/BE-21A.md)) | Builder BE - Almenara | fix/be-mural (wt-be-mural) | 735d1d96 APROVADO ([entrega](pacotes/BE-21A-ENTREGA.md)), suíte 1759 ok, integrado; publica junto com o FE-44 |
| FE-44 mural do grupo, tela ([pacote](pacotes/FE-44.md)) | Builder BE - Almenara | fix/fe-mural (wt-fe-mural, sobre 29e0fef) | 080cc6b entregue ([entrega](pacotes/FE-44-ENTREGA.md)); ajustes 11cec88 APROVADOS ([parecer](achados/REVISAO-FE-44.md), [entrega](pacotes/FE-44-AJUSTES-ENTREGA.md)), suíte 3762 ok, integrado em 4b76911, 3b ok (QA-P5) |
| BE-22A habilidades do personagem e "Usar" na Sessão, servidor ([pacote](pacotes/BE-22A.md)) | Builder BE - Clarim | fix/be-habilidades (wt-be-habil) | 186ab399 APROVADO ([entrega](pacotes/BE-22A-ENTREGA.md)), suíte 1780 ok, integrado; publica junto com o FE-43 |
| FE-43 habilidades do personagem e "Usar" na Sessão, tela ([pacote](pacotes/FE-43.md)) | Builder FE - Alaúde | fix/fe-habilidades (wt-fe-habil, sobre 4914a11) | 45025ab APROVADO, suíte 3762 ok, integrado em 4b76911, 3b ok (QA-P5) ([entrega](pacotes/FE-43-ENTREGA.md)) |
| BE-18A histórico de XP com correção, servidor ([pacote](pacotes/BE-18A.md)) | Builder BE - Marcador | fix/be-historico-xp (wt-be-xp) | f3c04670 APROVADO ([entrega](pacotes/BE-18A-ENTREGA.md)), suíte 1789 ok, integrado; publica junto com o FE-35 |
| FE-35 histórico de XP com correção, tela ([pacote](pacotes/FE-35.md)) | Builder FE - Carretel | fix/fe-historico-xp (wt-fe-xp, sobre 4b76911) | 2e5f07f APROVADO ([entrega](pacotes/FE-35-ENTREGA.md)); campos numéricos d5c8256 APROVADO, suíte 3835 ok, integrado em b781a89, 3b feito ([QA-P6](achados/QA-P6.md)): passa menos os campos já focados, FE-82 |
| BE-19A condições temporárias, servidor ([pacote](pacotes/BE-19A.md)) | Builder BE - Trovão | fix/be-condicoes (wt-be-cond) | cc59e31e entregue ([entrega](pacotes/BE-19A-ENTREGA.md)), suíte 1823 ok, AJUSTES ([parecer](achados/REVISAO-BE-19A.md)) feitos em 61e6409f, APROVADO ([entrega](pacotes/BE-19A-AJUSTES-ENTREGA.md)), suíte 1831 ok, integrado; publica junto com o FE-36 |
| FE-74 miudezas dos testes na tela ([pacote](pacotes/FE-74.md)) | Builder FE - Pinça | fix/fe-miudezas (wt-fe-miud) | a62ac18 APROVADO, suíte 3835 ok, integrado em b781a89, 3b feito ([QA-P6](achados/QA-P6.md)): passa menos os campos já focados, FE-82 ([entrega](pacotes/FE-74-ENTREGA.md)) |
| FE-36 condições temporárias, tela ([pacote](pacotes/FE-36.md)) | Builder FE - Neblina | fix/fe-condicoes (wt-fe-cond, sobre 248b41d) | 9a7e93e entregue ([entrega](pacotes/FE-36-ENTREGA.md)), AJUSTES ([parecer](achados/REVISAO-FE-36.md)) feitos em 1fd0dcb, APROVADO ([entrega](pacotes/FE-36-AJUSTES-ENTREGA.md)), suíte 3835 ok, integrado em b781a89, 3b feito ([QA-P6](achados/QA-P6.md)): passa menos os campos já focados, FE-82 |
| FE-39 imprimir ou salvar a ficha em PDF ([pacote](pacotes/FE-39.md)) | Builder FE - Papiro | fix/fe-imprimir (wt-fe-print, sobre b781a89) | 928d93f, APROVADO ([entrega](pacotes/FE-39-ENTREGA.md)), na junção da 7ª leva |
| Sobras do plano antigo: o que falta, em ordem ([análise](achados/SOBRAS-DO-PLANO.md)) | Analista - Rosácea (dispensada) | | 12 pacotes: BE-55 a 59, FE-75 a 81 |
| FE-75 dano, cura e essência pelo painel ([pacote](pacotes/FE-75.md)) | Builder FE - Clava | fix/fe-painel-vida (wt-fe-vida, sobre b781a89) | fab8388, APROVADO ([entrega](pacotes/FE-75-ENTREGA.md)), na junção da 7ª leva |
| BE-55 requisito com pontos de nível, `base` em bônus, sigla acentuada ([pacote](pacotes/BE-55.md)) | Builder BE - Sílaba | fix/be-requisito (wt-be-req) | 7a8b604c, APROVADO ([entrega](pacotes/BE-55-ENTREGA.md)), suíte 1835 ok, integrado |
| BE-56 custo de vantagem total ou por nível ([pacote](pacotes/BE-56.md)) | Builder BE - Sílaba | fix/be-custo (wt-be-req, sobre 7a8b604c) | 5f2eae55, APROVADO, suíte 1853 ok, integrado; em TOTAL a subida nunca cobra menos que 0 ([entrega](pacotes/BE-56-ENTREGA.md)); publica com o FE-76 |
| FE-80 miúdos que confundem ([pacote](pacotes/FE-80.md)) | Builder FE - Bigode | fix/fe-miudos-7 (wt-fe-miud7, sobre 399cd44) | 109851c, APROVADO ([entrega](pacotes/FE-80-ENTREGA.md)), na junção da 7ª leva |
| FE-76 escolher como a vantagem cobra ([pacote](pacotes/FE-76.md)) | Builder FE - Clava | fix/fe-custo (wt-fe-vida, sobre e853d62) | 417d3ab, APROVADO ([entrega](pacotes/FE-76-ENTREGA.md)), na junção da 7ª leva; publica com o BE-56 |
| BE-57 efeito por fórmula em vantagem passa a calcular ([pacote](pacotes/BE-57.md)) | Builder BE - Alambique | fix/be-efeito-formula (wt-be-form, sobre 5f2eae55) | a42e458e, APROVADO ([entrega](pacotes/BE-57-ENTREGA.md)), suíte 1860 ok, integrado; publica com o FE-77 |
| FE-82 número digitado substitui sempre; XP do painel vazio ([pacote](pacotes/FE-82.md)) | Builder FE - Sopro | fix/fe-numero (wt-fe-num, sobre e853d62) | itens 1 a 4 em ecb285e, APROVADOS ([entrega](pacotes/FE-82-ENTREGA.md)); 5 e 6 (o menos sumia: −100 trocado por −50 virava +50) em construção; **segura a 6ª leva**; o defeito já existe na 5ª (4b76911) e no ar (5072a92): "Dar XP" abre preenchido, sem seleção; itens 5 e 6 APROVADOS em 79db911, na junção da 7ª leva |
| BE-58 jogo nasce com dificuldades de NPC ([pacote](pacotes/BE-58.md)) | Builder BE - Alambique | fix/be-dificuldades (wt-be-form, sobre a42e458e) | 4859ef46, APROVADO ([entrega](pacotes/BE-58-ENTREGA.md)), suíte 1866 ok, integrado; publica com o FE-78; números sugeridos, o dono revê |
| BE-59 Mestre escolhe os atributos de vida, essência e carga ([pacote](pacotes/BE-59.md)) | Builder BE - Lampião | fix/be-papeis (wt-be-papel, sobre a42e458e) | 3cdcb614, APROVADO ([entrega](pacotes/BE-59-ENTREGA.md)), suíte 1875 ok, integrado; publica com o FE-79 |
| FE-77 tela do efeito por fórmula ([pacote](pacotes/FE-77.md)) | Builder FE - Ampola | fix/fe-efeito-formula (wt-fe-form, sobre 0df42f9) | 25b2f4a, APROVADO ([entrega](pacotes/FE-77-ENTREGA.md)), na junção da 7ª leva; efeito "só descrição" sem fórmula cortado (a vantagem já tem descrição); publica com o BE-57 |
| FE-78 tela das dificuldades de NPC ([pacote](pacotes/FE-78.md)) | Builder FE - Gralha | fix/fe-dificuldades (wt-fe-dif, sobre 0df42f9) | 389c19b, APROVADO ([entrega](pacotes/FE-78-ENTREGA.md)), na junção da 7ª leva; X do Novo NPC e sigla na busca em 5cde87e, juntados; publica com o BE-58 |
| FE-79 papéis dos atributos na tela ([pacote](pacotes/FE-79.md)) | Builder FE - Tarrafa | fix/fe-papeis (wt-fe-papel, sobre 0df42f9) | 669ef00, APROVADO ([entrega](pacotes/FE-79-ENTREGA.md)), textos e Novo NPC em 03a0493, na junção da 7ª leva; publica com o BE-59 |
| FE-81 duplicar jogo ([pacote](pacotes/FE-81.md)) | Builder FE - Ampola | fix/fe-duplicar (wt-fe-form, sobre 2cb8142) | 7515e4d, APROVADO ([entrega](pacotes/FE-81-ENTREGA.md)), na junção da 7ª leva |
| Ensaio da troca 033ab2f2 → e9d7b669 em PostgreSQL 16 | Orquestrador | — | OK (25/12 07:27): 1 lista alargada, 0 falhas; ficha antiga abre; XP, condições, rodada repetida, papéis (vida e essência mudam e voltam iguais) e dificuldades conferidos; 0 erro de servidor fora os da base alterada direto no banco pelo ensaio |
| Sétima leva das telas integrada (FE-35, 36, 39, 74 a 82) | Orquestrador | fix/revisao-geral | 980434a: 3953 testes (1 falhou por teste desatualizado, corrigido e repetido), tsc, build e lint ok; no 3b final ([roteiro](achados/ROTEIRO-P7.md)) |
| FE-83 número no Safari/iPhone ainda se junta em campo já focado (3b: −50 virou −5050) | Builder FE - Cinamomo | fix/fe-numero-safari (wt-fe-saf, sobre 980434a) | 80c7951, APROVADO ([entrega](pacotes/FE-83-ENTREGA.md)): 100/100 em 4 motores e 12/12 no simulador de iPhone; juntado; Vigia repetiu e PASSOU (09:46) |
| 3b final da leva completa ([resultado](achados/QA-P7.md)) | QA - Vigia | — | itens 2 a 12 passaram; item 1 (Safari) corrigido no FE-83, repetido e PASSOU; 4 ajustes em FE-84 e BE-60 |
| FE-84 ajustes 1 a 3 do 3b final | Builder FE - Marchetaria | fix/fe-ajustes-p7 (wt-fe-p7, sobre 5953b25) | bad57fe, APROVADO ([entrega](pacotes/FE-84-ENTREGA.md)), juntado |
| BE-60 mensagens com nome interno de campo | Builder BE - Bambu | fix/be-mensagens (wt-be-msg) | 6da9a77f, APROVADO ([entrega](pacotes/BE-60-ENTREGA.md)): só textos, suíte 1958 ok, integrado |
| FE-85 lista do diálogo fecha sozinha no WebKit (popstate do voltar-fecha) | Builder FE - Sabugueiro | fix/fe-voltar-safari (wt-fe-volta, sobre 5953b25) | REAL no Safari 27 (iOS 27); corrigido em 68b0a67, APROVADO ([entrega](pacotes/FE-85-ENTREGA.md)), suíte 3988 ok (a2e1742), Vigia LIBEROU |
| Telas com os ajustes do teste final | Orquestrador | fix/revisao-geral | bb71301: 3982 testes, build e lint ok |
| Candidata a publicar: servidor 6da9a77f (1958 testes) e telas a2e1742 (3988 testes) | Orquestrador | fix/revisao-geral | Vigia LIBEROU (10:16); aguarda o ok do dono para push, Redeploy e telas |

## 2026-12-25 13:50 — Publicação e pedidos novos
- Ok do dono no terminal do Cais: "publica logo e joga na main uai" e "manda tudo pro orquestrador e bota ele pra trabalhar".
- be56c566 entrou no ar às 13:32; cópia diária do banco no R2 funcionando e restauração testada.
- Servidor novo enviado para a main: 4e396b01 (mesma árvore de código de 6da9a77f). Redeploy com o Cais. Depois dele saem as telas a2e1742.
- Pedidos novos: imagens opcionais em itens e raças, com detalhe da raça (BE-61, FE-87); tags para buscar itens, habilidades e NPCs (BE-62, FE-88), os quatro em análise; páginas de privacidade, termos e apresentação para o Google (FE-86), em construção. O texto dessas páginas só sobe com ok do dono.
- 13:52 servidor 4e396b01 no ar (ok do dono no terminal do Cais); 0 falha nas listas do banco, cerca de 40 s fora na troca. Volta: ficha-api-volta:be56c566.
- 13:58 telas a2e1742 no ar (esteira 51817760272), conferidas pelo conteúdo do site. Site 200, saúde 200, API sem login 401, entrada 302.
- O 502 que o dono viu em Gêneros foi a troca do servidor (13:51:49 a 13:52:25). As telas novas já mostram texto claro nesse caso.
- FE-86: construído e revisado (f9a07cf), com dois textos em ajuste. Falta o contato público e o ok do dono no texto.
- Em construção: BE-61 (fix/be-imagens-tags) e FE-87 (fix/fe-imagens-tags). Depois BE-62 e FE-88, nas mesmas branches.
- Tags: escolher duas mostra quem tem as duas; as de NPC só para Mestre e ADMIN; duplicar jogo segue sem copiar NPC.
- 14:20 BE-61 (ece03d94) e BE-62 (cf8fc2f0) construídos em fix/be-imagens-tags, em revisão Opus com PostgreSQL. FE-87 em construção; FE-88 em seguida.
- Pedidos novos do dono, em análise: cache em três camadas com testes obrigatórios (ANALISE-CACHE-COMPLETO), detalhar os cadastros (ANALISE-DETALHAR), requisitos "e/ou" para aptidão (ANALISE-REQUISITOS-APTIDAO).
- 14:25 revisão do BE-61: imagem quebrava quando a edição e a troca aconteciam juntas (150 de 150 no PostgreSQL); correção com o Sarrafo. BE-65 (Insólitus secreto na lista de vantagens) logo depois.
- FE-87 (6acc42e) construído, em revisão; FE-88 em construção. Pacotes prontos: FE-90, FE-91, BE-64, FE-92.
- Ordem do servidor: BE-61, BE-62, BE-65, BE-64, BE-63. Ordem das telas: FE-87, FE-88, FE-90, FE-91, FE-92, FE-89.
- 14:28 BE-62 aprovado (316 rotas varridas, sem vazamento; banco antigo sem a coluna conferido no PostgreSQL). Retoque: caractere de controle e invisível na tag. FE-87: dois ajustes com a Iluminura.
- 14:32 BE-61 corrigido (69e4a785): 0 de 150 quebras no PostgreSQL. Pacotes de cache prontos: BE-63, FE-89, OPS-10 (BE-65 antes é obrigatório).
- Pedidos novos: FE-100 (menu da conta solto e foto que nunca aparece), BE-66/FE-101 (trocar a foto), análise de UX do Mestre (organização, transição jogo/configurações, espaço vazio no computador) e depois do jogador. Ambiente de QA ligado (4211/8091/8099, banco ficha_ux).
- Decisão do dono ("pode ser"): dois Mestres mudando o mesmo cadastro, o segundo recebe aviso, o sistema não grava por cima e mantém o que foi digitado (FE-89).
- 14:50 Vigia entregou o uso do Mestre e do jogador (evidência em entregas/lidas: vigia-1447-ux-mestre, vigia-1449-ux-jogador). Bitácula desenha a do Mestre; a do jogador vem depois.
- Defeitos do jogador achados na rodada, ainda sem pacote: seletor mostra um jogo e a ficha é de outro; vida e membros "0 / 0"; bônus sem origem; trocar de raça só avisa o que saiu na Revisão; Voltar/Próximo somem com a busca em foco; contador "de 5" vira "de 6"; sem rede, a Mochila mostra vida antiga.
- Perguntado ao dono, sem resposta: começar já por jogo certo nas configurações, "Voltar ao jogo" e partes desligadas.
- Pacotes FE-102 (agrupar por tag) e análise do MCP (Autômato) abertos.
- 15:00 Dono: o que estiver maduro vai direto para construção. Em construção: FE-110 (Cabrestante), FE-111 (Esmeril), FE-90 (Claraboia), FE-102 (Iluminura), BE-65/66 (Sarrafo), BE-67 (Fornalha). Em revisão: FE-100 (Cotovia, bcfc491 e 6504d7b) e FE-87/88 (Andorinha, até 7166a65).
- MCP: proposta em mcp/PROPOSTA.md, pacotes BE-67 a 72, FE-103 a 105, OPS-11. Ordem: 67, 68, 70, 71 com FE-103/104 e OPS-11; depois 69; depois 72 e FE-105.
- 15:05 Proposta do Mestre pronta (ux/PROPOSTA-MESTRE.md). Ordem: FE-94 (Sarilho, agora) ; FE-95 e FE-96 depois do FE-110; FE-97 depois de FE-91/94/96; FE-98; FE-99 depois do FE-111. FE-93 livre. FE-89 (cache) por último. Rolagem (bônus + d20): Búzio desenhando.
- **Rotina:** conferir a cada seis meses (junho e dezembro) o fim do suporte gratuito do Spring Boot e atualizar antes. A linha 4.2 vai até 31/12/2027. Próxima conferência: junho de 2027.
- **Tudo atualizado, como rotina** (dono, 25/12): FE-130 (Optimus UI, continuação MIT do PrimeNG, e Angular 22), BE-67 e BE-74. Conferir todas as dependências em junho e dezembro.
- 15:10 Proposta do jogador pronta (ux/PROPOSTA-JOGADOR.md), pacotes FE-120 a 125; começam depois de FE-110 e FE-111. Bitácula dispensada.
- Regra do dono: subir de nível enche vida, essência e membros (BE-75, FE-124), ligada por padrão e desligável.
- Rolagem: proposta em ux/PROPOSTA-ROLAGEM.md; BE-73 (Alento, depois do BE-75); FE-112, 113, 114, 115 depois de FE-120/121. Sem sorteio no aplicativo e sem crítico até o dono dizer.
- Dono quer rolar dados no app: d20 animado na gaveta do bônus e aba "Dados" livre (ANALISE-DADOS, Astrágalo). Páginas do Google: falta o e-mail de contato e o ok para publicar.
- BE-65 revisado (Vedeta): 2 ajustes no requisito de item e o NPC com números liberados, com o Sarrafo. FE-88 revisado (Andorinha): 4 ajustes, com a Iluminura.
- FE-94 pronto (fe23e54, 90cad8d, branch fix/fe-npc-painel), em revisão com a Cotovia. Fila menor: no Painel, marcar só NPC deixa "Dinheiro (1)" desligado com "Nenhum personagem em jogo", e NPC + personagem diz (2) e envia 1.
- Pedido novo: companheiros (águia do caçador), ANALISE-COMPANHEIROS, com o Falcoeiro. FE-100: ajustes com o Sarilho (lista em janela, selo ADM). FE-94: ajuste do dinheiro com o Sarilho.
- Dados: proposta em ux/PROPOSTA-DADOS.md. FE-116 (aba Dados) em construção com o Pião; FE-117 depois do FE-112; BE-76 (Alento) depois do BE-73.
- BE-67: o Hibernate 7.4 muda comportamento (2 testes); decidido Boot 4.2.1 com Hibernate 7.2.26 e BE-78 para o 7.4. Dados: dono reprovou o desenho próprio; Joalheiro compara bibliotecas 3D prontas; Pião faz só o que não é visual.
- Documentação por etapas: DOC-1, com o Cronista (etapa 0 e 1 primeiro). Publicar README e wiki exige ok.
- OPS-12: ficha no Grafana existente do Coolify, com painéis próprios (Cais, fase 1 agora). BE-82 (métricas em porta interna) depois do BE-67.
- Companheiros: ux/PROPOSTA-COMPANHEIROS.md. Ordem BE-77 (Tratador, agora), 79 (depois do 75), 80 (depois do 76), FE-140 a 143; depois modelos (BE-81, FE-144). Não publicar BE-77 sem BE-79.
- Grafana (Cais, fase 1): dá para ligar sem reiniciar nada, com um bloco no prometheus.yml e recarga a quente. BE-82 depois do BE-67. Esperando o dono: gravar o bloco também no repositório do outro projeto; por onde avisar.
- DOC-1 etapa 0 aceita; etapa 1 com o Cronista. BE-83 (subir do zero) com a Escora, branch fix/be-subir-do-zero. Dono decide: licença, ligar a wiki do GitHub, registros internos no repositório público.
- Licença: MIT confirmada pelo dono; LICENSE nos dois repositórios com o Cronista.
- Wiki do GitHub ligada nos dois repositórios (ordem do dono, 25/12). Vazia: publicar páginas só com ok.
- BE-67 pronto em fix/be-spring (107e0e47, befc8876): 1961 testes, 0 falhas. Em revisão com o Ferrete (Opus). BE-82 com a Fornalha em fix/be-metricas, sobre ele.
- BE-68 pronto em fix/be-propostas (1a0bff32); jev-gate RETRY/COMPLETE 0,53, levado mesmo assim à revisão Opus (Ferrete, depois do BE-67). BE-70 com o Tabelião em fix/be-chaves-ia, sobre ele.
- Dados 3D: Joalheiro propõe @diegesis/dice (A) ou pollyroll (B), em pedra, osso ou metal; recomendado A em osso. FE-116 parte 2 e FE-117 esperam a escolha do dono; parte 1 segue com o Pião.
- FE-110 pronto em fix/fe-jogo-certo (0ea8156), revisão com a Cotovia. FE-95 e FE-96 com o Cabrestante em fix/fe-config-mestre, sobre ele.
- Dono escolheu a opção A dos dados (@diegesis/dice); material osso por padrão. FE-116 parte 2 liberada, com o Pião.
- QA-20: rever configuração e velocidade dos testes, com o Relojoeiro (Opus). Segunda vaga na fila só com ok do dono.
- 25/12 ~16:05, ordem do dono ("pode dar commit e push em tudo"): branches vivas enviadas aos dois repositórios, histórico varrido antes (sem segredo, e-mail ou IP). main intocada, nada publicado. Fora: fix/ops-partida (parada; o GitHub tem versão diferente, sem forçar), worktree-agent-* de abril e trabalho pela metade dos builders.
- FE-110 com 2 ajustes (Cotovia): leitura da ficha cancelada ao sair da tela; Voltar ao jogo não guarda ficha de outro jogo; mais o dono da aba. Com o Cabrestante, antes de seguir no FE-95.
- BE-83 pronto (b13c3222): sobe do zero só com Docker (151 s). Acabamento com a Escora; trava de produção em revisão com o Ferrete. Ao integrar: o dono passa a precisar de FRONTEND_DIR no compose dele.
- BE-68 revisado (Ferrete): acesso sem furo; 2 ajustes com o Tabelião (desfazer não apaga trabalho posterior do Mestre; ADMIN aplica e desfaz como nos cadastros).
- BE-70 pronto em fix/be-chaves-ia (8ebc3856), revisão de segurança com o Ferrete. BE-71 (endereço /mcp) com o Tabelião depois dos ajustes do BE-68, sobre be-chaves-ia + be-spring.
- FE-94 aprovado no código (05c40e4, conferido pelo Orquestrador). Entra na próxima junção de telas; falta o teste de uso.
- BE-77 pronto em fix/be-companheiros (ae9f4513), revisão Opus com a Vedeta. Não publicar sem o BE-79.
- **Banco de testes, regra para todo pacote:** usar o usuário de QA que está em `scripts/qa/subir-backend.sh` (é de teste, fixo no script) e só criar e apagar um banco próprio. Não ler variável do container nem criar papel de acesso. Dois builders criaram papel temporário por falta desta linha; apagados.
- BE-83: nenhum caminho aberto na produção de hoje; trava ampliada para os três endereços de login e todos os provedores (Escora). Se a imagem nativa voltar, a trava precisa valer nela.
- BE-82 pronto em fix/be-metricas (e4568313), revisão com o Ferrete. Painéis (OPS-12, fase 3) com o Cais, só arquivos. BE-69 com a Fornalha em fix/be-ia-raca-npc.
- BE-67 APROVADO (Ferrete) e integrado. Prazo do BE-78 (Hibernate 7.4): até 31/01/2027 e antes de subir o Spring de novo; a linha 7.2 já saiu do suporte normal.
- Conferido no site no ar (25/12, 16:12): X-Forwarded-Host, -Port, -Prefix e Forwarded forjados não mudam a volta do login.
- BE-84 aberto: limite de pedidos não vale no login (defeito antigo).
- Painéis do Grafana prontos (ops/paineis-ficha, 001ed0a3): entram com o BE-82. Ligar depois da publicação: APP_METRICAS_PORTA, bloco no Prometheus, importar os 3 arquivos com o dono logado. Falta medidor da última cópia.
- FE-90 construído (607304c): falta conferência na tela (Claraboia) e junção com tags (conflito em itens-config e base-config-table). 2 falhas são das tags/imagens (cobertura do voltar; NG0950 ao trocar de jogo em Raças), com a Iluminura.
- BE-82: segurança aprovada (Ferrete). Ajuste com a Fornalha: teto de 300 rotas e dez faixas fixas no lugar do histograma completo, para não pesar no Prometheus do outro projeto.
- BE-70 APROVADO (Ferrete) com condições que entraram no BE-71: conexão presa ao jogo, nunca na sessão, banir/rebaixar/remover revoga de vez. O /mcp não abre sem elas.
- FE-100 ajustado (d46ab19, 178f450); reconferência com a Cotovia. Resíduo aceito: se a página rolar por baixo de janela aberta, a lista fica aberta mas não acompanha o botão; conferir com o teclado num celular real. FE-103 (IAs conectadas) com o Telégrafo, Opus, em fix/fe-ias-conectadas.
- FE-100 APROVADO (Cotovia). FE-100 e FE-94 juntos em wt-ajuste (fix/fe-juncao-7); suíte de telas roda depois de entrarem FE-110 e FE-111.
- BE-83 final (d0ea6b15): sobe do zero em 65 s; trava cobre todos os provedores. Reconferência curta com o Ferrete.
- BE-82 e painéis integrados (aad2c6e2, 001ed0a3): cerca de 2 mil séries medidas, contra quase 6 mil antes. Ligar só depois da publicação, com ok do dono.
- DOC-1 etapa 1 aceita (README do servidor, f108dc22; LICENSE nos dois). Etapa 2 com o Cronista. BE-85 (fontes no Docker, administrador, .env.example) com a Escora, antes do BE-84. docs/wiki só integra depois da reconferência do BE-83.
- BE-68 ajustado (1788c03b, 8fd63ebf); reconferência com o Ferrete. BE-71 começou (Tabelião, wt-be-chaves, já com propostas e Spring). Fila menor: administrador não cria nos cadastros se não participa do jogo (403), embora altere e exclua.
- BE-77 revisado (Vedeta): sem vazamento em 268 chamadas por perfil; 1 ajuste com o Tratador (duplicar companheiro trava antes o dono). Não publicar sem o BE-79. BE-65 ainda sem os ajustes em commit (Sarrafo).
- BE-83 APROVADO (Ferrete) e integrado (d0ea6b15). **Antes de publicar**: o Cais olha só os NOMES das variáveis da ficha-api no Coolify; não pode haver nenhuma começando em SPRING_SECURITY_OAUTH2_CLIENT_PROVIDER_, senão o servidor pode não partir. Lembrar o dono do FRONTEND_DIR no .env dele.
- Fila de testes: 18 esperas às 16:39, com builders rodando uma classe por vez e tsc na fila; avisados. Segunda vaga descartada por ora: a máquina já usa 8 GB de disco como memória.
- BE-68 APROVADO (Ferrete) e integrado (8fd63ebf). Novo BE-86: Mestre banido ainda passa em conferências que não olham a situação (provado na exportação) e sigla usada em efeito pode ser excluída. O /mcp não chama exportarSemConferirAcesso direto.
- BE-69 entregue (467f6454, a4d0a495): 80 testes H2 e 39 PG; 1 ajuste com a Fornalha (desfazer NPC não apaga trabalho posterior); imagem e tags dependem da integração de be-imagens-tags. BE-84 (64e48810) pronto, aguardando o Cais dizer como o endereço chega: hoje um X-Forwarded-For/X-Real-IP forjado escapa do limite.
- BE-75 entregue (a51fe378): 643 testes + 13 + 15, 2 em PG. Revisão com a Vedeta. Mudar a tabela de níveis NÃO enche (fica assim). BE-73 com o Alento, na mesma branch, contexto limpo. BE-79 sai quando BE-75 e BE-77 forem aprovados.
- FE-111 entregue (2b556ed): 326 testes verdes nos 9 specs. Revisão de código com a Cotovia e teste como jogador com o Vigia. Sugestões aceitas para depois: Painel do Mestre explicar "Vida 0/0".
- BE-87 (endereço do limite de pedidos) com a Escora, junto do BE-84; revisão Opus dos dois. OPS-13 (acesso ao servidor) anotado fora do repositório; depende de ok do dono.
- FE-90 com telas conferidas (97d6467b); revisão de código com a Cotovia, depois do FE-111. Quatro acertos visuais do painel foram para o FE-98. Junção com fe-imagens-tags depois dos ajustes da Iluminura.
- BE-66 entregue (c5b33e20): foto própria; 200 trocas simultâneas em PG sem perda. Revisão de acesso com o Ferrete; Sarrafo segue nos ajustes do BE-65. FE-101 com a Claraboia (contexto limpo), branch fix/fe-foto-propria sobre a junção com o menu.
- FE-111 revisado (Cotovia): 1 ajuste (rascunho retomado com kit novo trava a Revisão) e 1 menor (aviso de classe que fica na tela), com o Esmeril. Aceitos: NPC sem saldo de atributo; "Passo N" sem total enquanto não há raça e classe.
- FE-90 revisado (Cotovia): segredo do Mestre protegido; 1 ajuste (painel fixo não relê depois de editar) + apoio lido pelo leitor de tela. Vai com a junção das tags.
- FE-111 testado em uso (Vigia): 8 de 10 passaram; falhas e incômodos viraram FE-145, com o Esmeril, na mesma branch. FE-111 e FE-145 integram juntos.
- Para o dono, na revisão dos valores padrão: kit da raça + kit da classe somam cerca de 24 kg e um personagem novo carrega 8 kg por ponto de Força, então NPC e personagem de Força 1 já nascem com Agilidade −5.
- BE-77 aprovado e integrado (9a36b8de); não publicar sem o BE-79. BE-73 entregue (f78e9128), revisão junto com o BE-76. BE-76 com o Alento. BE-79 com o Tratador assim que o BE-75 for aprovado.
- FE-110 com os 3 ajustes (até c5b3f8d1). Decidido: o guard volta a mandar para a lista quem não tem jogo aprovado (teste de app.routes já dizia isso). Depois, revisão Opus dos guards e da troca de conta com o Ferrete.
- FE-103 entregue e visto (9edd4b7a): extras aceitos (Como funciona, endereço, abas da administração). Revisão com a Cotovia (vida da chave). FE-104 com o Telégrafo, mesma branch, contrato no BE-68 já integrado; publicar os dois juntos. App do ChatGPT, do Gemini e do Muse dependem do login por OAuth (BE-72). BE-66 é 187b2c50.
- BE-66 revisado (Ferrete): acesso certo; 2 ajustes no servidor com o Sarrafo (avisar toda a mesa; foto de não aprovado) e 1 na tela com a Claraboia (sempre redesenhar, tira a localização). Não publicar BE-66 sem o FE-101.
- Dono (25/12 ~17:25): fechar o acesso direto ao servidor (com o Cais), contato das páginas = contato@hydroon.com.br, e atualizar o Hibernate já: BE-78 antecipado, builder Opus, branch fix/be-hibernate.
- FE-103 revisado (Cotovia): 2 ajustes (Esc com a chave na tela; erro fora da vista no celular), com o Telégrafo antes do FE-104. Troca de conta em outra aba: limite do app todo.
- FE-111 com os ajustes (01b4536f), entra na junção quando o Vigia largar wt-ajuste. BE-84 e BE-87 prontos (64e48810, 66183991); revisão Opus dos dois com o Ferrete. BE-85 segue com a Escora. BE-78 em construção pelo caminho aprovado (persister próprio + teste que varre as associações).
- OPS-13 feito pelo Cais com ok do dono (acesso direto fechado e provado de fora). BE-75: 3 ajustes + 1 com o Alento; BE-79 espera.
- FE-100 e FE-94 testados em uso (Vigia): passaram; menu de linha cortado embaixo e o Painel com 416 px vazios em 1920 viraram FE-146 (Builder FE - Escudeiro). Tratador dispensado; BE-79 vai para outro builder. FE-111 com ajustes entrou na junção.
- BE-85 integrado (9b68e176 no servidor, d01373c4 na junção das telas). Fila menor: estágio de produção do Dockerfile das telas não termina (não é usado pelo site).
- Pedido do dono: bônus em todo personagem e NPC, recolhido por padrão, com o d20 = FE-147 (substitui o FE-114). Parte 1 com Builder FE - Ourives, parte 2 com Escudeiro depois do FE-146.
- Dono pediu UI/UX nos bônus do Painel e dos NPCs: Analista - Miçanga (Opus) desenha; a parte 2 do FE-147 espera.
- QA-20 parte 1 integrada (13c2648f): curto na frente, sem cobertura no dia a dia, metade da memória em até 3 classes, `testar.sh`. Telas em medição.
- Dono: aptidões e vantagens também visíveis e fáceis em todo personagem e NPC (menos usadas que os bônus). Acrescentado ao FE-147, com a Miçanga.
- DOC-1 etapas 1 e 2 aceitas e integradas (docs/wiki f56abc69, docs/readme 13a8abd2). Etapa 3 (arquitetura) com o Cronista. Fila menor: `calculo-ficha.casos.spec.ts` procurar também a pasta com o nome público do repositório; `app-form-field-error` com cor escrita contra o PADROES-UI; `NgTemplateOutlet` sem uso em StepAtributos.
- BE-76 pronto (ca76a4e9): revisão 3a de BE-73 + BE-76 com a Vedeta, junto do ajuste do BE-75. FE-110 guard pronto (c60969d8): revisão com o Ferrete, depois do limite.
- Desenho dos bônus, aptidões e vantagens na linha aprovado por mim (Miçanga dispensada): `ux/PROPOSTA-BONUS-NA-LINHA.md` e demo enviada ao dono. Parte 2 do FE-147 liberada para o Escudeiro. Novo FE-148 (aba Vantagens no celular).
- BE-86 parte 1 pronta (6dbef271), em revisão 3a (Vedeta, Opus). A consulta antiga de Mestre foi apagada: as branches abertas que a usam precisam trocar na junção. NÃO enviar esta branch ao GitHub antes de publicar. Fila menor: Mestre não pode sair do jogo se for o único.
- Pedido do Mestre da mesa (trazido pelo dono): renascimento e ascensão. Análise com Analista - Fênix (Opus), `pacotes/ANALISE-RENASCIMENTO.md`.
- BE-84/87 revisados (Ferrete, Opus): 1 ajuste (IPv6 pela faixa) com a Escora; depende do Spring 4.2.1, já integrado. Cais confere se o servidor vê o endereço de cada pessoa pelo Worker.
- DOC-1 etapa 3 (wiki, arquitetura) aceita e integrada (6901c044). Publicar a wiki só depois das telas novas no ar. Etapa 4 (regras do sistema) com o Cronista. FE-86: conferir o link dos termos na tela de entrada.
- FE-110 revisado (Ferrete, Opus): guard aprovado em 72 combinações; ajuste da troca de conta em duas abas e link no papel certo com o Cabrestante.
- QA-20 integrado (a84e1d13 e f798e56b na junção das telas). Relojoeiro dispensado; a medição final da suíte faço eu ao rodar as completas. Segunda vaga: não, por memória. Fila menor: Hibernate conferindo objetos antes de cada consulta toma metade da suíte do servidor.
- FE-88 e FE-102 com os ajustes (40a1d89, a31f7c4): reconferência com a Cotovia. Iluminura faz a junção tags + detalhar (FE-90) com o ajuste pendente.
- FE-116 parte 1 pronta (c6666054), aba Dados: revisão com a Cotovia; Pião segue para a parte 2 (dados 3D, opção A). FE-88/FE-102 aprovados.
- Renascimento e ascensão analisados (Fênix, dispensada): BE-88 a 91, FE-149 a 151; BE-92 só se o Mestre mudar as dúvidas 1 ou 2. Ordem no resultado da análise. Dúvidas 1 e 2 têm de ser respondidas antes de publicar.
- FE-130 fase 1 aceita (Rotor, dispensado; prova/optimus fdaa277e, provas em entregas/rotor-provas): ir até Optimus 2 com Angular 22, sem nenhuma branch de tela aberta. Fase 2 com revisão Opus e teste do Vigia. Esteira precisa de Node 22.22.3 ou mais novo.
- FE-116 parte 1 revisada (Cotovia): sorteio justo aprovado; 1 ajuste de toque (44 px na regra comum, `.p-togglebutton`) com o Pião.
- FE-95 pronto (3c49f27a): revisão com a Cotovia.
- FE-95 aprovado (Cotovia) e, com o FE-110, junto em fix/fe-juncao-7. Vigia deve conferir a troca com personagens e Prospecções em jogo sem a parte. Fila menor: aviso ao trocar de jogo com a edição do jogo não salva.
- 25/12: páginas de privacidade, termos e apresentação publicadas (telas f4da0adc, a partir de b59f28e9), depois de o dono cobrar o que já devia estar no ar.
- Cache passou para a frente: BE-63 (Builder BE - Corisco), OPS-10 (Cais) e FE-89 parte 1 (Builder FE - Centelha) em paralelo. O BE-64 passa a vir depois do BE-63.
- Lote 1 (ordem do dono, 25/12: "já sobe o que dá para subir"): telas 70bad734 (fix/fe-juncao-7: FE-94, 95, 100, 110, 111, páginas públicas, aba Dados); servidor em pub/lote-1 (sem companheiros; com limite do login, imagens, tags, Insólitus secreto e acesso só do Mestre aprovado). Suítes completas e teste do Vigia antes de publicar. Lote 2: menu de configurações, tags e detalhe, nível enche, cache, foto, IA.
- Falta no acesso do Mestre: Mestre único que sai do jogo fica trancado fora; precisa de saída (impedir a saída do último Mestre). Entra na correção que a Vedeta montou.
- DOC-1 etapa 4a integrada (eeffb488); 4b (níveis e pontos, itens e carga, condições) com o Cronista. BE-73 e BE-76 aprovados (Vedeta).
- DECISÃO DO DONO: no jogo padrão, subir 27 de 28 vantagens é de graça depois do nível 1 (modo "número é o custo total" com preço fixo). Saídas: jogo novo nascer em "Cada nível é pago à parte" (recomendado) ou fórmulas padrão `nivel * N`.
- Achados do Cronista, a empacotar: 30 vantagens padrão com requisito só no texto (ver BE-64 e BE-91); `custo_base` vale 0 na compra; prévia aceita `base` em bônus e salvar recusa; aviso "sigla não existe" para sigla de vantagem; Riqueza com texto diferente do preço; Glória diz "anotado pelo Mestre" e não há onde anotar.
- BE-65 ajustes aprovados (70b82d05, Ferrete). Fila menor: sigla secreta igual ao nome de vantagem comum (registrar primeiro as visíveis); nome próprio do dado aparece no NPC liberado (dono decide).
- Dono explicou a escada: 5 renascimentos (4 prospecções de d4 a d12) e 5 ascensões (dado junto do d20 em toda jogada), número da sorte e tabela de críticos (documento a receber). BE-88 a 92 e FE-149 a 151 EM ESPERA até a segunda análise (ANALISE-RENASCIMENTO-2, Analista - Crisol).
- PRIORIDADE DO DONO (25/12): renascimento, ascensão e Glória ("na ascensão o que muda é a conquista da glória"). O texto escrito do Mestre ainda vem. Glória já tem coluna em FichaBonus, sem tela para anotar.
- Vigia: lote 1 das telas (70bad734) sem nada que impeça publicar. Menor: personagem novo nasce acima do peso só com o kit; duas mensagens no link de ficha sem acesso.
- DOC-1 etapa 4 completa (98c2f20b), Cronista dispensado. DECISÃO DO DONO: (1) dano com vida máxima reduzida por condição custa mais do que parece (5 de 6, envenenado mostra 1 de 1, toma 1, curado fica 0 de 6; hoje é de propósito); (2) Envenenado (Vigor −5) quase mata personagem de nível baixo; (3) 40 itens padrão sem requisito de atributo; sem limite de peças equipadas.
- Suíte do servidor: 28 ambientes de teste não cabem mais em 1 GB (parou de andar); -Xmx1536m em pub/lote-1.
- FE-152 (Glória com botão e lista próprios) em construção: Builder FE - Láurea, fix/fe-gloria. Correção: a Glória já se anota por Ajustes do Mestre > Tipo, só estava escondida.
- BE-93 (escada de 5 renascimentos e 5 ascensões, dado da ascensão, número da sorte) em construção: Builder BE - Obelisco, fix/be-escada, sobre ca76a4e9; trazer os ajustes do BE-75 depois. Revisão Opus. BE-88 fica quase todo substituído.
- BE-94 (anotar etapa e 4 prospecções; depois do BE-93, com o Obelisco) e FE-153 (dado da ascensão e número da sorte na tabela do d20; depois da parte 1 do FE-147) prontos para construir.
- FE-154 (escada em Regras do jogo; depois do BE-93), FE-155 (etapa e prospecções na ficha; depois do BE-94) e FE-156 (rolar com a ascensão; depois de FE-153, FE-116 parte 2 e FE-117) prontos. 154 e 155 podem andar juntos.
- Lote 1: suíte das telas 4155 (1 ajustada e repetida); servidor 2101, 26 erros numa classe só, por ambiente de teste fechado que apaga as tabelas comuns do H2 (mais de 32 ambientes). A arrumar (QA-21): menos ambientes diferentes ou um banco por ambiente.
- Análise da ascensão completa (Crisol, dispensada). Ordem: FE-152, BE-93 → BE-94, FE-153, FE-154 → FE-155; depois BE-91, FE-149, FE-156. Recomeço do ciclo (BE-88, 89, 90, FE-150, 151) espera as duas respostas do dono.
- Lote 1 na main do servidor (9e28b2d6, sem companheiros): suíte 2101 (classe que caiu repetida, 36 verdes), 39 em PostgreSQL, subiu sobre banco existente com 45 fichas. Publicação com o Cais; telas (ed811678) logo depois. BE-65, 66 (falta avisar colegas da foto), 86 parte 1 e 87 integrados aqui. IPv6 (d177e380) no lote 2, em revisão.
- Dono respondeu as prospecções: por sessão, começa em 0, ganha uma a cada 20 até o número de faces do dado, o que sobra se perde; no 1 natural a ascensão soma e só anula o erro gastando um uso; Glória a critério do Mestre. Corrige BE-93/94 e FE-153 a 156: ANALISE-RENASCIMENTO-3 (Analista - Zodíaco). Ainda sem resposta: pontos de nível, de vantagem e de aptidão a cada ciclo.
- FE-96 entregue (4842c05f, 117/117; gate RETRY): revisão com a Cotovia. Nomes longos cortados no menu a resolver.
- FE-146 entregue (0b9b645d, 86/86), menos o item 5. Decidido: um aviso por tipo, com desfazer em cadeia; colunas de 37rem para ter duas listas mesmo com "Esperando você" aberto. Com o Escudeiro.
- BE-66 ajustado (75bedb9e): revisão curta com o Ferrete, junto do IPv6. A TELA da foto (FE-101) só publica se sempre redesenhar a imagem (tira a localização) e recusar a que não abre.
- Glória explicada: até 10 por ciclo; o que não ganhou se perde ao renascer; na ascensão só avança com os 10. Com o Zodíaco (ANALISE-RENASCIMENTO-3).
- BE-87 IPv6 aprovado (d177e380). FE-96: 3 ajustes com o Cabrestante. BE-86 parte 2 entregue (6e734a27): revisão com o Ferrete.
- RETOMADA (25/12, 18:38, limite de uso do Orquestrador): servidor do lote 1 (9e28b2d6) sendo publicado pelo Cais; conferir a entrega cais-*-publicado. Só depois, telas: fix/fe-juncao-7 ed811678 num commit único sobre origin/main do front (f4da0adc) e deploy-cloudflare.yml com front_ref completo.
- Prontos para revisar ou juntar no lote 2: IPv6 d177e380 (aprovado), BE-73/76 (aprovados), BE-69 7dba3655 (revisar; não enxerga companheiros), foto 75bedb9e e BE-86 parte 2 6e734a27 (Ferrete), FE-96 (ajustes com o Cabrestante). Entregas novas em entregas/ e entregas/lidas.
- Obelisco no BE-93; BE-94 e telas da ascensão com o Zodíaco; cache com Corisco, Centelha e Cais.
- Lote 1 no ar: servidor 9e28b2d6 (37 s fora) e telas fe34a5b5 (run 51852185477; conferir conclusão). OPS-10 pausado sem commit em wt-ops-borda, 28/28 na prova local.
- 19:35: site e servidor do lote 1 conferidos no ar (telas fe34a5b5). Integrados e aprovados: IPv6 d177e380, foto 75bedb9e, sigla em uso 6e734a27.
- Ascensão: BE-94, FE-154, 155 reescritos; BE-93, FE-153, 156 com emenda; novos FE-157 (Glória do ciclo) e FE-158 (encerrar sessão). BE-94 publica junto de FE-157. Obelisco no BE-93 → 94.
- Em revisão: BE-71 e OPS-10 (Ferrete); BE-75, 78, 69 (Vedeta); FE-110, 104, 101, 89-1 (Girassol); FE-152, 147-1, 146, 96 (Cotovia).
- Decidido: o último Mestre não pode sair nem ser removido do jogo; Mestre removido volta como Jogador; conta pendente na outra aba reconhecida por e-mail.
- Dúvidas da ascensão com padrão adotado: o uso que anula o erro é a prospecção ganha com o 20; o máximo é de ganhas na sessão; entrar na 1ª ascensão não exige Glória; quem ascendeu ganha o dado do último renascimento.
- Ao restaurar cópia do banco: desligar a IA antes de reabrir (chaves revogadas voltam).
- BE-74 entregue (c238e49a, só pom, 156 verdes, diff conferido): junta com o BE-78 quando aprovado, uma suíte para os dois. Montagem nativa a repetir na esteira (só o plugin mudou de versão; a nativa está parada).
- FE-147 parte 1: 1 ajuste com o Ourives; a releitura precisa distinguir bônus de aptidão. BE-64 começou (Escora, sobre 325cb17d). OPS-10: as três chaves do cache chegam à ficha-api pelo Coolify.
- FE-147 parte 2 entregue (588e34ac, 230/230): prints vistos, 3 retoques com o Escudeiro; revisão com a Cotovia. Essa branch entra por squash (commits antigos com linha de coautoria).
- BE-93 entregue (2b135252, 207 verdes, PostgreSQL sobre esquema antigo ok): revisão com a Vedeta, prioridade. Obelisco no BE-94.
- BE-73, 75 e 76 aprovados e integrados (32841c00), compilando. Junção de 19:36 (BE-86 + companheiros) não compilava: corrigida em 65a5b764. Regra: compilar com testes antes de gravar toda junção.
- BE-71: 2 ajustes pequenos (Ferrete), com o Tabelião. OPS-11 (endereços da IA no Worker) com o Cais, branch fix/ops-ia sobre a borda. Wiki: 12 páginas prontas em docs/wiki, espera o dono salvar a primeira página no GitHub e dar o ok.
- FE-152 aprovado e integrado (95a515ee). Lote 2 das telas começa aqui.
- FE-96 aprovado e integrado (26627034), tsc limpo.
- BE-78 (1cb0fa0c) e BE-74 (c238e49a) integrados, compilando; suíte inteira no fechamento do lote 2. BE-93: 1 ajuste (Ameaça de ficha antiga com renascimento), Cais contando se há alguma em produção. FE-154 entregue (fe433ee8): revisão com a Cotovia. Perguntas da ascensão entregues ao dono para o Mestre.
- BE-93 aprovado e integrado (2b135252): nenhuma ficha em produção tem renascimento (contagem do Cais), então a ressalva da Ameaça antiga não se aplica. FE-110: 1 ajuste (conta pendente em outra aba), com o Cabrestante.
- FE-116 parte 2 entregue (ac412ef4, dados 3D; 239 kB só ao rolar, 56 fps com 12 dados). Falta prazo de cache em /dados/* (_headers), com o Pião; revisão com a Cotovia. Depois Pião no FE-117.
- FE-101 aprovado e integrado (219a79dd) com imagens e tags (FE-88) e o texto de privacidade; 670 testes dos arquivos da junção. FE-89 parte 1: 4 ajustes, com a Dracena (nova). Os três pontos de dado errado: papel que mudou, erro 4xx depois de salvar, Insólitus revogado na primeira carga.
- FE-153 entregue (e6c51d84, 164/164): revisão com a Girassol (quem vê o número da sorte). FE-120 começa com o Ourives em fix/fe-ficha-partes (peças do dado já dentro; depois FE-121, FE-113, FE-112 itens 6 e 7).
- FE-103 aprovado; FE-104 com 1 ajuste (link "outra proposta" não troca a tela), com o Cabrestante em fix/fe-ias-conectadas.
- FE-159 (cor dos dados por pessoa, pedido do dono): com o Pião em fix/fe-dados, antes do FE-117.
- FE-154: 1 ajuste pequeno (campo apagado fica vazio), com a Láurea. FE-116 cache 47348e2c aceito.
- Aviso de contas esperando solto no iPhone (print do dono): corrigido em 01f9d53d, conferência com o Vigia. FE-104 ajustado (edba6104): reconferência com a Girassol.
- FE-89 parte 1 ajustado (2a0742b0): reconferência com a Girassol. FE-124 (subir de nível, telas do BE-75) com a Dracena, branch fix/fe-subir-nivel: publica junto do servidor.
- FE-153: 1 ajuste (campo do dado com mais de 12 faces), com o Ourives em fix/fe-ficha-partes. Na junção com fix/fe-escada: `renascimento` em `FichaResumo` aparece duas vezes, ficar com um tipo só. No Painel, passar `[daFicha]` à gaveta depois de juntar. ced10b6b tem linha de coautoria: publicar sempre por commit único.
- BE-95 e FE-160 (pedido do dono): conta liberada pelo administrador entra direto em qualquer jogo; aprovação do Mestre vira chave por jogo, desligada por padrão; banido continua fora. BE-95 com o Ferrolheiro depois do BE-86 parte 3; FE-160 com o Cabrestante em fix/fe-entrar-direto.
- BE-69: 1 ajuste (corrida no desfazer: travar os NPC antes de conferir), com o Corisco depois do BE-63. Administrador fora do jogo continua recebendo 403 com NPC, igual à criação fora da IA. Vedeta segue no BE-94 quando chegar.
- BE-63 completo (325cb17d, d20107b7, 217 verdes, contrato final): revisão com a Vedeta. CACHE_* chegam pelo Coolify, sem mexer no arquivo de produção.
- FE-145 entregue (01a7318e, partes A e B, sem gate): revisão com a Cotovia. FE-122 e FE-123 (criação) com o Esmeril em fix/fe-criacao-curta (d73bea4f, já com o FE-145).
- Painel (588e34ac): 3 ajustes com o Escudeiro. NPCs ao trocar de jogo: conferido, o layout já recria a tela.
- FE-147 e FE-146 finais (7df1e8e2, PRONTO, 235 verdes): conferência dos 3 ajustes com a Cotovia, entra por commit único. Dono mandou publicar só o cache: publica/cache (f0f80c24) e publica/fe-cache (943cb552) montadas sobre o que está no ar; faltam as três revisões.
- FE-89 parte 1 APROVADO (2a0742b0). FE-103 e FE-104 APROVADOS (edba6104): entram com o BE-71. FE-90 na junção de tags (6bf165d6, 807 verdes) e FE-157 (0eba08c5, com o item 5 e o ajuste do FE-154): revisão com a Girassol. FE-91 com a Iluminura, FE-155 com a Láurea (contrato do BE-94), FE-125 com o Escudeiro.
- BE-79 entregue (721c7e8c, 07064dd8, b5147f70; 406 com 3 falhas herdadas de MestreForaDoJogo, consertadas em aa29c3ef na fix/be-chaves-ia): revisão com o Ferrete depois do cache. BE-80 com o Alento.
- BE-63 APROVADO; OPS-10 aprovado com correção (resposta cortada não vira cópia, 01fd89af / e7f67512). Publicação só do cache, autorizada pelo dono em 25/12: servidor 0bcaa58c na main, telas em seguida. Volta: 9e28b2d6 e fe34a5b5.
- BE-86 parte 3 entregue (aa995691): revisão com a Vedeta. Texto do 409 não pode mandar passar o jogo, porque não existe essa rota: ajuste junto do BE-95. A perguntar ao dono: passar o jogo a outro Mestre.
- FE-116 parte 2: 1 ajuste (pasta public/dados com o mesmo nome da tela; vira public/dados-3d), com o Pião junto do FE-159.
- FE-110 final (7618b350, a434330e; 2072 verdes; gate RETRY por área sensível): reconferência com a Girassol.
- **NO AR (25/12, 20:15): cache.** Servidor 0bcaa58c (46 s fora; cópia ficha-20261225-230540Z.dump; volta 9e28b2d6), telas 386640a1 e Worker (run 51862329614). Não testado com conta logada. Na branch das telas: 705f5530 (cache e dados 3D 1c8e2170).
- BE-79 APROVADO (exige aa29c3ef, que vem com o BE-71). Dono morto e companheiro vivo podem ficar com níveis diferentes: a perguntar ao dono.
- BE-71 junção e ajustes (01afdabe): revisão final com o Ferrete. BE-72 com o Tabelião.
- Integrados no servidor: cache (d20107b7, e7f67512) e BE-79 (b5147f70), em 02cc8c4c. FE-110 APROVADO e integrado (4cc4e6e8). FE-90 na junção de tags APROVADO, em junção. FE-157 e ajuste do FE-154 APROVADOS (0eba08c5): publicar com o BE-94; sugestão 1 (caixa já marcada) com a Láurea no FE-155. BE-72 com o Caduceu (fix/be-oauth-ia), Tabelião dispensado.
- FE-90 (detalhar) e FE-116 parte 2 integrados nas telas junto do cache; 470 testes da junção verdes. Aviso de contas no cabeçalho conferido pelo Vigia em WebKit. A conferir no QA do lote: painel do detalhe relê depois de editar, com o cache ligado.
- FE-145: 1 ajuste (aviso de pontos da troca não some depois de gravar), com o Esmeril dentro da fix/fe-criacao-curta. O voltar-fecha já está certo na ponta das telas.
- FE-125 entregue (29c5a81f, f5a9ff72, cd3a054a em fix/fe-avisos; gate RETRY): revisão com a Cotovia. Painel (7df1e8e2) APROVADO, em junção.
- Painel (FE-146/147) integrado nas telas (281 verdes). Falta passar [daFicha] à gaveta dele quando entrar a fix/fe-ficha-partes.
- BE-86 parte 3 APROVADO e integrado (20cbf7c0, varreduras 24 verdes). Nome do Mestre na lista pública com um banido: junto do BE-95.
- BE-69 ajuste aceito (b785cf68, PRONTO). O Corisco junta com fix/revisao-geral e cobre companheiros antes de integrar; investiga o teste herdarNome, que falhou uma vez em PostgreSQL.
- FE-125 APROVADO com o ajuste (56b79190), em junção. FE-160 entregue (4c68edcb): revisão com a Cotovia; publica com o BE-95. Voltar no Painel, jogo e mural corrigido (7fd8be4e). Escudeiro e Cabrestante dispensados.
- BE-72 Etapa 0 passou (H2 e PostgreSQL). Decisão do Orquestrador: opção A (renovação de 30 dias para cliente público pelos pontos de extensão do Spring) e renovação antiga reapresentada derruba a conexão. Exige revisão de segurança em Opus.
- FE-120 entregue com o conserto do FE-153 (d1128be9, e17c88b4, 0a68dd08 em fix/fe-ficha-partes). Medida aceita: 1.362 px a página. 3a com a Girassol, 3b com o Vigia. Ourives junta a ponta das telas e segue no FE-121. Busca de aptidões só acima de 8.
- BE-80 entregue (466bd78b em fix/be-companheiro-nivel; 3 falhas da base já corrigidas na principal): revisão com a Vedeta. Alento junta a principal e segue no BE-81.
- FE-160 APROVADO (4c68edcb), em junção; só tem efeito com o BE-95. OPS-11 entregue (a7bc1194 em fix/ops-ia, nada publicado): revisão de segurança com o Ferrete, depois do BE-71. Antes de publicar: BE-71 no ar, porteiro com os 8 endereços, exceção no painel da Cloudflare (dono).
- FE-124 entregue (5 commits até ea083d30 em fix/fe-subir-nivel): revisão com a Cotovia. Publica com o BE-75.
- OPS-11: porteiro (9838dcba) e passo a passo do painel prontos. Nada aplicado.
- FE-124: 2 ajustes com a Dracena. BE-96 aberto (pontosSomamNoAtual no resumo), com o Ferrolheiro depois do BE-95.
- FE-120 3b (Vigia): passa; 3 melhorias com o Ourives (Sorte com cara de botão, seletor fixo ao rolar no celular, contagem no botão do computador). Voltar na última parte vista fica como está.
- FE-155 entregue (babde91c, f4ce5951, 610cff0b em fix/fe-escada; 346 verdes): revisão com a Cotovia. Láurea junta a ponta das telas e cobre os testes que faltam. Publica com o BE-94.
- FE-120 e o conserto do FE-153 APROVADOS (Girassol 3a, Vigia 3b). Integra quando o Ourives entregar os ajustes já com a ponta das telas.
- FE-122, FE-123 e ajuste do FE-145 entregues (até be9caeb4 em fix/fe-criacao-curta; 22 toques, aceito): 3a com a Girassol, 3b com o Vigia. Esmeril ordena o resumo de bônus e junta a ponta das telas.
- BE-71 APROVADO e integrado (01afdabe + trava em deletarJogo; 105 verdes). Fórmula fora do log em CargaService. FE-103/104 em junção.
- FE-103/104 integrados nas telas (238 verdes), com Propostas da IA no menu novo.
- FE-124 APROVADO e integrado (325d69fd). Precisa do BE-96 antes ou junto. Dracena dispensada.
- BE-80 APROVADO com 1 conserto pronto (Vedeta): Alento aplica na junção, antes do BE-81. FE-143: avisar antes de voltar ao nível do dono, porque apaga o XP próprio.
- DECISÃO DO DONO (25/12): dado rolado no aplicativo hoje não impacta nada no jogo. Conferido: aba Dados e FE-117 não gravam. FE-156 perdeu as frases de erro crítico e "Registre em Tirei 20" e foi para o fim da fila. "Tirei 20" continua sendo anotação manual do dado físico.
- FE-155: 1 ajuste (o "Desfazer" não pode usar lista antiga de ganhos), com a Láurea.
- Criação 3b (Vigia): passa do zero à ficha, com achados. Abertos FE-161 (retomar no passo certo, peso à vista, etc.) e FE-162 (NPC mostra o que a raça dá), com o Esmeril, nessa ordem. Vigia livre.
- Para o dono, na revisão dos valores padrão: descrição da raça Karzarcryer diz "+8 Resistência, −3 Percepção", mas os bônus dizem "+24 Vigor". Guerreiro padrão começa com 27,38 kg para um limite de 16.
- BE-96 integrado (566ec8d5; 36 verdes).
- BE-80 integrado (b537ac85).
- OPS-11 APROVADO (a7bc1194, Ferrete: 84 conferências, 64/64). Cais faz 4 reforços pequenos antes de eu juntar. Nada publicado.
- Criação 3a (Girassol): APROVADA com 1 ajuste de uma linha, com o Esmeril, antes do FE-161. Pergunta ao dono: arma de duas mãos impede escudo? Hoje nada confere (requerDuasMaos só é guardado); Atlas tem quatro braços.
- FE-159 entregue (b50188e3 em fix/fe-dados, PRONTO): revisão com a Girassol. Sem desenho simples: decisão do pacote estava errada, aceito como está. Pião segue no FE-117.
- FE-163 aberto (d1000 como três d10, ok do dono), com o Pião depois do FE-117.
- FE-121 entregue (até b26ff48d em fix/fe-ficha-partes): 3a Cotovia, 3b Vigia. Ourives faz o rodapé observar o número da vida e segue no FE-113.
- BE-64 entregue (até f1fa5258 em fix/be-requisitos-aptidao, PRONTO): revisão com o Ferrete (Opus). Escora junta a principal e depois pega o BE-91.
- BE-94 entregue (46241141, e1c6b85b, 64fb9863, c5fa0047 em fix/be-escada): revisão de segurança com a Vedeta (Opus); Obelisco junta a principal. FE-155 com o ajuste (f704c351) em junção. Láurea segue no FE-158.
- FE-159: 3 ajustes com o Pião (contraste medido no dado desenhado, conta do aviso em Minha cor, mesa vazia ao fechar a gaveta). Osso com número preto, decisão do Orquestrador.
- FE-154, FE-155 e FE-157 integrados nas telas (89567b18, 466 verdes). Só publicar com o BE-94.
- OPS-11 integrado (fbe4a36a; 67 testes da borda e tsc verdes já com a junção; reforços 11516935 conferidos pelo Orquestrador). Nada aplicado no servidor nem na Cloudflare. Ordem ao publicar: servidor, porteiro, painel, Worker.
- FE-121: 3a da Cotovia com 1 ajuste pequeno (observador se refaz quando a barra aparece), com o Ourives junto do rodapé. 3b com o Vigia.
- FE-121: 3b do Vigia (combate simulado) passou na ordem nova e achou 5 ajustes: viraram o FE-164 (Ourives, antes do FE-113). Rolar direto do bônus já é o FE-117.
- FE-163: prints do d1000 conferidos e enviados ao dono; faltam commit, testes e gate (Pião).
- BE-72 entregue (b4434c88, 4486b9eb, dc2eef7c em fix/be-oauth-ia; 272 H2, 76 PostgreSQL, inspetor oficial ok). Devolvido ao Caduceu por um ponto: códigos e tokens não podem ficar legíveis no banco nem nas cópias; depois, revisão de segurança com o Ferrete. Gate 0,89 aceito com revisão obrigatória. Renovações simultâneas derrubarem a conexão: aceito. FE-105 aberto com o Sabiá.
- BE-97 aberto com o Ferrolheiro, depois do BE-95 (pacote na pasta local). Próximos livres: BE-98, FE-165.
- FE-158 entregue (5b7b1fb0 em fix/fe-escada, 94 verdes): 3a Cotovia. Ajuste meu: a ação não pode depender de rolar a lista; GET da sessão passa a dizer temRenascido (Obelisco no BE-94, Láurea na tela). QA da ascensão inteira com o Vigia quando sair a junção do BE-94.
- Corte para publicar agora (ok do dono, 25/12): servidor aaa6fe51, telas 3c0b7335, sem ascensão, sem BE-97 e sem passos da IA. Suíte inteira e QA em andamento; Cais sem impedimento.
- Limpeza (pedido do dono): 52 worktrees já integradas ou paradas removidas, branches mantidas; Girassol dispensada. Ficou `small-config-tests` (Copilot), aguardando ok.
- Aviso de CSP do beacon da Cloudflare: inofensivo; não afrouxar a CSP. O dono desliga o Web Analytics automático no painel.
- FE-164 entregue (674e5a7c, d4d5b4ea): decidido "Para rolar" antes da Essência no celular e frase do item "O efeito não é aplicado sozinho."; 3a Cotovia depois do FE-158. Entra no próximo lote.
- Corte: suíte das telas 4616 verdes (3c0b7335); servidor 2316 verdes (cfc153e8, só testes mudaram desde aaa6fe51). Falta o QA do Vigia para publicar.
- Corte: QA do Vigia sem impedimento (banco antigo sobe igual, jogador em 390, Mestre em 390 e 1440). Pode esperar: avisos patchState no console, telas da IA sem entrada de menu, Poção de Cura do padrão sem efeito cadastrado; companheiros ainda sem tela. Publicando.
- BE-94: 3a da Vedeta com 3 ajustes pequenos (Obelisco); BE-98 (pacote na pasta local) vai junto. Aviso na tela quando a Glória máxima for menor que a exigida: Láurea. Próximos livres: BE-99, FE-165.
- Criação curta (FE-122, 123 e 145) integrada nas telas (2f83f059, 2023 verdes na própria ponta). Esmeril segue no FE-161 e FE-162. Próximo lote.
- FE-158: 3a da Cotovia com 1 ajuste (não dizer que encerrou quando o servidor não encerrou), com a Láurea junto do temRenascido.
- Publicação do corte: main do servidor em 70d408d9, cópia do banco e marca de volta feitas. Parada no Redeploy: a trava da sessão do Cais exige o ok do dono no terminal dele. Telas (f60ce23a) prontas e NÃO enviadas; só depois do servidor.
- FE-164: 3a com 2 ajustes (tirar a frase do dano, que o servidor nunca produz: erro do pacote; condição sem detalhe não vira botão), com o Ourives. Depois integrar FE-121 e FE-164 e abrir as telas dos companheiros (FE-140 a 144).
- BE-81 modelos de companheiro entregue (8c9d48a5, 228 verdes): revisão Opus com a Vedeta. Cópia de companheiro morto e recadastro de modelo: aceitos como estão.
- BE-95 entregue (a4330cc1, 5ec89b70, 07b3b224): a falha do Custo de vantagem já está corrigida na principal (cfc153e8, era só o teste). Revisão Opus com a Vedeta, na frente do BE-81. Ferrolheiro segue no BE-97.
- FE-163 (d1000) APROVADO (Cotovia, 74d48ff8); integra junto dos ajustes de cor do FE-159. Conferir na junção o pacote inicial das telas (317,6 → 346,1 kB).
- BE-72: códigos, tokens e state só em resumo no banco (5f692a11; 125 H2 e 78 PostgreSQL; teste lê todas as tabelas). Revisão de segurança com o Ferrete, depois do BE-64. Sabiá pode provar a tela do FE-105 contra esse servidor.
- BE-64: 3a do Ferrete com 2 ajustes (desfazer exclusão de aptidão pela IA; trava ao trocar condições), com a Escora. Desfazer com condição: recusa com frase clara, decisão do Orquestrador. Segredo não vaza em nenhuma leitura.
- 22:12 Redeploy da ficha-api (70d408d9) clicado pelo Orquestrador com o ok escrito do dono neste terminal; Cais confere. FE-121/164 integrados (ffcdecdc, 278 verdes). FE-91 entregue (6276fd53), revisão com a Cotovia.
- Pedido do dono: catálogo de itens padrão (fichas/ITENS-PADRAO.md). Mascate (Opus) analisa e propõe; construção só depois do ok do dono na lista.
- Companheiros nas telas: Quimera no FE-140 e depois FE-141 (fix/fe-companheiros, sobre ffcdecdc).
- Integrados: BE-69 (158c5e33, 58 verdes) e cor dos dados + d1000 (telas 18e54a86, 58 verdes). Kits de aventureiro no pedido do Mascate.
- **PUBLICADO 25/12 22:20**: servidor 70d408d9 (36 s fora), telas f60ce23a. Volta: servidor 0bcaa58c, telas 386640a1. Conferido sem login; login completo é do dono. IA desligada.
- **Autorização permanente do dono (25/12)**: "pode fazer deploy sozinho SEMPRE quando terminar as coisas". Lote terminado, suítes verdes, QA e cópia do banco: publicar e avisar.
- BE-81: 1 ajuste da Vedeta (cópia de companheiro morto cresce até o nível do dono; aceito, muda a decisão anterior), com o Alento.
- FE-158 ajustado (5855a08a, 121 verdes): integrar e provar com o BE-94. FE-113 entregue (db0575c6): no celular, 2 aptidões em vez de 4, para a Essência não descer; 3a Cotovia.
- BE-72 APROVADO na revisão de segurança (Ferrete); 3 reforços com o Caduceu antes de juntar. Tela (FE-105): destaque no endereço de retorno, aviso de quem começou a conexão e botão sem duplo clique.
- BE-97 entregue (61f8391c, 101 verdes): revisão Opus com o Ferrete. Ferrolheiro livre: aguarda a revisão do BE-95.
- Catálogo de itens: proposta da Mascate enviada ao dono (150 itens, 13 kits, preço em pratas nos jogos novos). BE-99 a 102 e FE-165 a 168 escritos; BE-99 espera o ok na lista e nos preços. Livres: BE-103, FE-169.
- FE-91, FE-113 e FE-158 APROVADOS (Cotovia); junção em andamento. FE-97 com a Láurea, depois o FE-98.
- BE-95: 2 ajustes da Vedeta (trava em aprovar, recusar e cancelar; texto da rota) e fechar a saída do banido que é Mestre, com o Ferrolheiro.
- FE-105 pronto (54aa4196). Decisão: NÃO afrouxar form-action. O aceite vai por fetch e o servidor devolve o destino em JSON (Caduceu); a tela navega (Sabiá).
- Telas em 05e79315 (FE-91, FE-113, FE-158; 292 verdes). Vigia adianta o QA do próximo lote: criação curta, Sessão nova, cor dos dados, d1000 e detalhe nas listas.
- FE-112 itens 6 e 7 entregue (a68bf8de): bônus com dado na Sessão e na Ficha. 3a Cotovia. Ourives segue no FE-115. Essência a 1030 px em 390 com 1 condição: o rodapé cobre; ver com o QA.
- FE-161 entregue (cd59f62a, 412 verdes): achados do teste de uso na criação. Aceitos: carga vinda do servidor, NPC abre nos atributos como antes. 3a Cotovia depois do FE-112; Esmeril segue no FE-162.
- BE-72 final (f576b0e4; 197 H2 e 92 PostgreSQL): 3 reforços, login novo não reabre autorização antiga, destino em JSON. Falta o Ferrete olhar só a diferença (mexe na falha do login do site); depois integrar. Sabiá liberada para a prova final.
- FE-161: 3a com 2 ajustes (Próximo não prende quem o Mestre reduziu; peso relido na Revisão), com o Esmeril junto do FE-162.
- **BE-94 e BE-98 integrados (ad642009, 112 verdes na junção; 322 H2 e 37 PostgreSQL na ponta).** Vedeta confere a diferença. Próximo: jar de QA com a ascensão e o Vigia no ciclo inteiro.
- QA lote 3 parte 1 (Vigia): Sessão, dados, detalhe em 21 listas e criação passaram. F1: "Recuperamos o que você tinha preenchido" com formulário vazio, com o Esmeril.
- FE-112 APROVADO e integrado nas telas. QA ligado com a ascensão (qa-lote3.jar) sobre o banco antigo ficha_ux.
- FE-97 construído (45e178f2). Decisão: lista de até 2 colunas mantém o teto de 720 com o painel aberto; listas do jogo com 40rem; a meta de vão vira "não piorar"; 56% de altura com a escada aceito. Depois 3a Cotovia e FE-98.
- BE-95 integrado (entrada direta). Ferrolheiro só espera a revisão do BE-97.
- BE-81 integrado (modelos de companheiro). Alento dispensado.
- BE-81 e BE-95 integrados. BE-97 aprovado, retoques com o Ferrolheiro. FE-97 final (75721b8f): Regras em três colunas; 3a Cotovia. PADROES-UI com a largura por tipo de tela.
- BE-94 final APROVADO (Vedeta). Obelisco dispensado.
- FE-115 APROVADO e integrado em fix/fe-juncao-7 (a pasta das telas só avança quando o Vigia terminar). Ourives dispensado.
- FE-161 integrado em fix/fe-juncao-7. Usar sempre o ngc na junção: o tsc não vê erro de template.
- **BE-72 APROVADO e integrado** (conexão das IAs pelo login). Caduceu dispensado. A IA segue desligada; porteiro e painel só com o roteiro local.
- **BE-64 integrado** (requisitos de aptidão). Escora retoma o BE-91 sobre a principal.
- FE-162 entregue (76491ad0): NPC novo mostra o que raça e classe dão. Extras aceitos. 3a Cotovia. Suíte inteira do servidor rodando na ponta com BE-94, 95, 81, 69, 72 e 64.
- **QA da ascensão PASSOU (Vigia, 23:00).** NPC renasce: mantido, era erro do meu roteiro (a pergunta está com o Mestre da mesa). Retoques: FE-169 com o Esmeril, entra neste lote.
- FE-105 final (0f9cfa30, 100 verdes; prova com o inspetor oficial e a política publicada): 3a Opus com o Ferrete. Fora do lote que sai agora, a menos que aprove antes.
- FE-92 entregue (90c6caa4, 9a4acb1f; 1570 verdes): telas dos requisitos de aptidão. 3a com a Vedeta (muda quem pode pôr pontos).
- **Suíte inteira do servidor VERDE em bd0bd7de** (2491 testes, 0 falhas, 7 pulados). Falta: FE-169, suíte das telas, varredura, cópia do banco.
- FE-97: produção aprovada; 1 ajuste só no teste (dublê do toast sem `success`). Fica para o lote seguinte, com QA das telas de computador.
- FE-169 entregue (43c03532), juntando.
- FE-169 integrado (86ad6c4b, 248 verdes). Suíte das telas rodando; Vigia com o passe final curto do lote (jar bd0bd7de).
- FE-140 entregue (01c4662e, 20e9efc7, 15dcf89a, 6dabb790; 380 verdes): telas de companheiros, lote seguinte. 3a com a Vedeta depois do FE-92. FE-141 em construção.
- BE-97 integrado, para o lote seguinte (pede variável no Coolify). Commit de publicação do lote 3 já congelado sem ele. FE-162 APROVADO, para o lote seguinte. Ferrolheiro dispensado.
- **Suíte das telas VERDE em 86ad6c4b** (4945, 0 falhas). Commits de publicação congelados: servidor c65d5835; telas em `front-lote3.hash`. FE-162 integrado depois, para o lote seguinte. Esmeril dispensado.
- FE-97 integrado em fix/fe-juncao-7, para o lote seguinte, com QA das telas de computador antes.
- FE-105 APROVADO (Ferrete) com 2 reforços de leitura e 2 sugestões aceitas; com a Sabiá. Ferrete dispensado.
- FE-92 (3a Vedeta): 2 ajustes, com a Iluminura. FE-140 APROVADO; aptidões do companheiro entram no FE-141.
- FE-117 entregue (78dbe243, 550 verdes): rolar o dado na gaveta. Opção A mantida. Pião junta a ponta; 3a Cotovia.
- 23:19: uso do plano em 95%. PAUSADOS até renovar (~00:20): Láurea (FE-98), Iluminura (FE-92 final), Quimera (FE-140/141), Pião (junção FE-117), Sabiá (FE-105 final), Escora (BE-91), Cotovia (3a FE-117). Retomar com "continue de onde parou". Só Vigia, Cais e a publicação seguem.
- **LOTE 3 NO AR, 25/12 23:3x: servidor c65d5835, telas 9c947e0e.** Volta: servidor 70d408d9 (`ficha-api-volta:70d408d9`), telas f60ce23a; cópia `ficha-20261226-022201Z.dump`. Cais conferiu: 0 erros, 84 tabelas, 3 fichas, 2 jogos, 5 usuários, IA desligada. Fora do ar 36 s. Login real não testado.
- Para o lote 4: integrados BE-97, FE-162, FE-97; FE-140 pronto (7402452e, 565 verdes); FE-141 entregue (7f545975, 3a a pedir); BE-91 entregue (d3798ba2, 521 verdes, 3a a pedir, falta pacote do botão da rota nova); FE-92, FE-105, FE-117, FE-98 pausados. Falta: tela não conhece a parte "Companheiros" desligada.
- 00:25: agentes retomados. FE-140 integrado em fix/fe-juncao-7. BE-91 em 3a (Vedeta); FE-117 e FE-141 em 3a (Cotovia).
- FE-105 pronto (b1130bdf); último toque das aspas com a Sabiá. FE-117: 1 ajuste com o Pião.
- FE-141 APROVADO e integrado em fix/fe-juncao-7.
- FE-105 integrado em fix/fe-juncao-7 (depende do BE-72, já no ar). Sabiá dispensada.
- FE-98 entregue (27eb6e19, b8a2ce51; 413 verdes): lista abre com o detalhe no monitor grande. Ocupação de 89% em listas estreitas aceita. 3a Cotovia. Anotado: lista diz "custo 4, 4, 4" e o detalhe "paga 4, 0, 0" em vantagem de custo fixo (ligado ao modo de custo, com o dono).
- BE-91 (3a Vedeta): 3 ajustes pequenos, com a Escora. Publicar SÓ junto com o FE-149, que passa à frente do FE-99, com a Láurea.
- FE-117 integrado em fix/fe-juncao-7. Pião dispensado.
- FE-92 integrado em fix/fe-juncao-7. Iluminura dispensada. Sobra: o servidor mandar o tipo da alternativa (vantagem com nome terminado em número mostra "(tem 0)").
- BE-91 integrado (sai só com o FE-149). Jar de QA do lote 4 montado.
- Vigia no QA do lote 4 (telas a73c00a9, jar 06d5c903). FE-98: 3 ajustes com a Láurea depois do FE-149. BE-99 com a Escora em branch à parte; publicar só com o ok do dono.
- FE-142 entregue (22bf2520, 833a0074): companheiros no Painel. 3a Vedeta. Quimera segue no FE-143, com o alinhamento das barras de vida.
- FE-149 entregue (6de96caa, f3dc00ef; 200 verdes). 3a Cotovia, urgente: segura a publicação do lote 4.
- FE-142 (3a Vedeta): 1 ajuste (rodada mexe em companheiro escondido) e 2 sugestões aceitas, com a Quimera, antes do FE-143. Fica para o lote seguinte.
- FE-149 APROVADO e integrado em fix/fe-juncao-7. QA passa pela compra.
- Suíte do servidor do lote 4 VERDE em 15787b61 (2518). BE-99 entregue (2827e101, 37e87c3b, branch feat/be-itens-padrao): 3a Vedeta; publicar só com o ok do dono. Escora segue BE-101, BE-102 e BE-100 na mesma branch, mais "ícone vazio apaga".
- Suíte das telas do lote 4 VERDE em 56568bfe (5193). Falta o Vigia.
- **QA do lote 4 PASSOU (Vigia, 00:55).** Falta só o passe curto do FE-149 (56568bfe). Commits congelados: servidor cf09eb1e, telas 822c5c4a. Sugestões do QA anotadas: Jogo em 1920 alinhado à esquerda; ordem das etiquetas do NPC muda entre aberturas.
- BE-99 (3a Vedeta): 1 ajuste. Regra decidida no adendo: importar nunca muda o valor; o jogo fica com a menor das duas moedas e converte. Peso com Força 1 (Arqueiro 8,5, Berserker 11, Guerreiro 14,5 para limite 8) vai para a revisão do dono.
- FE-98 integrado em fix/fe-juncao-7, para o lote 5. Láurea no FE-99.
- FE-143 e ajuste do FE-142 entregues (c8b31027, 2c929576, a0e0d398; 1175 verdes): 3a Cotovia. Parte desligada esconde os companheiros (vale o FE-143). Quimera segue no FE-144.
- FE-99 entregue (942a8c6d, 31ceffed; 1209 verdes): 3a Cotovia. Ligar também as gavetas de Painel, Jogo e NPCs fica para depois.
- FE-142 e FE-143 APROVADOS e integrados em fix/fe-juncao-7, para o lote 5. QA olha 1024 com XP próprio.
- **LOTE 4 NO AR, 26/12 01:3x: servidor cf09eb1e, telas 822c5c4a.** Volta: servidor c65d5835 (`ficha-api-volta:c65d5835`), telas 9c947e0e; cópia `ficha-20261226-041949Z.dump`. Cais: 0 erros, 3 fichas, 2 jogos, 5 usuários, IA desligada. BE-97 no ar mas desligado: faltam as duas variáveis (pedido ao dono).
- FE-99 APROVADO (Cotovia). Entregues: frase de irregular e busca da compra (4819a221, a85de277), 3a Cotovia; BE-101 kits (18072c3b), 3a Vedeta; Escora segue no ajuste do BE-99 e no BE-102.
- Lote 5 já tem: FE-98, FE-142, FE-143.
- Frase de irregular e busca da compra APROVADAS (Cotovia): integrar em fix/fe-juncao-7.
- BE-101 (3a Vedeta): 1 ajuste, valorTotal do kit em Long; sugestão aceita (kit sem peça válida não pode ser aberto).
- BE-99 final entregue (77056cd0, 339 verdes): 3a Vedeta. Confirmado: arquivo sem a moeda dos preços não troca as moedas do jogo; 200 com avisos. Tela do aviso: FE-170, Láurea.
- FE-144 entregue (f5e91fef, 44fbbc73; 326 verdes): 3a Cotovia. Falta a chave config.companheiroModelo.tela no AJUDA.md. Última da frente dos companheiros.
- FE-170 EM ESPERA: a Láurea parou certo, não existe tela de importar; o ajuste de preços do BE-99 só vale para quem chamar a API.
- FE-89 parte 2 com a Láurea (adendo no pacote): listas, dois Mestres e fontes, para o lote 6. Revisão Opus.
- FE-99, frase de irregular e busca da compra integrados em fix/fe-juncao-7, para o lote 5.
- FE-144 APROVADO (Cotovia): na junção. **Lote 5 fechado** (só telas): FE-98, FE-99, FE-142, FE-143, FE-144, frase de irregular e busca da compra. Suíte e QA em curso.
- FE-171 (do número à regra no Painel, Jogo e NPCs; arestas dos modelos): Quimera, lote 6.
- BE-101 final (7680c7bb, 47 verdes): conserto provado pela Vedeta, diff conferido. Escora segue no BE-102.
- Lote 5: FE-144 integrado (905d0c16), suíte 5298 verdes, commit congelado b2c8e2bc505ce71179c17ecc766e4d85ab9d53f5. Falta o QA do Vigia.
- BE-102 entregue (b958f496, 510 verdes): 3a Vedeta com prova em PostgreSQL. Escora no BE-100, último da frente de itens.
- BE-102 (3a Vedeta): 2 ajustes: soma acima de 9999 vai para outra linha (hoje perde itens) e não somar em linha equipada. Trava provada em PostgreSQL. Ficha morta aceita kit, igual a adicionar item: fica assim. Anotado: ração nova em linha gasta assume a duração dela.
- BE-99 final (3a Vedeta): 2 ajustes: converter pelo valor da moeda antes da troca; arquivo sem marca não tira a moeda de preço.
- Lote 5 IMPEDIDO pelo Vigia (01:57): FE-99, ir da parcela à configuração deixa a camada da gaveta presa em body e trava a tela. Conserto com a Quimera em fix/fe-gaveta-presa; o commit congelado b2c8e2bc NÃO vale mais.
- FE-89 parte 2: listas (91162a0d) e dois Mestres (4d24c602) entregues; 3a com a Sextilha (Opus, nova). Aceito: dificuldades de NPC e Regras do jogo seguem sem a conferência. Falta fontes e prova de dois Mestres no navegador (Láurea).
- BE-100 entregue (4903170d, 1458 verdes): 3a Vedeta, com PostgreSQL. A tela (FE-166) deve dizer que item apagado volta como estava. Escora nos quatro ajustes.
- Quatro ajustes entregues (38c398f8 kits, 0cafef6c importação; 345 e 36 verdes): reconferência da Vedeta depois do BE-100.
- FE-89 parte 2 (3a Sextilha, Opus): 8 ajustes provados, 4 impedem (resposta atrasada tira a proteção; reabrir não relê; falso conflito quando a resposta se perde; 403 deixa a tela). Todos com a Láurea. Aviso "Sem conexão" com dado guardado: mantém.
- Kits e importação: quatro ajustes APROVADOS (Vedeta). BE-101 e BE-102 fechados. BE-100: 1 ajuste (item restaurado com efeito de alvo excluído derruba a mochila com 500), conserto provado; sugestão aceita: a prévia avisa quando vai criar raridade ou tipo.
- Telas de itens e kits começam: FE-165 sem o download (espera o dono), depois FE-166, FE-167, FE-168. Builder nova, Tabuleiro, branch feat/fe-itens-kits em wt-fe-imagens. Só publica com o ok do catálogo.
- Cópias de trabalho integradas retiradas (branches mantidas).
- QA do lote 5 terminado (Vigia, 02:12): IMPEDE só pela camada presa (FE-99). Antes de publicar também: barras do Painel somem em 1024 (Quimera, mesma branch). FE-98, 142, 143, 144, irregular e busca passaram. Achados menores no acréscimo do FE-171.
- Camada presa consertada na diretiva comum das gavetas (d217ad0e): 3a Cotovia. Faltam as barras em 1024.
- BE-100 APROVÁVEL: ajuste feito (74fd46e4, 104 verdes), reconferência curta da Vedeta. Servidor de itens e kits construído.
- BE-103 (novo, Escora): efeito com alvo excluído derruba a mochila com 500 também na linha no ar, só com dado antigo ou arquivo editado. Cais conta casos em produção, só leitura.
- Contagem do Cais: 0 itens com alvo excluído em produção; BE-103 é proteção. Camada presa (3a Cotovia): 1 ajuste, limpeza num lugar só, sem soltar a rolagem de diálogo aberto.
- BE-100 APROVADO (74fd46e4). Servidor de itens e kits (BE-99 a BE-102) todo aprovado em feat/be-itens-padrao; suíte completa em curso. Entra na linha principal só com o ok do catálogo.
- FE-89 parte 2: oito ajustes e o achado a69ba0de entregues, com prova de dois Mestres no navegador; reconferência da Sextilha, incluindo fontes (4a9fba1c). Lote 6.
- Suíte do servidor com itens e kits sobre a linha principal: 2589 testes, 0 falhas (ensaio d6e0904b). Tipos dos testes das telas: de 69 para 25 erros (30045b72); Láurea termina os 15 arquivos, base para o Angular 22.
- Tipos dos testes das telas: 0 erros (3cd758d1; 700 verdes). selects-obrigatorios não provava nada e foi consertado. Entra comando local "tipos".
- FE-156 (rolar o d20 com o dado da ascensão): Láurea, branch fix/fe-rolar-ascensao, lote 6.
- FE-89 parte 2 (reconferência Sextilha): os 8 resolvidos; 4 ajustes pequenos novos (rede ruim e perda de acesso), com patch testado. Láurea faz antes do FE-156.
- BE-103 entregue (2a699447, 1024 verdes): efeito e pré-requisito com alvo excluído são ignorados na leitura (@SQLRestriction). 3a Vedeta com PostgreSQL. Ao juntar com os itens, usar EfeitosSemAlvo no lugar de ItensDoPadraoService.semAlvo.
- FE-165 sem o download entregue (5f2700a4, 463 verdes): 3a Cotovia. Tabuleiro segue no FE-167.
- FE-89 parte 2 APROVADO: patch da Sextilha aplicado sem mudança (4ed27d63), 4 provas viram teste, 2758 verdes. Entra na ponta assim que o lote 5 for congelado. Sextilha dispensada.
- FE-165 APROVADO sem o download (Cotovia). Pendência: BE-104 (Escora), foto do item no equipamento inicial, e a tela correspondente (Tabuleiro).
- Lote 5: consertos da gaveta (80920fb0) e das barras (7ff9ae17) na junção; suíte, 3a e QA finais em curso.
- Lote 5 congelado de novo: a08ba830 (origem 2b04301b, suíte 5308 verdes). FE-89 parte 2 integrado em fix/fe-juncao-7, lote 6. Junções das telas passam a rodar "npm run tipos".
- BE-103 (3a Vedeta): 3 ajustes; o filtro em vantagem liberava compra bloqueada pelo BE-3. Pacote corrigido, conserto provado, Escora aplica. Build de produção do lote 5 verde; 3a final da Cotovia aprovada; falta o Vigia.
- BE-104 entregue (cb5b1264, 367 verdes): 3a Vedeta. Tabuleiro avisado do campo imagem.
- BE-103 integrado em fix/revisao-geral (b1639a48, patch da Vedeta). Escora junta a linha principal na feat/be-itens-padrao, com EfeitosSemAlvo no lugar de semAlvo.
- **LOTE 5 NO AR, 26/12 02:5x: telas a08ba830** (origem 2b04301b, QA final do Vigia PODE PUBLICAR). Servidor segue cf09eb1e. Volta: telas 822c5c4a.
- Lote 6 já tem: FE-89 parte 2 (telas) e BE-103 (servidor). Em construção: FE-156, FE-171. Itens e kits à parte, com o ok do dono.
- Itens: linha principal junta na feat/be-itens-padrao (26b073ef, 1127 verdes). Falta a 3a do BE-104 (Vedeta) e as telas (Tabuleiro).
- BE-104 APROVADO (Vedeta). Servidor de itens e kits completo e aprovado em feat/be-itens-padrao (26b073ef). Escora e Vedeta dispensadas.
- FE-171 entregue (93151751 a 7a1c8009, 508 verdes): 3a Cotovia. FE-166 passa do Tabuleiro para a Quimera, branch feat/fe-itens-trazer saindo de feat/fe-itens-kits.
- FE-156 entregue (4be33729, a750dcf1; 937 verdes): 3a Cotovia. Aceito: só o d20 em 3D e nenhuma frase que sugira mexer na ficha.
- FE-172 (arestas da fila): Láurea, lote 6.
- FE-166 já feito pelo Tabuleiro (c74b276f). Quimera dispensada; ajuste do FE-171, se houver, fica com a Láurea (branch fix/fe-numero-regra, wt-companheiros).
- FE-171 (3a Cotovia): 1 ajuste, ligação só quando o jogo da ficha é o jogo atual; vale também para a ficha (FE-99, no ar, só com jogo inativo). Láurea.
- FE-156 APROVADO (Cotovia) e integrado em fix/fe-juncao-7 (a750dcf1), lote 6.
- FE-171 ajuste final entregue (9a6a0c26, 1269 verdes): 3a Cotovia. Aceito: administrador liga quando o jogo da ficha é o do seletor.
- BE-105 (ficha de jogo excluído dá 500): Builder BE - Tamborim, branch fix/be-jogo-excluido, lote 6.
- FE-171 APROVADO (Cotovia) e integrado em fix/fe-juncao-7 (9a6a0c26), lote 6. Faltam FE-172 (telas) e BE-105 (servidor).
- BE-105 entregue (f77fafe6, 137 verdes em H2): 3a Cotovia com PostgreSQL (travas, tempo, referências a Ficha).
- Telas de itens e kits entregues (FE-165 a FE-168, ponta 16da6d55, 355 verdes): 3a Revisor - Marimba (Opus). "Dias de ração" fora: o servidor não manda o campo e o kit já mostra "Ração de Viagem 7×". Ajustes visuais pedidos ao Tabuleiro: preço "—" nos kits, peso com vírgula, título do catálogo.
- FE-172 entregue (c8c7445d, 7e360559, 5a05877f, a5253b5e; 127 verdes): 3a Cotovia depois do BE-105. Item 5 sem mudança: quem rola é a página. Complemento com a Láurea: contorno preso em botões com [outlined] condicional.
- FE-172 contorno: defeito só em ficha-item-detalhe-drawer (branch de itens), passado ao Tabuleiro. Láurea dispensada; ajustes do FE-172, se houver, em wt-escada (fix/fe-arestas-6).
- BE-105 (3a Cotovia): PostgreSQL ok; 1 bloqueante, 10 rotas filhas ainda dão 500 para o administrador. Tamborim conserta.
- FE-172 APROVADO (Cotovia) e integrado. Telas do lote 6 completas em fix/fe-juncao-7, suíte inteira verde. Falta BE-105.
- Suíte das telas do lote 6: 5527 testes, 289 arquivos, 0 falhas (f0eaf756).
- Telas de itens (3a Marimba): 6 ajustes, todos aceitos, mais o mesmo conserto no item avulso. "Dias de ração" sai do pacote. Fila: FE-173, conferência de dois Mestres nos modelos de companheiro.
- Publicação dos itens: servidor antes das telas; preço dividido em moedas também em jogo antigo ainda espera o dono.
- Tabuleiro: 4 pontos visuais prontos (cd9c1a1b, 220 verdes); preço "—" era do banco de teste, todo kit do padrão tem preço. Seguem os 6 ajustes da Marimba, mais o título de Tipos de item.
- BE-105 ajustes entregues (9d81ed79): 3a Cotovia; suíte inteira do servidor em ensaio no wt-suite.
- Suíte do servidor no ensaio do lote 6: 2533 testes, 1 falha (PaiNuloOuApagadoIntegrationTest.jogoApagado, esperava ficha de jogo apagado alcançável). Tamborim confere quem depende disso antes de mudar o teste.
- BE-105 APROVADO na 3a (Cotovia); falta só o teste antigo. QA do lote 6 com o Vigia (qa-lote6.jar, telas f0eaf756).
- BE-105 integrado em fix/revisao-geral (8b7f9edf); nenhum consumidor dependia da ficha de jogo apagado. Tamborim dispensado. Suíte inteira de novo.
- Telas de itens: 6 ajustes entregues (0bc9d795, 657 verdes): 3a final Marimba. FE-173 (dois Mestres nos modelos de companheiro): Tabuleiro, branch fix/fe-modelos-conferencia.
- Lote 6 congelado: suíte do servidor 2533 e das telas 5527, 0 falhas; varredura limpa. Falta o Vigia.
- Telas de itens e kits APROVADAS (Marimba, 0bc9d795). Itens e kits completos nos dois lados, esperando o ok do dono (catálogo e ícones; preço dividido em jogo antigo). Fila: identificador por pedido no servidor para não duplicar item. Complemento pequeno com o Tabuleiro: "Fechar" liberado após 20 s em Trazer itens.
- FE-173 entregue (4f62763d, 146 verdes): 3a Cotovia. Entra depois do lote 6, já congelado.
- FE-173 APROVADO (Cotovia) e integrado em fix/fe-juncao-7, depois do lote 6 (F só avança quando o Vigia terminar).
- Trazer itens: fechar após 20 s entregue (afb16f37): 3a Cotovia. Tabuleiro dispensado. Depois do lote 6, o Vigia testa itens e kits para ficarem prontos à espera do ok.
- afb16f37 APROVADO (Cotovia, dispensada). Itens e kits: telas em afb16f37, servidor em 26b073ef.
- **LOTE 6 NO AR, 26/12 04:1x: servidor dcc5fa25, telas 7e5c78d7** (origem f0eaf756). QA do Vigia PODE PUBLICAR, 41 s fora, conferido pelo Cais. Volta: servidor cf09eb1e (`ficha-api-volta:cf09eb1e`), telas a08ba830; cópia ficha-20261226-070925Z.dump.
- Fila do QA: só reordenar com outro Mestre editando repete a ordem; aviso "Não foi salvo" cobre o Nome em 390; "Ficha não encontrada: 64" mostra número interno; pacote-regras pedido duas vezes ao abrir configuração.
- OPS-14 (ajuste no Worker, detalhes em local/): Builder BE - Berimbau; 3a e prova no ar com o Cais.
- Itens e kits sobre a linha principal: servidor 30f00ff0 (2605 verdes), telas 582d0080 (5599 verdes). QA com o Vigia (qa-itens.jar). Publicar só com o ok do dono.
- **OPS-14 NO AR, 26/12 04:4x** (main do back 304addcc, telas 7e5c78d7 sem mudança; servidor segue dcc5fa25, igual em código). Os limites voltaram a contar por pessoa também pelo endereço principal; provado com pedido marcado e pelo contador. Volta: republicar o Worker a partir de dcc5fa25.
- FE-174 (observações do QA do lote 6): Builder FE - Bandolim, branch fix/fe-observacoes-lote6. Cópias de trabalho integradas do back retiradas, branches mantidas.
- Itens e kits: QA do Vigia PRONTO, sem impedimentos. Texto das poções acertado na feat/be-itens-padrao. FE-175 (retoques): Builder FE - Zabumba, branch fix/fe-itens-retoques.
- Decisão que falta ao dono: em jogo antigo com preço em Ouro, "Trazer" arredonda para cima (Tocha e Flecha, 1 Prata, viram 1 Ouro; 44 dos 150 itens).
- FE-174 entregue (08d8d095 a 1d0eb3d4, 794 verdes): 3a Revisor - Cavaquinho (Opus). Aceito: texto do Diário copiável na ficha excluída; faixas de carga conferem pela rota própria. Complemento: aviso repetido sobre "Ficha indisponível".
- FE-175 entregue (da5fc141 a ebec9e67, 359 verdes): item 3 desfeito (limite 0 = sem limite no servidor); depois 3a Cavaquinho.
- FE-174 (3a Cavaquinho): 3 ajustes pequenos aceitos, mais o role repetido e as frases com ID à vista. Bandolim.
- FE-175 final entregue (b21d43a3): 3a Cavaquinho.
- FE-175 (3a Cavaquinho): 2 ajustes pequenos, Zabumba. Foco de mago é FERRAMENTA e fica fora do "Equipar tudo"; equipa-se um a um.
- FE-175 APROVADO (Cavaquinho, 0a720b23). Falta só o teste da ligação janela-store.
- FE-174 ajustes entregues (e3a55f1f a 4ce10257, 860 verdes): 3a final Cavaquinho.
- FE-175 completo na feat/fe-itens-kits (6d46f6eb); Zabumba dispensado. Itens e kits: telas 6d46f6eb, servidor c58f060c.
- FE-174 APROVADO e integrado (com ajuste meu num teste que não montava o MessageService). Lote 7 (só telas) congelado: c428e133, origem 19a71970, suíte verde. Falta o Vigia.
- Lote 7: Vigia PODE PUBLICAR, mas SEGURADO por mim: em 1280 Configurações voltou a ~25 pedidos (lote 6 tinha 6). FE-176 aberto (fix/fe-config-pedidos, wt-fe-config).
- 26/12: dono respondeu "pode subir tudo": itens e kits (150 itens, 13 kits) aprovados para o ar, junto com o lote 7. Ordem: servidor, depois telas. Baixar os 156 ícones e mexer no Coolify NÃO estão incluídos.
- 26/12: dono autorizou ("sim") baixar os 156 ícones do game-icons.net. FE-165 itens 1 e 6: Builder FE - Maracá, branch feat/fe-itens-icones (wt-fe-imagens).
- Suítes do conjunto verdes (back 2605, front 5734). Servidor congelado e966fc37. Ensaio do Cais passou na ida e na volta. Falta fumaça das telas do ar contra o servidor novo.
- FE-165 ícones (b6602560, Maracá, dispensado): 156 = 156 do servidor, sem script nem link; 3a do Orquestrador por conferência; juntando em fix/fe-juncao-7.
- FE-176 entregue (9e8b1843, Pandeiro): 31 -> 9 pedidos em 1280. 3a Revisor - Chocalho.
- FE-176 APROVADO e integrado (esperado dos kits acertado no teste). Suíte final das telas 5745 verde. Fila: menu mantém contagens quando o jogo vira nulo (preparado.next(null)). Pandeiro e Chocalho dispensados.
- 26/12 07:15: SERVIDOR NO AR e966fc37 (itens e kits), 36 s fora. Volta: ficha-api-volta:dcc5fa25 com as telas 7e5c78d7; cópia ficha-20261226-101143Z.dump. Telas congeladas 11364fa8 (origem 1797f22c), falta a passada final do Vigia.
- 26/12 07:18: dono achou os preços estranhos (jogo novo criado com o servidor novo e as telas antigas: "12500150 Prata"). Aceitou arredondar os mágicos e pediu preço separado em Joia, Ouro, Prata e Bronze: BE-106 (Builder BE - Cuíca, fix/be-precos-moedas, wt-suite) e FE-177 (Builder FE - Viola, Opus, feat/fe-preco-moedas, wt-fe-imagens).
- 26/12 07:20: dono relatou lista parada em página inexistente ao filtrar: FE-178, Builder FE - Agogô, fix/fe-filtro-pagina (wt-fe-filtro).
- 26/12 07:21: telas 11364fa8 em publicação (esteira 51933878307). Dono pediu dificuldade de NPC pela força do grupo: ficha NPC-DIFICULDADE, Analista - Afoxé (Opus).
- 26/12: TELAS NO AR 11364fa8 (lote 7 + itens, kits e ícones; origem 1797f22c), servidor e966fc37. Volta: telas 7e5c78d7 + servidor dcc5fa25, juntos.
- Vigia completou o conjunto no ar: sem achado grave. Fila: dois kits na mesma ficha deixam linhas repetidas do mesmo item (Cantil x1 duas vezes); avaliar juntar quando iguais e não equipados.
- NPC-DIFICULDADE: proposta do Afoxé aceita (dispensado), com piso nos valores da dificuldade. Pergunta da mesa já coberta (nº 8 da ANALISE-RENASCIMENTO-2); Glória média por renascimento = 5, a confirmar. BE-107: Builder BE - Caxixi (feat/be-npc-tabela, wt-be-renascimento). FE-179: Builder FE - Ganzá (feat/fe-npc-tabela, wt-fe-npc).
- BE-106 entregue (38b31e05, Cuíca): 38 mágicos arredondados, Bronze em jogo novo. 3a Revisor - Cajón. BE-108 (importar com moeda sem valor; linhas repetidas de kit) com a Cuíca, mesma branch.
- FE-177 entregue (60efc4af, 1773a205, Viola): preço por moeda e atalho para Kits; prints aprovados pelo Orquestrador. 3a Revisor - Pife.
- BE-106 (3a Cajón): AJUSTES. Importar com Bronze renomeado inflava preço: BE-108 itens 3 e 4, Cuíca. Menor das duas moedas mantida (decisão minha).
- 26/12 07:50: dono cobrou Kits sem detalhar (única das 24 listas). Causa: cobertura só conferia quem já tinha detalhe; regra não estava escrita. FE-180 com a Viola; lista obrigatória em PADROES-UI.
- FE-177 (3a Pife): 2 ajustes aceitos (moeda relida ao abrir o formulário; divisão em BigInt). Viola, depois do FE-180.
- BE-107 entregue (ecd85084, Caxixi, 167 verdes): 3a Cajón.
- FE-178 entregue (3d9d65f0, Agogô, 502 verdes): 3a Pife. Trocar de jogo com a lista aberta deve voltar à página 1: ajuste pedido.
- FE-178 (3a Pife): 1 ajuste (trava contra laço em usuários). Agogô, junto com a troca de jogo.
- BE-107 (3a Cajón): ajuste da gravação simultânea; decidido por mim: jogo que excluiu atributo compara só as siglas que ainda tem. Caxixi.
- 26/12 08:00, dono: "não terá o caso de 2 mestres...". Não abrir mais trabalho, revisão nem teste para isso. O que já está no ar fica como está.
- FE-178 ajustes entregues (096ba3c6, e1c17849, Agogô, 1023 verdes): conferência final do Pife.
- FE-178 APROVADO (3a Pife). Junção em wt-ajuste em curso; Agogô dispensado.
- FE-178 integrado em fix/fe-juncao-7 (3e741852): 281 testes e tipos verdes.
- BE-108 entregue (9706c7e7, 5463c1ae, fdc257f2, 329d60ee, Cuíca, 960 verdes): 3a Cajón. Decisão minha: item que se equipa NÃO soma ao abrir kit (duas adagas ficam em duas linhas, cada uma com desgaste e botão próprios). Cuíca ajusta.
- BE-109 (fila): moeda apagada e restaurada pela importação volta no fim da lista com relação errada (Bronze valendo como Joia). PUT de moeda sem relação apaga a relação: mesmo pacote.
- FE-180 e ajustes do FE-177 entregues (4932d33e, 4bce823f, c32576a2, e74815ca, a73f97b3, Viola, 2570 verdes): 3a Pife.
- FE-181 (fila): ver o detalhe em NPCs (nome tocável e "?"), Conceder Insólitus/Dar desvantagem, modelo de companheiro e equipamentos da criação.
- BE-107 ajustes entregues (19d34273, 8c5bcf29, 60053d78, 5d21ea67, Caxixi, 169 verdes): conferência final do Cajón, depois do BE-108.
- FE-177/FE-180 APROVADOS (3a Pife); o voltar de um passo virou o item 0 do FE-181 (já era assim em qualquer ligação). Junção em wt-ajuste.
- BE-108 ajuste do equipável entregue (39184981, 134 verdes). Decisão minha: foco também fica à parte, e ferramenta com desgaste ou efeito no cadastro também; ferramenta simples soma.
- FE-177 e FE-180 integrados em fix/fe-juncao-7 (b4c3538d): suíte completa das telas 5827 verdes (4 testes do FE-178 precisaram registrar o campo de preço), tipos verdes.
- FE-181 item 0 entregue (b2e86347, Viola, 2762 verdes): 3a Revisor - Triângulo. Aceito: o voltar também volta à lista com um item escolhido ou item próprio (item 0b).
- FE-179 entregue (86f69976, Ganzá, 554 verdes, API simulada): visual volta por atributos escondidos no computador e tabela sem sinal de editável; juntar com fe-juncao-7 (conflito em npcs.component.spec.ts) e provar com servidor real. Caxixi dispensado.
- FE-181 item 0 APROVADO (3a Triângulo); junta com o 0b.
- 26/12, dono: "pode fazer só a 1 e a 2". ESCOPO FECHADO: (1) lote 9: FE-177, FE-178, FE-180, voltar de um passo, BE-106, BE-108, BE-109; (2) NPC por nível/etapa/dificuldade (BE-107, FE-179) e FE-181. PARADOS até o dono pedir: FE-130 fase 2 (Optimus/Angular), Grafana, guias com prints, wiki e a fila menor. Achado novo fora disso: só registrar.
- BE-108 (3a Cajón): 1 ajuste (inverter dois ramos em importarMoedas), correção já testada por ele. Cuíca, junto do BE-109. Prata apagada com relações divergentes: só registrado.
- FE-181 0b (7e6e05e1, Viola): diff de 5 linhas revisado pelo Orquestrador, aprovado; junção com suíte completa em curso. Triângulo dispensado.
- BE-107 APROVADO (3a Cajón, 5d21ea67). Vai no servidor do lote 9, para a tela de NPC (FE-179) depois subir sem reiniciar o servidor. Cantos registrados: valor órfão e jogo sem nenhuma sigla de fábrica.
- FE-182 (pedido do dono, 26/12): exemplos de tags no campo. Viola, commit próprio e prioridade, para ir no lote 9.
- Voltar de um passo integrado (3ace493a): suíte completa das telas verde ( Tests 5833 passed (5833)).
- FE-182 (dd9a348a, Viola) revisado pelo Orquestrador e integrado (8cf8829a): 208 testes e tipos verdes. Telas do lote 9 FECHADAS.
- FE-181 entregue (90ee48f6, 97909be5, 8431a9e7, d2ef8e9c, Viola, 2909 verdes): 3a Revisor - Reco-reco. Decisão minha: nas opções de equipamento o nome continua escolhendo e há botão "Detalhes". Viola dispensada. AJUDA.md atualizado.
- FE-181 (3a Reco-reco): 1 ajuste de rótulo feito pelo Orquestrador na junção; conflito com FE-178 em npcs.component.spec.ts resolvido mantendo os dois. Suíte completa em curso; entra no lote 9.
- FE-179 ajustes entregues (9e523f9a, 2ded02a6, f1478570, fe6a0f81, Ganzá, 786 verdes, servidor real: vida 45, ameaça 28, Glória 56): visual aprovado; 3a Revisor - Xequerê. Ver no QA: pontos de atributo disponíveis = -11 na ficha do NPC criado.
- FE-179 (3a Xequerê): 2 ajustes (aviso de falha diz tudo que faltou; nível vazio volta a 1). O -11 não aparece em tela de NPC. Ganzá.
- FE-181 integrado (527c0c81): suíte completa das telas verde.
- BE-108 final e BE-109 entregues (e4e7b91f, e477bec4, a59607c3, 23ff4a52, Cuíca, 412 verdes): 3a Cajón. Junção do servidor (preços + NPC) em fix/be-juncao-9, wt-be-renascimento, com suíte completa em paralelo.
- Servidor do lote 9 junto em fix/be-juncao-9 (1e71944d): suíte completa 2646, 0 falhas, 7 pulados; jar qa-l9.jar. Falta a 3a do Cajón.
- FE-179 final (c26f211c, 64fb3d9e, 5e27e8f6, Ganzá): diff revisado e junto em wt-ajuste (conflito das tags resolvido). QA-LOTE-9 com o Vigia; jar qa-l9 no ar no ambiente de teste.
- FE-179 integrado (b66141bd): suíte completa das telas verde. Falta QA e 3a do servidor.
- BE-106, BE-108 e BE-109 APROVADOS (3a Cajón, matriz de 2523 importações). Servidor integrado em fix/revisao-geral a partir de fix/be-juncao-9. Cajón e Cuíca dispensados. Registrado sem trabalho: moeda restaurada empatada; aventura com efeito soma no kit.
- LOTE 9 NO AR, 26/12 09:41: servidor a6cc52b3 (47 s fora) e telas f3946ec6. Cais conferiu: 0 ERROR, contagens e preços iguais. Volta: e966fc37 + telas 11364fa8, juntos.
- PAUSADO pelo dono: "sobe o que já tem e pode pausar tudo aqui". Nenhum trabalho novo sem ele pedir.
- Lote 10 em construção: BE-111 Carrilhão, BE-110 e BE-113 Samaúma, FE-183 Jequitibá, BE-112 e FE-184 Aroeira. Depois BE-90 e FE-151 (mesa atual está na ascensão do d10). Dúvidas 1 e 2 respondidas pelo PDF; BE-92 arquivado. Falta: sentido do "+10% de experiência" e os Badalares além dos 11.
- BE-110 entregue (2e23831c + ajustes), BE-112 entregue (1ae7fa53, 3a com Jacarandá), contrato do BE-111 (579f84fc), FE-183 entregue e devolvido por specs.
- BE-112: AJUSTES (Jacarandá). Itens 1 a 4 com a Aroeira; item 5 (sobra no teto) aceito como está.
- BE-112 APROVADO (1ae7fa53 + 12359366; 3a Jacarandá, ajustes lidos pelo Orquestrador). BE-113 entregue (003ab119), na fila do Jacarandá com o BE-110. Falta juntar: esperar o BE-111.
- FE-184 entregue (feat/fe-influencia), na fila do Jacarandá.
- Dono respondeu: +10% por renascimento é XP a mais para subir. BE-114/FE-186 no lote 10.
- BE-111 APROVADO (3a Opus, Sucupira). Vida e essência voltam ao desfazer: com o Carrilhão, no BE-114. FE-183 e FE-184: AJUSTES (Jacarandá), com os autores. FE-151 e FE-186 entregues.
- Junções em curso: servidor fix/be-juncao-10 (53e33fa1: Influência, renascer, Badalares, conteúdo); telas fix/fe-juncao-8 (725a1fa7: renascer, já renasceu, XP, Influência).
- Só registro: companheiro com atributo baixado à mão sobe ao desfazer (já existia ao corrigir XP); teto acumulado vai a 720 na mesa real; quem já pôs os 20 de vantagem na tabela recebe em dobro.
- BE-90 entregue (d7f7e5bb), 3a com Sucupira.
- BE-110 e BE-113 APROVADOS (Jacarandá). Ajuste: cadastro de Badalares só para o Mestre; limite de custo ao importar.
- FE-183 e FE-184 APROVADOS e juntos em fix/fe-juncao-8 (6e5df92c, 54c1a5b3), tipos verdes. Aroeira e Jacarandá dispensados. Máquina dormiu das 12h13 às 14h08.
- BE-114 entregue (e8533622), 3a curta com Sucupira. Junto com o BE-90 em fix/be-juncao-10 (2a535313, compila). FE-151 com o contrato (46147ac1) lido, aprovado e junto nas telas. Pendentes: revisão do BE-90 e ajustes, BE-113 ajustes, FE-185.
- BE-90 AJUSTES (Sucupira): zerar com Outros no pedido, informar de novo cria ponto, zerar ficha copiada. Com o Carrilhão.
- BE-114 AJUSTES (Sucupira): corrigir XP dado por engano derrubava o nível protegido; companheiro passava do dono ao refazer níveis. Com o Carrilhão. Barra de XP do companheiro com o Jequitibá.
- BE-114 ajustes entregues (97dabb23), 3a final com Sucupira. FE-185 junto nas telas (2c7418ac), com correção de texto repetido. NOVO do dono: BE-115/FE-187 (item: listas nos requisitos, cadastrar e editar efeitos e requisitos já na criação), com Samaúma e Jequitibá. Só registro: renomear raça/classe deixa requisito de item "não reconhecido".
- BE-90 ajustes conferidos (Sucupira): falta uma linha (baixar a base some com pontos), com o Carrilhão; depois disso, APROVADO.
- FE-187 entregue, lido e junto nas telas (c7224767). LOTE 11, primeiro da fila: transferir item entre personagens (BE-116/FE-188: jogador passa o dele direto, Mestre qualquer um; parte da quantidade; vai com desgaste, notas e efeitos próprios; registro dos dois lados; desligável) e liberar seções travadas até salvar em Vantagens, Classes, Raças e imagem do item.
- LOTE 11 fichado (pacotes/LOTE-11.md): transferir item, inclusive NPC para NPC; item que dá vantagem ou condição enquanto equipado e vantagem exclusiva de item; cadastros sem seção travada.
- BE-114 APROVADO (Sucupira, dispensado). BE-90 aprovado com a última linha. Só registro: o piso da correção vale mesmo tirando mais do que o lançamento deu; cópia de quem renasceu aqui depois do informe guarda o Outros ao zerar. Suíte das telas 5974/0; servidor junto em 2805af22.
- BE-90 APROVADO com a última linha (6d2af445). Novo pedido do Mestre: busca em todas as anotações (BE-118/FE-191), em construção.
- BE-115 (64c353f6) e BE-118 (2c21533a) lidos, aprovados e juntos; varredura de quem está fora do jogo conhece as rotas do renascer (19/0). Suíte do servidor em curso.
- NOVO do dono: dano por parte do corpo limitado ao membro, corpo desenhado e dano/cura no corpo todo (BE-119/FE-192), primeiro do lote 11.
- NOVOS do dono: NPC em cena e grupos (BE-120/FE-193) e conflito entre grupos (BE-121/FE-194, regras respondidas pelo dono em 26/12). Lote 11.
- NOVO do dono: na criação o jogador desfaz vantagens; Finalizar torna definitivo; progressão mostra o que muda (BE-122/FE-195), primeiro do lote 11.
- FE-195 (Cumaru) aprovado: pacote pronto. Achado: no modo de custo TOTAL, nível 2+ de vantagem de custo fixo sai de graça (BE-123, decisão do dono).
- FE-191 (d2f0bd07) lido e junto. Suíte do servidor cortada em 30 min com 2.365 testes e só 2 falhas de contagem, corrigidas (05d18f3f); os 41 arquivos restantes em curso. Envio de imagem no ar falha com 401 do R2: chave nova com o dono.
- Imagens no ar: chave do R2 trocada pelo dono; ler, gravar e apagar conferidos no container. `scripts/qa/conferir-imagens.sh` entra na conferência de toda publicação.
- BE-122 entregue (Ipê, 86bb898b em feat/be-criacao-livre): 14/14 na classe nova; ficha reaberta fecha o kit. Falta 3a (Opus, permissão) junto com o FE-195. Lote 10: suíte das telas 5990/0; ensaio e QA em curso.
- FE-195 entregue (Angico, 1b7cffa4 em feat/fe-criacao-livre): 654/0, sem prints. Revisão 3a do BE-122 + FE-195 com Revisor - Pequi (Opus).
- NOVO do dono: habilidades por classe com progressão (BE-124/FE-196 + conteúdo). Ficha em HABILIDADES-POR-CLASSE.md; Analista - Baobá.
- 3a BE-122/FE-195 (Pequi): AJUSTES, 3 obrigatórios e 4 menores; Cedro (servidor) e Angico (telas) corrigindo.
- Pacotes BE-119 e FE-192 (Mulungu) aprovados; Builder BE - Cajueiro e Builder FE - Paineira construindo.
- QA-21 (Vigia): lote 10 sem impedimento, 10 de 10; sobras em FE-197. Main: servidor 08bede5f, telas c2c73f4b. Publicação em curso.
- FE-195 ajustes entregues (0f61a323). Angico segue para o FE-197.
- BE-119 entregue (b66e211a, 358/359; a falha é da base). Revisão: Revisor - Pitangueira.
- CORREÇÃO: a suíte do lote 10 tinha 3 falhas, não 2. A terceira (VersaoDasRegrasTest, lista sem ItemConfigService.criarCompleto e ItemRequisitoService.atualizarRequisito) foi ao ar sem ser vista. Lista e testes do aviso completados em fix/be-juncao-11.
- Pacotes BE-124, FE-196 e as 156 habilidades (Baobá) aprovados. Builder BE - Umbuzeiro no BE-124. Baobá segue para o pacote de cena, grupos e conflito (BE-120, BE-121, FE-193, FE-194).
- LOTE 10 NO AR: servidor 08bede5f, telas c2c73f4b. Conferido pelo Cais (0 ERROR, dados e preços iguais, imagens OK) e pelos textos no site.
- fix/be-juncao-11: criação livre + VersaoDasRegras completo; 180/0 nas 12 classes da área.
- BE-119 aprovado (Pitangueira) e integrado em fix/be-juncao-11. Anotado, sem corrigir: desfazer o desfazer de um CURAR_TUDO não refaz o dano das partes (só por chamada direta).
- FE-197 itens 1 a 9 entregues; importar ganha a opção de não trazer regras nem moedas.
- Pacotes BE-120, FE-193, BE-121, FE-194 (Baobá) prontos. Decisão (o dono deixou comigo): conflito soma METADE da diferença ao dano; Baobá refaz conta, motor e números esperados.
- BE-121/FE-194 com metade da diferença (vale sobre o texto do LOTE-11.md); motor em pacotes/BE-121-MotorDeConflito.java.txt. Baobá dispensada.
- FE-197 integrado em fix/fe-juncao-11. Pendente anotado: converter preço ao importar sem as moedas exige servidor (a tela avisa). Angico no FE-196.
- BE-119 na junção provado (12 classes, ver junc11b.log).
- Dono (26/12 16:15): magia tem dano maior que arma; magia de grande porte, saindo a tempo, elimina fácil um grupo de guerreiros. Analista - Jabuticaba refaz números das habilidades e o conflito (preparo que pode ser interrompido).
- Pedido do dono: bônus e efeito especial por raridade nos itens prontos (BE-125/FE-198 em LOTE-11.md). Jabuticaba pega depois das magias.
- FE-199 (Glória à vista) anotado; Paineira pega depois do FE-192.
- FE-192 integrado em fix/fe-juncao-11 (ca6cb577), 638/638 nos specs. Revisão: Cajazeira. Paineira no FE-199.
- Magias mais fortes entregues (24 das 156 mudaram; conflito com preparo, 1 rodada, D10 por 2 níveis). Umbuzeiro avisado para copiar de novo. Jabuticaba no BE-125/FE-198.
- 156 habilidades lidas por inteiro; 6 textos acertados (preparo x Costurar/Roubar/Transbordar/Flor da Pele, 1 no d20 em Comprar o Destino, Presa Sem Abrigo 2d6).
- FE-200 (imprimir a ficha / PDF): UX - Marupiara (Opus) desenha e constrói.
- Habilidades: leitura integral feita.
- Dono (26/12 16:25): publicar logo o que está pronto; prioridade para itens, conflito e habilidades. Gameleira no BE-120 e BE-121. FE-192 aprovado (Cajazeira).
- BE-125/FE-198 e catálogo de 194 itens (Jabuticaba, dispensada). Builder BE - Juazeiro no BE-125.
- Dono: tirar bônus de atributo dos itens prontos, deixar só os outros bônus. Catálogo, pacote e lista ajustados; Juazeiro avisado.
- Dono: Anel da Força com +1 B.B.A e +20 kg de carga. Efeito novo BONUS_CARGA em BE-125/FE-198.
- FE-200: desenho aprovado; dono pediu também a ficha em branco.
- FE-200: ficha vazia é um modelo pronto, sem personagem nem configuração de jogo (correção do dono).
- BE-124 integrado em fix/be-juncao-11. Dono pediu 3 classes exclusivas por raça (BE-126/FE-201): Analista - Copaíba (Opus), em lotes de 2 raças.
- FE-199 (Glória no alto da ficha) entregue: 41470c3b, 246/246. BE-120 (cena e grupos) entregue: a2cca38b, 34/0. BE-124 junto em fix/be-juncao-11: b879510a.
- Dono, classes por raça: uma raça por vez, rivalidades e contrapontos, Atlas = titãs, Ikarúz = ex-aliados dos 12 deuses.
- Sangue Real: rodada separada depois das classes por raça, um para cada raça, classe a mais (BE-128/FE-202).
- FE-200 (ficha preenchida para imprimir) integrada em fix/fe-juncao-11: vai na 1ª publicação. Vazias em construção.
- BE-127 integrado (2b2ed016): lote11.jar montado. Ensaio com o Cais, suíte das telas e QA em paralelo. Telas: 3ec97417.
- 6 raças escritas (18 classes, 234 habilidades, validadas): RACA-1 a RACA-6. BE-126: Gameleira. FE-194: Angico. BE-121 entregue: 7f68a4da (152/0). Copaíba dispensada.
- Ensaio do lote 11 PASSOU (Cais 16:54). Dono pediu para publicar logo: a suíte completa do servidor roda depois de publicar; antes, só as classes juntadas.
- Lote 11 no servidor desde 17:06 (4f610080), conferido pelo Cais. Dono RECUSOU as habilidades e classes escritas: refazer com base em outros sistemas (HABILIDADES-REFEITAS.md). Amostra: Analista - Pitombeira (Opus). BE-126 segue só como sistema; o conteúdo troca.
- Lote 11 no ar inteiro às 17:11 (servidor 4f610080, telas d4641612): site 200, rotas certas, textos presentes, 0 erro. Suíte do servidor rodando depois da publicação: 12 falhas até aqui, todas em ConfiguracaoSoDoJogoIntegrationTest (teste desatualizado; sem brecha de acesso) → BE-129 parte A com a Gameleira. Parte B do BE-129 (trocar as 156 recusadas) espera o conteúdo aprovado.
- Amostra das classes (Guerreiro, Mago, 3 Atlas; 65 habilidades, base D&D 5e e Ragnarok) entregue pela Pitombeira e posta na página de revisão às 17:17; esperando o sim do dono. AMOSTRA-CLASSES.md, amostra-*.json.
- Dono mandou o sistema antigo dele e pediu classes e habilidades a partir dali, sem Ragnarok → CLASSES-DO-MUNDO.md; amostra anterior descartada como conteúdo. Analista - Cambuí (Opus).
- Dono: 12 classes comuns saem (padrão e jogos existentes); Karzarcryer e Anakarys sem classe por ora; insólitas Samurai, Elaya, Horror e Nimbuz.
- Dono deu sinal verde para as 16 classes inteiras; insólitas só cadastradas. Uso das classes antigas em produção: 5 fichas (Guerreiro 3, Necromante 1, Fauno 1); recomendado manter nelas e esconder das escolhas, aguardando resposta.
- Ikarúz completos (Phaedrus, Tyler, Dialteruz, Kaymer) na página de revisão às 17:38; o dono deixou a página pública.
- 17:43: Hankráz e Humanos (com Tecnomancer e Samurai) na página. Spiritia com Tarumã. CLASSES.pdf (12 classes) registrado em CLASSES-DO-CLA.md, na fila depois de Spiritia.
- 17:46: Atlas na página; 16 classes e 2 insólitas escritas (Cambuí dispensada). Linhagens dos três códices com Imbuia (A) e Peroba (B), saída em local/.
- 17:49: Spiritia parte 1 (Enirah, Lignus, Venumbra, Warlock) na página pública. Linhagens: 8 conjuntos, 69 habilidades, em página separada e privada (slug 8220c951-6be5-47df-ae72-f185469e17cd, script linhagens-montar.py); dados só em local/. Imbuia e Peroba dispensadas. Tarumã segue com Spiritia 2 e as 12 classes.
- 17:50: Spiritia completa na página: 8 classes, 66 habilidades, 60 livres e 6 exclusivas. Tarumã segue para as 12 classes do CLASSES.pdf.
- 17:55: a suíte do servidor (código do lote 11, já no ar) parou por falta de memória com 1536 MB: 221 grupos rodaram, 54 não. Falhas dos que rodaram: só as 13 conhecidas (12 de ConfiguracaoSoDoJogo, 1 de RecalculoEmMassa). Os 54 rodam à parte com 3 GB. Conferir o motivo do consumo antes da próxima suíte inteira (BE-130).
- 17:58: 12 classes do CLASSES.pdf escritas como clã (nome A DEFINIR): 156 habilidades, 38 do documento e 118 propostas pela receita dos Badalares. Na página. Tarumã dispensada. Conteúdo completo; falta a resposta do dono para programar.
- 18:02: os 54 grupos que faltavam da suíte do servidor passaram (599 testes, 0 falhas, 4 min 35 s). Com isso os 275 grupos do lote 11 rodaram: só as 13 falhas conhecidas (BE-129 A). `fix/be-juncao-11` e `fix/fe-juncao-11` juntadas em `fix/revisao-geral`.
- 18:03: FE-200 fichas vazias entregue (fbae58f5), PDFs mandados ao dono. Goiabeira revisa BE-120/121 e FE-199/200.
- 18:05: BE-129 A (9802805a) revisto e junto em `fix/be-juncao-12` (wt-be-juncao), base do lote 12. As 13 falhas conhecidas da suíte ficam resolvidas (101 testes verdes). Falta teste do POST para ADMIN, vem no BE-126.
- 18:07: Goiabeira aprovou BE-120/121, juntos em `fix/be-juncao-12`. FE-200: 1 ajuste (opção de anotações secretas fica lembrada entre fichas; já no ar pelo lote 11) com a Marupiara. Decidido: com Essência desligada, o conflito não conta magia de grande porte (Gameleira). Goiabeira dispensada.
- 18:08: Goiabeira aprovou BE-120/121, juntos em `fix/be-juncao-12`. FE-200: 1 ajuste (opção de anotações secretas fica lembrada entre fichas; já no ar pelo lote 11) com a Marupiara. Decidido: com Essência desligada, o conflito não conta magia de grande porte (Gameleira). Goiabeira dispensada.
- 18:16: dono: "ficaram boas e pode aplicar conforme for vendo eu vou mexendo". Ficha BE-131/FE-203 (CONTEUDO-NO-JOGO.md) com padrões para as perguntas em aberto; Ipê-roxo (Opus) escreve os pacotes. BE-125 revisto pelo Orquestrador e junto em `fix/be-juncao-12`; FE-200 com ajustes junto em `fix/fe-juncao-12`. FE-198 com a Quaresmeira. Marupiara e Juazeiro dispensados.
- 18:19: dono quer classes e habilidades no ar HOJE; escopo cortado (urgente-hoje). Imagens: classes sem imagem; 6 raças geradas no Real Oficial dentro do plano (0 crédito).
- 18:24: BE-131-1 (Flamboyant) e FE-203-1 (Angico) em construção para hoje. Dono dispensou cópia de segurança do banco e pediu itens para classes e raças (Castanheira). FE-193 e FE-194 juntas em `fix/fe-juncao-12`; Paineira dispensada.
- 18:32: lote 12 na main do servidor (47317e18), Redeploy clicado. Dono pediu refazer a luta (feito, vai neste lote) e jogadores em cenas diferentes (ficha CENAS-SEPARADAS, BE-132/FE-204).
- 18:36: lote 12 do servidor no ar e conferido; telas (10045605) publicando. Dono: sem imagens nas raças (nada foi salvo); classes, raças, habilidades e itens são o PADRÃO de todo jogo novo. 144 itens de classe e raça na branch feat/be-itens-classes. FE-203-1 (8f34e132) e Essência no conflito (1cc33daa) no lote 13.
- 19:25: **LOTE 13 NO AR.** Servidor main 4b4174e5, telas main d512aae3. Carga nos jogos 2 e 4 conferida em produção: 38 classes, 456 habilidades, 353/339 itens, 0 erro. Dono dispensou cópia do banco e a última rodada de testes; volta de imagem `ficha-api-volta:47317e18` (não desfaz a carga). Conserto junto: Mestre de dois jogos ativos cria outro. Pendente: rodar os testes da versão junta (ensaio-13) e publicar FE-198 (d4ca0fbb em fix/fe-juncao-13). Fila: CENAS-SEPARADAS, transferir item, GASTAR-ITEM.
- 19:45: FE-198 no ar (telas d63e0836).
- 20:11: conserto no ar (telas 60fae398): trocar raça ou classe de ficha finalizada travava a gravação; 208 testes.
- 20:38: **LOTE 14 NO AR** (BE-134, servidor main b46e7b6a). Saíram as 12 classes comuns dos jogos 2 e 4 e do padrão: 26 classes por jogo, conferido em produção. Trocas: ficha 1 Kyrie, 2 Dialteruz, 3 Ceifador Sombrio, 6 Lignus (morta, sem habilidade nova). Ensaio na cópia do banco aprovado. Suíte completa não rodou. Volta: `ficha-api-volta:4b4174e5`.
- 20:46: **LOTE 15 NO AR** (BE-132/133/116, FE-204/205/188; servidor main 5b55e141, telas main 73619b9a). Cenas separadas, passar e gastar item, vistas na tela de teste. Volta: `ficha-api-volta:b46e7b6a`.
- Em construção: LOTE-16-PONTOS (BE-135 Aroeira, FE-206 Embaúba) e FE-207 habilidades na classe (Cedro). Decisões do dono: subir vantagem sempre custa; trava em qualquer ponto a mais, inclusive NPC; NPC mostra quanto tem a mais que um jogador.
- Aguarda o dono: página de balanceamento; classes próprias para Anakarys e Karzarcryer.
- 21:10: **FE-207 NO AR** (telas main a5346518): ver e editar habilidades dentro da classe. 62 testes na versão juntada; vista em computador e 390 px.
- 28/12: dono CANCELOU o Sangue Real (BE-128/FE-202) e AUTORIZOU aplicar o balanceamento; magos devem ter mais habilidades que os outros.
- Dono, prioridade depois da trava e do balanceamento: ESTABILIDADE. "ainda há muito probleminha de UX, coisas estranhas que nem sabemos onde edita ou como edita". Só depois: mais habilidades para escolher, caminhos e evoluções das classes.
- Ensaio 16 (Cais): PODE PUBLICAR. Defeito que sobrou do lote 14: um item do jogo 4 exige a classe Arqueiro, que não existe mais.
- 28/12: página de balanceamento refeita em linguagem simples; o dono manda ao MESTRE validar. O lote 17 pode ser construído, mas NÃO sobe antes da validação. Amostra dos magos pronta em pacotes/LOTE-17-MAGOS.md (falta o ok do dono para as outras 48).
- 28/12: pacotes do lote 17 prontos (LOTE-17-PACOTES.md). Decisões confirmadas pelo Orquestrador: D1 a D6; companheiro também recebe vida e defesa. Em construção: BE-17A/B (Cajá) e FE-17 (Pequi). Não sobe antes da validação do Mestre.
- 28/12: **LOTE 16 NO AR** (trava de pontos). Servidor main daa760be, telas main 3a9c5316. 0 ERROR; ficha 1 sem limite, ficha 5 com trava; compras das 6 fichas iguais. 968 testes do servidor e 1.136 das telas na versão juntada. Volta: `ficha-api-volta:5b55e141`. Aberta a varredura ONDE-EDITA (QA Cambará).
- 28/12: dono relatou que não dá para gastar ração. Causa: kit antigo de um item só no jogo 2. Pacote BE-136/FE-208 com Umburana; sobe assim que passar, sem esperar o balanceamento.
- 28/12: dono aprovou atributo no lugar do nível nos itens prontos (BE-137, Ingá) e reclamou de incluir habilidade em NPC e de editar classe (desenho com Pitomba, UX-CLASSE-NPC).
- 28/12: desenho UX-CLASSE-NPC aceito. BE-138 com Mangaba. FE-209 espera o FE-17; FE-210 espera a varredura ONDE-EDITA e o BE-138. Pergunta ao dono: habilidade de NPC guardada no jogo aparece para os jogadores?
- 28/12: varredura ONDE-EDITA recebida (30 achados). FE-211 (criar e editar) com Mangostão. Dono pediu habilidades agrupadas, só as relevantes, e escolha pelo jogador ao subir de nível e na criação: desenho com Bacuri, substitui o FE-209. Pergunta C15 pendente.
- 28/12: dono pediu plano do modo online (Cupuaçu, planos/MODO-ONLINE.md). FE-208 entregue (b88a2ddf), em revisão.
- 28/12: BE-137 aceito (058f6ae8; 202 itens; 0 com nível). BE-150/FE-220 NPC só nome e imagens, com Cagaita. Modo online: exceção, protocolo primeiro.
- 28/12: FE-17 entregue (a61ac708, feat/fe-balanceamento; 402 testes). Falta revisar, juntar com BE-17A/B e a validação do Mestre. Pendente: chave config.regras.vidaInicial no AJUDA.md. Próximo da fila de telas: ONDE-EDITA pacote 2 (cadastros), quando abrir vaga.
- 28/12: desenho ESCOLHA-HABILIDADES aceito (BE-139, BE-140, FE-212 a 216; substitui FE-209). Espera BE-136/137/138 e BE-17. Perguntas ao dono: 2 no começo?; renascido escolhe de novo? (rec. não); jogador ainda edita/apaga habilidade do cadastro (vem da Spec 021; ninguém usou, segundo o log do porteiro) (rec. só o Mestre); troca de classe depois de finalizar (C15).
- 28/12: BE-138 revisado e aceito (2be6cf8d). FE-210 (com complemento T1/T3/T4) com Graviola. FichaDeJogoExcluido: 2 falhas antigas na rota gastar (400 no lugar de 404), a conferir na junção.
- 28/12: plano do modo online pronto (planos/MODO-ONLINE.md), 5 perguntas ao dono, sem pressa. Junção do servidor (ensaio-13) já tem BE-137 e BE-138; falta BE-136.
- 28/12: BE-136 revisado e juntado; LOTE 18 = BE-136, BE-137, BE-138, FE-208 (ensaio-13 23babc31; fe-juncao-13 450b84d5). Ensaio com Guariroba.
- 28/12: modo online: o Mestre comanda quem rola, acerto e dano (dono). BE-17A entregue (08e8cd4f), revisão pendente; Cajá segue no 17B.
- 28/12: boneco chibi 3D com roupinhas (dono); ele quer gerar no Tripo. Lote 18: +itens da primeira versão e tipos da versão nativa (ce196577); ensaio B e C pendentes.
- 28/12: LOTE 18 servidor NO AR (bad45c95; volta daa760be), 3 fichas com ração 10; telas 035780e2 na esteira. FE-211 revisado e junto (f0c25db3). Em construção: BE-17B Cajá, BE-150/FE-220 Cagaita, FE-210 Graviola, FE-221 Pindaíba; Sapucaia (Opus) escreve ONLINE-1.
- 28/12: LOTE 18 NO AR completo (servidor bad45c95, telas 035780e2).
- 28/12: ONLINE-1 escrito (10 pacotes, Sapucaia). Memória do servidor medida: 9 GB livres, API 724 MB. Em construção: BE-141A Jatobá, FE-217A Carnaúba. Falta a etapa 0 (atraso do canal no site) antes de publicar.
- 28/12: BE-150 (d2c78bf2) e FE-220 (2c4b0686) revisados e aceitos; Cagaita acrescenta "Só para o Mestre" no envio.
- 28/12: BE-17B (c4d53cab) revisado e aceito; balanceamento A+B e FE-17 prontos para juntar, sobem só após validação do Mestre. Conserto à parte: FichaAparenciaConcorrenciaTest usa classe que só serve a Atlas.
- 28/12: BE-141A (c2f8b411) revisado e aceito; Jatobá no BE-141B.
- 28/12: FE-217A (5d3d4ebf + b9964969 ajuda) revisado e aceito; Carnaúba no FE-217B. achados/AJUDA.md em dia.
- 28/12: BE-141B (23e731b4) revisado linha a linha e aceito. Juazeiro em BE-142A, 142B e 141C. LOTE 19 (FE-211 + BE-150/FE-220) em ensaio com Imburana: servidor 49348078, telas 43adc070.
- 28/12: FE-217B (6fa06f95) e FE-217D (3cf3b957) revisados e aceitos. Carnaúba no FE-217C, Buriti no FE-218A.
- 28/12: FE-210 entregue (a7582fe5), em revisão com Aroeirinha (Opus).
- 28/12: revisão do FE-210: 2 graves, 3 médios, 4 leves (achados/REV-FE-210.md); voltou à Graviola.
- 28/12: BE-142A (540c9be5, o Mestre chama) revisado no código e aceito: não chamado recebe 404 igual a chamada inexistente, dificuldade só para o Mestre, repetir o envio devolve a mesma jogada. Juazeiro segue no BE-142B e no BE-141C.
- 28/12: FE-221 (6469d570, cadastros do Mestre) revisado e aceito. Lote 20 começa em fix/fe-juncao-14 (worktree wt-fe-cadastros), sobre 43adc070; falta entrar o FE-210. Lote 19 segue em ensaio, sem mudança.
- 28/12 9h35: pausa pedida pelo dono até as 13h. Tudo guardado em commits locais; ver RETOMADA.md.
- 28/12 13h56: retomada. Dono pediu revisão das vantagens (mais opções, bônus e custos): Murici (Opus) em achados/VANTAGENS.md; amostra de 12 antes da massa.
- 28/12: BE-142B (4b6d6140, dano com desfazer) revisado e aceito; dois acertos pequenos pedidos (dono da ação, danos sem jogada). Juazeiro segue para o BE-141C.
- 28/12: ensaio 19 PODE PUBLICAR (Imburana). Publicando lote 19: servidor 4e0637e4, volta ficha-api-volta:bad45c95. FE-222 (Voltar depois de Descartar, pergunta que some) com Cambuci, para o lote 20.
- 28/12: BE-142C (b8d88cef: dano não sobrescreve o de outra ficha, danos sem jogada, situação da chamada) revisado e aceito. Juazeiro no BE-141C.
- 28/12: LOTE 19 NO AR: servidor 4e0637e4, telas 940a93c5, 0 ERROR; volta bad45c95. FE-217C (fdb870b4, mesa na ficha do jogador) revisado e aceito; falta baixar a peça do dado no computador.
- 28/12: BE-141C (dbf34c76, imagem dos colegas) revisado e aceito: servidor da mesa completo. VANTAGENS.md entregue (Murici): 82 no padrão, 65/73 nos jogos; 26 novas, 60 ideias, 6 decisões; página para o dono.
- 28/12: página privada "Revisão das vantagens" (slug a1466739-2ded-44d7-b4cf-a4a37fe6fa69), respostas na coleção escolhas (d1-d5, v-<sigla>, i1-i60). Gerador: scratchpad/pagina-vant/montar.py lê VANTAGENS.md.
- 28/12: servidor da mesa completo em feat/be-142-mestre (d758a52d, já com a junção 49348078; teto de medição 350). Juazeiro dispensado.
- 28/12: FE-217C completo (d915e8fd) aceito. Carnaúba nas janelas do FE-218B (chamar e dano), em feat/fe-218b-janelas; ligar no Painel depois do FE-218A.
- 28/12: FE-218A (30f365d0) revisado e aceito. Junção da mesa: feat/fe-218b-chamadas ced3c00d (217C d915e8fd + 218A). Baru nas chamadas da coluna (Buriti dispensado, contexto 61%); falta a ligação final das janelas da Carnaúba.
- 28/12: chamadas na coluna (8c86848b, Baru, feat/fe-218b-chamadas) revisadas. Na ligação final: "Chamar", "Digitar por X", "Aplicar dano", "dano · Desfazer" (com danosSemJogada) e, no celular, a linha da mesa avisar "X quer rolar". Achado à parte: em janela estreita com mouse, o p-toast vazio do painel-vida-grupo engole o clique (styles.css, .p-toast até 767 px).
- 28/12: FE-210 ajustes (a23e295e) aceitos + descrição longa (classe/raça 500→2000; tipo de item 500→300). Defeito estava no ar: 26 classes dos jogos 2 e 4 e 1 raça de cada jogo não salvavam. Junção 15 bc3f0673 (FE-210 + FE-221), 616 testes verdes; ensaio 20 com Angico. FE-222 fica para o lote seguinte. Servidor a fazer: devolver bônus/aptidões em ordem fixa.
- 28/12: janelas de chamar e dano (2a26ce1f) aceitas; servidor da mesa dab152d5 (chamada do Mestre com tipo/configId/livre). Tudo junto em feat/fe-218b-ligacao 928a5f73; Ipezinho faz a ligação final no Painel.
- 28/12: ensaio 20 (Angico) PODE PUBLICAR; lote 20 em publicação. Leves para depois: Esc não fecha a janela com o foco numa aba (Classes, Raças, Itens); vantagem insólita da raça aparece como "Dado pelo Mestre"; jogador sem caminho até o detalhe de classe/raça ("Quem é"); botões da pergunta com textos diferentes.
- 28/12: FE-218B ligação (d54bea14, Ipezinho) aceita. Mesa inteira: servidor dab152d5, telas fix/fe-juncao-16 4f1575c9 (com lote 20). QA completo com Sabiá.
- 28/12: LOTE 20 NO AR (telas 64633472, fonte bc3f0673; servidor continua 4e0637e4). Conferido: esteira ok, site 200, textos novos no .js, 0 ERROR.
- 28/12: FE-222 (ddd03a9c) aceito. FE-223 com Curió (Opus): trava da gaveta "Mais" no celular (Mais > Sair > Continuar aqui), já no ar, + 4 acertos; branch fix/fe-223-travas 3afb4b05.
- 28/12: QA da mesa (Sabiá, achados/QA-MESA-ONLINE.md) PODE PUBLICAR. Lote 21 em publicação: servidor 698343e3 (fonte dab152d5), telas da fonte 4f1575c9; volta ficha-api-volta:4e0637e4. Para depois (FE-224): depois de "Agora não", manter "Quero rolar"/rolagem livre; conta banida fora de "Chamar todos"; nome repetido "d10 9 (d10)". BE: avatar de banido com presença aberta.
- 28/12: FE-223 (c8f3435f, Curió) aceito: máscara da gaveta sai mesmo sem animação; Esc na aba; aviso vazio não engole clique. Junção 17 2a197c61. FE-224 com Tangará: "Desfazer" do dano em grupo sem resposta ao toque (já no ar) e acertos da mesa.
- 28/12: LOTE 21 NO AR: MESA ONLINE. Servidor 698343e3, telas b5127fc3 (fonte 4f1575c9), volta ficha-api-volta:4e0637e4. Conferido: 0 ERROR, saúde 200 (um 502 na troca), 6 tabelas criadas, desligada nos 4 jogos, 6 fichas intactas, textos no .js. Falta a etapa 0: medir o atraso entre dois aparelhos pela internet (precisa de duas contas entradas; pedir ao dono).
- 28/12: FE-224 (b2bb1440) aceito. Lote 22 = FE-222/223/224, 459 testes verdes, ensaio com Bem-te-vi. Começaram: FE-225 (Sanhaço, ONDE-EDITA 3), FE-226 (Saíra, ONDE-EDITA 5), BE-143 (Tico-tico), desenho da mesa etapa 3 (Uirapuru). Tarefas em scratchpad/tarefa-*.md. Para depois: aviso que volta após Desfazer em Sessão encerrada e dano de um só.
- 28/12: desenho da mesa etapa 3 (Uirapuru) aceito: pacotes/ONLINE-3.md (FE-230A a D, sem servidor) e maquetes/mesa-desenhada.html; imagens enviadas ao dono. Gaturamo no FE-230A/B (feat/fe-230a-mesa-desenhada).
- 28/12: BE-143 (cdbb03ef, Tico-tico) aceito: ordem fixa, contaBanida, mensagem do conflito, Física/Mental em jogo novo, concedidaPor, dois testes da base. Publicar junto com FE-225/226 (a tela tira o banido do Chamar). Ensaio 22 PODE PUBLICAR; lote 22 em publicação.
- 28/12: LOTE 22 NO AR (telas 32f40879, fonte b2bb1440; servidor 698343e3).
- 28/12: BE-143 completo em d4e7a467 (importar casa tipo sem acento). Tico-tico dispensado. Servidor do lote 23 = fix/be-143-acertos.
- 28/12: FE-230A (40838e87) e FE-230B (05b92e9a) aceitos (Gaturamo, 93 testes). Tiê no FE-230C (feat/fe-230c-mesa-jogador, com o retoque da conta no bordado), Coleirinho no FE-230D (feat/fe-230d-mesa-mestre).
- 28/12: FE-225 aceito (Sanhaço, feat/fe-225-numero-edicao; teste antigo das gavetas acertado). 1679 testes verdes. Falta conferir na tela com o servidor novo (concedidaPor). Espera o FE-226 para juntar no lote 23.
- 28/12: FE-230D (737fa9ad, Coleirinho) aceito, 165 testes; ao juntar com o C, apagar pessoas-da-mesa e o spec. Saíra estava parada num ng build travado; avisada.
- 28/12: FE-226 aceito (Saíra, 628 testes). LOTE 23 juntado: telas fix/fe-juncao-23 8ce0f5ea (FE-225 + FE-226), servidor fix/be-143-acertos d4e7a467. Ensaio com Azulão (tarefa-ensaio23.md). Publicar: servidor e telas juntos.
- 28/12: dono: "a ficha tem que ficar de fácil acesso" com a mesa aberta. Cardeal (Opus) desenha a troca ficha/mesa do jogador: pacote FE-230E (ONLINE-3E.md), entra sobre o FE-230C e antes de publicar a etapa 3. Pergunta aberta ao dono: aviso de mesa aberta e jogadas num canal do Discord.
- 28/12: dono achou os dados estranhos: FE-231 com Pintassilgo (Opus), feat/fe-231-dados-bonitos: número de pé e em destaque, dados maiores, sombra. Tiê fica com a conta junta (4d10 (7 + 6 + 1 + 8) + 5).
- 28/12: desenho ficha e mesa juntas (Cardeal) aceito: pacotes/ONLINE-3E.md, maquetes/ficha-e-mesa.html. Corrupião no E1 (chamada sempre à vista, defeito no ar), fix/fe-230e1-chamada-a-vista sobre 32f40879; publicar logo. E2 e E3 depois do FE-230C.
- 28/12: ensaio 23 PODE PUBLICAR (achados/ENSAIO-23.md, 2 defeitos leves). LOTE 23 em publicação: servidor 846b6aa0, telas sobre 32f40879. Canário no BE-144 (leitura junta total e parcelas de instantes diferentes; acento no tipo), Pardal no FE-232 (defeitos leves).
- 28/12: LOTE 23 NO AR: servidor 846b6aa0 (volta ficha-api-volta:698343e3), telas b66a1ae0; 0 erros, 200/401/302, esteira success. FE-230E1 (98836496) aceito, 175 + 23 testes, em publicação sobre b66a1ae0 (fix/fe-juncao-23b, 32d9bc45). FE-230C aceito. Junção da mesa: fix/fe-juncao-24 em wt-fe-juncao, 7bd4d4f0 (23 + 230A a D + E1), tipos ok, 155 testes; falta FE-231, E2, E3 e QA-230. Para depois: celular deitado, a mesa usa medida grande e o centro sai da vista.
- 28/12: Rolinha no E2 e E3 (ficha e mesa juntas), feat/fe-230e-ficha-e-mesa em wt-fe-cadastros, sobre 7bd4d4f0.
- 28/12: FE-230E1 NO AR: telas be94f9f7 (base das próximas publicações), servidor 846b6aa0; conferido.
- 28/12: FE-231 (eb0ce918, dados de pé e maiores) aceito; antes e depois enviado ao dono. Juntado em fix/fe-juncao-24 e, sozinho, em fix/fe-juncao-24a (wt-fe-mesa-mestre) para subir antes da mesa, depois de visto no aplicativo. Sugestão guardada: ordenar dezena e unidade do d100 na tela, como no d1000.
- 28/12: BE-144 (fd1f157e, 49b674fb) e FE-232 (e363e6b6) aceitos. LOTE 24 em ensaio (Patativa): servidor 49b674fb, telas fix/fe-juncao-24a 66693e87 (base no ar be94f9f7). Canário no BE-145: 5 testes já vermelhos no que está no ar. Mesa: fix/fe-juncao-24 em 2341ca3d.
- 28/12: BE-145 (7fa2ff68, só testes) aceito: as 5 falhas eram testes velhos. Servidor do lote 24 = 7fa2ff68 (produção igual a 49b674fb). Texto para depois: "Faltam 4 pontos" ao concluir com pontos gastos a mais soa como "distribua mais 4" (FichaValidationService:43).
- 28/12: E2 (9cfa6c47, celular: ficha e mesa a um toque) aceito no código; Rolinha no E3.
- 28/12: ensaio 24 PODE PUBLICAR (achados/ENSAIO-24.md). LOTE 24 em publicação: servidor d3490d9b (volta ficha-api-volta:846b6aa0), telas 66693e87 sobre be94f9f7. Biguá no FE-233 (d4 legível, d100 em ordem e sem encostar, mão grande menos arrumada, amostra da cor).
- 28/12: LOTE 24 NO AR: servidor d3490d9b, telas 9378ea04 (base das próximas); 0 erros, 200/401/302, esteira success.
- 28/12: E3 (789922a8) aceito. Mesa completa em fix/fe-juncao-24, dbe426a8 (lote 24 + 230A a E), 199 + 154 testes, tipos ok. QA-230 com Jaçanã, três pessoas. Servidor 7fa2ff68 (mesma produção do ar). Para publicar: base das telas 9378ea04.
- 28/12: FE-233 (ecb7e866) aceito e juntado: versão a publicar 6299b17f (fix/fe-juncao-24). Jaçanã confere os dados no fim do QA-230.
- 28/12: QA-230 NAO PUBLICAR (achados/QA-230.md): cabeçalho quebra o nome com a mesa ao lado; texto cobre os dados na mesa estreita. Combate, segredo, 3 pessoas e mesa desligada passaram; servidor 0 ERROR. Socó no FE-234 (cabeçalho, Entrar, faixa, fora agora), Maguari no FE-235 (centro da mesa). Depois: juntar em fix/fe-juncao-24 (6299b17f) e reconferir.
- 28/12: MESA NOVA NO AR a pedido do dono ("já pode subir e fazer deploy"): telas 36984dd0 (fonte 6299b17f, base das próximas), servidor d3490d9b; 0 erros, 200/401/302, esteira success. Defeitos do QA-230 conhecidos e avisados; FE-234 e FE-235 sobem em seguida.
- 28/12: FE-234 (2cc0f626) aceito e juntado em fix/fe-juncao-24. Falta o FE-235 (Maguari) para publicar.
- 28/12: FE-235 (709aee13) aceito; consertos da mesa em publicação (493d6967 sobre 36984dd0). Gralha no FE-236 (cadastros: C11, C12, C13, I5, I9, I10, T3), Choca no FE-237 (criar e editar: C8, C9, C10, I1 e afins).
- 28/12: CONSERTOS DA MESA NO AR: telas 0950058c (fonte 493d6967, base das próximas), servidor d3490d9b; 0 erros, 200/401/302, esteira success.
- 28/12: FE-236 (7b4eaacd, ba477280) aceito e juntado. Surucuá na análise do item que dá vantagem, condição ou habilidade enquanto equipado (pacotes/ITEM-QUE-DA.md).
- 28/12: FE-237 (39842400) aceito; LOTE 27 em publicação: telas f1014ec0 sobre 0950058c. Confirmado (C15): jogador com ficha finalizada troca de classe sem pergunta; depende da regra "só o Mestre troca raça ou classe depois de finalizar", perguntada ao dono.
- 28/12: pacote ITEM-QUE-DA pronto (S1, S2 servidor; T1, T2 telas). Tesourinha na S1 (BE-117, feat/be-117-item-que-da, base 7fa2ff68). 4 perguntas ao dono; construindo com a resposta padrão de cada uma. Publicar S1 e S2 juntas, antes das telas; depois do primeiro efeito novo cadastrado, não dá para voltar o servidor à versão antiga.
- 28/12: LOTE 27 NO AR: telas c6a4b780 (fonte f1014ec0, base das próximas), servidor d3490d9b; 0 erros, 200/401/302, esteira success.
- 28/12: BE-117 S1 pronta (07389d69, 0e750c0e, 3fefa1a6), em revisão (Quero-quero, com PostgreSQL). Cigarra na S2, Marreca na T1 (FE-189). Falta a T2, depois da S2 e da T1.
- 28/12: revisão da S1 (achados/REVISAO-BE-117-S1.md): 6 achados, nenhum vazamento nem nível gravado errado; troca de versão provada em PostgreSQL 18. Siriri conserta em fix/be-117-s1-ajustes. Decisão minha, a avisar: jogador não pega sozinho item que dá Insólitus ou vantagem só por item.
- 28/12: ajustes da S1 aceitos (cc894683, e70098ef, a87d01b6 em fix/be-117-s1-ajustes; campo soOMestreEntrega no item). A juntar com a S2; a recusa de virar Título e o soOMestreEntrega precisam olhar também as dádivas do exemplar.
- 28/12: BE-117 S2 pronta (0601c631, 3db5551a) e junta com os ajustes em fix/be-juncao-28 (c3d8dbd4; 214 testes verdes). Carcará revisa. Marreca termina a T1; depois a T2.
- 28/12: FE-189 T1 aceita (e6c8fbc7, d2b4b2ef) e juntada em fix/fe-juncao-28 (9b622f4a, com modelos e texto comuns). T2 dividida: Irerê (ficha, impressão, item trancado) e Saracura (Sessão, Dar efeito, tempo real).
- 28/12: revisão da S2 (achados/REVISAO-BE-117-S2.md): sem vazamento nem perda; PostgreSQL 18 ok. Batuíra conserta 1, 2, 4, 5, 6 e 7 em fix/be-117-s2-ajustes. Decisões minhas, a avisar: jogador que duplica a própria ficha não leva o que só o Mestre entrega; opção posta pelo Mestre no kit da classe continua valendo.
- 28/12: pedido do dono: revisão de UX de todas as telas do jogador, com foco no que deveria ser escolhível ou configurável. Japacanim (entrada, criação, conta, dados, mural, impressão) e Bigodinho (ficha aberta e mesa). Saída em achados/UX-JOGADOR-1.md e -2.md. Dono avisado das quatro regras das habilidades; ainda sem resposta.
- 28/12: ajustes da segunda revisão aceitos (a3144a6b, 3c9894d4, 70f6df0a, 7779c61f) e juntos em fix/be-juncao-28 (78f73bc4), em teste. Ao publicar: conferir a SQL alterada em PostgreSQL no ensaio final.
- 28/12: UX-JOGADOR-2 pronta (achados/UX-JOGADOR-2.md). Bigodinho escreve o pacote (pacotes/UX-JOGADOR-2.md): parte 1 sem decisão, parte 2 à espera do dono.
- 28/12: DONO APROVOU ("pode fazer todos") as propostas da UX-JOGADOR-2 com os padrões sugeridos: redistribuir pontos só pelo Mestre (jogo novo), Comprei/Ganhei, chaves do Mestre (pegar item, somar dinheiro, curar tudo, ver itens do Mestre, número da sorte), requisitos das vantagens valendo; jogos existentes não mudam sozinhos. Não foi resposta às quatro regras da escolha de habilidades.
- 28/12: UX-JOGADOR-1 pronta (achados/UX-JOGADOR-1.md). Japacanim escreve o pacote. Decisões a pedir ao dono: sair do jogo, começar gênero/índole/presença vazios, duplicar personagem, companheiro, mural.
- 28/12: pacote UX-JOGADOR-2 pronto (S0 a S4, T0 a T5). S0 = BE-146 (Choró-boi, base 78f73bc4); S1 a S3 = BE-147 a 149; S4 = BE-151; T0 a T5 = FE-238 a 243, depois da T2 do item.
- 28/12: pacote UX-JOGADOR-1 pronto (P1 a P5 sem decisão; A1, A2 e R à espera do dono). Números: P1 = FE-244, P2 = BE-152, P3 = FE-245, P4 = FE-246, P5 = FE-247.
- 28/12: T2A (44f21a80, e0f5a81a, c893431b) e T2B (7ca60fef, 63e66bce, ea08de5c, 20fa8a17) aceitas e juntas em fix/fe-juncao-28 (298ea229; 805 testes). Trinca-ferro no ensaio final com o servidor 78f73bc4.
- 28/12: em construção, a partir de 298ea229 e 78f73bc4: FE-244 (Guaxe), FE-246 e 247 (Tuim), BE-152 (Anu, wt-be-ux). FE-245 depois.
- 28/12: S0 = BE-146 (313f2852) aceito, com o desfazer da IA consertado; BE-152 (115861d0) aceito e junto: base f2d7d499. Em construção: BE-147 (Maracanã, wt-be-mesa), BE-149 e 148 (Ararinha, wt-be-ux). PostgreSQL 18 do BE-152 fica para o ensaio do lote.
- 28/12: NO AR o item que dá vantagem, condição e habilidade (BE-117, FE-189): servidor 41e82093 (= 78f73bc4; volta ficha-api-volta:d3490d9b, só até alguém cadastrar o primeiro efeito novo), telas 73d4a53a (= c8fedeae). Ensaio Trinca-ferro: PODE; achado 1 consertado (c8fedeae), achado 2 = FE-248 (Noivinha). Sobra pequena: a Revisão da criação não conta item dado pelo Mestre no rascunho. BE-147 a 149 sobre f2d7d499. FE-245 com a Noivinha.
- 28/12: BE-149 (2ca66f5f) e BE-148 itens 1 a 3 (80db0ba2) entregues. Item 4 (esconder itens): decidido como os Insólitus, um lugar só, com o que a pessoa conhece na chave da cópia do pacote de regras; Ararinha segue.
- 28/12: FE-248 (9d4d45b2) aceito e publicado só nas telas (publicar29); hash em origin/main.
- 28/12: FE-244 (ed4de7a0) aceito e junto em fix/fe-juncao-28; espera FE-246 e 247 (Tuim) para subir.
- 28/12: FE-245 (3a87ac43) aceito e junto em fix/fe-juncao-28; sem efeito até o servidor com BE-152 subir.
- 28/12: S1 = BE-147 (ded484bc) aceito, com dois testes antigos atualizados (3e344d4f). S4 = BE-151 com a Jandaia, wt-be-mesa.
- 28/12: BE-148 fechado (161d0164, com ajuste de velocidade meu em teste). FE-246 (2733747a) e FE-247 (5aa52633) aceitos e juntos (ffdc54c5). T0 = FE-238 com a Pipira, wt-fe-classe.
- 28/12: NO AR telas 5c6f30f1 (= ffdc54c5): FE-244 a 247. Servidor segue 41e82093.
- 28/12: T0 = FE-238 (b868a146) aceito e junto. Servidor junto em fix/be-juncao-28: 7a29f7f1 (S0, S1, S2, S3, BE-152). Em construção: FE-239 (Gavião), FE-240 (Seriema), FE-241 (Jacu), FE-242 (Mutum). A fazer: BE-153, duas regras gravadas juntas perdem uma (travar o jogo com findByIdParaAlterar antes de ler, com teste de concorrência).
- 28/12: FE-239 (be9dbe1a) e FE-242 (6d8cf7ae) aceitos, com retoques meus, e juntos em fix/fe-juncao-28. Pequeno para depois: em Membros do corpo os nomes sem vida aparecem em duas frases seguidas.
- 28/12: FE-240 (9c413909, com conserto meu: 409 de choque de gravação não é compra feita) e FE-241 (fb39d67b) aceitos e juntos em fix/fe-juncao-28 = 83f26b85. BE-151 (cfbf2b55) aceito e junto em fix/be-juncao-28 = ac127c14. Em construção: FE-243 (Maria-faceira), BE-153 e BE-154 com prova em PostgreSQL 18 (Sovi). Depois: ensaio de QA com tudo junto e publicação, servidor antes das telas.
- 28/12: BE-153 (167f72e2) e BE-154 (f3896a99) aceitos; servidor do lote em fix/be-juncao-28 = f3896a99. Provado em PostgreSQL 18: sobe sobre o banco do ar, jogo antigo igual. VOLTA: 41e82093 sobe no banco novo, mas jogo com requisito BONUS dá erro nas vantagens; a saída é marcar esses requisitos como excluídos (anotar os ids antes, com ok do dono). Ensaio QA-231 com Savacu. Para depois: faixas de carga e escada também segurarem o jogo ao gravar.
- 29/12: FE-243 (9a23ef69) aceito; telas do lote completas em fix/fe-juncao-28 = 9a23ef69. Falta o ensaio QA-231 e publicar.
- 29/12: PUBLICADO o lote 31 (UX-JOGADOR-2 inteira). Servidor main 9682b9e7 (= 61d5a68c em fix/be-juncao-28), telas main 2ae8171c (= 91e530f8 em fix/fe-juncao-28). 0 erros, 200/401/302, textos no ar, contagens do banco iguais (9 fichas, 87 itens, 57 requisitos, 5 jogos), 0 requisitos BONUS. Volta: ficha-api-volta:41e82093, limpa só enquanto ninguém criar jogo novo nem requisito de bônus.
- Ensaio QA-231 (Savacu): impedia só o "Repor" de graça fora do modo Livre; consertado, junto com kit/item escondido que contava o nome e o aviso de tirar pontos que o jogador não pode tirar. PARA DEPOIS (pequenos): janela de compra não relê o saldo aberta; motivo fora de "Prospecções pendentes"; salvar ficha morta a traz de volta sem avisar; descrição recusada em ficha morta; preço em Prata e cobrança em Bronze; no celular cabem 2 das 4 favoritas, na ordem do cadastro; faixas de carga e escada segurarem o jogo ao gravar.
- 29/12: retorno de quem usou a ficha impressa: folha Completa para jogar só no papel (origens em atributos, vida e bônus; sorte nas aptidões; mais espaço em vantagens, habilidades e itens). [FE-249](pacotes/FE-249.md), Builder FE - Urutau (Opus).
- 29/12: FE-249 (f5462c9d, ec1268b8) revisada, junta em fix/fe-juncao-28 (6ffc4ccb) e publicada, só telas: main aa9e3482. Servidor segue 9682b9e7. Falta alguém imprimir em papel. Em aberto com o dono: classe dar atributo? quem soma a sorte da aptidão (hoje só o Mestre)?
