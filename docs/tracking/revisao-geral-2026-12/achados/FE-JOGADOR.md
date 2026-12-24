# FE-JOGADOR · Auditoria do front (jogador + core)

Analista - Bússola · 2026-12-24 · leitura concluída

Escopo: `src/app/features/jogador` e `src/app/core`, no repo `ficha-controlador-front-end` (branch `fix/revisao-geral`).
Caminhos relativos a `src/app/`. `JD/` = `features/jogador/pages/ficha-detail/`; `WZ/` = `features/jogador/pages/ficha-form/`.
Onde a linha não aparece, cito função ou bloco. "Confirmado por" = leitura do código (front e, quando dito, back). Nada foi testado em tela nem por build/teste.

## 1. Achados confirmados

Formato: `ID | severidade | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por`

### P0: fluxo não funciona

- **J01 | P0 | WZ/ficha-wizard.component.ts:638** | Termina de criar o personagem e cai em "página não encontrada" | `router.navigate(['/fichas', id])`; a rota não existe, cai em `**` | navegar para `['/mestre/fichas', id]` ou `['/jogador/fichas', id]` conforme o papel ativo | app.routes.ts
- **J02 | P0 | core/services/api/fichas-api.service.ts `concederXp`** | Mestre concede XP e sempre dá erro; ninguém sobe de nível | envia `{quantidade}`, o back exige `xp` (`ConcederXpRequest`, @NotNull) → 400 | enviar `{ xp: quantidade }`; tipar retorno como `FichaResumo` (não `Ficha`); em `JD/ficha-detail.component.ts:658` usar `ficha.nome`, pois o resumo é o tipo devolvido | DTO do back
- **J03 | P0 | core/services/api/ficha-visibilidade.api.service.ts `atualizarVisibilidade`; JD/components/npc-visibilidade `sincronizarAcessosGranulares`** | Mestre libera NPC para um jogador e aparece "Erro parcial" | envia `{jogadorId, temAcesso}`, o back exige `{jogadoresIds, substituir}` → 400 | um único PUT `{ jogadoresIds: idsSelecionados, substituir: true }`, no lugar do laço de chamadas; dispensa o DELETE por jogador | DTO do back
- **J04 | P0 | JD/ficha-detail.component.ts:152 e :390** | Botão "N atrib. para distribuir" não faz nada ao abrir a ficha | o dialog só renderiza com `atributos().length > 0`, e atributos só carregam na aba 1 (:692) ou em `onLevelUp` (:675). Aptidões nem em `onLevelUp` carregam: passo 2 vazio | carregar atributos **e** aptidões em `carregarFichaCompleta` (:591); criar `abrirLevelUp()` que espera ambos; se o jogo não tem atributos, abrir mesmo assim com aviso | leitura

- **J05 | P0 | ficha-resumo-tab.component.ts:80, 82, 135** | A ficha abre com a aba Resumo quebrada (erro no console a cada atualização) | `number:'1.0-0':'pt-BR'` sem `registerLocaleData` em nenhum lugar do `src`: o `DecimalPipe` lança "Missing locale data for the locale pt-BR" | em `main.ts` ou `app.config.ts`: `registerLocaleData(localePt, 'pt-BR')` com `import localePt from '@angular/common/locales/pt'`, e `{ provide: LOCALE_ID, useValue: 'pt-BR' }` | busca em todo o `src`; nenhum registro
- **J06 | P0 | core/stores/config.store.ts; leitores: ficha-sessao-tab.component.ts:296, ficha-detail.component.ts:564, level-up-dialog.component.ts:118, mestre/pages/config/config-sidebar.component.ts:156-254, categorias-vantagem-config.component.ts:263** | A aba Sessão nunca mostra os membros do corpo, então não dá para registrar dano por membro; o level-up mostra teto 999 e tudo em "Geral"; a barra lateral de configuração do Mestre conta tudo como 0 | o `ConfigStore` é lido em 5 lugares e **ninguém o preenche**: não há nenhuma chamada de escrita fora do spec | criar em um serviço de negócio `carregarConfigsDoJogo(jogoId)` que preencha o store (níveis, aptidões, membros do corpo e as demais) e chamá-lo ao abrir a ficha com `ficha.jogoId`; limpar ao trocar de jogo; na aba Sessão, recalcular os membros quando a configuração chegar (hoje copia uma vez só) | busca por `configStore.` em todo o `src`
- **J08 | P0 | shared/layout/header.component.ts:221; core/services/current-game.service.ts `hasCurrentGame`; app.routes.ts:216-232** | **Jogador comum não consegue usar o sistema:** clica em "Entrar" no jogo, vai para Fichas e lê "Nenhum jogo selecionado. Selecione no menu superior", onde não há seletor para ele; "Nova Ficha" fica desabilitado | `hasCurrentGame` procura o id na lista do store de jogos, que só é carregada por `loadJogos()`; o header só a chama se `isMestre()`, e as rotas de fichas do jogador não têm `currentGameGuard`. `jogos-disponiveis` busca pela API sem preencher o store. Só funciona se ele passar antes por Habilidades, a única rota com guard | carregar jogos no header para todo usuário autenticado; pôr `currentGameGuard` em `jogador/fichas` e filhas (com J14); `jogos-disponiveis` usar `JogoBusinessService.loadJogos()`; mostrar o seletor também ao jogador com mais de um jogo | busca por `loadJogos(` em todo o `src`

