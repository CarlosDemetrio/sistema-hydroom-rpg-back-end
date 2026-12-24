# CONTRATO · Front x Back (Analista - Ponte)

Estado: CONCLUÍDO em 24/12/2026. Base: branch `fix/revisao-geral` nos dois repositórios. Nada foi executado em tela. "Prova em execução" = teste HTTP (MockMvc + H2) rodado numa cópia isolada do back, fora do repositório; o resto vem de leitura de código.

Abreviações: `API/` = `src/app/core/services/api/`; `CFG/` = `src/app/features/mestre/pages/config/configs/`; `BE/` = `src/main/java/br/com/hydroom/rpg/fichacontrolador/`.
Formato: ID | severidade | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por.

## Achados confirmados

| ID | Sev | Arquivo:linha | O que o usuário vê | Causa | Correção exata | Confirmado por |
|---|---|---|---|---|---|---|
| CT-01 | P0 | `API/fichas-api.service.ts` `concederXp`; chamada em `ficha-detail.component.ts:651` | Mestre concede XP e sempre recebe "dados inválidos" (400) | Front envia `{quantidade}`; `ConcederXpRequest` exige `xp` (@NotNull) | Enviar `{ xp: quantidade }`. Tipar o retorno como `FichaResumo` (o back devolve `FichaResumoResponse`, não `Ficha`) | DTO, controller e service lidos |
| CT-02 | P0 | `API/config-api.service.ts:216,221-241,394,399-419`; telas `CFG/classes-config/classes-config.component.ts:736,766,904` e `CFG/racas-config/racas-config.component.ts:763,777,791,822` | Em Classes: não adiciona/remove bônus nem bônus de aptidão, nem reordena. Em Raças: não adiciona/remove bônus de atributo nem classe permitida, nem reordena | 14 chamadas sem endpoint: `classes/{id}/bonus`, `classes/{id}/aptidao-bonus`, `classes/reordenar`, `racas/{id}/bonus-atributos`, `racas/{id}/classes-permitidas`, `racas/reordenar`. O service tem os métodos, o controller não os expõe | Recriar os endpoints em `ClasseController` e `RacaController` (GET/POST/DELETE dos 4 sub-recursos + PUT `/reordenar`) delegando a `ClasseConfiguracaoService.adicionarBonus/listarBonus/removerBonus/adicionarAptidaoBonus/...:112-168`, `RacaConfiguracaoService:109-165` e `ReordenacaoService.reordenarClasses:70`/`reordenarRacas:136`. Escrita MESTRE, leitura MESTRE/JOGADOR | Cruzamento automático dos 232 mapeamentos + `git show ba52d29` (Spec 015 T2), que removeu esses endpoints dos dois controllers: é regressão e o código antigo serve de base |
| CT-03 | P0 | `config.models.ts` (`ClasseBonusConfig`, `ClasseAptidaoBonus`, `RacaBonusAtributo`) e `API/config-api.service.ts:225,237,403` | Mesmo com CT-02 corrigido, adicionar daria 400 | Nomes diferentes. Front: `bonusConfigId`, `aptidaoConfigId`, `atributoConfigId`. Back (request e response): `bonusId`, `aptidaoId`, `atributoId`. Front ainda declara `classeId`/`racaId`, que o back não devolve | Adotar no front os nomes do back, nos models, nos DTOs e nas telas de classe e raça. Fazer junto com CT-02 | DTOs dos dois lados |
| CT-04 | P0 | `core/services/business/config/categoria-vantagem-config.service.ts` `createItem`; `pontos-vantagem-config.service.ts` `createItem` | Criar categoria de vantagem e criar pontos de vantagem sempre falha com 400 | O front não manda `jogoId` no corpo (só no path); `CreateCategoriaVantagemRequest` e `CreatePontosVantagemRequest` têm `@NotNull Long jogoId` | Remover `@NotNull` de `jogoId` nos dois requests (o controller já usa o `jogoId` do path), ou enviar `jogoId` no corpo | DTO, controller e service lidos |
| CT-05 | P0 | `BE/mapper/JogoMapper.java:38,49`; `features/jogador/pages/jogos-disponiveis/jogos-disponiveis.component.ts:123,180,237,264-273` | Em "Jogos Disponíveis" o jogador aparece como "Mestre" em todos os jogos e não vê Entrar, Solicitar nem Cancelar | `meuRole` é `ignore = true` no mapper e ninguém o preenche; chega sempre `null`. `JogoService.getMeuRole:197` existe e não é chamado | Preencher `meuRole` em `JogoController` (listar, buscar, ativo, criar, atualizar, ativar) a partir da participação do usuário atual. Usuário com dois papéis no mesmo jogo exige lista de papéis: `findRoleByJogoIdAndUsuarioId` devolve `Optional` e estoura com 2 linhas | Prova em execução: `GET /jogos` devolve `meuRole:null` |
| CT-06 | P0 | `BE/service/JogoService.java` `listarJogosDoUsuario`; `jogos-disponiveis.component.ts:222` | Jogador novo nunca encontra jogo para pedir entrada: a lista só traz jogos em que ele já participa | Não existe endpoint de descoberta; o próprio front tem um TODO pedindo `GET /jogos/publicos` | **Decisão pendente do dono**: lista pública, código de convite ou link. Só então criar o endpoint | Query `findByParticipantesUsuarioId` + TODO no template |
| CT-07 | P0 | `BE/filter/RefreshAuthoritiesFilter.java` | ADMIN recebe 403 e cai em `/unauthorized` no painel de usuários; perde também os atalhos de `AuthorizationService.isAdmin()` | No login a autoridade é `ROLE_ADMIN` (`CustomOAuth2UserService.resolveRoleGlobal`). O filtro espera `ROLE_` + `usuario.getRole()`, que para admin é `MESTRE`; como não acha, remove `ROLE_ADMIN` e põe `ROLE_MESTRE` | Calcular a role esperada com a mesma regra do login (`tipoUsuario == ADMIN` → `ADMIN`), extraída para um método único usado pelos dois | Prova em execução: `ROLE_ADMIN` entra no filtro e sai `ROLE_MESTRE` |
| CT-08 | P0 (produção) | `API/config-api.service.ts:323-363,825-841`; `API/ficha-item.service.ts:21` | Publicado, não carregam nem salvam: categorias de vantagem, pontos de vantagem, habilidades e todo o inventário da ficha | URL relativa `/api/...`. Em produção a API é `https://api.<domínio>`; o Firebase reescreve qualquer path para `index.html` | Usar `environment.backendUrl` + `/api/jogos/...` (atenção: em dev `backendUrl` é absoluto e fura o proxy; melhor criar `apiRoot` em cada environment) e `environment.apiUrl` no `ficha-item.service` | `environment*.ts` e `firebase.json` lidos |
| CT-09 | P0 | `core/models/ficha.model.ts` `AtualizarVisibilidadeDto`; `npc-visibilidade.component.ts:317` | Mestre tenta liberar um NPC para um jogador e recebe 400 | Front envia `{jogadorId, temAcesso}`; back exige `{jogadoresIds: Long[] @NotNull, substituir: boolean}` | Conceder: `{ jogadoresIds: [id], substituir: false }`. Revogar: usar o DELETE `/visibilidade/{jogadorId}`, já existente | Tipos e DTO |
| CT-10 | P0 | `core/models/vantagem-config.model.ts` (`VantagemPreRequisito`, `AddPreRequisitoDto`); `CFG/vantagens-config/vantagens-config.component.ts:968` | Pré-requisito do tipo "Vantagem" não é salvo com a vantagem escolhida; os existentes aparecem sem nome | Front usa `preRequisitoId`/`preRequisitoNome`; back usa `requisitoId`/`requisitoNome` | Renomear no front para os nomes do back | Tipos e DTOs. Falta ler como o service trata `requisitoId` nulo |
| CT-11 | P1 | `services/auth.service.ts` `UserInfo`; `shared/layout/header.component.ts:162,170,175,267`; `shared/components/header/header.component.ts:97,169`; `mestre-dashboard.component.ts:26`; `jogador-dashboard.component.ts:42` | Cabeçalho e boas-vindas sem nome, avatar vazio | Front lê `name`/`picture`; `/usuarios/me` devolve `nome`/`imagemUrl`/`fotoPerfil`. `id` é número, tipado como string; `tipoUsuario` só pode ser `USUARIO` ou `ADMIN` | Alinhar `UserInfo` ao `UsuarioResponse` e trocar os usos | `UsuarioService.buscarAtualComContexto` |
| CT-12 | P1 | `API/admin-api.service.ts` `listar` | Filtro por tipo de usuário não filtra nada | Front manda `tipoUsuario`; o controller lê `tipo` | `params.set('tipo', tipoUsuario)` | Controller lido |
| CT-13 | P1 | `API/jogo-contexto-api.service.ts:24,36`; `core/services/context.service.ts:135,167-177` | Mestre não consegue entrar como jogador; nenhuma tela oferece a opção e a chamada falharia | Falta `/participantes` no path. No erro, `switchContext` é chamado de novo com a mesma chave ausente: repetição sem fim de requisições | Corrigir os 2 paths para `/jogos/{id}/participantes/entrar-como-jogador` e `/sair-como-jogador`; no `error`, avisar e parar | Controller `:202,:221` |
| CT-14 | P1 | `BE/repository/JogoParticipanteRepository.java` `findByJogoIdAndUsuarioId`, `findRoleByJogoIdAndUsuarioId` | Ao funcionar CT-13, `meu-status` e `minha-solicitacao` dão erro 500 | `Optional` com 2 linhas quando o usuário é MESTRE e JOGADOR no mesmo jogo | `meuStatus`/`cancelarSolicitacao` devem filtrar por role JOGADOR (`findByJogoIdAndUsuarioIdAndRole`) | Queries lidas |
| CT-15 | P1 | `BE/exception/GlobalExceptionHandler.java` `handleGenericException`; `interceptors/error.interceptor.ts` | Rota inexistente, verbo errado, parâmetro faltando, id não numérico e JSON inválido aparecem como "erro interno" (500); mensagens de 404 do back são trocadas por "Recurso não encontrado"; erro de validação não diz qual campo | `@ExceptionHandler(Exception.class)` engole as exceções do Spring MVC. O interceptor ignora `error.error.message` no 404 e nunca lê `errors` (mapa campo → mensagem) | Back: mapear 400 (`HttpMessageNotReadable`, parâmetro ausente, tipo errado), 404 (`NoResourceFound`), 405. Front: no 404 usar a mensagem do corpo; no 400 com `errors`, listar as mensagens dos campos | Handler e interceptor lidos |
| CT-16 | P1 | `interceptors/error.interceptor.ts` caso 403 | Qualquer chamada secundária negada expulsa o usuário da tela para `/unauthorized` | Navegação global no 403, inclusive em chamadas de fundo e em escrita | Só mostrar a mensagem do back; deixar a navegação para os guards | Interceptor lido |
| CT-17 | P0 | `core/models/dtos/ficha.dto.ts` `UpdateFichaDto.descricao`; `NpcCreateDto` | Passo 2 do assistente (Descrição) mostra "salvo" e o texto é perdido (`ficha-wizard.component.ts` `salvarPasso2`) | `UpdateFichaRequest` não tem `descricao` (campo descartado). `NpcCreateDto` não declara `descricao` nem `visivelGlobalmente`, que o back aceita | Incluir `descricao` em `UpdateFichaRequest` e no service; completar o DTO de NPC | DTOs e `salvarPasso2` lidos |
| CT-18 | P2 | `BE/service/JogoService.java` `usuarioPertenceAoJogo` + `existsByUsuarioIdAndJogoId` | Quem está PENDENTE, REJEITADO ou BANIDO aparece com o jogo na lista e abre os dados dele | As consultas só excluem soft delete, não olham `status` | Só a parte de uso: o front ignora participação não aprovada (FE-1, item 2). O acesso em si é endurecimento, fora do escopo por decisão do dono | Queries lidas |
| CT-19 | P1 | `BE/service/JogoService.java` `atualizarJogo`; `core/models/dtos/jogo.dto.ts` | Editar nome ou descrição apaga data de início, data de fim e imagem do jogo | O PUT grava `null` no que não veio; `UpdateJogoDto` só tem `nome` e `descricao` | Alterar só os campos enviados, como nos demais updates | Prova em execução: `dataInicio` 2026-01-10 vira `null` após PUT com nome e descrição |
| CT-20 | P1 | `BE/service/CustomOAuth2UserService.java` `atualizarDadosUsuario` | Nome alterado no Perfil volta ao nome do Google no próximo login | O login sempre sobrescreve `nome` | Não sobrescrever `nome` depois da criação do usuário | Service lido |
| CT-21 | P1 | `BE/mapper/JogoMapper.java` `totalParticipantes` | "N jogadores" conta também o Mestre, pendentes, rejeitados e banidos | Filtro só por `isActive()` (soft delete) | Contar role JOGADOR com status APROVADO | Mapper lido |
| CT-22 | P1 | `BE/controller/FichaController.java:441` | Não há como marcar ficha como morta ou abandonada | `PUT /fichas/{id}/status` não tem método no front | Criar `atualizarStatus` em `FichasApiService` e a ação na ficha | Cruzamento automático |
| CT-23 | P1 | `BE/controller/configuracao/NpcDificuldadeConfigController.java:91-221`; `npc-dificuldade-config.model.ts` | Mestre não consegue configurar os níveis de dificuldade de NPC; a abreviação do atributo vem vazia | CRUD existe no back, sem tela nem rota no front. `atributoAbreviacao` não existe em `NpcDificuldadeAtributoResponse` | Tela de configuração (decisão do dono sobre escopo); incluir `atributoAbreviacao` na resposta | Cruzamento + rotas + DTO |
| CT-24 | P2 | `core/models/jogo.model.ts` `DuplicarJogoResponse`; `CreateVantagemDto`; `createBonus` | Sem efeito hoje | `id` no front x `jogoId` no back; `formulaCusto` e `sigla` (bônus) opcionais no front e obrigatórios no back | Alinhar tipos | DTOs |
| CT-25 | P0 | `CFG/vantagens-config/vantagens-config.component.ts` `setupInsolitusEffect`, `buildForm`; `CreateVantagemRequest.java:39` | Não dá para criar vantagem do tipo Insólitus: 400. Vantagem comum com custo vazio também falha, sem aviso no campo | Ao marcar Insólitus o campo `formulaCusto` é desabilitado, e `form.value` omite campo desabilitado; o back exige `@NotBlank`. No tipo comum o front não marca o campo como obrigatório | Back: tornar `formulaCusto` opcional quando `tipoVantagem = INSOLITUS` (validar no service). Front: `Validators.required` no tipo comum | Form e DTO lidos |
| CT-26 | P0 | `BE/service/FichaService.java:776-857` (`inicializarSubRegistros`), `:672-676`, `:721-725` | Mestre cria atributo, aptidão, bônus, membro do corpo ou dado depois que já há fichas: o item novo não aparece nelas; se a tela enviar o id novo, erro 404 "Atributo de ficha não encontrado" | Os sub-registros são criados uma única vez, na criação da ficha. Nada sincroniza depois | Rotina `sincronizarSubRegistros(ficha)` que cria os faltantes, chamada antes de recalcular e ao abrir a ficha para edição | Service lido |
| CT-27 | P1 | `BE/service/configuracao/BonusConfiguracaoService.java:111`; `BE/service/FichaCalculationService.java` `recalcularBonus`/`calcularBaseBonus` | Bônus com fórmula que usa `nivel` ou `base` é aceito na configuração, mas vale sempre 0 na ficha | O cálculo só passa siglas de atributo; variável ausente gera exceção, capturada com `base = 0` | Incluir `nivel` (nível da ficha) nas variáveis; definir o que é `base` (decisão pendente) ou retirá-la das permitidas | Validação e cálculo lidos |
| CT-28 | P1 | mesmos arquivos de CT-27 + `AtributoConfiguracaoService.java:86-112,128` | Mestre renomeia a sigla de um atributo ou o exclui: bônus que a usavam passam a valer 0 em todas as fichas, sem aviso. Sigla em minúscula (`for`) também passa na validação e zera | Nenhuma verificação das fórmulas dependentes ao alterar ou excluir; o cálculo é sensível a maiúsculas e a validação não | Ao renomear ou excluir, recusar com 409 listando os bônus afetados. Normalizar siglas para maiúsculas na validação e no cálculo | Services lidos |
| CT-29 | P1 | `BE/service/FichaCalculationService.java` `recalcular` (`"VIG"`, `"SAB"`) | Jogo sem atributo de sigla VIG ou SAB: vida e essência ignoram atributos, sem nenhum aviso | Siglas fixas no código, contra a regra "nada pode supor nome fixo" | **Decisão pendente**: campo no jogo/atributo dizendo qual serve a vida e qual serve a essência. O PO havia aceitado o fixo para o MVP (Q16); a prioridade de 24/12 reabre | Cálculo lido |
| CT-30 | P1 | `BE/service/FichaCalculationService.java` `calcularVidaTotal`, `calcularEssenciaTotal` | Personagem com 0 de vida (ou 0 de essência) volta ao máximo no próximo recálculo | `vidaAtual == 0` é tratado como "não inicializado" | Tratar só `null` como não inicializado e inicializar na criação da ficha | Cálculo lido |
| CT-31 | P1 | `BE/service/configuracao/RacaConfiguracaoService.java:176`, `ClasseConfiguracaoService.java:179`, `AbstractConfiguracaoService.java:96` | Mestre exclui raça, classe, gênero, vantagem, atributo etc. em uso por fichas e o sistema deixa | Só há bloqueio por pré-requisito de vantagem; nenhuma checagem de ficha. Efeito nas fichas: ver prova em execução abaixo | Contar fichas que usam o item e devolver 409 com a quantidade | Prova em execução: DELETE de gênero, raça e atributo em uso → 204 |
| CT-32 | P0 | `ficha-form/ficha-wizard.component.ts`, 2 primeiros `effect` do construtor (passos 3 e 4), `carregarDadosPasso3`, `carregarDadosPasso4` | Jogo sem nenhum atributo (ou sem aptidão): ao chegar no passo a tela pisca o carregamento sem parar e dispara requisições sem fim. Também ocorre se a carga falhar, com um toast de erro por volta | O efeito recarrega sempre que a lista está vazia e não está carregando. Lista vazia legítima satisfaz a condição de novo | Trocar "lista vazia" por sinais `atributosCarregados`/`aptidoesCarregadas`, marcados no `next` e no `error`; com lista vazia, mostrar aviso "este jogo ainda não tem atributos" e deixar avançar | Lógica dos signals lida; reproduzir em tela |
| CT-33 | P0 | `ficha-form/ficha-wizard.component.ts` `confirmarCriacao` (`navigate(['/fichas', id])`) | Ao concluir a criação do personagem o usuário cai na página 404 | Não existe rota `/fichas/:id`; só `/jogador/fichas/:id` e `/mestre/fichas/:id` | `navigate([isMestre() ? '/mestre' : '/jogador', 'fichas', ficha.id])`. Corrigir o spec que fixa o path antigo, se houver | `app.routes.ts` lido inteiro |
| CT-34 | P0 | `shared/layout/sidebar.component.ts:107`; `ficha-detail.component.ts` `deletarFicha` | Menu "Participantes" leva a 404. Mestre que exclui ficha também cai em 404 | Rotas `/mestre/participantes` e `/mestre/fichas` (lista) não existem | Participantes: apontar para `/mestre/jogos/{jogoAtual}` (onde ficam os participantes). Exclusão pelo mestre: ir para `/mestre/npcs` | Rotas lidas |
| CT-35 | P0 | `CFG/vantagens-config/vantagens-config.component.ts` `buildForm`, `setupInsolitusEffect`; `shared/components/base-config/base-config.component.ts` `resetForm` | Criar vantagem comum falha com "Violação de integridade dos dados" (409) | `form.reset()` põe `tipoVantagem` em `null` e o efeito só repõe quando o interruptor muda; o back tenta gravar `null` | No front, `resetForm` voltar aos valores padrão do `buildForm` (controles `nonNullable` ou `reset(valoresIniciais)`), o que vale para todas as telas. No back, `tipoVantagem` nulo vira `VANTAGEM` | Prova em execução: POST com `tipoVantagem:null` → 409 |
| CT-36 | P0 | `BE/service/FichaService.java` `validarERecalcular`; `BE/service/configuracao/RacaConfiguracaoService.java:176` | Mestre exclui uma raça em uso: a ficha abre com a raça em branco e, ao salvar, dá "Erro interno" (500) | Exclusão lógica + `@SQLRestriction`: a ficha guarda o id, mas o registro some; o recálculo carrega a raça e lança `EntityNotFoundException` | Bloquear a exclusão de item em uso (CT-31) e, no recálculo, tratar referência ausente como nula | Prova em execução: DELETE raça → 204; GET ficha → `racaId:null`; PUT ficha → 500 |
| CT-37 | P1 | `core/stores/config.store.ts`; `config-sidebar.component.ts:156-254`; `ficha-detail.component.ts:564`; `level-up-dialog.component.ts:118`; `ficha-sessao-tab.component.ts:296`; `categorias-vantagem-config.component.ts:263`; `ficha-calculation.service.ts:101` | Contadores do menu de configuração sempre 0; dados do nível atual ausentes na ficha; aptidões do level up sem agrupamento; contagem por categoria sempre 0 | O `ConfigStore` é lido em 6 lugares e nenhum código chama os seus `set...` | Carregar o store ao selecionar o jogo (`CurrentGameService`) e atualizá-lo após cada gravação nas telas de configuração | grep em todo `src/app` |
| CT-38 | P1 | `BE/controller/configuracao/*Controller.java` `atualizar` + `AbstractConfiguracaoService.java:82` | Mestre consegue dar a um atributo a sigla já usada por um bônus: a regra de sigla única não vale na edição. Nome repetido dá mensagem genérica "Este recurso já existe" | O controller altera a própria entidade gerenciada antes de validar; `existente` e `atualizado` são o mesmo objeto e a comparação nunca acusa mudança | Validar contra o request antes de aplicar (passar nome/sigla originais) ou mapear para uma entidade nova não gerenciada | Prova em execução: PUT atributo com sigla `BBA` → 200 |
| CT-39 | P1 | requests do back com `boolean`/`int` primitivo: `DuplicarFichaRequest`, `FichaItemAdicionarRequest`, `FichaItemDuracaoRequest`, `AtualizarVisibilidadeRequest`, `TipoItemConfigRequest`, `ClasseEquipamentoInicialRequest` | Se a tela não envia o campo, ou envia `null`, a resposta é "Erro interno" (500) | O Jackson 3 recusa `null` em primitivo e a falha cai no handler genérico (CT-15) | Trocar por `Boolean`/`Integer` com valor padrão no construtor compacto | Prova em execução: duplicar sem `manterJogador` → 500 |
| CT-40 | P0 | `BE/service/configuracao/AbstractConfiguracaoService.java:94-101` e os `deletar` próprios | Mestre exclui um item usado por OUTRA configuração e telas inteiras param de abrir com "Erro interno", sem saída pela tela (quadro em "Exclusão x telas") | Mesma causa do BE-09: o item some por `@SQLRestriction`, a referência fica e o mapper estoura `EntityNotFoundException` | A do BE-3 (409 por uso em outras configurações). **Falta no pacote:** jogo que já excluiu continua quebrado; ver DP-4 | Prova em execução |
| CT-42 | P1 | `BE/service/FichaValidationService.java` `validarLimitadorAtributo`; `level-up-dialog.component.ts` `salvarAtributos`; `level-up-atributos-step.component.ts` `podeAdicionar` | Risco na correção do J64: o "+" do level-up deixa de travar no teto e o erro aparece só depois, ao salvar outra tela | O registro diz que o teto vale para o valor base "como o back já valida", mas o back valida `base + nivel`. E o level-up grava os pontos em `nivel`, não em `base`: comparar só `base` nunca chega ao teto | No FE-4, comparar `a.base + a.nivel + adicionados` com o teto (sem raça, vantagem e itens). Corrigir a frase da decisão no REGISTRO | Leitura dos três arquivos |
| CT-43 | P1 | mappers com `NullValuePropertyMappingStrategy.IGNORE` (todos os de `BE/mapper/configuracao`) x formulários de `CFG/` | Mestre apaga um campo opcional (descrição, fórmula do bônus), salva, vê "sucesso" e o valor antigo continua | O front manda `null` (ou omite); o back entende `null` como "não mudar". O BE-52 cita itens, habilidades e NPC, mas vale para todas as configurações | Contrato único: o front manda `""` para limpar texto, e o back converte `""` em nulo nos `atualizarCampos`. Conferir a validação de cada campo com `""` | Prova em execução: PUT bônus com `formulaBase:null` mantém a fórmula |
| CT-44 | P1 | `CFG/niveis-config/niveis-config.component.ts:274`; `BE/model/NivelConfig.java:77-78`; `CreateNivelRequest.java:39` | Criar um nível sem tocar em "Permitir renascimento" dá "Violação de integridade dos dados" | `form.reset()` deixa o campo `null` (mesma raiz de FM-04 e CT-35); o mapper copia o nulo para coluna obrigatória | FM-04 resolve no front. No back, nulo vira `false` ao criar | Prova em execução: POST nível com `permitirRenascimento:null` → 409 |
| CT-45 | P1 | `BE/config/defaults/DefaultNiveisProvider.java:14-15`; `BE/service/FichaService.java` (nível inicial 1; `concederXp`) | No jogo padrão, conceder os primeiros 1000 XP não sobe de nível nem abre o level-up: o personagem já nasce no nível 1, que custa 1000 XP | A ficha nasce com nível 1 e XP 0, mas a tabela diz que XP 0 é nível 0 | Pontos e teto por `ficha.nivel` (BE-03) resolvem a edição. O nível inicial é decisão pendente DP-1 | Prova em execução: XP 1000 → nível 1; XP 3000 → nível 2 |
| CT-46 | P1 | `BE/service/FichaItemService.java`, `FichaVantagemService.java` (`verificarAcessoLeitura`), `FichaAnotacaoService.java` x `FichaVidaService.java` | Jogador com acesso liberado a um NPC vê o resumo, mas ao tocar em Vantagens ou Equipamentos é expulso para "sem permissão" | Vida e resumo aceitam o acesso liberado; vantagens e itens recusam qualquer NPC para jogador. O J28 evita a carga automática das abas, não o clique | No FE-4, para jogador vendo NPC, mostrar só as abas que a API atende. Se ele deve ver o resto, é decisão pendente DP-2 | Leitura dos quatro services |
| CT-47 | P2 | `CFG/niveis-config/niveis-config.component.ts:114,269`; `CFG/pontos-vantagem-config/pontos-vantagem-config.component.ts:134,237` | O Mestre não consegue cadastrar nível acima de 35 | Teto fixo no front; os DTOs do back não têm `@Max` | Remover o máximo fixo (tudo é configurável) | Leitura; o back não recusou o nível 36 pelo número |

