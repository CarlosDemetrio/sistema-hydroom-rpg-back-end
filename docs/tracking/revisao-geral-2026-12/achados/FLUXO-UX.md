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