### P1: funciona errado

**Configurável: jogo vazio, parcial ou alterado (prioridade do dono)**
- **J60 | P1 | back FichaService.inicializarSubRegistros (~:776)** | Mestre cria um atributo, aptidão ou membro do corpo depois; as fichas já existentes nunca o mostram | os registros da ficha só nascem na criação da ficha (só há dois pontos que criam `FichaAtributo`: criar e duplicar) | completar os registros faltantes ao listar/recalcular a ficha, com valor zero; enquanto isso, a tela não tem como avisar | busca no back
- **J61 | P1 | back AbstractConfiguracaoService.deletar:96; Raca:176, Classe:179, Atributo:129, Aptidao:97** | Mestre exclui raça, classe, atributo ou vantagem em uso sem nenhum aviso | só se verifica uso como pré-requisito; **nenhum** serviço de configuração consulta fichas (a regra registrada de "409 ao excluir classe em uso" não existe no código) | recusar com 409 e a contagem de fichas, ou o que o dono decidir em D05 | busca por repositórios de ficha em `service/configuracao`
- **J62 | P1 | WZ/steps/step-identificacao.component.ts:105-185** | **Jogo sem raças, classes, gêneros…:** lista vazia em inglês ("No available options"), sem dizer o motivo; como raça e classe são exigidas para concluir (`FichaValidationService:168-171`), o jogador fica preso | não há `emptyMessage` nem `translation` pt no `providePrimeNG`; nenhuma verificação das configurações mínimas | ao abrir o wizard, verificar as configurações obrigatórias; faltando alguma, painel "Este jogo ainda não está pronto: faltam Raças, Classes" (para o Mestre, com link a `/mestre/config/...`; para o jogador, "avise o Mestre"). Também `translation` pt global | leitura
- **J63 | P1 | WZ/steps/step-identificacao (classe desabilitada até escolher raça)** | **Raça cujas classes permitidas foram excluídas:** o select de classe fica vazio, sem explicação | a lista filtrada fica vazia | mensagem "Nenhuma classe permitida para esta raça" no select | leitura
- **J64 | P1 | level-up-atributos-step.component.ts:`podeAdicionar`, `[value]` da barra** | O level-up barra o "+" antes do wizard para o mesmo atributo; sem nível configurado, mostra "12/999" | o level-up compara o **total** (com raça e outros) com o teto; o wizard e o back comparam só `base` | comparar a mesma grandeza nos três (decisão D06); sem `NivelConfig`, esconder o teto | FichaService (validação de limitador)

**Navegação**
- **J09 | P1 | shared/layout/sidebar.component.ts:107** | Mestre clica em "Participantes" no menu e cai em "página não encontrada" | `/mestre/participantes` não existe nas rotas; os participantes ficam em `jogos/:id` | navegar para `['/mestre/jogos', jogoAtualId]` (ou `/mestre/jogos` se não houver jogo) | app.routes.ts