Cadeia que trava usuário novo: todo cadastro nasce JOGADOR (`CustomOAuth2UserService.criarNovoUsuario`) e só o ADMIN promove a MESTRE, mas o painel do ADMIN está bloqueado (CT-07). Jogador também não acha jogo (CT-06) nem entra nele (CT-05).

## Chamadas sem endpoint
CT-02 (14 chamadas) e CT-13 (2 chamadas). Nenhuma outra.

## Endpoints sem uso no front
Sem método no front: `GET /api/v1/auth/me`, `GET /api/user`, `GET /api/public/health`, `PUT /fichas/{id}/status`, `POST /api/jogos/{id}/formulas/preview`, `GET /api/jogos/{id}/formulas/variaveis`, `GET /api/jogos/{id}/siglas`, `GET/{id}`, `POST`, `PUT`, `DELETE` de `npc-dificuldades`.
Com método no front, mas nenhuma tela chama: jogos `ativar`, `duplicar`, `ativo`, `config/export`, `config/import`; `fichas/{id}/preview`; `updateItemEfeito`, `updateClassePontosConfig`, `updateClasseEquipamentoInicial`; `listItemEfeitos`, `listItemRequisitos`, `listVantagemPreRequisitos`; os `GET/{id}` das configurações simples.

## Exclusão x telas (prova em execução)
Uma ficha existente, exclusões feitas em sequência no mesmo jogo. Só está atribuído a cada exclusão o erro que cita o item excluído.

