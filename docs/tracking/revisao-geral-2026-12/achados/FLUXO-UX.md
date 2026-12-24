# FLUXO-UX · Fluxos ponta a ponta e redesenho mínimo

Analista - Trilha · 2026-12-24 · **EM ANDAMENTO** (gravação por partes)

Só leitura de código, specs e prints do QA. Nada foi executado: nem teste, nem build, nem navegador.
Caminhos relativos a `src/app/` do front, salvo indicação. `WZ/` = `features/jogador/pages/ficha-form/`; `JD/` = `features/jogador/pages/ficha-detail/`; `CFG/` = `features/mestre/pages/config/`.
Defeito já descrito em outro relatório aparece só pelo ID (FM = FE-MESTRE, J = FE-JOGADOR, BE, CT = CONTRATO, QA). Os IDs `FX` são deste relatório.
Severidade: P0 não funciona, P1 funciona errado, P2 cosmético ou dívida.

## 1. Resumo

Nenhum dos cinco fluxos chega ao fim sem travar.

| Fluxo | Onde para hoje | O que destrava |
|---|---|---|
| 1. Mestre cria, configura, convida, aprova | Mestre sem jogo não entra em `/mestre/*`; a configuração não tem saída; não há como convidar | F1, F2, F4, F9 |
| 2. Jogador entra, cria, usa, sobe de nível | Jogador novo não passa da home; sem "jogo atual" não cria ficha; o wizard termina em 404; os pontos do nível não abrem | F1, F4, F5, F6 |
| 3. Mestre conduz a sessão | XP sempre dá erro; dano por membro não aparece; cada ação exige abrir uma ficha | F6, F8 |
| 4. Configuração com fichas existentes | A mudança não chega às fichas e excluir algo em uso não avisa | B1, F10, F11 |
| 5. Troca de papel e de jogo | Dois "atuais" independentes: o cabeçalho diz um jogo e a tela edita outro | F1, F2 |

A causa que mais se repete: **"jogo atual", "contexto" e "papel global" são três estados separados**. Unificar isso resolve boa parte dos fluxos 1, 2 e 5.

## 2. Fluxos

### 2.1 Mestre cria jogo, configura, convida e aprova

| Passo | Hoje | Vem de / vai para | Como sabe que deu certo |
|---|---|---|---|
| 1. Entrar | login → `/dashboard` | home com "Bem-vindo, Mestre !" sem nome (QA-04) | não sabe |
| 2. Criar jogo | "Criar Novo Jogo" → `/mestre/jogos/novo` | sem nenhum jogo, cai em "sem permissão" (FX-01) | toast em dobro no meio da tela (FM-42, QA-05) |
| 3. Depois de criar | volta à lista | nada leva a configurar ou convidar (FX-05) | o jogo não vira o atual (QA-03) |
| 4. Configurar | `/mestre/config` → abre em Atributos | 19 itens de menu sem ordem nem indicação do que falta (FX-07) | toast; contadores nunca aparecem (FM-29) |
| 5. Sair da configuração | **não há caminho** (FX-06) | só pelo "voltar" do navegador | |
| 6. Convidar | **não existe** | menu "Participantes" dá 404 (FM-21) | |
| 7. Aprovar | Meus Jogos → olho → aba Participantes | nenhum aviso visível de pedido pendente (FX-08) | toast |

- **FX-01 | P0 | `guards/role.guard.ts:30-38`, `core/services/context.service.ts:40-89`** | Quem ainda não tem jogo clica em "Criar Novo Jogo" ou "Jogos Disponíveis" e recebe "sem permissão". | O papel ativo sai só de `user.jogos`; lista vazia dá papel nulo e o guard recusa. | Sem contexto, usar `user.role` como papel ativo. Liberar sempre `/mestre/jogos`, `/mestre/jogos/novo` a quem tem `role=MESTRE`, e `/jogador/jogos` a qualquer autenticado. | Leitura dos dois arquivos. Confirma o "possível P0, primeiro jogo" do FE-MESTRE.
- **FX-05 | P1 | `features/mestre/pages/jogo-form/jogo-form.component.ts` (sucesso do criar)** | Cria o jogo, volta à lista e não sabe o próximo passo. | Só navega para `/mestre/jogos`; não seleciona o jogo. | Selecionar o jogo criado e ir para `/mestre/jogos/:id`, com o bloco "Próximos passos" (seção 4.3). | Leitura; QA-03.
- **FX-06 | P0 | `CFG/config-layout.component.ts:44-164`, `app.routes.ts:252`, `backRoute="/mestre/config"` em 10 telas** | Entra em Configurações e não consegue voltar ao resto do sistema. O botão "Voltar" leva sempre para Atributos. | A rota fica fora do `MainLayoutComponent`, e o layout próprio só tem hambúrguer, seletor e etiqueta: nenhum link de saída. `/mestre/config` redireciona para `atributos` (`app.routes.ts:20-23`). | No cabeçalho do layout, botão "Voltar ao jogo" → `/mestre/jogos/{id atual}`. Remover `app-page-header` das 10 telas: o título já está na tabela. | Leitura; print `modal-novo-vantagens.png`.
- **FX-07 | P1 | `CFG/config-sidebar.component.ts:150-262`** | Menu com 19 itens em ordem que contraria a dependência: Vantagens vem antes de Categorias, que é obrigatória; Dica de Atributos cita "DES, CON, CAR", que não são do sistema. | Lista fixa sem agrupamento nem dependência. | Agrupar e ordenar como na seção 4.4, com contagem e alerta "falta configurar". | Leitura.
- **FX-08 | P1 | `features/dashboard/mestre-dashboard`, `features/mestre/pages/dashboard/dashboard-mestre.component.ts`** | Chega pedido de entrada e o Mestre não fica sabendo se não abrir o jogo. No computador, o selo de pendentes nem aparece. | O selo está só na sidebar global, que no desktop fica escondida (FM-25). | Mostrar pendentes no painel do jogo, com Aprovar e Recusar ali mesmo. | Leitura.
- **FX-09 | P2 | `jogos-api.service.ts:108-136`** | Reativar, duplicar, exportar e importar jogo existem na API e não têm botão. O filtro "Inativo" nunca encontra nada. | Ações sem tela; `ativo` equivale a "não excluído". | Tirar o filtro agora. Duplicar e exportar ficam na decisão D-F5: hoje perdem configuração (BE-24, BE-25). | Busca em `src/app`.