**Wizard**
- **J10 | P1 | WZ/ficha-wizard.component.ts:182-183, 714, 777; steps/step-atributos, step-aptidoes** | Ao retomar ou editar, o saldo aparece menor que o real e o "+" trava; na revisão, avisa de pontos sobrando já gastos | o back já devolve saldo restante (total − gastos) e o step subtrai de novo a soma dos valores; o sinal não é atualizado após salvar | total do passo = disponíveis + soma já salva (atributos: `base + nivel`; aptidões: `base`), fixado no carregamento; passar o restante calculado à revisão | FichaResumoService
- **J11 | P1 | WZ/ficha-wizard.component.ts:222-243** | **Jogo sem atributos ou aptidões configurados:** passo 3/4 pisca carregando e dispara requisições sem parar; em erro, repete toasts | o effect decide por lista vazia e o sinal `carregando*` volta a dispará-lo | flag `carregado*` marcada em sucesso e em erro; estado vazio "O Mestre ainda não configurou…" com botão de tentar de novo | leitura
- **J12 | P1 | WZ (passo 2) + back `UpdateFichaRequest`** | A descrição do personagem nunca é salva, sem erro | o PUT manda `descricao`, campo que o back não tem e ignora. A descrição de NPC do passo 1 também se perde | back: incluir `descricao` em `UpdateFichaRequest` e chamar `FichaService.atualizarDescricao`; front: levar `formPasso1.descricao` ao passo 2 | DTO do back
- **J13 | P1 | app.routes.ts (`jogador/fichas/nova`, `/criar`, `/:id/edit`, `mestre/fichas/:id/edit`)** | F5 no wizard expulsa com "Selecione um jogo" | sem `currentGameGuard`; o `ngOnInit` lê `hasCurrentGame()` antes de os jogos carregarem | aplicar `currentGameGuard` nas 4 rotas | leitura (ver T01)
- **J14 | P1 | core/guards/current-game.guard.ts** | Jogador sem jogo escolhido cai em "sem permissão" | redireciona sempre a `/mestre/jogos`; sem `catchError` | redirecionar conforme papel (`/jogador/jogos` para jogador) e tratar erro | leitura
- **J15 | P1 | WZ/steps/step-atributos + wizard (`nivel === 1`)** | Ficha de nível alto fica presa ao teto do nível 1 | limitador fixo no nível 1 | usar o nível da ficha (`resumo.nivel`), com `1` só na criação. Sem NivelConfig para o nível, mostrar aviso | leitura
- **J16 | P1 | WZ/ficha-wizard.component.ts (carregamento dos passos 3 a 5)** | Troca raça/classe e os bônus continuam os antigos | atributos, aptidões e vantagens só carregam uma vez | invalidar os três após salvar o passo 1 com raça ou classe diferente | leitura
- **J17 | P1 | WZ/steps/step-identificacao `onRacaChange`** | Troca a raça e uma classe não permitida continua escolhida | emite a raça (o pai zera a classe) e, em seguida, `emitirFormChanged` reenvia o `classeIdLocal` antigo | zerar `classeIdLocal` antes de `emitirFormChanged` | ordem dos emits
- **J18 | P1 | WZ/ficha-wizard.component.ts:87** | Mestre clica em voltar e cai em "sem permissão" | `backRoute="/jogador/fichas"` fixo | calcular pelo papel ativo | leitura
- **J19 | P1 | WZ (título, botão, isNpc)** | Editar mostra "Criar Personagem"; mudar "é NPC" depois de criada não tem efeito | textos fixos; `UpdateFichaRequest` não tem `isNpc` | textos por modo; desabilitar o toggle quando já existe `fichaId` | DTO do back
- **J20 | P1 | WZ/steps/step-vantagens** | Pré-requisitos em etiquetas vazias | lê `preRequisitoNome`; o back devolve `requisitoNome` e campos por tipo | mostrar nome por tipo (vantagem, raça, classe, atributo, aptidão, nível…) com `valorMinimo` | DTO do back
- **J21 | P1 | WZ/steps/step-vantagens (custo)** | Vantagem com fórmula de custo com variáveis aparece com a fórmula no lugar do preço e vale 1 ponto no saldo | `Number(formula)` = NaN → 1 | o back devolver o custo calculado; até lá, mostrar "custo calculado na compra" e não bloquear por estimativa | leitura
- **J22 | P1 | WZ/steps/step-vantagens + back `FichaVantagemService.comprar`** | Jogador consegue comprar Insólitus, e comprar sem saldo | front não filtra `INSOLITUS`; o back não checa tipo nem saldo | front: filtrar; back: recusar Insólitus e saldo insuficiente (422) | service do back

**Permissão e sessão**
- **J25 | P1 | services/auth.service.ts `isMestre()`; usado em JD/ficha-detail.component.ts:527,544,548,827,881,906; JD/components/prospeccao; core/services/business/ficha-business.service.ts; WZ** | Quem é Mestre em um jogo e Jogador em outro vê botões e rotas do papel errado | usa o papel global, não o papel no jogo (`ContextService.activeRole`) | derivar do contexto ativo, em um único `computed` | leitura
- **J26 | P1 | JD/ficha-detail.component.ts:532-534** | Mesma causa: anotações e galeria recebem o papel global em `userRole` | idem | `userRole` derivado do mesmo computed de J25 | leitura
- **J27 | P1 | core/services/context.service.ts `_entrarComoJogador`** | Entrar como jogador pode repetir requisições sem fim quando dá erro | no erro, recarrega o usuário e chama `switchContext` de novo, sem limite | uma tentativa e erro visível. Também ignorar participações PENDENTE/REJEITADO na lista de contextos | leitura
- **J28 | P1 | JD/ficha-detail.component.ts:276-284, 298-307** | Jogador com acesso liberado a um NPC abre a ficha e é jogado em "sem permissão" | as abas são projetadas em `p-tabpanel` e instanciadas todas ao abrir; `prospeccao` chama `listarUsos`, que responde 403 a quem não é dono, e o interceptor navega para `/unauthorized`. Vantagens tem o mesmo 403 (`verificarAcessoLeitura`) | montar cada aba só quando ativa (`@if (abaAtiva() === n)`); esconder Prospecção/Sessão para não dono; back: `verificarAcessoLeitura` aceitar `FichaVisibilidade` | services do back