| Mestre exclui (em uso) | Resposta | O que para de abrir (500) |
|---|---|---|
| Categoria de vantagem | 204 | Vantagens (lista inteira) |
| Tipo de aptidão | 204 | Aptidões (lista inteira) |
| Atributo com efeito ou bônus de raça | 204 | Vantagens e Raças (listas), efeitos da vantagem |
| Aptidão com bônus de classe ou efeito | 204 | Classes (lista), efeitos da vantagem |
| Bônus com bônus de classe ou efeito | 204 | Classes (lista), efeitos da vantagem |
| Membro do corpo com efeito | 204 | Efeitos da vantagem |
| Vantagem pré-definida de classe | 204 | Aba Vantagens da classe |
| Item do equipamento inicial | 204 | Nada quebra, mas o item some da classe sem aviso |
| Raça ou atributo usados como pré-requisito | 409 | Nada: já bloqueia |

As fichas continuam abrindo, ganhando XP e sendo criadas nesses casos. A exceção é raça ou classe excluída da própria ficha (CT-36).

## Os quatro estados pedidos pelo dono
| Fluxo | (a) padrão | (b) sem itens | (c) parcial | (d) alterada ou excluída com fichas |
|---|---|---|---|---|
| Criar jogo e configurar | CT-04, CT-35, CT-44 | contadores zerados (CT-37) | CT-27 | CT-40, CT-38, CT-28 |
| Vantagens | CT-25, CT-10 | falta categoria: campo obrigatório vazio | pré-requisito em cadeia dá 500 (BE-23, provado) | CT-40 |
| Classes e raças | CT-02, CT-03 | selects vazios (FM-53) | raça sem classe permitida libera todas | CT-36, CT-40 |
| Criar personagem | CT-32, CT-33, CT-17 | passo 1 trava sem explicar (FX-12) | **jogo sem níveis**: cria a ficha, só com pontos de classe e raça, e a tela não diz por quê | CT-26 |
| Progredir (XP, level-up) | CT-01, CT-45, CT-42 | sem níveis: aceita XP e nunca sobe, sem aviso (provado) | BE-33 | CT-26, CT-30 |
| NPC | CT-09, CT-46 | sem dificuldade: CT-23 | atributos da dificuldade perdidos (FM-76) | BE-19 |

Percurso (de onde vem, passos, onde trava, para onde vai) está em FLUXO-UX.md; aqui só entrou o que a API decide.

## Situação em cada pacote
Já cobertos: BE-1 (CT-02, 04, 05, 06, 07, 14, 15, 17, 19, 20, 21), BE-2 (CT-26, 27, 30, 36), BE-3 (CT-25, 28, 31, 38, 40), FE-1 (CT-11, 12, 13, 16, 18, menu do CT-34), FE-4 (exclusão do CT-34, FX-19), FE-2 (CT-35), FE-3 (CT-01, 09, 22, 37), FE-5 (CT-32, 33), FE-9 (CT-10, 25), FE-10 e FE-7 (CT-03, 08).

**Acréscimos pedidos a pacotes existentes** (mesmos arquivos, sem pacote novo):
- **FE-4:** CT-42, trocar "comparar o valor base" (J64) por "comparar base + nível + adicionados". CT-46, abas do jogador em NPC.
- **FE-12:** CT-47, tirar o máximo 35 de níveis e pontos de vantagem.
- **FE-5:** jogo sem níveis: o passo de atributos avisa que o Mestre ainda não configurou níveis.
- **BE-3:** CT-40, jogos que já têm exclusão feita (depende da DP-4).

Sem pacote, aguardando decisão: CT-23 (DP-5), CT-29 (DP-6), CT-43 (DP-3), CT-45 (DP-1). CT-24 é só alinhamento de tipos, sem efeito para o usuário.

## Decisões pendentes
- **DP-1 · Nível inicial:** personagem nasce no nível 1 com 0 XP, mas o padrão cobra 1000 XP pelo nível 1. Recomendo manter o nascimento no nível 1 e só avisar na tela quanto falta para o nível 2; mudar a tabela altera a configuração padrão.
- **DP-2 · NPC liberado ao jogador:** ele vê só o resumo, ou também vantagens e equipamentos? Recomendo só o resumo, que é o que a API permite hoje.
- **DP-3 · Limpar campo opcional:** adotar "texto vazio apaga, nulo mantém" em todas as configurações? Recomendo sim. Toca os formulários e o back juntos.
- **DP-4 · Jogos já quebrados por exclusão:** restaurar o item excluído, ou mostrar a referência como "(excluído)"? Recomendo a segunda, que não desfaz o que o Mestre fez. Antes, conferir em produção se existe algum caso.
- **DP-5 · Dificuldades de NPC:** o cadastro existe no back e não tem tela. Criar a tela agora ou depois?
- **DP-6 · VIG e SAB fixos no cálculo de vida e essência** (também D-08 em BE.md): deixar o Mestre escolher o atributo?

## Pacote proposto
```
PACOTE BE-6 · Campo opcional ausente não derruba a requisição
Objetivo: omitir (ou mandar nulo em) um campo opcional usa o valor padrão, em vez de 500 ou 409.
Não mudar: campos obrigatórios, regras de negócio, respostas, nomes de campos. Não tocar em services.
Repo, branch e worktree: ficha-controlador, branch fix/be-campos-opcionais, worktree a criar pelo Orquestrador. Independe dos demais pacotes.
Mudanças (CT-39 e CT-44), em src/main/java/br/com/hydroom/rpg/fichacontrolador/dto/request:
  - DuplicarFichaRequest.manterJogador, FichaItemAdicionarRequest.forcarAdicao, FichaItemDuracaoRequest.restaurar,
    AtualizarVisibilidadeRequest.substituir, configuracao/TipoItemConfigRequest.requerDuasMaos
      -> boolean vira Boolean, padrão false no construtor compacto
  - FichaItemAdicionarRequest.quantidade, FichaItemCustomizadoRequest.quantidade, configuracao/ClasseEquipamentoInicialRequest.quantidade
      -> int vira Integer, padrão 1 no construtor compacto; manter @Min e @Max
  - configuracao/CreateNivelRequest.permitirRenascimento -> padrão false no construtor compacto
Modelo:
    public record DuplicarFichaRequest(
        @NotBlank(message = "Novo nome é obrigatório") @Size(max = 100) String novoNome,
        Boolean manterJogador
    ) {
        public DuplicarFichaRequest {
            if (manterJogador == null) manterJogador = false;
        }
    }
Teste a escrever primeiro: novo RequestsOpcionaisTest, só com ObjectMapper do contexto:
  dado {"novoNome":"X"}, quando desserializa DuplicarFichaRequest, então manterJogador é false; um caso por record, ausente e nulo.
Comandos de verificação (um por vez): scripts/qa/um-teste.sh ./mvnw -q test -Dtest=RequestsOpcionaisTest
  depois, um por comando: FichaItemServiceIntegrationTest, FichaVisibilidadeServiceIntegrationTest, ClasseEquipamentoInicialServiceIntegrationTest,
  FichaCalculationItemEfeitoIntegrationTest (com "Classe,Classe$*" para incluir as aninhadas).
Pronto quando: testes verdes + jev gate COMPLETE >= 0,90
Se algo não bater com o pacote: PARE e reporte. Não improvise.
Entrega: hash + diff --stat + saída dos comandos + veredito do gate
```