### 2.2 Jogador entra, cria ficha, joga e sobe de nível

| Passo | Hoje | Onde trava |
|---|---|---|
| 1. Entrar | `/dashboard` do jogador | "Selecione um jogo no topo", mas o seletor não existe para ele (FX-10) |
| 2. Achar o jogo | `/jogador/jogos` | FX-01; a lista só traz jogos de que já participa (CT-06); todo cartão diz "Mestre" (CT-05) |
| 3. Pedir entrada e esperar | botão não aparece (CT-05) | nada avisa quando o Mestre aprova (FX-11) |
| 4. Criar ficha | "Nova Ficha" | desabilitada: não há jogo atual (FX-02) |
| 5. Wizard, 6 passos | salva rascunho a cada passo | laço de requisições sem atributos ou aptidões (J11); "Próximo" travado sem motivo se falta raça, classe, gênero, índole ou presença (FX-12) |
| 6. Concluir | "Criar" | página 404 (J01) |
| 7. Usar na sessão | aba Sessão, a última de 9 | sem membros do corpo (J06); o cabeçalho não acompanha (J38) |
| 8. Subir de nível | botão "N para distribuir" | não abre (J04); "Voltar" mostra saldo errado (J33); não há onde comprar vantagem nova (FX-13) |

- **FX-02 | P0 | `shared/layout/header.component.ts:221`, `features/jogador/pages/jogos-disponiveis/jogos-disponiveis.component.ts:222`, `core/services/current-game.service.ts`** | Jogador aprovado vê "Nenhum jogo selecionado" e "Nova Ficha" desabilitada. O wizard o manda embora (`WZ/ficha-wizard.component.ts:463`). | O header só carrega os jogos se `isMestre()`, e a tela de jogos chama a API sem alimentar o store de onde sai o jogo atual. | Carregar os jogos para qualquer papel, em um só lugar. Se houver um único jogo aprovado, ele vira o atual. "Entrar" seleciona o jogo e vai para `/jogador/fichas`. | Leitura.
- **FX-10 | P1 | `features/dashboard/jogador-dashboard/jogador-dashboard.component.ts`** | "Voltar" leva à mesma tela, e a orientação cita um seletor que o Jogador não vê. | Texto e rota fixos. | Trocar pela home da seção 4.2. | Leitura.
- **FX-11 | P1 | `jogos-disponiveis.component.ts`** | Pede entrada e precisa recarregar a página para saber se foi aprovado. | Estado lido só ao abrir (GAP-025-06, prioridade P1 na Spec 025). | Reler ao voltar o foco à janela e pelo botão "Atualizar". Quando aprovado, o cartão vira "Entrar". | Leitura e Spec 025.
- **FX-12 | P1 | `WZ/steps/step-identificacao`** | Jogo sem raça, classe, gênero, índole ou presença: select vazio, "Próximo" apagado, nenhuma explicação. | Obrigatórios sem tratamento de lista vazia. | `p-message severity="warn"` no topo do passo: "Este jogo ainda não tem: Raças, Índoles". Para o Mestre, link direto a cada configuração. Para o Jogador, "Avise o Mestre". | Leitura.
- **FX-13 | P0 | `JD/components/level-up-dialog`, `JD/components/ficha-vantagens-tab`** | O level-up manda ir à aba Vantagens "para comprar ou evoluir", mas lá só dá para evoluir o que já tem. Pontos novos não compram vantagem nova. | A compra só existe no passo 5 do wizard. | Botão "Comprar vantagem" na aba, abrindo em dialog o `step-vantagens` que já existe. | Leitura; `comprarVantagem` já existe em `ficha-business.service.ts:171`.
- **FX-14 | P1 | `WZ/ficha-wizard.component.ts`** | Não há "Sair e continuar depois", embora o rascunho seja salvo. | `cancelar()` existe e nenhum botão o chama. | Botão de texto "Sair e continuar depois" no rodapé, com o aviso "Rascunho salvo". | Leitura.
- **FX-15 | P1 | `WZ/steps/step-vantagens`** | A compra grava no clique e o Jogador não consegue desfazer, enquanto nos outros passos o "+" é reversível. | Compra imediata, sem aviso. | Confirmar mostrando custo e saldo: "Comprar X por 3 pontos? Restam 2. Só o Mestre pode desfazer." | Leitura.

### 2.3 Mestre conduz a sessão

Uma sessão com 5 personagens hoje, só para dar XP: 5 × (abrir jogo → aba Fichas → abrir ficha → Resumo → "+XP" → confirmar → voltar), cerca de 35 cliques. E o XP dá erro (J02).