**Detalhe da ficha**
- **J30 | P1 | JD/ficha-detail.component.ts:196-201, 596** | A aba Resumo abre dizendo "Nenhum atributo distribuído ainda" mesmo com atributos | mesma causa de J04 | carregar atributos junto da ficha | leitura
- **J31 | P1 | JD/ficha-detail.component.ts:196-201; ficha-resumo-tab `niveis`** | Barra de XP sempre cheia, como nível máximo, e sem o próximo nível | o input `niveis` nunca é passado (padrão `[]`) | passar `[niveis]`, com os níveis carregados do jogo da ficha; sem níveis configurados, mostrar "Níveis não configurados", não barra cheia | leitura
- **J32 | P1 | JD/ficha-detail.component.ts:687-708, 637** | Depois de distribuir pontos ou subir nível, atributos e aptidões mostram valores antigos | `recarregar()` só busca ficha e resumo, e as abas só buscam se a lista estiver vazia | recarregar também as listas já carregadas | leitura
- **J33 | P1 | level-up-dialog.component.ts `salvarAtributos`/`salvarAptidoes` + steps** | Voltar a um passo já salvo mostra saldo descontado em dobro (até negativo) | após salvar, o pai recebe o saldo novo, mas o step mantém `pontosAdicionados` | zerar a distribuição após sucesso, junto da recarga de J32 | leitura
- **J34 | P1 | JD/ficha-detail.component.ts:403** | "Ir para Vantagens" abre a aba vazia | muda `abaAtiva` sem chamar o carregamento | `onTabChange(3)` | leitura
- **J35 | P1 | JD/ficha-detail.component.ts:907 e :576** | Duplica a ficha, a URL muda, mas a tela continua na original; as edições vão para a original | o Angular reaproveita o componente na mesma rota e o id vem de `snapshot` no `ngOnInit` | ler o id de `route.paramMap` (ou `input` de rota) e limpar atributos, aptidões e vantagens | leitura
- **J36 | P1 | JD/ficha-detail.component.ts:796-817** | Conceder Insólitus ou revogar vantagem não muda bônus, vida nem saldo | não recarrega o resumo; o back também não recalcula nessas operações | front: buscar resumo após sucesso; back: `recalcular` em comprar/aumentar/conceder/revogar | service do back
- **J37 | P1 | JD/ficha-detail.component.ts:543, 832-888** | "Deletar" em ficha de jogador sempre falha | o botão aparece para qualquer ficha; o back só aceita NPC | `podeDeletar = isMestre && ficha.isNpc` | FichaService
- **J38 | P1 | ficha-sessao-tab.component.ts (constructor, `salvar`, `resetar`)** | Salvar dano não muda a vida no cabeçalho; "Resetar Estado" no cabeçalho não muda a aba | a aba copia o resumo uma única vez e não emite nada ao pai | output `estadoAlterado` → pai recarrega resumo; ressincronizar quando o resumo mudar e não houver edição pendente | leitura
- **J39 | P1 | ficha-sessao-tab.component.ts `iniciarPolling`** | Uma falha de rede para a sincronização até reabrir a tela; dano nos membros nunca sincroniza; roda mesmo com outra aba aberta | o erro encerra o stream do timer; o polling busca só o resumo | `catchError(() => EMPTY)` dentro do `switchMap`; buscar `getEstadoCombate`; montar só com a aba ativa (J28). O erro também gera toast do interceptor a cada ciclo: usar `SKIP_ERROR_INTERCEPTOR` | leitura
- **J40 | P1 | npc-visibilidade.component.ts `ngOnInit`** | Jogadores que já têm acesso não aparecem selecionados, e não dá para revogar | copia o input antes de a resposta de `carregarVisibilidadeNpc` chegar (`ficha-detail:600`) | sincronizar por effect quando `jogadoresComAcesso` mudar e não houver alteração pendente | ordem das chamadas

**Visual (UI)**
- **J07 | P1, prioridade alta | todo o JD/, WZ/, jogos-disponiveis, npc-visibilidade e telas do Mestre/shared** | Rótulo e campo lado a lado em vez de empilhados, grades desalinhadas, itens sem centralizar ou sem espaçar | as telas usam classes do **Tailwind** (`flex-col`, `items-center`, `justify-between`, `grid-cols-*`, `truncate`, `w-56`, `max-h-64`, `py-10`), mas o projeto só tem **PrimeFlex**: não há Tailwind no package.json, e nem `styles.css` nem `primeflex.css` definem essas classes. `grid` do PrimeFlex é flex com margem negativa, não grid CSS | trocar pelas equivalentes PrimeFlex (`flex-column`, `align-items-center`, `justify-content-between`, `grid` + `col-12 sm:col-6 lg:col-3`), como o CLAUDE.md do front manda; se for preciso rapidez, ver nota do pacote | busca em `primeflex.css` e `styles.css`