## A confirmar em tela
- CT-46: abrir um NPC liberado como jogador e tocar em Vantagens e Equipamentos.
- CT-42: level-up com atributo perto do teto do nível.
- Pastas de anotação: o jogador consegue abrir pasta criada pelo Mestre?

## O que ficou sem ler
Todos os endpoints e todas as chamadas HTTP do front foram extraídos por script e cruzados (232 endpoints, 238 chamadas; anexo). O número CT-41 não foi usado. Não li por inteiro:
- **Front, lógica lida e template só por busca:** abas da ficha, level-up, passos Descrição e Revisão, `npcs`, `jogo-*`, `fichas-list`, `prospeccao-pendentes`, `admin-usuarios`, `jogador-habilidades`, `config-layout`, `efeito-form`, `classe-equip-inicial`, `formula-editor`.
- **Front, só formulário e gravação:** telas simples de `CFG/`, itens, raridades e tipos de item.
- **Front, não lidos:** abas Atributos e Aptidões, `idle.service`, `WZ/sections/*` (código morto, J80).
- **Back, não lidos:** `AnotacaoPastaService`, `FichaImagemService`, `VantagemAutoConcessaoService`, `JogoDuplicacaoService`, `ConfigExportImportService`, e parte dos services e mappers das configurações simples.

<!-- ANEXO -->
## Anexo: inventário completo de endpoints e chamadas

Gerado por varredura dos controllers e dos arquivos com HttpClient. `?` = parâmetro opcional.