| Ação | Hoje | Problema |
|---|---|---|
| XP | dentro de cada ficha | sempre 400 (J02); em seguida o level-up abre para o Mestre, sem dizer quem distribui |
| Dano, vida, essência | aba Sessão, 9ª aba | membros ausentes (J06); 0 de vida volta ao máximo (BE-32) |
| Vantagem e Insólitus | aba Vantagens | bônus não muda (J36, BE-30); revogar não pergunta nem deixa conceder de novo (BE-20) |
| Prospecção | aba da ficha ou "Prospecção Pendentes" | conceder não muda nada na tela (J45); lista não segue a troca de jogo (FM-06) |
| NPC | Novo NPC no menu do Mestre | FX-17, FX-18 |

- **FX-16 | P1 | `features/mestre/pages/dashboard/dashboard-mestre.component.ts`** | Não existe visão do grupo: o painel mostra totais e "últimas alterações", nada que se use durante o jogo. | O painel da sessão foi desenhado em `docs/design/MODO-SESSAO.md` (seção 3) e não foi construído. | Transformar `/mestre/dashboard`, que já tem rota e menu, no painel da seção 4.5. Não exige rota nova. | Leitura da tela e do design.
- **FX-17 | P1 | `features/mestre/pages/npcs/npcs.component.ts:584-592`** | Escolhe a dificuldade, os atributos se preenchem, cria o NPC, e ele nasce com tudo zerado. | Os campos `atributo_*` nunca são enviados, e `NpcCreateRequest` não os aceita. | Após criar, chamar `atualizarAtributos(npc.id, [...])`, que já existe (`fichas-api.service.ts:227`). Valor acima do limite do nível é recusado pelo back: ver T-05. | Front e DTO do back lidos. Resolve a dúvida aberta no FE-MESTRE.
- **FX-18 | P1 | `npcs.component.ts:88-92`, `app.routes.ts:187`** | O NPC criado exige achar a linha e clicar no olho para continuar. "Voltar" vai para Meus Jogos. | Sem próximo passo; `mestre/fichas/criar-npc` é rota sem nenhum botão que leve a ela. | Depois de criar, abrir a ficha do NPC. Remover a rota órfã `criar-npc`. | Busca em `src/app`.
- **FX-19 | P0 | `JD/ficha-detail.component.ts:881`** | Excluir um NPC pela ficha termina em 404. | Navega para `/mestre/fichas`, que não existe. | Ir para `/mestre/npcs`. Esconder "Deletar" em ficha de jogador (J37). | `app.routes.ts`.
- **FX-20 | P1 | `JD/ficha-detail.component.ts`; `PUT /fichas/{id}/status` no back** | Personagem morre e não há como marcar. | Endpoint sem tela (CT-22; US-025-01, P0 na Spec 025). | Ação do Mestre "Marcar como morta" ou "abandonada", com confirmação e etiqueta no cabeçalho. | Busca em `src/app`.
- **FX-21 | P1 | `mestre/fichas/criar` (`app.routes.ts:182`)** | O Mestre não tem botão para criar ficha de personagem. Pela URL, a ficha nasce sem dono. | Rota órfã; o back só preenche o jogador se o usuário não for Mestre. | Manter sem botão até D-F2. | Busca e `FichaService`.

### 2.4 Manutenção de configuração com fichas existentes

| O Mestre faz | O que acontece com as fichas | O que a tela diz |
|---|---|---|
| Cria atributo, aptidão, bônus, membro ou dado | não aparece nas fichas antigas (CT-26, BE-17) | "criado com sucesso" |
| Muda fórmula, bônus ou efeito | ficam com o número antigo até alguém editar cada uma (BE-16) | "atualizado com sucesso" |
| Renomeia sigla | bônus que a usam viram 0 (BE-11) | nada |
| Exclui item em uso | o sistema deixa (BE-10, CT-31) | "não pode ser desfeita", sem dizer quem usa (FM-58) |
| Exclui e recria com o mesmo nome | 409 sem explicação (BE-18) | erro genérico |
| Usa sigla já existente ao editar | a validação não acusa (BE-26) | "atualizado com sucesso" |

- **FX-22 | P1 | telas de `CFG/configs/*`, `core/services/business/config/*`** | O Mestre não tem como saber que uma mudança não chegou às fichas. | O sucesso do cadastro não fala das fichas. | O back recalcula as fichas do jogo ao salvar (pacote B1) e o toast informa: "Atributo salvo. 5 fichas atualizadas." | Leitura; BE-16.
- **FX-23 | P1 | `shared/components/base-config/base-config.component.ts:165-189`** | Excluir algo em uso não explica a consequência. | A confirmação é texto fixo e o back não informa uso. | Com o 409 do back trazendo a contagem, mostrar "Guerreiro está em 3 fichas: Aldric, Lyra, Thorin". O comportamento é a decisão D-F1. | Leitura.

**Dependências que a interface não explica** (ordem em que precisam existir):

| Para cadastrar | Precisa antes de | Hoje |
|---|---|---|
| Aptidão | Tipo de aptidão | explica, com link (`CFG/configs/aptidoes-config:79`). **É o modelo a copiar** |
| Vantagem | Categoria de vantagem | select vazio (FM-68) |
| Item | Raridade e Tipo de item | dois selects vazios (FM-52) |
| Bônus | Atributos, pelas siglas da fórmula | dica com siglas fixas (FM-57) |
| Classe: bônus, aptidões, equipamento | Bônus, Aptidões, Itens | selects vazios (FM-53, FM-63) |
| Raça: bônus, classes permitidas | Atributos, Classes | selects vazios (FM-53) |
| Dificuldade de NPC | Atributos | não há tela (CT-23) |
| Criar ficha | Gênero, Raça, Classe, Índole, Presença, Níveis, Atributos, Aptidões | trava sem explicar (FX-12, J11) |

**Os quatro estados por área:**