**Vantagens e level-up (complemento)**
- **J41 | P1 | ficha-vantagens-tab.component.ts (botão "Subir Nivel")** | O botão fica bloqueado com "Pontos insuficientes" mesmo havendo saldo | compara `custoPago` (total já gasto) com o saldo; o back substitui o custo pelo do nível novo, então o preço real é a diferença | o back devolver `custoProximoNivel` (= custo(nível+1) − custoPago); o front compara e exibe esse valor | FichaVantagemService:146-148
- **J42 | P1 | level-up-dialog.component.ts:~70 e `onVisibleChange`** | Clicar no título do passo 2 pula sem salvar os atributos; fechar no X e escolher "Continuar" some com a janela, e o botão não a reabre | `p-stepper` sem `linear`; o `p-dialog` se fecha internamente (`close()` põe `visible=false`) enquanto o pai mantém `[visible]="true"` | `[linear]="true"`; controlar por signal `aberto`, que volta a `true` em "Continuar" | primeng-stepper.mjs:395, primeng-dialog.mjs:628
- **J43 | P1 | ficha-anotacoes-tab.component.ts (`dialogConteudo().trim()`)** | Apagar todo o texto da anotação trava a janela | o `p-editor` emite `null` quando vazio e `null.trim()` lança erro no template | `dialogConteudo.set($event ?? '')` | primeng-editor.mjs:289-298
- **J44 | P1 | ficha-equipamentos-tab ("FOR x 3") + back `FichaItemService`:104-109** | **Jogo sem atributo de sigla FOR (ou renomeado):** capacidade vira 0, mostra "5 / 0 kg", sem explicação | sigla e multiplicador fixos no back e no texto | front: com capacidade 0, "Capacidade de carga não configurada"; tirar o texto fixo; regra configurável é a decisão D04 | service do back

**Prospecção, anotações, equipamentos**
- **J45 | P1 | prospeccao.component.ts `dadosDisponiveis`** | O jogador escolhe qualquer dado do jogo, sem saber quantos tem; o Mestre concede e nada muda na tela | a lista é a configuração do jogo; não há GET de quantidades (`FichaVidaService.listarProspeccoes` existe, sem endpoint) | back: `GET /fichas/{id}/prospeccao`; front: mostrar quantidade e oferecer só `quantidade > 0` | controller do back
- **J46 | P1 | ficha-anotacoes-tab.component.ts `salvarNovaAnotacao`** | Marca "Compartilhar com todos" ao criar e não compartilha; criar dentro de uma pasta salva fora dela | o DTO de criação não leva `visivelParaTodos` nem `pastaPaiId` | incluir os dois (o back já aceita ambos em `CriarAnotacaoRequest`) | leitura
- **J47 | P1 | ficha-anotacoes-tab.component.ts** | Não há como criar, renomear ou excluir pastas | a barra lateral só aparece se já houver pasta e nenhuma ação de pasta existe | botão "Nova pasta" e ações no nó | leitura
- **J48 | P1 | ficha-equipamentos.store.ts `equipar`, `desequipar`, `remover`, `adicionar`** | Peso e capacidade não mudam até reabrir | só as listas são atualizadas, embora o comentário diga que recarrega | recarregar o inventário após sucesso, sem esconder a lista; avisar o pai para recarregar o resumo (bônus de item) | leitura
- **J49 | P1 | ficha-equipamentos-tab.component.ts `confirmarRemocao`, `onAlterarDurabilidade`** | Diz "removido"/"atualizada" mesmo quando falhou | o toast sai antes da resposta | mover para o `next`, com `onSuccess` como em `adicionar` | leitura
- **J50 | P1 | ficha-equipamentos-tab.component.ts (barra de carga)** | "Sobrecarregado!" já com 80% da carga | usa percentual fixo e ignora `store.sobrecarregado()` | usar `sobrecarregado()`; entre 80% e 100%, "Perto do limite" | leitura
- **J51 | P1 | ficha-item-adicionar-dialog.component.ts `confirmarCustomizado`** | **Jogo sem raridades:** item customizado falha ou aponta raridade de outro jogo; com raridades, usa sempre a primeira sem mostrar | `raridades()[0]?.id ?? 1` | select de raridade obrigatório; sem raridades, bloquear e orientar a configurar | leitura