| Método | Path | Query | Role | Entrada | Saída | Controller:linha | Método no front |
|---|---|---|---|---|---|---|---|
| GET | `/api/v1/fichas/{fichaId}/anotacao-pastas` | - | MESTRE/JOGADOR | - | `<List<AnotacaoPastaResponse>>` | AnotacaoPastaController.java:37 | `listarPastas<AnotacaoPasta[]> fichas-api.service.ts:375` |
| POST | `/api/v1/fichas/{fichaId}/anotacao-pastas` | - | MESTRE/JOGADOR | CriarPastaRequest | `<AnotacaoPastaResponse>` | AnotacaoPastaController.java:47 | `criarPasta<AnotacaoPasta> fichas-api.service.ts:383` |
| PUT | `/api/v1/fichas/{fichaId}/anotacao-pastas/{id}` | - | MESTRE/JOGADOR | AtualizarPastaRequest | `<AnotacaoPastaResponse>` | AnotacaoPastaController.java:59 | `atualizarPasta<AnotacaoPasta> fichas-api.service.ts:391` |
| DELETE | `/api/v1/fichas/{fichaId}/anotacao-pastas/{id}` | - | MESTRE/JOGADOR | - | `<Void>` | AnotacaoPastaController.java:72 | `deletarPasta<void> fichas-api.service.ts:402` |
| GET | `/api/v1/auth/me` | - | - | - | `<UsuarioResponse>` | AuthController.java:52 | **sem chamada** |
| POST | `/api/v1/auth/logout` | - | - | - | `<Void>` | AuthController.java:92 | `logout<any> auth.service.ts:86` |
| GET | `/api/user` | - | - | - | `Map<String, Object>` | AuthController.java:133 | **sem chamada** |
| GET | `/api/public/health` | - | - | - | `Map<String, String>` | AuthController.java:176 | **sem chamada** |
| GET | `/api/v1/jogos/{id}/dashboard` | - | MESTRE | - | `<DashboardMestreResponse>` | DashboardController.java:26 | `getDashboard<DashboardMestre> jogos-api.service.ts:144` |
| GET | `/api/v1/fichas/{fichaId}/anotacoes` | ?pastaPaiId | MESTRE/JOGADOR | - | `<List<AnotacaoResponse>>` | FichaAnotacaoController.java:39 | `getAnotacoes<Anotacao[]> fichas-api.service.ts:318`; `listarAnotacoes<Anotacao[]> fichas-api.service.ts:357` |
| POST | `/api/v1/fichas/{fichaId}/anotacoes` | - | MESTRE/JOGADOR | CriarAnotacaoRequest | `<AnotacaoResponse>` | FichaAnotacaoController.java:51 | `criarAnotacao<Anotacao> fichas-api.service.ts:326` |
| PUT | `/api/v1/fichas/{fichaId}/anotacoes/{id}` | - | MESTRE/JOGADOR | AtualizarAnotacaoRequest | `<AnotacaoResponse>` | FichaAnotacaoController.java:64 | `atualizarAnotacao<Anotacao> fichas-api.service.ts:335`; `editarAnotacao<Anotacao> fichas-api.service.ts:344` |
| DELETE | `/api/v1/fichas/{fichaId}/anotacoes/{id}` | - | MESTRE/JOGADOR | - | `<Void>` | FichaAnotacaoController.java:77 | `deletarAnotacao<void> fichas-api.service.ts:365` |
| GET | `/api/v1/jogos/{jogoId}/fichas` | ?nome, ?classeId, ?racaId, ?nivel | MESTRE/JOGADOR | - | `<List<FichaResponse>>` | FichaController.java:74 | `listFichas<Ficha[]> fichas-api.service.ts:81` |
| GET | `/api/v1/jogos/{jogoId}/fichas/minhas` | - | MESTRE/JOGADOR | - | `<List<FichaResponse>>` | FichaController.java:90 | `listMinhasFichas<Ficha[]> fichas-api.service.ts:89` |
| POST | `/api/v1/jogos/{jogoId}/fichas` | - | MESTRE/JOGADOR | CreateFichaRequest | `<FichaResponse>` | FichaController.java:99 | `createFicha<Ficha> fichas-api.service.ts:121` |
| GET | `/api/v1/fichas/{id}` | - | MESTRE/JOGADOR | - | `<FichaResponse>` | FichaController.java:122 | `getFicha<Ficha> fichas-api.service.ts:105` |
| PUT | `/api/v1/fichas/{id}` | - | MESTRE/JOGADOR | UpdateFichaRequest | `<FichaResponse>` | FichaController.java:131 | `updateFicha<Ficha> fichas-api.service.ts:129` |
| DELETE | `/api/v1/fichas/{id}` | - | MESTRE | - | `<Void>` | FichaController.java:142 | `deleteFicha<void> fichas-api.service.ts:137` |
| GET | `/api/v1/jogos/{jogoId}/npcs` | - | MESTRE | - | `<List<FichaResponse>>` | FichaController.java:150 | `listNpcs<Ficha[]> fichas-api.service.ts:97` |
| POST | `/api/v1/jogos/{jogoId}/npcs` | - | MESTRE | NpcCreateRequest | `FichaResponse` | FichaController.java:159 | `criarNpc<Ficha> fichas-api.service.ts:276` |
| POST | `/api/v1/fichas/{id}/duplicar` | - | MESTRE/JOGADOR | DuplicarFichaRequest | `DuplicarFichaResponse` | FichaController.java:187 | `duplicarFicha<DuplicarFichaResponse> fichas-api.service.ts:287` |
| GET | `/api/v1/fichas/{id}/resumo` | - | MESTRE/JOGADOR | - | `<FichaResumoResponse>` | FichaController.java:200 | `getFichaResumo<FichaResumo> fichas-api.service.ts:113` |
| POST | `/api/v1/fichas/{id}/preview` | - | MESTRE/JOGADOR | FichaPreviewRequest | `<FichaPreviewResponse>` | FichaController.java:210 | `previewFicha<unknown> fichas-api.service.ts:154` |
| GET | `/api/v1/fichas/{id}/vantagens` | - | MESTRE/JOGADOR | - | `<List<FichaVantagemResponse>>` | FichaController.java:223 | `listVantagens<FichaVantagemResponse[]> fichas-api.service.ts:162` |
| POST | `/api/v1/fichas/{id}/vantagens` | - | MESTRE/JOGADOR | ComprarVantagemRequest | `<FichaVantagemResponse>` | FichaController.java:232 | `comprarVantagem<FichaVantagemResponse> fichas-api.service.ts:170` |
| PUT | `/api/v1/fichas/{id}/vantagens/{vid}` | - | MESTRE/JOGADOR | - | `<FichaVantagemResponse>` | FichaController.java:243 | `aumentarNivelVantagem<FichaVantagemResponse> fichas-api.service.ts:178` |
| POST | `/api/v1/fichas/{id}/vantagens/insolitus/{vantagemConfigId}` | - | MESTRE | - | `<FichaVantagemResponse>` | FichaController.java:256 | `concederInsolitus<FichaVantagemResponse> fichas-api.service.ts:195` |
| DELETE | `/api/v1/fichas/{id}/vantagens/{vid}` | - | MESTRE | - | `<Void>` | FichaController.java:268 | `revogarVantagem<void> fichas-api.service.ts:206` |
| GET | `/api/v1/fichas/{id}/atributos` | - | MESTRE/JOGADOR | - | `<List<FichaAtributoResponse>>` | FichaController.java:281 | `getAtributos<FichaAtributoResponse[]> fichas-api.service.ts:218` |
| PUT | `/api/v1/fichas/{id}/atributos` | - | MESTRE/JOGADOR | List<AtualizarAtributoRequest> | `<List<FichaAtributoResponse>>` | FichaController.java:291 | `atualizarAtributos<FichaAtributoResponse[]> fichas-api.service.ts:228` |
| GET | `/api/v1/fichas/{id}/aptidoes` | - | MESTRE/JOGADOR | - | `<List<FichaAptidaoResponse>>` | FichaController.java:305 | `getAptidoes<FichaAptidaoResponse[]> fichas-api.service.ts:238` |
| PUT | `/api/v1/fichas/{id}/aptidoes` | - | MESTRE/JOGADOR | List<AtualizarAptidaoRequest> | `<List<FichaAptidaoResponse>>` | FichaController.java:315 | `atualizarAptidoes<FichaAptidaoResponse[]> fichas-api.service.ts:247` |
| PUT | `/api/v1/fichas/{id}/vida` | - | MESTRE/JOGADOR | AtualizarVidaRequest | `<FichaResumoResponse>` | FichaController.java:329 | `atualizarVida<FichaResumo> fichas-api.service.ts:257` |
| GET | `/api/v1/fichas/{id}/estado-combate` | - | MESTRE/JOGADOR | - | `<FichaEstadoCombateResponse>` | FichaController.java:341 | `getEstadoCombate<FichaEstadoCombate> fichas-api.service.ts:298` |
| PUT | `/api/v1/fichas/{id}/prospeccao` | - | MESTRE/JOGADOR | AtualizarProspeccaoRequest | `<FichaResumoResponse>` | FichaController.java:352 | `atualizarProspeccao<FichaResumo> fichas-api.service.ts:265` |
| POST | `/api/v1/fichas/{id}/prospeccao/conceder` | - | MESTRE | ConcederProspeccaoRequest | `<FichaResumoResponse>` | FichaController.java:366 | `conceder<FichaResumo> prospeccao.api.service.ts:34` |
| POST | `/api/v1/fichas/{id}/prospeccao/usar` | - | MESTRE/JOGADOR | UsarProspeccaoRequest | `ProspeccaoUsoResponse` | FichaController.java:377 | `usar<ProspeccaoUsoResponse> prospeccao.api.service.ts:45` |
| PATCH | `/api/v1/fichas/{id}/prospeccao/usos/{usoId}/confirmar` | - | MESTRE | - | `<ProspeccaoUsoResponse>` | FichaController.java:388 | `confirmar<ProspeccaoUsoResponse> prospeccao.api.service.ts:56` |
| PATCH | `/api/v1/fichas/{id}/prospeccao/usos/{usoId}/reverter` | - | MESTRE | - | `<ProspeccaoUsoResponse>` | FichaController.java:399 | `reverter<ProspeccaoUsoResponse> prospeccao.api.service.ts:67` |
| GET | `/api/v1/fichas/{id}/prospeccao/usos` | - | MESTRE/JOGADOR | - | `<List<ProspeccaoUsoResponse>>` | FichaController.java:410 | `listarUsos<ProspeccaoUsoResponse[]> prospeccao.api.service.ts:78` |
| GET | `/api/v1/jogos/{jogoId}/prospeccao/pendentes` | - | MESTRE | - | `<List<ProspeccaoUsoResponse>>` | FichaController.java:419 | `listarPendentesJogo<ProspeccaoUsoResponse[]> prospeccao.api.service.ts:88` |
| PUT | `/api/v1/fichas/{id}/completar` | - | MESTRE/JOGADOR | - | `<FichaResponse>` | FichaController.java:431 | `completar<Ficha> fichas-api.service.ts:146` |
| PUT | `/api/v1/fichas/{id}/status` | - | MESTRE | AtualizarStatusFichaRequest | `<FichaResponse>` | FichaController.java:441 | **sem chamada** |
| PUT | `/api/v1/fichas/{id}/xp` | - | MESTRE | ConcederXpRequest | `<FichaResumoResponse>` | FichaController.java:457 | `concederXp<Ficha> fichas-api.service.ts:187` |
| GET | `/api/v1/fichas/{id}/visibilidade` | - | MESTRE | - | `<FichaVisibilidadeResponse>` | FichaController.java:471 | `listarVisibilidade<FichaVisibilidadeResponse> ficha-visibilidade.api.service.ts:30` |
| POST | `/api/v1/fichas/{id}/visibilidade` | - | MESTRE | AtualizarVisibilidadeRequest | `<FichaVisibilidadeResponse>` | FichaController.java:479 | `atualizarVisibilidade<FichaVisibilidadeResponse> ficha-visibilidade.api.service.ts:38` |
| DELETE | `/api/v1/fichas/{id}/visibilidade/{jogadorId}` | - | MESTRE | - | `<Void>` | FichaController.java:490 | `revogarAcesso<void> ficha-visibilidade.api.service.ts:46` |
| PATCH | `/api/v1/fichas/{id}/visibilidade/global` | - | MESTRE | AtualizarVisibilidadeGlobalRequest | `<FichaResponse>` | FichaController.java:500 | `atualizarGlobal<Ficha> ficha-visibilidade.api.service.ts:54` |
| POST | `/api/v1/fichas/{id}/resetar-estado` | - | MESTRE | - | `<FichaResumoResponse>` | FichaController.java:513 | `resetarEstado<FichaResumo> fichas-api.service.ts:308` |
| GET | `/api/v1/fichas/{fichaId}/imagens` | - | MESTRE/JOGADOR | - | `<List<FichaImagemResponse>>` | FichaImagemController.java:51 | `getImagens<FichaImagem[]> fichas-api.service.ts:414` |
| POST | `/api/v1/fichas/{fichaId}/imagens` | arquivo, tipoImagem, ?titulo | MESTRE/JOGADOR | - | `<FichaImagemResponse>` | FichaImagemController.java:64 | `adicionarImagem<FichaImagem> fichas-api.service.ts:430` |
| PUT | `/api/v1/fichas/{fichaId}/imagens/{id}` | - | MESTRE/JOGADOR | - | `<FichaImagemResponse>` | FichaImagemController.java:84 | `atualizarImagem<FichaImagem> fichas-api.service.ts:439` |
| DELETE | `/api/v1/fichas/{fichaId}/imagens/{id}` | - | MESTRE/JOGADOR | - | `<Void>` | FichaImagemController.java:100 | `deletarImagem<void> fichas-api.service.ts:450` |
| GET | `/api/v1/fichas/{fichaId}/itens` | - | MESTRE/JOGADOR | - | `<FichaInventarioResponse>` | FichaItemController.java:43 | `listarInventario<FichaInventarioResponse> ficha-item.service.ts:29` |
| POST | `/api/v1/fichas/{fichaId}/itens` | - | MESTRE/JOGADOR | FichaItemAdicionarRequest | `<FichaItemResponse>` | FichaItemController.java:70 | `adicionar<FichaItemResponse> ficha-item.service.ts:40` |
| POST | `/api/v1/fichas/{fichaId}/itens/customizado` | - | MESTRE | FichaItemCustomizadoRequest | `<FichaItemResponse>` | FichaItemController.java:83 | `adicionarCustomizado<FichaItemResponse> ficha-item.service.ts:51` |
| PATCH | `/api/v1/fichas/{fichaId}/itens/{itemId}/equipar` | - | MESTRE/JOGADOR | - | `<FichaItemResponse>` | FichaItemController.java:96 | `equipar<FichaItemResponse> ficha-item.service.ts:62` |
| PATCH | `/api/v1/fichas/{fichaId}/itens/{itemId}/desequipar` | - | MESTRE/JOGADOR | - | `<FichaItemResponse>` | FichaItemController.java:108 | `desequipar<FichaItemResponse> ficha-item.service.ts:73` |
| POST | `/api/v1/fichas/{fichaId}/itens/{itemId}/durabilidade` | - | MESTRE | FichaItemDuracaoRequest | `<FichaItemResponse>` | FichaItemController.java:120 | `alterarDurabilidade<FichaItemResponse> ficha-item.service.ts:88` |
| DELETE | `/api/v1/fichas/{fichaId}/itens/{itemId}` | - | MESTRE/JOGADOR | - | `<Void>` | FichaItemController.java:133 | `remover<void> ficha-item.service.ts:99` |
| GET | `/api/v1/jogos` | - | MESTRE/JOGADOR | - | `<List<JogoResumoResponse>>` | JogoController.java:45 | `listJogos<JogoResumo[]> jogos-api.service.ts:56` |
| GET | `/api/v1/jogos/meus` | - | MESTRE/JOGADOR | - | `<List<MeuJogoResponse>>` | JogoController.java:54 | `listMeusJogos<MeuJogo[]> jogos-api.service.ts:64` |
| GET | `/api/v1/jogos/{id}` | - | MESTRE/JOGADOR | - | `<JogoResponse>` | JogoController.java:62 | `getJogo<Jogo> jogos-api.service.ts:80` |
| GET | `/api/v1/jogos/ativo` | - | MESTRE/JOGADOR | - | `<JogoResponse>` | JogoController.java:71 | `getJogoAtivo<Jogo> jogos-api.service.ts:72` |
| POST | `/api/v1/jogos` | - | MESTRE | CriarJogoRequest | `<JogoResponse>` | JogoController.java:80 | `createJogo<Jogo> jogos-api.service.ts:88` |
| PUT | `/api/v1/jogos/{id}` | - | MESTRE | EditarJogoRequest | `<JogoResponse>` | JogoController.java:89 | `updateJogo<Jogo> jogos-api.service.ts:96` |
| DELETE | `/api/v1/jogos/{id}` | - | MESTRE | - | `<Void>` | JogoController.java:98 | `deleteJogo<void> jogos-api.service.ts:104` |
| POST | `/api/v1/jogos/{id}/ativar` | - | MESTRE | - | `<JogoResponse>` | JogoController.java:106 | `ativarJogo<Jogo> jogos-api.service.ts:112` |
| POST | `/api/v1/jogos/{id}/duplicar` | - | MESTRE | DuplicarJogoRequest | `<DuplicarJogoResponse>` | JogoController.java:115 | `duplicarJogo<DuplicarJogoResponse> jogos-api.service.ts:120` |
| GET | `/api/v1/jogos/{id}/config/export` | - | MESTRE | - | `<ConfigExportResponse>` | JogoController.java:126 | `exportarConfig<unknown> jogos-api.service.ts:128` |
| POST | `/api/v1/jogos/{id}/config/import` | - | MESTRE | ConfigImportRequest | `<Void>` | JogoController.java:133 | `importarConfig<void> jogos-api.service.ts:136` |
| GET | `/api/v1/jogos/{jogoId}/participantes` | ?status | MESTRE/JOGADOR | - | `<List<ParticipanteResponse>>` | JogoParticipanteController.java:37 | `listParticipantes<Participante[]> jogos-api.service.ts:156` |
| GET | `/api/v1/jogos/{jogoId}/participantes/meu-status` | - | MESTRE/JOGADOR | - | `<ParticipanteResponse>` | JogoParticipanteController.java:56 | `meuStatusParticipacao<Participante> jogos-api.service.ts:165` |
| POST | `/api/v1/jogos/{jogoId}/participantes/solicitar` | - | MESTRE/JOGADOR | - | `<ParticipanteResponse>` | JogoParticipanteController.java:74 | `solicitarParticipacao<Participante> jogos-api.service.ts:180` |
| PUT | `/api/v1/jogos/{jogoId}/participantes/{participanteId}/aprovar` | - | MESTRE | - | `<ParticipanteResponse>` | JogoParticipanteController.java:94 | `aprovarParticipante<Participante> jogos-api.service.ts:188` |
| PUT | `/api/v1/jogos/{jogoId}/participantes/{participanteId}/rejeitar` | - | MESTRE | - | `<ParticipanteResponse>` | JogoParticipanteController.java:110 | `rejeitarParticipante<Participante> jogos-api.service.ts:199` |
| PUT | `/api/v1/jogos/{jogoId}/participantes/{participanteId}/banir` | - | MESTRE | - | `<ParticipanteResponse>` | JogoParticipanteController.java:126 | `banirParticipante<Participante> jogos-api.service.ts:210` |
| PUT | `/api/v1/jogos/{jogoId}/participantes/{participanteId}/desbanir` | - | MESTRE | - | `<ParticipanteResponse>` | JogoParticipanteController.java:145 | `desbanirParticipante<Participante> jogos-api.service.ts:221` |
| DELETE | `/api/v1/jogos/{jogoId}/participantes/{participanteId}` | - | MESTRE | - | `<Void>` | JogoParticipanteController.java:164 | `removerParticipante<void> jogos-api.service.ts:232` |
| DELETE | `/api/v1/jogos/{jogoId}/participantes/minha-solicitacao` | - | MESTRE/JOGADOR | - | `<Void>` | JogoParticipanteController.java:184 | `cancelarSolicitacao<void> jogos-api.service.ts:242` |
| POST | `/api/v1/jogos/{jogoId}/participantes/entrar-como-jogador` | - | @authz.isMestreNoJogo(#jogoId) | - | `<ParticipanteResponse>` | JogoParticipanteController.java:202 | **sem chamada** |
| DELETE | `/api/v1/jogos/{jogoId}/participantes/sair-como-jogador` | - | @authz.isMestreNoJogo(#jogoId) | - | `<Void>` | JogoParticipanteController.java:221 | **sem chamada** |
| GET | `/api/v1/admin/usuarios` | ?page, ?size, ?search, ?tipo | ADMIN | - | `<Page<UsuarioAdminResponse>>` | UsuarioAdminController.java:35 | `listar<PageResponse<UsuarioAdmin>> admin-api.service.ts:68` |
| PUT | `/api/v1/admin/usuarios/{id}/tipo-usuario` | - | ADMIN | AlterarTipoUsuarioRequest | `<UsuarioAdminResponse>` | UsuarioAdminController.java:51 | `alterarTipoUsuario<UsuarioAdmin> admin-api.service.ts:84` |
| PUT | `/api/v1/admin/usuarios/{id}/status` | - | ADMIN | AlterarStatusUsuarioRequest | `<UsuarioAdminResponse>` | UsuarioAdminController.java:63 | `alterarStatus<UsuarioAdmin> admin-api.service.ts:93` |
| GET | `/api/v1/usuarios/me` | - | isAuthenticated() | - | `<UsuarioResponse>` | UsuarioController.java:33 | `loadUserProfile<UsuarioDetalhado> profile.component.ts:161`; `getUserInfo<UserInfo> auth.service.ts:64` |
| PUT | `/api/v1/usuarios/me` | - | isAuthenticated() | AtualizarUsuarioRequest | `<UsuarioResponse>` | UsuarioController.java:42 | `salvarNome<UsuarioDetalhado> profile.component.ts:185` |
| PUT | `/api/v1/configuracoes/aptidoes/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | AptidaoController.java:55 | `reordenarAptidoes<void> config-api.service.ts:126` |
| GET | `/api/v1/configuracoes/aptidoes` | jogoId, ?tipoAptidaoId, ?nome | MESTRE/JOGADOR | - | `<List<AptidaoResponse>>` | AptidaoController.java:65 | `listAptidoes<AptidaoConfig[]> config-api.service.ts:106` |
| GET | `/api/v1/configuracoes/aptidoes/{id}` | - | MESTRE/JOGADOR | - | `<AptidaoResponse>` | AptidaoController.java:99 | `getAptidao<AptidaoConfig> config-api.service.ts:110` |
| POST | `/api/v1/configuracoes/aptidoes` | - | MESTRE | CreateAptidaoRequest | `<AptidaoResponse>` | AptidaoController.java:116 | `createAptidao<AptidaoConfig> config-api.service.ts:114` |
| PUT | `/api/v1/configuracoes/aptidoes/{id}` | - | MESTRE | UpdateAptidaoRequest | `<AptidaoResponse>` | AptidaoController.java:154 | `updateAptidao<AptidaoConfig> config-api.service.ts:118` |
| DELETE | `/api/v1/configuracoes/aptidoes/{id}` | - | MESTRE | - | `<Void>` | AptidaoController.java:195 | `deleteAptidao<void> config-api.service.ts:122` |
| PUT | `/api/v1/configuracoes/atributos/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | AtributoController.java:57 | `reordenarAtributos<void> config-api.service.ts:95` |
| GET | `/api/v1/configuracoes/atributos` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<AtributoResponse>>` | AtributoController.java:67 | `listAtributos<AtributoConfig[]> config-api.service.ts:75` |
| GET | `/api/v1/configuracoes/atributos/{id}` | - | MESTRE/JOGADOR | - | `<AtributoResponse>` | AtributoController.java:105 | `getAtributo<AtributoConfig> config-api.service.ts:79` |
| POST | `/api/v1/configuracoes/atributos` | - | MESTRE | CreateAtributoRequest | `<AtributoResponse>` | AtributoController.java:139 | `createAtributo<AtributoConfig> config-api.service.ts:83` |
| PUT | `/api/v1/configuracoes/atributos/{id}` | - | MESTRE | UpdateAtributoRequest | `<AtributoResponse>` | AtributoController.java:200 | `updateAtributo<AtributoConfig> config-api.service.ts:87` |
| DELETE | `/api/v1/configuracoes/atributos/{id}` | - | MESTRE | - | `<Void>` | AtributoController.java:264 | `deleteAtributo<void> config-api.service.ts:91` |
| PUT | `/api/v1/configuracoes/bonus/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | BonusController.java:52 | `reordenarBonus<void> config-api.service.ts:639` |
| GET | `/api/v1/configuracoes/bonus` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<BonusResponse>>` | BonusController.java:62 | `listBonus<BonusConfig[]> config-api.service.ts:612` |
| GET | `/api/v1/configuracoes/bonus/{id}` | - | MESTRE/JOGADOR | - | `<BonusResponse>` | BonusController.java:82 | `getBonus<BonusConfig> config-api.service.ts:616` |
| POST | `/api/v1/configuracoes/bonus` | - | MESTRE | CreateBonusRequest | `<BonusResponse>` | BonusController.java:94 | `createBonus<BonusConfig> config-api.service.ts:623` |
| PUT | `/api/v1/configuracoes/bonus/{id}` | - | MESTRE | UpdateBonusRequest | `<BonusResponse>` | BonusController.java:111 | `updateBonus<BonusConfig> config-api.service.ts:631` |
| DELETE | `/api/v1/configuracoes/bonus/{id}` | - | MESTRE | - | `<Void>` | BonusController.java:125 | `deleteBonus<void> config-api.service.ts:635` |
| GET | `/api/jogos/{jogoId}/config/categorias-vantagem` | - | MESTRE/JOGADOR | - | `<List<CategoriaVantagemResponse>>` | CategoriaVantagemController.java:35 | `listCategoriasVantagem<CategoriaVantagem[]> config-api.service.ts:323` |
| GET | `/api/jogos/{jogoId}/config/categorias-vantagem/{id}` | - | MESTRE/JOGADOR | - | `<CategoriaVantagemResponse>` | CategoriaVantagemController.java:42 | `getCategoriaVantagem<CategoriaVantagem> config-api.service.ts:327` |
| POST | `/api/jogos/{jogoId}/config/categorias-vantagem` | - | MESTRE | CreateCategoriaVantagemRequest | `<CategoriaVantagemResponse>` | CategoriaVantagemController.java:49 | `createCategoriaVantagem<CategoriaVantagem> config-api.service.ts:331` |
| PUT | `/api/jogos/{jogoId}/config/categorias-vantagem/{id}` | - | MESTRE | UpdateCategoriaVantagemRequest | `<CategoriaVantagemResponse>` | CategoriaVantagemController.java:60 | `updateCategoriaVantagem<CategoriaVantagem> config-api.service.ts:335` |
| DELETE | `/api/jogos/{jogoId}/config/categorias-vantagem/{id}` | - | MESTRE | - | `<Void>` | CategoriaVantagemController.java:72 | `deleteCategoriaVantagem<void> config-api.service.ts:339` |
| GET | `/api/v1/configuracoes/classes` | jogoId | MESTRE/JOGADOR | - | `<List<ClasseResponse>>` | ClasseController.java:64 | `listClasses<ClassePersonagem[]> config-api.service.ts:196` |
| GET | `/api/v1/configuracoes/classes/{id}` | - | MESTRE/JOGADOR | - | `<ClasseResponse>` | ClasseController.java:89 | `getClasse<ClassePersonagem> config-api.service.ts:200` |
| POST | `/api/v1/configuracoes/classes` | - | MESTRE | CreateClasseRequest | `<ClasseResponse>` | ClasseController.java:106 | `createClasse<ClassePersonagem> config-api.service.ts:204` |
| PUT | `/api/v1/configuracoes/classes/{id}` | - | MESTRE | UpdateClasseRequest | `<ClasseResponse>` | ClasseController.java:141 | `updateClasse<ClassePersonagem> config-api.service.ts:208` |
| DELETE | `/api/v1/configuracoes/classes/{id}` | - | MESTRE | - | `<Void>` | ClasseController.java:175 | `deleteClasse<void> config-api.service.ts:212` |
| GET | `/api/v1/configuracoes/classes/{id}/pontos-config` | - | MESTRE/JOGADOR | - | `<List<ClassePontosConfigResponse>>` | ClasseController.java:200 | `listClassePontosConfig<ClassePontosConfig[]> config-api.service.ts:246` |
| POST | `/api/v1/configuracoes/classes/{id}/pontos-config` | - | MESTRE | ClassePontosConfigRequest | `<ClassePontosConfigResponse>` | ClasseController.java:208 | `addClassePontosConfig<ClassePontosConfig> config-api.service.ts:250` |
| PUT | `/api/v1/configuracoes/classes/{id}/pontos-config/{pontosConfigId}` | - | MESTRE | ClassePontosConfigRequest | `<ClassePontosConfigResponse>` | ClasseController.java:220 | `updateClassePontosConfig<ClassePontosConfig> config-api.service.ts:254` |
| DELETE | `/api/v1/configuracoes/classes/{id}/pontos-config/{pontosConfigId}` | - | MESTRE | - | `<Void>` | ClasseController.java:232 | `removeClassePontosConfig<void> config-api.service.ts:258` |
| GET | `/api/v1/configuracoes/classes/{id}/vantagens-predefinidas` | - | MESTRE/JOGADOR | - | `<List<ClasseVantagemPreDefinidaResponse>>` | ClasseController.java:244 | `listClasseVantagensPreDefinidas<ClasseVantagemPreDefinida[]> config-api.service.ts:263` |
| POST | `/api/v1/configuracoes/classes/{id}/vantagens-predefinidas` | - | MESTRE | ClasseVantagemPreDefinidaRequest | `<ClasseVantagemPreDefinidaResponse>` | ClasseController.java:253 | `addClasseVantagemPreDefinida<ClasseVantagemPreDefinida> config-api.service.ts:267` |
| DELETE | `/api/v1/configuracoes/classes/{id}/vantagens-predefinidas/{predefinidaId}` | - | MESTRE | - | `<Void>` | ClasseController.java:264 | `removeClasseVantagemPreDefinida<void> config-api.service.ts:271` |
| GET | `/api/v1/configuracoes/classes/{classeId}/equipamentos-iniciais` | - | MESTRE/JOGADOR | - | `<List<ClasseEquipamentoInicialResponse>>` | ClasseEquipamentoInicialController.java:37 | `listClasseEquipamentosIniciais<ClasseEquipamentoInicial[]> config-api.service.ts:797` |
| POST | `/api/v1/configuracoes/classes/{classeId}/equipamentos-iniciais` | - | MESTRE | ClasseEquipamentoInicialRequest | `<ClasseEquipamentoInicialResponse>` | ClasseEquipamentoInicialController.java:49 | `addClasseEquipamentoInicial<ClasseEquipamentoInicial> config-api.service.ts:801` |
| PUT | `/api/v1/configuracoes/classes/{classeId}/equipamentos-iniciais/{id}` | - | MESTRE | ClasseEquipamentoInicialUpdateRequest | `<ClasseEquipamentoInicialResponse>` | ClasseEquipamentoInicialController.java:62 | `updateClasseEquipamentoInicial<ClasseEquipamentoInicial> config-api.service.ts:805` |
| DELETE | `/api/v1/configuracoes/classes/{classeId}/equipamentos-iniciais/{id}` | - | MESTRE | - | `<Void>` | ClasseEquipamentoInicialController.java:76 | `removeClasseEquipamentoInicial<void> config-api.service.ts:809` |
| PUT | `/api/v1/configuracoes/dados-prospeccao/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | DadoProspeccaoController.java:38 | `reordenarDadosProspeccao<void> config-api.service.ts:477` |
| GET | `/api/v1/configuracoes/dados-prospeccao` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<DadoProspeccaoResponse>>` | DadoProspeccaoController.java:48 | `listDadosProspeccao<DadoProspeccaoConfig[]> config-api.service.ts:457` |
| GET | `/api/v1/configuracoes/dados-prospeccao/{id}` | - | MESTRE/JOGADOR | - | `<DadoProspeccaoResponse>` | DadoProspeccaoController.java:57 | `getDadoProspeccao<DadoProspeccaoConfig> config-api.service.ts:461` |
| POST | `/api/v1/configuracoes/dados-prospeccao` | - | MESTRE | CreateDadoProspeccaoRequest | `<DadoProspeccaoResponse>` | DadoProspeccaoController.java:64 | `createDadoProspeccao<DadoProspeccaoConfig> config-api.service.ts:465` |
| PUT | `/api/v1/configuracoes/dados-prospeccao/{id}` | - | MESTRE | UpdateDadoProspeccaoRequest | `<DadoProspeccaoResponse>` | DadoProspeccaoController.java:73 | `updateDadoProspeccao<DadoProspeccaoConfig> config-api.service.ts:469` |
| DELETE | `/api/v1/configuracoes/dados-prospeccao/{id}` | - | MESTRE | - | `<Void>` | DadoProspeccaoController.java:82 | `deleteDadoProspeccao<void> config-api.service.ts:473` |
| POST | `/api/jogos/{jogoId}/formulas/preview` | - | MESTRE | FormulaPreviewRequest | `<FormulaPreviewResponse>` | FormulaController.java:33 | **sem chamada** |
| GET | `/api/jogos/{jogoId}/formulas/variaveis` | - | MESTRE/JOGADOR | - | `<VariaveisDisponiveisResponse>` | FormulaController.java:45 | **sem chamada** |
| PUT | `/api/v1/configuracoes/generos/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | GeneroController.java:38 | `reordenarGeneros<void> config-api.service.ts:539` |
| GET | `/api/v1/configuracoes/generos` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<GeneroResponse>>` | GeneroController.java:48 | `listGeneros<GeneroConfig[]> config-api.service.ts:519` |
| GET | `/api/v1/configuracoes/generos/{id}` | - | MESTRE/JOGADOR | - | `<GeneroResponse>` | GeneroController.java:57 | `getGenero<GeneroConfig> config-api.service.ts:523` |
| POST | `/api/v1/configuracoes/generos` | - | MESTRE | CreateGeneroRequest | `<GeneroResponse>` | GeneroController.java:64 | `createGenero<GeneroConfig> config-api.service.ts:527` |
| PUT | `/api/v1/configuracoes/generos/{id}` | - | MESTRE | UpdateGeneroRequest | `<GeneroResponse>` | GeneroController.java:73 | `updateGenero<GeneroConfig> config-api.service.ts:531` |
| DELETE | `/api/v1/configuracoes/generos/{id}` | - | MESTRE | - | `<Void>` | GeneroController.java:82 | `deleteGenero<void> config-api.service.ts:535` |
| GET | `/api/jogos/{jogoId}/config/habilidades` | - | MESTRE/JOGADOR | - | `<List<HabilidadeConfigResponse>>` | HabilidadeConfigController.java:41 | `listHabilidades<HabilidadeConfig[]> config-api.service.ts:825` |
| GET | `/api/jogos/{jogoId}/config/habilidades/{id}` | - | MESTRE/JOGADOR | - | `<HabilidadeConfigResponse>` | HabilidadeConfigController.java:49 | `getHabilidade<HabilidadeConfig> config-api.service.ts:829` |
| POST | `/api/jogos/{jogoId}/config/habilidades` | - | MESTRE/JOGADOR | HabilidadeConfigRequest | `<HabilidadeConfigResponse>` | HabilidadeConfigController.java:59 | `createHabilidade<HabilidadeConfig> config-api.service.ts:833` |
| PUT | `/api/jogos/{jogoId}/config/habilidades/{id}` | - | MESTRE/JOGADOR | HabilidadeConfigUpdateRequest | `<HabilidadeConfigResponse>` | HabilidadeConfigController.java:73 | `updateHabilidade<HabilidadeConfig> config-api.service.ts:837` |
| DELETE | `/api/jogos/{jogoId}/config/habilidades/{id}` | - | MESTRE/JOGADOR | - | `<Void>` | HabilidadeConfigController.java:88 | `deleteHabilidade<void> config-api.service.ts:841` |
| PUT | `/api/v1/configuracoes/indoles/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | IndoleController.java:38 | `reordenarIndoles<void> config-api.service.ts:570` |
| GET | `/api/v1/configuracoes/indoles` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<IndoleResponse>>` | IndoleController.java:48 | `listIndoles<IndoleConfig[]> config-api.service.ts:550` |
| GET | `/api/v1/configuracoes/indoles/{id}` | - | MESTRE/JOGADOR | - | `<IndoleResponse>` | IndoleController.java:57 | `getIndole<IndoleConfig> config-api.service.ts:554` |
| POST | `/api/v1/configuracoes/indoles` | - | MESTRE | CreateIndoleRequest | `<IndoleResponse>` | IndoleController.java:64 | `createIndole<IndoleConfig> config-api.service.ts:558` |
| PUT | `/api/v1/configuracoes/indoles/{id}` | - | MESTRE | UpdateIndoleRequest | `<IndoleResponse>` | IndoleController.java:73 | `updateIndole<IndoleConfig> config-api.service.ts:562` |
| DELETE | `/api/v1/configuracoes/indoles/{id}` | - | MESTRE | - | `<Void>` | IndoleController.java:82 | `deleteIndole<void> config-api.service.ts:566` |
| GET | `/api/v1/configuracoes/itens` | jogoId, ?nomeQuery, ?raridadeId, ?categoriaItem, ?page,size,sort | MESTRE/JOGADOR | - | `<Page<ItemConfigResumoResponse>>` | ItemConfigController.java:59 | `listItens<PageResponse<ItemConfigResumo>> config-api.service.ts:742` |
| GET | `/api/v1/configuracoes/itens/{id}` | - | MESTRE/JOGADOR | - | `<ItemConfigResponse>` | ItemConfigController.java:74 | `getItem<ItemConfigResponse> config-api.service.ts:746` |
| POST | `/api/v1/configuracoes/itens` | - | MESTRE | ItemConfigRequest | `<ItemConfigResponse>` | ItemConfigController.java:83 | `createItem<ItemConfigResponse> config-api.service.ts:750` |
| PUT | `/api/v1/configuracoes/itens/{id}` | - | MESTRE | ItemConfigUpdateRequest | `<ItemConfigResponse>` | ItemConfigController.java:100 | `updateItem<ItemConfigResponse> config-api.service.ts:754` |
| DELETE | `/api/v1/configuracoes/itens/{id}` | - | MESTRE | - | `<Void>` | ItemConfigController.java:124 | `deleteItem<void> config-api.service.ts:758` |
| GET | `/api/v1/configuracoes/itens/{id}/efeitos` | - | MESTRE/JOGADOR | - | `<List<ItemEfeitoResponse>>` | ItemConfigController.java:135 | `listItemEfeitos<ItemEfeitoResponse[]> config-api.service.ts:764` |
| POST | `/api/v1/configuracoes/itens/{id}/efeitos` | - | MESTRE | ItemEfeitoRequest | `<ItemEfeitoResponse>` | ItemConfigController.java:144 | `addItemEfeito<ItemEfeitoResponse> config-api.service.ts:768` |
| PUT | `/api/v1/configuracoes/itens/{id}/efeitos/{efeitoId}` | - | MESTRE | ItemEfeitoRequest | `<ItemEfeitoResponse>` | ItemConfigController.java:155 | `updateItemEfeito<ItemEfeitoResponse> config-api.service.ts:772` |
| DELETE | `/api/v1/configuracoes/itens/{id}/efeitos/{efeitoId}` | - | MESTRE | - | `<Void>` | ItemConfigController.java:167 | `removeItemEfeito<void> config-api.service.ts:776` |
| GET | `/api/v1/configuracoes/itens/{id}/requisitos` | - | MESTRE/JOGADOR | - | `<List<ItemRequisitoResponse>>` | ItemConfigController.java:177 | `listItemRequisitos<ItemRequisitoResponse[]> config-api.service.ts:782` |
| POST | `/api/v1/configuracoes/itens/{id}/requisitos` | - | MESTRE | ItemRequisitoRequest | `<ItemRequisitoResponse>` | ItemConfigController.java:186 | `addItemRequisito<ItemRequisitoResponse> config-api.service.ts:786` |
| DELETE | `/api/v1/configuracoes/itens/{id}/requisitos/{reqId}` | - | MESTRE | - | `<Void>` | ItemConfigController.java:197 | `removeItemRequisito<void> config-api.service.ts:790` |
| PUT | `/api/v1/configuracoes/membros-corpo/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | MembroCorpoController.java:38 | `reordenarMembrosCorpo<void> config-api.service.ts:601` |
| GET | `/api/v1/configuracoes/membros-corpo` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<MembroCorpoResponse>>` | MembroCorpoController.java:48 | `listMembrosCorpo<MembroCorpoConfig[]> config-api.service.ts:581` |
| GET | `/api/v1/configuracoes/membros-corpo/{id}` | - | MESTRE/JOGADOR | - | `<MembroCorpoResponse>` | MembroCorpoController.java:57 | `getMembroCorpo<MembroCorpoConfig> config-api.service.ts:585` |
| POST | `/api/v1/configuracoes/membros-corpo` | - | MESTRE | CreateMembroCorpoRequest | `<MembroCorpoResponse>` | MembroCorpoController.java:64 | `createMembroCorpo<MembroCorpoConfig> config-api.service.ts:589` |
| PUT | `/api/v1/configuracoes/membros-corpo/{id}` | - | MESTRE | UpdateMembroCorpoRequest | `<MembroCorpoResponse>` | MembroCorpoController.java:73 | `updateMembroCorpo<MembroCorpoConfig> config-api.service.ts:593` |
| DELETE | `/api/v1/configuracoes/membros-corpo/{id}` | - | MESTRE | - | `<Void>` | MembroCorpoController.java:82 | `deleteMembroCorpo<void> config-api.service.ts:597` |
| GET | `/api/v1/configuracoes/niveis` | jogoId | MESTRE/JOGADOR | - | `<List<NivelResponse>>` | NivelController.java:38 | `listNiveis<NivelConfig[]> config-api.service.ts:162` |
| GET | `/api/v1/configuracoes/niveis/{id}` | - | MESTRE/JOGADOR | - | `<NivelResponse>` | NivelController.java:46 | `getNivel<NivelConfig> config-api.service.ts:166` |
| POST | `/api/v1/configuracoes/niveis` | - | MESTRE | CreateNivelRequest | `<NivelResponse>` | NivelController.java:53 | `createNivel<NivelConfig> config-api.service.ts:177` |
| PUT | `/api/v1/configuracoes/niveis/{id}` | - | MESTRE | UpdateNivelRequest | `<NivelResponse>` | NivelController.java:63 | `updateNivel<NivelConfig> config-api.service.ts:181` |
| DELETE | `/api/v1/configuracoes/niveis/{id}` | - | MESTRE | - | `<Void>` | NivelController.java:72 | `deleteNivel<void> config-api.service.ts:185` |
| GET | `/api/v1/configuracoes/npc-dificuldades` | jogoId, ?foco | MESTRE/JOGADOR | - | `<List<NpcDificuldadeConfigResponse>>` | NpcDificuldadeConfigController.java:55 | `listNpcDificuldades<NpcDificuldadeConfig[]> config-api.service.ts:817` |
| GET | `/api/v1/configuracoes/npc-dificuldades/{id}` | - | MESTRE/JOGADOR | - | `<NpcDificuldadeConfigResponse>` | NpcDificuldadeConfigController.java:91 | **sem chamada** |
| POST | `/api/v1/configuracoes/npc-dificuldades` | - | MESTRE | CreateNpcDificuldadeConfigRequest | `<NpcDificuldadeConfigResponse>` | NpcDificuldadeConfigController.java:115 | **sem chamada** |
| PUT | `/api/v1/configuracoes/npc-dificuldades/{id}` | - | MESTRE | UpdateNpcDificuldadeConfigRequest | `<NpcDificuldadeConfigResponse>` | NpcDificuldadeConfigController.java:169 | **sem chamada** |
| DELETE | `/api/v1/configuracoes/npc-dificuldades/{id}` | - | MESTRE | - | `<Void>` | NpcDificuldadeConfigController.java:221 | **sem chamada** |
| GET | `/api/jogos/{jogoId}/config/pontos-vantagem` | - | MESTRE/JOGADOR | - | `<List<PontosVantagemResponse>>` | PontosVantagemController.java:35 | `listPontosVantagem<PontosVantagemConfig[]> config-api.service.ts:347` |
| GET | `/api/jogos/{jogoId}/config/pontos-vantagem/{id}` | - | MESTRE/JOGADOR | - | `<PontosVantagemResponse>` | PontosVantagemController.java:42 | `getPontosVantagem<PontosVantagemConfig> config-api.service.ts:351` |
| POST | `/api/jogos/{jogoId}/config/pontos-vantagem` | - | MESTRE | CreatePontosVantagemRequest | `<PontosVantagemResponse>` | PontosVantagemController.java:49 | `createPontosVantagem<PontosVantagemConfig> config-api.service.ts:355` |
| PUT | `/api/jogos/{jogoId}/config/pontos-vantagem/{id}` | - | MESTRE | UpdatePontosVantagemRequest | `<PontosVantagemResponse>` | PontosVantagemController.java:60 | `updatePontosVantagem<PontosVantagemConfig> config-api.service.ts:359` |
| DELETE | `/api/jogos/{jogoId}/config/pontos-vantagem/{id}` | - | MESTRE | - | `<Void>` | PontosVantagemController.java:72 | `deletePontosVantagem<void> config-api.service.ts:363` |
| PUT | `/api/v1/configuracoes/presencas/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | PresencaController.java:38 | `reordenarPresencas<void> config-api.service.ts:508` |
| GET | `/api/v1/configuracoes/presencas` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<PresencaResponse>>` | PresencaController.java:48 | `listPresencas<PresencaConfig[]> config-api.service.ts:488` |
| GET | `/api/v1/configuracoes/presencas/{id}` | - | MESTRE/JOGADOR | - | `<PresencaResponse>` | PresencaController.java:57 | `getPresenca<PresencaConfig> config-api.service.ts:492` |
| POST | `/api/v1/configuracoes/presencas` | - | MESTRE | CreatePresencaRequest | `<PresencaResponse>` | PresencaController.java:64 | `createPresenca<PresencaConfig> config-api.service.ts:496` |
| PUT | `/api/v1/configuracoes/presencas/{id}` | - | MESTRE | UpdatePresencaRequest | `<PresencaResponse>` | PresencaController.java:73 | `updatePresenca<PresencaConfig> config-api.service.ts:500` |
| DELETE | `/api/v1/configuracoes/presencas/{id}` | - | MESTRE | - | `<Void>` | PresencaController.java:82 | `deletePresenca<void> config-api.service.ts:504` |
| GET | `/api/v1/configuracoes/racas` | jogoId | MESTRE/JOGADOR | - | `<List<RacaResponse>>` | RacaController.java:49 | `listRacas<Raca[]> config-api.service.ts:374` |
| GET | `/api/v1/configuracoes/racas/{id}` | - | MESTRE/JOGADOR | - | `<RacaResponse>` | RacaController.java:56 | `getRaca<Raca> config-api.service.ts:378` |
| POST | `/api/v1/configuracoes/racas` | - | MESTRE | CreateRacaRequest | `<RacaResponse>` | RacaController.java:63 | `createRaca<Raca> config-api.service.ts:382` |
| PUT | `/api/v1/configuracoes/racas/{id}` | - | MESTRE | UpdateRacaRequest | `<RacaResponse>` | RacaController.java:72 | `updateRaca<Raca> config-api.service.ts:386` |
| DELETE | `/api/v1/configuracoes/racas/{id}` | - | MESTRE | - | `<Void>` | RacaController.java:81 | `deleteRaca<void> config-api.service.ts:390` |
| GET | `/api/v1/configuracoes/racas/{id}/pontos-config` | - | MESTRE/JOGADOR | - | `<List<RacaPontosConfigResponse>>` | RacaController.java:91 | `listRacaPontosConfig<RacaPontosConfig[]> config-api.service.ts:424` |
| POST | `/api/v1/configuracoes/racas/{id}/pontos-config` | - | MESTRE | RacaPontosConfigRequest | `<RacaPontosConfigResponse>` | RacaController.java:99 | `createRacaPontosConfig<RacaPontosConfig> config-api.service.ts:428` |
| PUT | `/api/v1/configuracoes/racas/{id}/pontos-config/{pontosConfigId}` | - | MESTRE | RacaPontosConfigRequest | `<RacaPontosConfigResponse>` | RacaController.java:111 | `updateRacaPontosConfig<RacaPontosConfig> config-api.service.ts:432` |
| DELETE | `/api/v1/configuracoes/racas/{id}/pontos-config/{pontosConfigId}` | - | MESTRE | - | `<Void>` | RacaController.java:123 | `deleteRacaPontosConfig<void> config-api.service.ts:436` |
| GET | `/api/v1/configuracoes/racas/{id}/vantagens-predefinidas` | - | MESTRE/JOGADOR | - | `<List<RacaVantagemPreDefinidaResponse>>` | RacaController.java:135 | `listRacaVantagensPreDefinidas<RacaVantagemPreDefinida[]> config-api.service.ts:441` |
| POST | `/api/v1/configuracoes/racas/{id}/vantagens-predefinidas` | - | MESTRE | RacaVantagemPreDefinidaRequest | `<RacaVantagemPreDefinidaResponse>` | RacaController.java:144 | `createRacaVantagemPreDefinida<RacaVantagemPreDefinida> config-api.service.ts:445` |
| DELETE | `/api/v1/configuracoes/racas/{id}/vantagens-predefinidas/{predefinidaId}` | - | MESTRE | - | `<Void>` | RacaController.java:155 | `deleteRacaVantagemPreDefinida<void> config-api.service.ts:449` |
| GET | `/api/v1/configuracoes/raridades-item` | jogoId | MESTRE/JOGADOR | - | `<List<RaridadeItemConfigResponse>>` | RaridadeItemConfigController.java:40 | `listRaridadesItem<RaridadeItemConfig[]> config-api.service.ts:681` |
| GET | `/api/v1/configuracoes/raridades-item/{id}` | - | MESTRE/JOGADOR | - | `<RaridadeItemConfigResponse>` | RaridadeItemConfigController.java:49 | `getRaridadeItem<RaridadeItemConfig> config-api.service.ts:685` |
| POST | `/api/v1/configuracoes/raridades-item` | - | MESTRE | RaridadeItemConfigRequest | `<RaridadeItemConfigResponse>` | RaridadeItemConfigController.java:58 | `createRaridadeItem<RaridadeItemConfig> config-api.service.ts:689` |
| PUT | `/api/v1/configuracoes/raridades-item/{id}` | - | MESTRE | RaridadeItemConfigUpdateRequest | `<RaridadeItemConfigResponse>` | RaridadeItemConfigController.java:74 | `updateRaridadeItem<RaridadeItemConfig> config-api.service.ts:693` |
| DELETE | `/api/v1/configuracoes/raridades-item/{id}` | - | MESTRE | - | `<Void>` | RaridadeItemConfigController.java:91 | `deleteRaridadeItem<void> config-api.service.ts:697` |
| GET | `/api/jogos/{jogoId}/siglas` | - | MESTRE/JOGADOR | - | `<List<SiglaEmUsoResponse>>` | SiglaController.java:30 | **sem chamada** |
| PUT | `/api/v1/configuracoes/tipos-aptidao/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | TipoAptidaoController.java:38 | `reordenarTiposAptidao<void> config-api.service.ts:154` |
| GET | `/api/v1/configuracoes/tipos-aptidao` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<TipoAptidaoResponse>>` | TipoAptidaoController.java:48 | `listTiposAptidao<TipoAptidao[]> config-api.service.ts:134` |
| GET | `/api/v1/configuracoes/tipos-aptidao/{id}` | - | MESTRE/JOGADOR | - | `<TipoAptidaoResponse>` | TipoAptidaoController.java:57 | `getTipoAptidao<TipoAptidao> config-api.service.ts:138` |
| POST | `/api/v1/configuracoes/tipos-aptidao` | - | MESTRE | CreateTipoAptidaoRequest | `<TipoAptidaoResponse>` | TipoAptidaoController.java:64 | `createTipoAptidao<TipoAptidao> config-api.service.ts:142` |
| PUT | `/api/v1/configuracoes/tipos-aptidao/{id}` | - | MESTRE | UpdateTipoAptidaoRequest | `<TipoAptidaoResponse>` | TipoAptidaoController.java:73 | `updateTipoAptidao<TipoAptidao> config-api.service.ts:146` |
| DELETE | `/api/v1/configuracoes/tipos-aptidao/{id}` | - | MESTRE | - | `<Void>` | TipoAptidaoController.java:82 | `deleteTipoAptidao<void> config-api.service.ts:150` |
| GET | `/api/v1/configuracoes/tipos-item` | jogoId | MESTRE/JOGADOR | - | `<List<TipoItemConfigResponse>>` | TipoItemConfigController.java:40 | `listTiposItem<TipoItemConfig[]> config-api.service.ts:705` |
| GET | `/api/v1/configuracoes/tipos-item/{id}` | - | MESTRE/JOGADOR | - | `<TipoItemConfigResponse>` | TipoItemConfigController.java:49 | `getTipoItem<TipoItemConfig> config-api.service.ts:709` |
| POST | `/api/v1/configuracoes/tipos-item` | - | MESTRE | TipoItemConfigRequest | `<TipoItemConfigResponse>` | TipoItemConfigController.java:58 | `createTipoItem<TipoItemConfig> config-api.service.ts:713` |
| PUT | `/api/v1/configuracoes/tipos-item/{id}` | - | MESTRE | TipoItemConfigUpdateRequest | `<TipoItemConfigResponse>` | TipoItemConfigController.java:74 | `updateTipoItem<TipoItemConfig> config-api.service.ts:717` |
| DELETE | `/api/v1/configuracoes/tipos-item/{id}` | - | MESTRE | - | `<Void>` | TipoItemConfigController.java:91 | `deleteTipoItem<void> config-api.service.ts:721` |
| PUT | `/api/v1/configuracoes/vantagens/reordenar` | jogoId | MESTRE | ReordenarRequest | `<Void>` | VantagemController.java:43 | `reordenarVantagens<void> config-api.service.ts:302` |
| GET | `/api/v1/configuracoes/vantagens` | jogoId, ?nome | MESTRE/JOGADOR | - | `<List<VantagemResponse>>` | VantagemController.java:53 | `listVantagens<VantagemConfig[]> config-api.service.ts:282` |
| GET | `/api/v1/configuracoes/vantagens/{id}` | - | MESTRE/JOGADOR | - | `<VantagemResponse>` | VantagemController.java:62 | `getVantagem<VantagemConfig> config-api.service.ts:286` |
| POST | `/api/v1/configuracoes/vantagens` | - | MESTRE | CreateVantagemRequest | `<VantagemResponse>` | VantagemController.java:69 | `createVantagem<VantagemConfig> config-api.service.ts:290` |
| PUT | `/api/v1/configuracoes/vantagens/{id}` | - | MESTRE | UpdateVantagemRequest | `<VantagemResponse>` | VantagemController.java:81 | `updateVantagem<VantagemConfig> config-api.service.ts:294` |
| DELETE | `/api/v1/configuracoes/vantagens/{id}` | - | MESTRE | - | `<Void>` | VantagemController.java:93 | `deleteVantagem<void> config-api.service.ts:298` |
| GET | `/api/v1/configuracoes/vantagens/{id}/prerequisitos` | - | MESTRE/JOGADOR | - | `<List<VantagemPreRequisitoResponse>>` | VantagemController.java:103 | `listVantagemPreRequisitos<VantagemPreRequisito[]> config-api.service.ts:307` |
| POST | `/api/v1/configuracoes/vantagens/{id}/prerequisitos` | - | MESTRE | VantagemPreRequisitoRequest | `<VantagemPreRequisitoResponse>` | VantagemController.java:114 | `addVantagemPreRequisito<VantagemPreRequisito> config-api.service.ts:311` |
| DELETE | `/api/v1/configuracoes/vantagens/{id}/prerequisitos/{prId}` | - | MESTRE | - | `<Void>` | VantagemController.java:124 | `removeVantagemPreRequisito<void> config-api.service.ts:315` |
| GET | `/api/v1/jogos/{jogoId}/configuracoes/vantagens/{vantagemId}/efeitos` | - | MESTRE/JOGADOR | - | `<List<VantagemEfeitoResponse>>` | VantagemEfeitoController.java:36 | `listVantagemEfeitos<VantagemEfeito[]> config-api.service.ts:650` |
| POST | `/api/v1/jogos/{jogoId}/configuracoes/vantagens/{vantagemId}/efeitos` | - | MESTRE | CriarVantagemEfeitoRequest | `<VantagemEfeitoResponse>` | VantagemEfeitoController.java:49 | `criarVantagemEfeito<VantagemEfeito> config-api.service.ts:660` |
| DELETE | `/api/v1/jogos/{jogoId}/configuracoes/vantagens/{vantagemId}/efeitos/{efeitoId}` | - | MESTRE | - | `<Void>` | VantagemEfeitoController.java:61 | `deletarVantagemEfeito<void> config-api.service.ts:671` |