| Área | a) padrão | b) vazio | c) parcial | d) alterada ou excluída |
|---|---|---|---|---|
| Wizard | termina em 404 (J01) | laço (J11), trava muda (FX-12) | raça sem classe permitida: conferir T-02 | rascunho com raça excluída: T-01 |
| Ficha: resumo | erro de locale (J05), XP cheio (J31) | "não distribuído" ambíguo (J30) | bônus com sigla inexistente vale 0 sem aviso | BE-11, BE-16 |
| Ficha: sessão | sem membros (J06) | sem mensagem | membro sem porcentagem: T-03 | membro novo não aparece (BE-17) |
| Level-up | não abre (J04) | teto 999 ou travado (J15) | nível sem pontos: botão some, correto | BE-33 |
| NPC | atributos perdidos (FX-17) | dificuldade sem opções e sem explicação | ok | T-01 |
| Prospecção | sem quantidade (J45) | "Conceder" abre select vazio | ok | T-01 |
| Configuração | padrões somem no "Novo" (FM-04) | ok na tabela base | FM-52, FM-53, FM-68 | FM-55, FM-58 |

### 2.5 Troca de papel e de jogo atual

Três fontes respondem hoje à pergunta "onde estou e quem sou":

| Fonte | Onde fica | Quem usa |
|---|---|---|
| `CurrentGameService.currentGameId` | localStorage | telas, configuração, wizard |
| `ContextService.contextKey` | sessionStorage | guards e etiqueta do cabeçalho |
| `AuthService.isMestre()` | papel global do usuário | dashboard, menu, ficha, wizard, prospecção |

- **FX-03 | P0 | as três fontes acima** | O cabeçalho diz "Klayrah QA" e a tela edita "Campanha Vigia" (QA-02). Quem é Mestre num jogo e Jogador em outro vê botões do papel errado (J25). | Estados independentes. | Fonte única: o contexto `{jogoId, papel}`. `currentGameId` e `isMestre` passam a ser `computed` dele, mantendo os nomes públicos para não mexer em cada tela. | Leitura; prints `mestre-dashboard.png` e `config-atributos.png`.
- **FX-04 | P1 | `shared/layout/header.component.ts`** | Dois seletores no topo com o mesmo nome repetido até três vezes (QA-09); no celular, nenhum. | Seletor de jogo só em `xl`, contexto só em `md`. | Um seletor só, em todos os tamanhos (seção 4.1). | Leitura e prints.
- **FX-24 | P1 | `features/mestre/mestre-layout.component.ts`** | O aviso "visualizando como Jogador" e o "Voltar para Mestre" nunca aparecem. | Estão no layout do Mestre, que não é usado em `/jogador/*`. | Dispensar o aviso: o seletor único mostra o papel e troca de volta. | Leitura.
- **FX-25 | P1 | `core/services/context.service.ts`** | Pedido pendente, recusado ou banido aparece como jogo disponível; ao entrar, "sem permissão". | A lista não olha o status (CT-18). | Só participação APROVADA vira contexto. | Leitura.
- **FX-26 | P1 | `services/auth.service.ts` (logout)** | Outra pessoa entra no mesmo navegador e herda o jogo atual anterior. | `currentGameId` não é limpo. | Limpar jogo e contexto no logout. | Leitura.
- **FX-27 | P1 | `interceptors/error.interceptor.ts`** | Uma chamada secundária negada tira a pessoa da tela. O texto do 403 diz sempre "restrita apenas para mestres", e "Ir para Home" dá em 404. | CT-16, FM-20. | 403 só mostra mensagem; navegação fica com os guards. Texto neutro: "Você não tem acesso a esta página neste jogo." | Leitura.

## 3. Padrão único

Conferido em `node_modules/primeng/types` (21.1.1). Layout só com PrimeFlex 3.3.1. As classes estilo Tailwind (`flex-col`, `items-center`, `justify-between`, `grid-cols-*`) não existem no projeto (J07): **cada pacote troca as dos arquivos que tocar**.

| Item | Padrão | Componente e entradas | Hoje |
|---|---|---|---|
| Cabeçalho de página | Voltar opcional, título, subtítulo e ações à direita; no celular as ações descem | `app-page-header` com `title`, `subtitle`, `backRoute` e conteúdo projetado `[acoes]`; `TooltipModule` importado | quatro formatos diferentes; o do NPC monta por fora |
| Tabela | Busca e "Novo" acima; ações na última coluna com `aria-label` | `p-table` com `[loading]`, `[scrollable]="true"`, `[rowHover]="true"`, `size="small"`, `#emptymessage`; paginador só acima de 10 linhas | `responsiveLayout`, `styleClass` e classes antigas misturados |
| Dialog de formulário | Botões sempre visíveis no rodapé; Cancelar em texto, ação à direita com `[loading]`; não fecha se der erro | `p-dialog` com `[modal]="true"`, `[draggable]="false"`, `#footer`, `[style]="{ width: '38rem' }"`, `[breakpoints]="{ '768px': '95vw' }"` | botões dentro do corpo, somem ao rolar; larguras em cinco formatos |
| Largura do dialog | 30rem simples, 38rem médio, 56rem com abas | `[style]` | vantagens sem largura (FM-66) |
| Estado vazio | Ícone, o que falta, por que importa e **um botão que resolve** | `app-empty-state` com `icon`, `message`, `description` e novos `actionLabel` e `(action)` | sem botão em nenhuma tela |
| Falta outra configuração | Aviso com link | `p-message severity="warn"` com `routerLink`, no modelo de Aptidões | só Aptidões tem |
| Select vazio | Diz o que falta | `p-select [emptyMessage]="'Nenhuma categoria cadastrada'"` | texto padrão |
| Carregando página | Forma do conteúdo | `p-skeleton`; tabela usa `[loading]` | pisca "Nenhum cadastrado" (FM-16) |
| Carregando ação | No próprio botão | `p-button [loading]` | sem indicação ao salvar em parte das telas |
| Erro ao carregar | Na página, com "Tentar novamente" | `p-message severity="error"` e `p-button` | aparece como lista vazia (J56) |
| Erro ao salvar | Uma mensagem só; campo inválido marcado | interceptor dá o toast; `app-form-field-error` no campo | dois toasts (FM-43, J70) |
| Sucesso | Toast curto no canto, dizendo o que mudou | `p-toast position="top-right"`, `[preventOpenDuplicates]="true"`, `[breakpoints]="{ '768px': { width: '92vw', right: '4vw', left: '4vw' } }"` | no centro, cobrindo a tela (QA-05) |
| Confirmação | Só para o que não se desfaz; botão com o verbo e nome do item no texto | `p-confirmDialog` + `acceptButtonProps: { severity: 'danger', label: 'Excluir' }`, `rejectButtonProps: { severity: 'secondary', text: true }` | parte das exclusões não pergunta (FM-11, FM-59, J71) |
| Mobile | Uma coluna abaixo de 768px, toque mínimo de 44px, abas roláveis, tabela com rolagem | `p-tabs [scrollable]="true"`, `p-inputnumber buttonLayout="horizontal"` | 9 abas e 6 passos não cabem |
| Passos | Número e só o rótulo do passo atual no celular | `p-stepper [linear]="true"`, já usado no level-up | wizard usa `p-steps` |