**Listas**
- **J55 | P1 | fichas-list.component.ts `fichasDoJogo`** | Jogador nunca vê os NPCs liberados; os selos "Aliado" e "Estatísticas ocultadas" são código morto | filtra só `jogadorId === usuário` | incluir `f.isNpc`; o back já filtra o que o jogador pode ver | leitura
- **J56 | P1 | fichas-list.component.ts (estado vazio)** | Falha ao carregar aparece como "Sua aventura começa aqui" | o erro não vira estado da tela | estado de erro com "Tentar novamente" | leitura
- **J57 | P1 | jogos-disponiveis.component.ts (`@default` do status)** | Sem participação ou após cancelar, o selo fica carregando para sempre | `null` significa ao mesmo tempo "carregando" e "sem participação" | separar os estados; mostrar "Sem participação" | leitura
- **J58 | P1 | jogos-disponiveis.component.ts** | Jogador novo não tem como achar um jogo e pedir entrada | a tela lista só jogos em que já participa; falta endpoint (o TODO no código admite) | decisão D01 | leitura
- **J59 | P1 | jogador-habilidades.component.ts `ngOnInit`** | Troca de jogo no topo e a lista continua a do jogo anterior; salvar grava no jogo novo | carrega uma vez só | effect sobre `currentGameId` | leitura

### P2: cosmético e dívida
- **J80 | P2** | Código morto, sem uso em nenhuma rota ou componente | `WZ/ficha-form.component.ts/.html`, `WZ/sections/*` (11 arquivos, ~1.400 linhas), `features/jogador/services/ficha-management-facade.service.ts`, `core/services/business/ficha-calculation.service.ts` (fórmulas fixas por nome de atributo), `core/services/business/config/config-facade.service.ts` + `limitador-config.service.ts` (simula sucesso sem salvar), modelos `ficha-{aptidao,descricao-fisica,equipamento,identificacao,progressao,runa,titulo,vantagem,vida}.model.ts` | remover, com seus specs e exports em `core/models/index.ts` | buscas de uso
- **J81 | P2 | services/auth.service.ts `UserInfo`** | Nome e foto podem não aparecer no topo, no perfil e nos dashboards | as telas leem `name`/`picture`; o `/usuarios/me` devolve `nome`/`imagemUrl`/`fotoPerfil` | adaptar a resposta em um único ponto, no `auth.service` | header:162,170; dashboards; UsuarioResponse
- **J82 | P2 | anotacao-card, galeria** | Anotação truncada em 4 linhas, sem forma de ler o resto quando não se pode editar | só existe a prévia | abrir leitura em janela ao clicar
- **J78 | P2** | Ícone de dado não aparece | `pi-dice` não existe no primeicons instalado | ficha-detail:183, prospeccao | usar `pi pi-box` ou outro existente
- **J79 | P2 | shared/pipes/markdown.pipe.ts** | O texto do editor já é HTML e ainda passa pelo conversor de Markdown de reserva (`marked` está no package.json, mas não é importado): `_` e `*` digitados viram itálico | renderizar o HTML sanitizado direto quando vier do editor
- **J70 | P2** | Toast duplicado | componentes chamam `toastService.error` além do interceptor | remover do componente ou usar `SKIP_ERROR_INTERCEPTOR` | WZ, step-vantagens, ficha-detail (:664, 718, 732, 753, 787, 803, 819, 868, 885, 910), level-up-dialog, anotações, galeria, prospecção, npc-visibilidade, jogos-disponiveis, habilidades (excluir)
- **J71 | P2** | Exclusões sem confirmação | revogar vantagem (ficha-detail:247), excluir anotação, excluir imagem | `ConfirmationService`
- **J72 | P2 | ficha-detail:849** | Botão de reset sem cor de aviso | `p-button-warning` é classe antiga | `acceptButtonProps: { severity: 'warn' }`; no :837, `'danger'` | severities do PrimeNG 21
- **J73 | P2** | Textos sem acento ("Aptidoes", "Sessao", "Insolitus", "Impeto", "Nao foi possivel") | wizard e todo o ficha-detail | corrigir textos
- **J74 | P2 | shared page-header** | Tooltip não aparece | falta `TooltipModule` nos imports | importar
- **J75 | P2 | core/services/business/participante-business.service.ts** | 404 tratado em `meuStatus` ainda gera toast "Recurso não encontrado" | falta `SKIP_ERROR_INTERCEPTOR` | adicionar
- **J76 | P2 | app.routes.ts** | `jogador/fichas/nova` e `/criar` são a mesma tela | manter uma e redirecionar a outra
- **J77 | P2 | aptidoes-tab e vantagens-tab** | Tudo no grupo "Geral"/"Vantagens" | a resposta não traz tipo nem categoria | enriquecer no back, ou cruzar com a configuração como o level-up já faz

## 2. A confirmar em tela
- **T01** Ficha cuja raça, classe, atributo ou vantagem foi excluída: o vínculo aponta para registro com exclusão lógica, filtrado por `@SQLRestriction`. Verificar se a ficha abre, se dá erro 500 ou se o item some. Decide a gravidade de J61 (**P0 se a ficha não abrir**).
- **T02** Fórmula com sigla que não existe mais (atributo renomeado ou excluído): a ficha recalcula ou falha?
- **T03** J81: qual campo do nome chega de fato no login.
- **T04** Galeria: selecionar uma segunda imagem após cancelar mantém o arquivo antigo no botão?
- **T05** "Gerenciar" em `jogos-disponiveis` com contexto ativo de Jogador: o `roleGuard` deve levar a `/unauthorized`.
- **T06** Mudar `[visible]` da janela mobile de visibilidade de NPC: há duas instâncias do mesmo painel (lateral e janela) com estados separados.