Textos: acentuação completa, "você", verbo no botão. Nome de enum nunca aparece para o usuário (FM-67).

## 4. Redesenho mínimo por tela

### 4.1 Cabeçalho e menu (todas as telas)
- Um `p-select` de contexto, em todos os tamanhos: cada opção mostra o nome do jogo e um `p-tag` "Mestre" ou "Jogador". O rodapé (`#footer`) tem "Encontrar jogo" e, para o Mestre, "Criar jogo".
- Trocar de contexto leva ao painel do papel: `/mestre/dashboard` ou `/jogador/fichas`.
- Um menu só, montado pelo papel do contexto. Fixo em `lg`; abaixo disso, `p-drawer` que fecha ao navegar. Sai o botão flutuante do Mestre.
- **Mestre:** Painel, Jogo e participantes (`/mestre/jogos/{id}`), NPCs, Configurações, Meus jogos.
- **Jogador:** Minhas fichas, Jogos, Habilidades (conforme D-F4).
- "Prospecção Pendentes" vai para dentro do Painel. A rota continua válida.

### 4.2 Home (`/dashboard`)
Vira ponto de passagem:
- Com contexto: redireciona ao painel do papel.
- Sem jogo, papel Mestre: estado vazio "Crie seu primeiro jogo".
- Sem jogo, papel Jogador: estado vazio "Encontre um jogo e peça para entrar" → `/jogador/jogos`.

Some o par de dashboards do Mestre, junto com os números errados ("Jogadores Ativos" mostra o total de jogos).

### 4.3 Jogo do Mestre (`/mestre/jogos/:id`)
- Bloco "Próximos passos", visível até haver jogador aprovado: (1) conferir a configuração, (2) avisar os jogadores para pedirem entrada pela lista de jogos, (3) aprovar pedidos.
- Aba na URL (`?aba=participantes`), para o menu e os avisos apontarem direto.
- Pendentes no topo da aba, com "Aprovar" e "Recusar". Recusar confirma.
- Contagem: "3 jogadores, 1 pedido pendente". Sem contar o Mestre (CT-21).

### 4.4 Configuração (`/mestre/config`)
- Cabeçalho: "Voltar ao jogo", nome do jogo e o seletor.
- Menu em grupos, na ordem de dependência:
  1. **Base:** Atributos, Tipos de aptidão, Aptidões, Bônus, Membros do corpo
  2. **Personagem:** Gêneros, Índoles, Presenças, Classes, Raças
  3. **Progressão:** Níveis, Pontos de vantagem, Categorias de vantagem, Vantagens
  4. **Sessão:** Prospecção, Habilidades
  5. **Equipamentos:** Raridades, Tipos de item, Itens
- `p-badge` com a contagem; `severity="warn"` e "0" quando o item é obrigatório para criar ficha.
- Celular: `p-drawer` no lugar da sobreposição feita à mão.

### 4.5 Painel do jogo (`/mestre/dashboard`)
Baseado em `docs/design/MODO-SESSAO.md`, seção 3, reduzido ao que a API já atende:
- **Pedidos de entrada** e **prospecções pendentes**, só quando houver, com a ação na própria linha.
- **Personagens:** `p-table` com nome, jogador, nível, vida e essência (`p-progressbar` com "25/30") e ações "+XP", "Prospecção" e "Abrir". Cada linha usa `GET /fichas/{id}/resumo`: com cerca de 5 fichas, o custo é aceitável.
- **NPCs:** a mesma tabela, recolhida.
- Atualiza ao abrir, ao voltar o foco à janela e pelo botão "Atualizar".
- XP para vários de uma vez: D-F3.
- Resultado: dar XP a 5 personagens cai de cerca de 35 para cerca de 15 cliques, sem sair da tela.

### 4.6 Jogos do Jogador (`/jogador/jogos`)
- Dois blocos: "Meus jogos" (Entrar, aguardando, recusado com "Pedir de novo") e "Jogos abertos" (nome, Mestre, jogadores e "Pedir para entrar"), com `GET /jogos/publicos` (BE-1, item 11).
- Vazio: "Nenhum jogo aberto no momento. Peça ao Mestre para criar um."