## 3. Decisões pendentes com o dono
- **D05** Excluir configuração em uso por fichas: bloquear (recomendo, com a contagem de fichas), ou permitir e manter o valor antigo nas fichas?
- **D06** O teto de atributo do nível vale para o valor base ou para o total com bônus? O back valida a base.
- **D04** Vida, essência e carga dependem das siglas VIG, SAB e FOR fixas no back (`FichaCalculationService:346,353`, `FichaItemService:107`). O Mestre deve escolher qual atributo cumpre cada papel? (campo `papel` já citado como pós-MVP)
- **D01** Como o jogador entra em um jogo novo: lista pública, código/convite, ou só o Mestre adiciona?
- **D02** Ficha comum criada pelo Mestre fica sem jogador: escolher o dono na criação, ou só permitir NPC?
- **D03** Ligar a visibilidade global de um NPC deve apagar os acessos individuais (hoje apaga ao salvar)?

## 4. Cobertura
Lidos por inteiro: wizard e os 6 passos, detalhe e todas as abas, level-up, equipamentos, prospecção, anotações, galeria, visibilidade de NPC, fichas-list, habilidades, jogos-disponiveis, stores, serviços de negócio de ficha/jogo/participante, contexto, guards e interceptors.

**Não lidos por inteiro:**
- `WZ/sections/*` e `ficha-form.component.html`: código morto; conferi só seletores, cabeçalho e ausência de uso.
- `core/services/api/config-api.service.ts`: li assinaturas e comentários de URL e comparei as bases com os controllers do back (batem); não conferi campo a campo os DTOs de configuração, que são do escopo do Mestre.
- `core/services/business/config/*`: 14 serviços conferidos só pelas delegações (corretas).
- `core/models/*`: li ficha, ficha-item, anotação, pasta, imagem, jogo, participante, user e vantagem-config; os demais de configuração, não. Dos sem uso, conferi só a ausência de imports.
- Arquivos `*.spec.ts` do escopo e `header`/`sidebar` por inteiro (li os trechos citados).
- Nada foi executado: nem build, nem testes, nem navegador.

## 5. Fluxos: onde travam
| Fluxo | De onde vem | Onde trava | Como sabe que deu certo / para onde vai |
| --- | --- | --- | --- |
| Entrar em um jogo | Menu Jogos | não acha jogo novo (J58); após "Entrar", "Nenhum jogo selecionado" (J08) | toast de sucesso, mas a tela seguinte o contradiz |
| Criar personagem (6 passos) | Fichas > Nova | J08, J62, J11, J12, J20, J21 | ao concluir, página não encontrada (J01) |
| Retomar / editar | selo "Incompleta" / Editar | saldo errado (J10), F5 expulsa (J13) | título "Criar" (J19) |
| Ver ficha | card | Resumo quebra (J05), atributos vazios (J30) | não se aplica |
| Subir de nível | Mestre dá XP | XP falha (J02); botão morto (J04); saldo em dobro (J33) | listas não atualizam (J32) |
| Sessão | aba Sessão | sem membros (J06) | cabeçalho não acompanha (J38) |
| Itens | aba Equipamentos | peso parado (J48), sem raridade (J51) | "sucesso" antes da resposta (J49) |
| Liberar NPC | painel do Mestre | erro ao salvar (J03), acessos atuais ocultos (J40) | jogador não vê na lista (J55) e cai em "sem permissão" (J28) |

## 6. Pacotes propostos
Comum a todos: repo `ficha-controlador-front-end` (raiz Angular), branch `fix/revisao-geral`, worktree a definir pelo Orquestrador. **Não mudar:** PrimeNG 21.1.1, regras de negócio, telas fora da lista. **Verificação:** `npx vitest run <specs do pacote>`, `npx tsc --noEmit -p tsconfig.app.json`, `npx eslint <arquivos>`. **Pronto quando:** testes verdes e gate do Jev COMPLETE ≥ 0,90. **Se algo não bater: PARE e reporte.** **Entrega:** hash, `diff --stat`, saída dos comandos, veredito do gate. As mudanças exatas estão em cada achado. Nenhum arquivo aparece em dois pacotes. Cada pacote troca as classes Tailwind (J07) e os textos sem acento (J73) dos **seus** arquivos.

Ordem: **P1 e P2** → **P3** → **P4 a P8** em paralelo → **P9**. O back (**PB**) pode correr ao lado.