### 4.7 Wizard
- `p-stepper`, botão de sair com rascunho, aviso do que falta configurar no passo 1.
- Título por modo: "Criar personagem", "Editar personagem", "Criar NPC".
- Saldo fixo no topo dos passos 3 a 5: "Restam 2 de 10 pontos".
- Sucesso: abre a ficha com o toast "Aldric está pronto".

### 4.8 Ficha
- De 9 para 6 abas: **Sessão**, Resumo (com atributos), Aptidões, Vantagens, Equipamentos, Diário (anotações e galeria). Prospecção entra em Sessão. Sessão é a primeira quando a ficha está ativa.
- Cabeçalho com até três ações visíveis e o resto em `p-menu` com `[popup]="true"`.
- "Distribuir pontos" sempre abre, com os dados já carregados, e inclui os pontos de vantagem.
- Estado vazio diz qual é o caso: "ainda não distribuiu" ou "o jogo não tem atributos configurados".

A fusão de abas é a parte mais cara. Se faltar fôlego, basta mover Sessão para a primeira posição e deixar as abas roláveis.

### 4.9 NPCs
- Dialog com nome, dificuldade, raça e classe à vista. O resto vai em `p-fieldset [toggleable]="true"` "Mais detalhes".
- Ao criar, abre a ficha do NPC.
- Sem dificuldades cadastradas, o campo não aparece.

## 5. Decisões pendentes com o dono

| ID | Pergunta | Recomendação |
|---|---|---|
| D-F1 | Excluir configuração usada por fichas: impedir ou permitir? (= BE D-04) | Impedir, mostrando quais fichas usam |
| D-F2 | O Mestre pode criar ficha de personagem para um jogador? (= J D02) | Por ora, só NPC. Se sim, com escolha obrigatória do jogador |
| D-F3 | XP para vários personagens de uma vez? O PO marcou como futuro | Sim: é a ação mais repetida da sessão |
| D-F4 | Jogador pode criar, editar e excluir Habilidades do jogo inteiro? Hoje pode (GAP-025-14) | Só consultar; o Mestre edita |
| D-F5 | Duplicar e exportar jogo ganham botão? | Só depois de BE-24 e BE-25 |
| D-F6 | Como alguém vira Mestre? Hoje só um ADMIN muda isso, e nenhuma tela explica | Quem cria um jogo é Mestre dele |
| D-F7 | Comprar vantagem depois da criação: sempre, ou só ao subir de nível? | Sempre que houver pontos |
| D-F8 | Depois de dar XP, quem distribui os pontos? Hoje a janela abre para o Mestre | O Jogador, na ficha dele; em NPC, o Mestre |
| D-F9 | Mudou a configuração: fichas recalculam sozinhas ou por botão? (= BE D-03) | Sozinhas, informando quantas mudaram |

Já decidido no REGISTRO: jogador novo encontra os jogos em lista pública e pede entrada (D01).

## 6. A confirmar em tela

- **T-01:** abrir ficha cuja raça, classe ou atributo foi excluído (BE C-01).
- **T-02:** wizard com raça sem nenhuma classe permitida: mostra todas as classes ou nenhuma?
- **T-03:** aba Sessão com membro do corpo sem porcentagem de vida.
- **T-04:** o que acontece ao trocar de jogo no seletor com um dialog de configuração aberto (FM-06).
- **T-05:** NPC de dificuldade alta: o limite de atributo do nível recusa os valores? Pelo código, sim, quando o valor passa do `limitadorAtributo` do nível da ficha.
- **T-06:** 390px de largura: abas da ficha, passos do wizard e dialog de 56rem com abas.

## 7. Pacotes propostos, em ordem de valor

Regras comuns: branch `fix/revisao-geral`, worktree própria, teste primeiro, rodar só os specs tocados (`npx vitest run <arquivo>`), depois lint dos arquivos e `ng build`. Texto em português com acento. PrimeNG 21.1.1. Trocar por PrimeFlex as classes Tailwind dos arquivos do pacote. Se algo não bater, PARE e reporte. Sem push. Entrega: hash, `diff --stat`, saída dos comandos e veredito do gate.

Nenhum arquivo aparece em dois pacotes. Estes pacotes **somam** os IDs dos outros relatórios que caem nos mesmos arquivos: o Orquestrador deve distribuir por arquivo, não por relatório. O detalhe de cada ID citado está no relatório de origem.

| Ordem | Pacote | Depende de | Pode ir junto com |
|---|---|---|---|
| 1 | F1 Contexto único e rotas | BE-1 | F3, B1, B2 |
| 1 | F3 Componentes do padrão | nada | F1, B1, B2 |
| 1 | B1 Configuração alterada chega às fichas | D-F1, D-F9 | F1, F3 |
| 1 | B2 Pontos e vantagens | BE-1 | F1, F3 |
| 2 | F2, F4, F5, F6, F7 | F1, F3 (F4 e F6 também BE-1) | entre si |
| 3 | F8, F9 | F1, F2, F3, F6 | entre si |
| 3 | F10, F11 | F3, B1 | entre si |