- **P1 · Entrada, jogo e papel** (J05, J08, J09, J13, J14, J27, J76, J81, translation de J62 e base de J25)
  Arquivos: `app.config.ts`, `app.routes.ts`, `guards/current-game.guard.ts`, `services/auth.service.ts`, `core/services/context.service.ts`, `core/services/current-game.service.ts`, `shared/layout/header.component.ts`, `shared/layout/sidebar.component.ts`.
  J25: criar `ehMestreAtivo` no `ContextService`; não pôr no `AuthService`, que geraria dependência circular. Os demais pacotes trocam o uso nos seus arquivos.
  Teste primeiro: `current-game.guard.spec.ts`: dado jogador com jogo ativo, quando abre `/jogador/fichas`, então os jogos carregam e a rota abre; sem jogo, vai a `/jogador/jogos`.
- **P2 · Serviços e contratos** (J02, J03, J06 base, J25, J75)
  Arquivos: `core/services/api/fichas-api.service.ts`, `core/services/api/ficha-visibilidade.api.service.ts`, `core/services/business/ficha-business.service.ts`, `core/services/business/participante-business.service.ts`, `core/stores/config.store.ts`, `core/models/ficha.model.ts`, `core/models/anotacao.model.ts` (campos de J46), novo `core/services/business/config-loader.service.ts`, `JD/components/npc-visibilidade/*` (J03, J40).
  Teste primeiro: `fichas-api.service.spec.ts`: dado 500 de XP, quando concede, então o corpo é `{ xp: 500 }`.
- **P3 · Detalhe e level-up** (J04, J06, J26, J28, J30 a J37, J41, J42, J64, J71 vantagem, J72, J77, J78)
  Arquivos: `JD/ficha-detail.component.ts` e `JD/components/{ficha-header,ficha-resumo-tab,ficha-atributos-tab,ficha-aptidoes-tab,ficha-vantagens-tab,level-up-dialog}/*`.
  Teste primeiro: `ficha-detail.component.spec.ts`: dado ficha com pontos, quando clica em distribuir sem abrir outra aba, então a janela abre com atributos e aptidões. Depende de P2; J41 e parte de J77 dependem de PB; J64 depende de D06.
- **P4 · Wizard** (J01, J10, J11, J12 front, J15 a J22 front, J62, J63)
  Arquivos: `WZ/ficha-wizard.component.ts`, `ficha-wizard.types.ts`, `WZ/steps/*`, `core/models/vantagem-config.model.ts`.
  Teste primeiro: `ficha-wizard.component.spec.ts`: dado jogo sem atributos, quando entra no passo 3, então há uma única requisição e o aviso aparece.
- **P5 · Sessão e prospecção** (J06 na aba, J38, J39, J45)
  Arquivos: `JD/components/{ficha-sessao-tab,prospeccao}/*`, `core/services/api/prospeccao.api.service.ts`. J45 depende de PB. O output de J38 é ligado no P3: combinar o nome `estadoAlterado`.
  Teste primeiro: dado erro em um ciclo, quando chega o próximo, então a aba sincroniza.
- **P6 · Equipamentos** (J44 front, J48 a J51)
  Arquivos: `stores/ficha-equipamentos.store.ts`, `JD/components/ficha-equipamentos-tab/**`. Output `inventarioAlterado`, ligado no P3.
  Teste primeiro: dado erro ao remover, então não há toast de sucesso.
- **P7 · Anotações e galeria** (J43, J46, J47, J71, J79, J82)
  Arquivos: `JD/components/{ficha-anotacoes-tab,anotacao-card,ficha-galeria-tab,imagem-card}/*`, `shared/pipes/markdown.pipe.ts`.
  Teste primeiro: dado pasta selecionada e "compartilhar" marcado, quando cria, então ambos vão no corpo.
- **P8 · Listas e habilidades** (J55 a J57, J59)
  Arquivos: `fichas-list`, `jogos-disponiveis`, `jogador-habilidades`, `shared/components/page-header` (J74). J58 aguarda D01.
  Teste primeiro: dado NPC liberado, então ele aparece na lista do jogador com o selo.
- **P9 · Remover código morto** (J80), depois dos demais.
- **PB · Back** (J12, J22, J28, J36, J41, J45, J60, J61; J44 após D04): conciliar com os pacotes do analista de back para não duplicar arquivo. `UpdateFichaRequest`, `FichaService`, `FichaVantagemService`, `FichaVantagemResponse`/mapper, controller de prospecção, `AbstractConfiguracaoService` e os serviços de raça, classe, atributo e aptidão.

**J07 fora deste escopo:** as telas do Mestre, admin e shared usam as mesmas classes (~68 classes ausentes; as mais usadas: `flex-col` 87x, `items-center` 54x, `justify-between` 20x). Alternativa rápida: um bloco de compatibilidade em `src/styles.css` conserta tudo de uma vez e dispensa a troca arquivo a arquivo, mas foge do "só PrimeFlex" do CLAUDE.md. Recomendo a troca pelas classes PrimeFlex; a escolha é do Orquestrador, antes do P3.