### PACOTE F1 · Um só contexto: jogo e papel
- **Objetivo:** cabeçalho, menu, guards e telas sempre concordam sobre jogo e papel, e quem não tem jogo consegue começar.
- **Não mudar:** nomes públicos de `CurrentGameService` e `AuthService`; papéis; login Google.
- **Mudanças:**
  - `core/services/context.service.ts`: fonte única; só participação APROVADA; sem contexto, papel = `user.role`; uma tentativa em `entrarComoJogador` (FX-01, FX-03, FX-25, J27).
  - `core/services/current-game.service.ts`: `currentGameId` derivado do contexto; `selectGame` troca o contexto (QA-02).
  - `services/auth.service.ts`: mapear `nome` e foto; `isMestre` pelo contexto; `recarregarUsuario()`; não sobrescrever o destino do login; limpar tudo no logout (CT-11, FM-27, J25, FX-26).
  - `guards/*.ts` e `app.routes.ts`: `authGuard` num nível acima dos demais em `mestre/config` e `admin` (QA-01); liberar as rotas de início de FX-01; `currentGameGuard` no wizard, redirecionando por papel (J13, J14); remover a rota `criar-npc`; `jogador/fichas/criar` redireciona para `nova` mantendo os parâmetros.
  - `interceptors/error.interceptor.ts`, `pages/unauthorized/*`, `pages/not-found/*`: FX-27, FM-20.
  - `core/services/api/jogo-contexto-api.service.ts`: caminhos do CT-13.
- **Teste primeiro:** `context.service.spec.ts`: dado usuário MESTRE sem jogos, quando lê o papel ativo, então é MESTRE; dado dois jogos, quando `selectGame(2)`, então contexto e jogo atual são o 2.
- **Pronto quando:** F5 em `/mestre/config/classes` permanece na tela; usuário sem jogo abre `/jogador/jogos` e `/mestre/jogos/novo`.

### PACOTE F3 · Componentes do padrão único
- **Objetivo:** as telas ganham o padrão da seção 3 por componentes compartilhados.
- **Não mudar:** nomes e entradas atuais dos componentes; as novas são opcionais.
- **Mudanças:** `shared/components/page-header/*` (`subtitle`, `[acoes]`, Tooltip); `empty-state.component.ts` (`actionLabel`, `action`); novo `error-state`; `loading-spinner`; `base-config/base-config.component.ts` (FM-04, FM-05, FM-06, FM-16); `base-config/base-config-table.component.ts` (FM-01, FM-02, FM-15, suporte a `#customCell` do FM-54); `formula-editor/*`; `src/styles.css` (aliases do FM-40, contraste do QA-08); `app.config.ts` ou `main.ts` com o locale pt-BR (J05); `app.html` com o toast da seção 3.
- **Teste primeiro:** `base-config.component.spec.ts`: dado form com padrão `nivelMaximo=1`, quando abre "Novo", então o valor é 1; quando o jogo atual muda, então recarrega e fecha o dialog.
- **Pronto quando:** nenhum spec das telas de configuração quebra.

### PACOTE F2 · Cabeçalho e menu únicos
- **Objetivo:** um seletor e um menu, iguais no computador e no celular, e saída da configuração.
- **Não mudar:** rotas; layout de admin.
- **Mudanças:** `shared/layout/header.component.ts`, `sidebar.component.ts`, `main-layout.component.ts`; `features/mestre/mestre-layout.component.ts` (vira só `router-outlet`); `CFG/config-layout.component.ts`, `CFG/config-sidebar.component.ts`; `core/services/business/participante-business.service.ts` (FM-23, FM-24, J75). Seções 4.1 e 4.4. Contagens por API, não pelo store vazio (FM-29).
- **Teste primeiro:** `sidebar.component.spec.ts`: dado contexto Jogador, então o menu mostra "Minhas fichas" e não mostra "Configurações"; dado erro ao contar pendentes, então o menu aparece mesmo assim.

### PACOTE F4 · Jogador entra no jogo
- **Objetivo:** jogador novo acha um jogo, pede entrada, vê a aprovação e chega às suas fichas.
- **Não mudar:** a aprovação continua com o Mestre.
- **Mudanças:** `features/jogador/pages/jogos-disponiveis/*` (4.6, FX-02, FX-11, J57); `core/services/api/jogos-api.service.ts` (`listPublicos`); `features/dashboard/jogador-dashboard/*` e `pages/dashboard/*` (4.2); `features/jogador/pages/fichas-list/*` (J55, J56); `features/jogador/pages/habilidades/*` (J59; D-F4).
- **Teste primeiro:** `jogos-disponiveis.component.spec.ts`: dado jogo aberto, quando clica em "Pedir para entrar", então o cartão mostra "Aguardando aprovação".

### PACOTE F5 · Wizard chega ao fim
- **Objetivo:** criar, retomar e editar personagem ou NPC sem 404, sem laço e com saldo certo.
- **Não mudar:** os 6 passos e o salvamento de rascunho.
- **Mudanças:** todo o `WZ/`: J01, J10, J11, J12 (parte do front), J15 a J22, FX-12, FX-14, FX-15, seção 4.7. `step-vantagens` precisa funcionar fora do wizard (entradas `fichaId`, `jogoId`, `saldo`; saída `comprada`), para o F6 usar.
- **Teste primeiro:** `ficha-wizard.component.spec.ts`: dado jogo sem atributos, quando abre o passo 3, então a API é chamada uma vez e aparece o aviso; quando conclui como Jogador, então navega para `/jogador/fichas/{id}`.

### PACOTE F6 · Ficha: XP, nível, sessão e vantagens
- **Objetivo:** dar XP, distribuir pontos, comprar vantagem e registrar dano funcionam, e a tela reflete na hora.
- **Não mudar:** fórmulas e limites (são do back).
- **Mudanças:** `core/services/api/fichas-api.service.ts` e `core/models/dtos/ficha.dto.ts` (J02, `atualizarStatus`); `core/stores/config.store.ts` e carga por jogo (J06); `JD/ficha-detail.component.ts`; `JD/components/` `ficha-header`, `ficha-resumo-tab`, `ficha-atributos-tab`, `ficha-aptidoes-tab`, `ficha-vantagens-tab`, `ficha-sessao-tab`, `level-up-dialog`. IDs J04, J28, J30 a J39, J41, J42, J77, FX-13, FX-19, FX-20 e seção 4.8.
- **Dividir em dois commits:** primeiro carga de dados, XP e level-up; depois sessão, vantagens e abas.
- **Teste primeiro:** `ficha-detail.component.spec.ts`: dado 2 pontos disponíveis e nenhuma aba visitada, quando clica em "Distribuir pontos", então o dialog abre com os atributos.
- **Dependência com F5:** a compra de vantagem entra só depois de o F5 integrar o `step-vantagens`.

### PACOTE F7 · Abas de apoio da ficha
- **Objetivo:** prospecção, visibilidade de NPC, equipamentos e anotações param de falhar.
- **Mudanças:** `JD/components/` `prospeccao`, `npc-visibilidade`, `ficha-equipamentos-tab/**`, `ficha-anotacoes-tab`, `anotacao-card`, `ficha-galeria-tab`, `imagem-card`; `core/services/api/ficha-visibilidade.api.service.ts`, `prospeccao.api.service.ts`, `ficha-item.service.ts`; store de equipamentos. IDs J03, J40, J43 a J51, CT-08 (parte do inventário).
- **Teste primeiro:** `npc-visibilidade.component.spec.ts`: dado dois jogadores escolhidos, quando salva, então há um único PUT com `{ jogadoresIds, substituir: true }`.

### PACOTE F8 · Painel do jogo e NPCs
- **Objetivo:** o Mestre conduz a sessão de uma tela só e cria NPC que nasce com os atributos escolhidos.
- **Não mudar:** rota `/mestre/dashboard`; `prospeccao-pendentes` continua acessível.
- **Mudanças:** `features/mestre/pages/dashboard/*` (4.5, FX-08, FX-16); `features/mestre/pages/npcs/*` (4.9, FX-17, FX-18); `features/mestre/pages/prospeccao-pendentes/*` (FM-06). XP em grupo só com D-F3.
- **Teste primeiro:** `npcs.component.spec.ts`: dado dificuldade com FOR 8, quando cria, então `atualizarAtributos` recebe FOR 8 e a tela abre a ficha.

### PACOTE F9 · Jogos do Mestre
- **Objetivo:** criar um jogo leva a configurar e a receber jogadores.
- **Mudanças:** `features/mestre/pages/jogos-list/*`, `jogo-form/*`, `jogo-detail/*`; `core/services/business/jogo-business.service.ts` (ligar `loading`; recarregar o usuário após criar, editar ou excluir); `features/dashboard/mestre-dashboard/*`. FX-05, FX-09, FM-41 a FM-45, QA-03, QA-06, QA-07, QA-10, seção 4.3.
- **Teste primeiro:** `jogo-form.component.spec.ts`: dado jogo criado com id 7, então ele vira o atual e a tela vai para `/mestre/jogos/7`.

### PACOTE F10 · Classes, raças e vantagens
- **Objetivo:** montar classe, raça e vantagem completas, sabendo o que falta antes.
- **Mudanças:** `CFG/configs/classes-config/**`, `racas-config/*`, `vantagens-config/**`; `core/services/api/config-api.service.ts`, `core/models/config.models.ts`, `core/models/vantagem-config.model.ts`. CT-03, CT-08 (parte da configuração), CT-10, CT-25, FM-50, FM-51, FM-53, FM-59 a FM-63, FM-66 a FM-68, FX-23.
- **Teste primeiro:** `vantagens-config.component.spec.ts`: dado jogo sem categoria, quando abre "Nova Vantagem", então aparece o aviso com link para Categorias.

### PACOTE F11 · Demais configurações
- **Objetivo:** as outras 16 telas seguem o padrão, sem perder valor nem ordem.
- **Mudanças:** as demais pastas de `CFG/configs/` e `core/services/business/config/*`. FM-03, FM-07 a FM-14, FM-52, FM-55 a FM-58; remover `app-page-header` das telas (FX-06); toast com fichas atualizadas (FX-22).
- **Teste primeiro:** `itens-config.component.spec.ts`: dado jogo sem raridades, quando abre "Novo Item", então aparece o aviso com link.

### PACOTE B1 · Configuração alterada chega às fichas (back)
- **Objetivo:** criar, alterar ou excluir configuração não deixa ficha desatualizada nem quebrada.
- **Não mudar:** fórmulas; configuração padrão.
- **Mudanças:** `AbstractConfiguracaoService` e services de configuração: BE-10, BE-11, BE-16, BE-17 (= CT-26), BE-18, BE-26. O 409 devolve a lista de fichas que usam o item.
- **Teste primeiro:** integração: dado jogo com ficha, quando cria um atributo, então a ficha passa a tê-lo com valor 0.
- **Exige:** D-F1 e D-F9.

### PACOTE B2 · Pontos e vantagens coerentes (back)
- **Objetivo:** pontos acumulam por nível, compra respeita o saldo e a vantagem muda os números na hora.
- **Mudanças:** `FichaResumoService`, `FichaValidationService`, `FichaVantagemService`, `FichaCalculationService`, `FichaService`: BE-03, BE-20, BE-30 a BE-35, parte do back de J22 e J41.
- **Teste primeiro:** integração: dado nível 3 com 3 pontos por nível, então o total disponível é 9.
- **Atenção:** `FichaService` também está no BE-1 (CT-17). Começar só depois de o BE-1 integrar.
