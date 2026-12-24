# Achados do backend (BE)

> **Estado: EM ANDAMENTO.** Gravação parcial, feita antes de terminar a leitura. Os itens marcados **executado** foram reproduzidos por HTTP (MockMvc) numa cópia do projeto contra PostgreSQL 16 descartável; os demais vêm de leitura. A suíte do projeto não foi rodada.
> Prioridade do dono: fluxo, UI/UX e funcionalidade; maior risco é tudo ser configurável. Segurança saiu do escopo (lista curta no fim).

Caminhos relativos a `src/main/java/br/com/hydroom/rpg/fichacontrolador/`.
Coluna "confirmado por": **lido** = causa inteira vista no código; **lido, falta X** = há um elo que ainda preciso conferir.

## P0: tela ou fluxo não funciona

| ID | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por |
|---|---|---|---|---|---|
| BE-01 | `service/JogoParticipanteService.java:177-190`, `service/JogoService.java:197-198`, `repository/JogoParticipanteRepository.java:25-26,43-49` | Mestre que entrou como Jogador no próprio jogo recebe erro 500 em "meu status", cancelar solicitação e na consulta do papel | `findByJogoIdAndUsuarioId` e `findRoleByJogoIdAndUsuarioId` devolvem `Optional`, mas a unique passou a ser (jogo, usuário, role): há 2 linhas e o Spring lança `IncorrectResultSizeDataAccessException` | Trocar por `List` (ordenada, MESTRE primeiro). `meuStatus`: devolver a linha JOGADOR se existir, senão a MESTRE. `cancelarSolicitacao`: usar `findByJogoIdAndUsuarioIdAndRole(..., JOGADOR)`. `getMeuRole`: MESTRE tem precedência | **executado**: 500, "Query did not return a unique result: 2 results" |
| BE-02 | `filter/RefreshAuthoritiesFilter.java:51-80` com `controller/UsuarioAdminController.java:27` | Administrador abre a tela de usuários e recebe 403 | O login dá `ROLE_ADMIN`, mas o filtro recalcula o papel só por `usuario.getRole()`, que para admin é `MESTRE`, e troca todos os `ROLE_*`; o controller exige `hasRole('ADMIN')` | No filtro, papel esperado = `ADMIN` quando `tipoUsuario == ADMIN`, senão `usuario.getRole()` (mesma regra de `CustomOAuth2UserService.resolveRoleGlobal:110-119`) | **executado**: 403 com usuário ADMIN |
| BE-03 | `service/FichaService.java:1076-1096` com `service/FichaValidationService.java:38-54,81-98,193-204` e `config/defaults` (níveis) | Depois de distribuir pontos, salvar qualquer dado da ficha (nome, raça, XP) é recusado com "Pontos de atributo excedidos" | `atualizar` (`:317`) chama `validarERecalcular`, que compara TODOS os pontos distribuídos com os pontos de UM nível. O padrão dá 3 por nível, sem acumular. Com XP 0 o nível encontrado é o 0, que dá 0 pontos. Ainda ignora pontos de classe e raça | Usar um único cálculo de pontos disponíveis (soma dos níveis até `ficha.nivel`, mais classe e raça), o mesmo do resumo (BE-33), e usar `ficha.nivel` em vez de buscar por XP | **executado**: distribuir 3 pontos (nível 1) dá 200; renomear em seguida dá 422 "distribuídos 3, disponíveis 0". No nível 2: "distribuídos 6, disponíveis 3" |
| BE-04 | `service/configuracao/ClasseConfiguracaoService.java:112-175`, `RacaConfiguracaoService.java:109-172`; `controller/configuracao/ClasseController.java`, `RacaController.java` | Não há como configurar bônus de classe, bônus de aptidão de classe, bônus de atributo de raça e classes permitidas | Os métodos existem no service, mas nenhum controller os chama: não há endpoint | Expor GET, POST e DELETE para os quatro sub-recursos | **executado**: 500 em `/classes/{id}/bonus` e `/racas/{id}/classes-permitidas`. O front chama os quatro (`config-api.service.ts:221-241,399-419`) |
| BE-05 | `service/FichaService.java:317-392` (falha ao tocar a classe ou raça), origem em `AbstractConfiguracaoService.java:94-101` | Depois que o Mestre exclui uma classe ou raça em uso, a ficha abre com o campo vazio e NENHUMA edição salva mais: erro 500 | A exclusão é permitida (BE-10); a ficha guarda o id de um registro que o filtro de excluídos esconde, e o Hibernate falha ao carregá-lo | Bloquear a exclusão em uso com 409 (BE-10). Para fichas já afetadas: ao salvar, tratar classe ou raça inexistente como vazia | **executado**: 500, "No row with the given identifier exists for entity ClassePersonagem" e idem `Raca` |
| BE-06 | `repository/UsuarioRepository.java:25-30`, `service/UsuarioAdminService.java:28-30` | Tela de usuários do administrador falha sempre que não há busca (é o segundo bloqueio, depois do BE-02) | Query: `:search IS NULL OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :search, '%'))`. Com `null`, o PostgreSQL recebe `bytea` | Montar o padrão no service (`"%" + busca.toLowerCase() + "%"`, ou `"%"` sem busca) e usar `LOWER(u.nome) LIKE :padrao` | **executado**: "function lower(bytea) does not exist". No H2 passa |
| BE-07 | `controller/configuracao/ClasseController.java`, `RacaController.java`; `service/ReordenacaoService.java:69-77,135-143` | Reordenar classes ou raças dá erro 500 | Falta o endpoint `PUT /reordenar`; a chamada cai em `PUT /{id}` com id "reordenar". O service já tem os métodos | Criar os dois endpoints iguais ao de `AptidaoController.java:55-62` | **executado** (classes); raças: lido. O front chama em `config-api.service.ts:215-216,393-394` |
| BE-08 | `mapper/JogoMapper.java:38,49`, `controller/JogoController.java:45-68`, `service/JogoService.java:197` | "Jogos disponíveis" do jogador fica sem os jogos dele | `meuRole` é ignorado no mapper e ninguém chama `getMeuRole`: a API devolve sempre `null`, e a tela filtra `meuRole === 'JOGADOR'` (`jogos-disponiveis.component.ts:237`) | Preencher `meuRole` em `listar` e `buscarPorId` com o papel do usuário atual | **executado**: `"meuRole":null`. Efeito na tela: a confirmar no navegador |

## P1: funciona errado

### Configuração parcial, alterada ou excluída

| ID | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por |
|---|---|---|---|---|---|
| BE-10 | `service/configuracao/AbstractConfiguracaoService.java:94-101`; `ClasseConfiguracaoService.java:177-186`; `RacaConfiguracaoService.java:174-183`; `AtributoConfiguracaoService.java:126-135`; `AptidaoConfiguracaoService.java:94-103` | Mestre exclui classe, raça, atributo, bônus, vantagem, membro etc. em uso por fichas e nada avisa | `deletar` faz soft delete sem olhar uso em fichas. Só há checagem de pré-requisito de vantagem (e de item para raridade e tipo de item) | Contar uso em fichas antes de excluir e responder 409 com a quantidade. A regra "classe em uso devolve 409" já é registrada como decisão, mas não existe no código | lido (ausência da checagem). **Executado**: exclusão de classe, raça e VIG em uso devolve 204. Ver BE-05 |
| BE-11 | `AtributoConfiguracaoService.java:103-111,126-135`, `BonusConfiguracaoService.java:107-118` | Mestre renomeia a sigla ou exclui um atributo e bônus calculados passam a valer 0, sem aviso | A fórmula do bônus continua citando a sigla antiga; nada valida as fórmulas dependentes. No cálculo, o erro da fórmula é capturado e vira 0 | Ao mudar a sigla ou excluir, procurar a sigla nas `formulaBase` do jogo e responder 409 listando os bônus afetados | lido |
| BE-12 | `service/FichaCalculationService.java` (`buildVariaveisAtributos`), `BonusConfiguracaoService.java:107-118`, `FormulaPreviewService.java:97-107` | Fórmula de bônus com `nivel` ou `base` é aceita e aparece válida no preview, mas o bônus fica 0 na ficha | A validação permite `nivel` e `base`; o cálculo só fornece siglas de atributos | Colocar `nivel` no mapa de variáveis do cálculo. `base` não tem significado definido: ver D-01 | **executado**: aceita com 200; log "Unknown function or variable 'nivel'" |
| BE-13 | `service/FormulaEvaluatorService.java:143-149` x `44-68` | Fórmula com sigla em minúsculas (`for+agi`) é salva e o bônus vale 0 | A validação compara com `toUpperCase()`, a avaliação é sensível a maiúsculas | Validar com a mesma sensibilidade da avaliação, ou normalizar as siglas usadas antes de avaliar | lido |
| BE-14 | `service/FormulaEvaluatorService.java:184-192` | Sigla que contém `MIN`, `MAX`, `ABS`, `CEIL`... (ex.: `MAXV`) quebra a fórmula | `replace` simples troca o trecho dentro da sigla (`maxV`) | Trocar só quando for chamada de função: regex `\b(MIN\|MAX\|ABS\|SQRT\|CEIL\|FLOOR)(?=\s*\()` | lido |
| BE-15 | `service/FichaVantagemService.java:86,97,147` com `FormulaEvaluatorService.java:232-237` | Vantagem cuja fórmula usa `custo_base` custa 0 | `calcularCustoVantagem` sempre recebe `custoBase = 0` | Não há campo de custo base em `VantagemConfig`: ver D-02. Até decidir, não oferecer `custo_base` como variável | lido |
| BE-16 | todos os services de configuração, `VantagemEfeitoService.java:67-105`, `ItemEfeitoService.java:56-121` | Mestre altera fórmula, efeito ou bônus e as fichas continuam com o número antigo até alguém editar cada ficha | Nenhum service de configuração dispara recálculo | Recalcular as fichas do jogo após a mudança, ou expor a ação "recalcular fichas": ver D-03 | lido |
| BE-17 | `service/FichaService.java` (`atualizarAtributos`, `atualizarAptidoes`) e criação de sub-registros | Atributo, aptidão, bônus, membro ou dado criado depois não aparece nas fichas que já existem; atualizar dá 404 | Os sub-registros da ficha só são criados junto com a ficha | Completar os sub-registros faltantes ao recalcular ou abrir a ficha | **executado**: 404 "Atributo de ficha não encontrado" |
| BE-18 | unique constraints das entidades de config x `AbstractConfiguracaoService.java:94-101` | Mestre exclui um item de configuração e recria com o mesmo nome (ou sigla, ou nível): 409 sem explicação | A unique do banco não considera `deleted_at` e a checagem do service não enxerga o registro excluído | No `criar`, procurar o excluído de mesmo nome e restaurar, ou trocar a unique por índice parcial `WHERE deleted_at IS NULL` | **executado**: 409 "Este recurso já existe" |
| BE-19 | `service/FichaVisibilidadeService.java:71-97` | Mestre salva a lista de quem vê o NPC mantendo um jogador que já estava: 409 | Com `substituir`, a linha é excluída por soft delete e outra igual é inserida; a unique (ficha, jogador) barra | Calcular a diferença: excluir só quem saiu, inserir só quem entrou e restaurar linha excluída | lido |
| BE-20 | `service/FichaVantagemService.java:214-230` x `71-107,165-200` | Mestre revoga uma vantagem ou Insólitus e não consegue conceder de novo | Mesma causa: soft delete com unique (ficha, vantagem) | Restaurar a linha excluída, zerando nível e custo | **executado**: 409 |
| BE-21 | `service/JogoParticipanteService.java:205-240` | Mestre sai como Jogador e não consegue entrar de novo | Mesma causa: unique (jogo, usuário, role) com a linha excluída | Restaurar a linha JOGADOR excluída antes de inserir | **executado**: 409 |
| BE-22 | `service/configuracao/ClassePontosConfigService.java:70-80`, `ClasseVantagemPreDefinidaService.java:64-74`, `RacaPontosConfigService.java:70-80`, `RacaVantagemPreDefinidaService.java:64-74` | Remover e recadastrar pontos ou vantagem pré-definida do mesmo nível: 409 | Mesma causa | Usar `repository.delete`, como já fazem `ClasseBonus` e `RacaBonusAtributo`, ou restaurar | lido |
| BE-23 | `service/configuracao/VantagemConfiguracaoService.java:331-334` | Adicionar pré-requisito do tipo Vantagem dá 500 quando a cadeia já tem pré-requisito de raça, classe, nível, atributo ou aptidão | `p.getRequisito().getId()` com `requisito` nulo: NullPointerException | `.filter(p -> p.getRequisito() != null)` antes do `map` | **executado**: 500, NullPointerException em `getRequisito()` |
| BE-24 | `service/JogoDuplicacaoService.java:87-99,178-298` | Jogo duplicado vem "vazio por dentro": vantagens sem efeito, raças sem bônus, Insólitus viram vantagem comum | Não copia: categorias, pontos de vantagem, efeitos, pré-requisitos, `tipoVantagem`, bônus/pontos/vantagens de classe e raça, classes permitidas, raridades, tipos, itens, habilidades, dificuldades de NPC, `permitirRenascimento` | Copiar tudo com mapas id antigo → entidade nova, na ordem do `GameConfigInitializerService` | lido |
| BE-25 | `service/ConfigExportImportService.java` | Exportar e importar perde as mesmas configurações do BE-24; import com lista ausente dá 500 | Export e import cobrem só parte das entidades; listas nulas não são tratadas; o import não valida sigla nem fórmula | Mesma cobertura do BE-24; tratar lista nula como vazia; validar como no cadastro | lido: o DTO de export também não tem esses campos |

| BE-26 | todos os `atualizar` de `controller/configuracao/*Controller.java` (ex.: `AtributoController.java:250-256`, `BonusController.java:120-122`, `VantagemController.java:85-90`) com `AbstractConfiguracaoService.java:82-91` | Mestre edita a sigla ou o nome para um já usado e a validação não acusa: duas configurações do jogo ficam com a mesma sigla | O controller busca a entidade, altera essa instância e a passa ao service, que busca de novo e recebe a MESMA instância (sessão aberta na requisição). `existente` e `atualizado` são o mesmo objeto, então toda comparação "mudou?" dá falso | No service, comparar com o valor do banco sem depender do objeto antigo: sempre checar com `...AndIdNot(id)`; ou o controller montar um objeto novo em vez de alterar o gerenciado | **executado**: sigla de atributo trocada para `BBA`, já usada por um bônus, foi aceita com 200. Repetida entre atributos só é barrada pelo banco, com mensagem genérica |
| BE-27 | `service/FichaCalculationService.java:344-356`, `service/FichaItemService.java:107-110` | Mestre renomeia ou não cria `VIG`, `SAB` ou `FOR` e vida, essência ou capacidade de carga caem sem aviso | As três siglas estão fixas no código e a ausência vira 0 | Decisão do dono: ver D-08 | lido |

| BE-28 | `service/configuracao/NpcDificuldadeConfiguracaoService.java:107-109` | Editar os valores de uma dificuldade de NPC dá 409 | `clear()` + `addAll()`: o Hibernate insere antes de excluir e a unique (dificuldade, atributo) barra | Atualizar `valorBase` das linhas existentes por atributo; inserir só novas e remover só ausentes | **executado**: 409 |

### Cálculo da ficha

| ID | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por |
|---|---|---|---|---|---|
| BE-30 | `service/FichaVantagemService.java:51-61,71-230` | Compra, sobe nível, recebe ou perde vantagem e os números da ficha não mudam | O service não depende do `FichaCalculationService` e o controller (`FichaController.java:232-277`) também não recalcula | Recalcular e salvar a ficha após comprar, subir nível, conceder e revogar | **executado**: Saúde de Ferro (+5 de vida) comprada; vida total 8 antes e 8 depois |
| BE-31 | `service/FichaVantagemService.java:71-160` | Compra vantagem sem ter pontos | `comprar` e `aumentarNivel` calculam o custo, mas não comparam com o saldo | Validar o saldo do `FichaResumoService` antes de salvar, 422 com saldo e custo | lido |
| BE-32 | `service/FichaCalculationService.java:167,208` | Personagem com 0 de vida ou essência volta cheio após qualquer recálculo; ficha nova fica com vida atual 1 | `atual == 0` é tratado como "não inicializado" | Distinguir nulo de zero; inicializar com o total só na criação; limitar `atual` ao total quando este cair | **executado**: ficha nova 1/1, após distribuir 1/4; vida zerada volta a 8/8 no recálculo seguinte |
| BE-33 | `service/FichaResumoService.java:92-98,125-139` | Pontos de atributo e aptidão disponíveis não acumulam ao subir de nível | Usa só o `NivelConfig` do nível atual; pontos de vantagem, classe e raça somam todos os níveis até o atual | Somar `NivelConfig` com nível ≤ atual (GAP-06) | lido: `DefaultNiveisProvider` dá 3 pontos em cada nível de 1 a 35, ou seja, é por nível |
| BE-34 | `service/FichaService.java` (`atualizarAtributos`, `atualizarAptidoes`), `FichaResumoService.java:92-139` | Distribui mais pontos do que tem e o saldo aparece 0 | O saldo não é validado e `Math.max(0, ...)` esconde o excesso | Validar o saldo ao salvar | **executado**: 6 pontos aceitos com só 3 disponíveis no resumo |
| BE-35 | `service/FichaCalculationService.java:500-520` | Troca de classe e mantém o bônus de aptidão da classe antiga | `FichaAptidao.classe` nunca é zerado | Zerar `classe` das aptidões antes de aplicar o bônus da classe atual | lido |
| BE-36 | `service/FichaService.java:423-471` | Ficha duplicada sem itens, descrição, descrição física e `outros` das aptidões | `duplicar` não copia esses campos | Copiar os quatro | lido |
| BE-37 | `service/FichaItemService.java:281` | Reduzir durabilidade de item sem durabilidade quebra e desequipa o item | `duracaoAtual` nula é tratada como 0 | Responder 422 quando `duracaoAtual` for nula | lido |

| BE-38 | `config/defaults` (fórmula de ímpeto de Intuição), `service/FormulaEvaluatorService.java:49-59,89-99,110` | Ímpeto de Intuição é sempre 0 no jogo padrão; fórmulas com `min` ou `max` são recusadas no cadastro | A fórmula padrão é `min(total / 20, 3)`, mas o exp4j não tem `min` nem `max`, e o código os trata como conhecidos sem registrá-los | Registrar `min` e `max` (2 argumentos) com `.functions(...)` nos três `ExpressionBuilder` | **executado**: "Unknown function or variable 'min'" |

### Erros e telas

| ID | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por |
|---|---|---|---|---|---|
| BE-40 | `exception/GlobalExceptionHandler.java:218` | Erro de entrada simples aparece como "erro interno" 500 | Sem tratamento para JSON inválido, parâmetro de tipo errado ou ausente, rota inexistente, método não suportado e arquivo grande demais | Criar handlers: 400, 404, 405 e 413 | lido |
| BE-41 | `exception/GlobalExceptionHandler.java:38` | Validação de classe inteira vira 500 | cast `(FieldError) error` em `ObjectError` | Usar `instanceof FieldError` e, senão, `error.getObjectName()` | lido |
| BE-42 | `service/JogoService.java:178-181`, `controller/JogoController.java:71-77` | Mestre sem jogo ativo recebe 500 em `/jogos/ativo` | `IllegalStateException` cai no handler genérico | `ResourceNotFoundException` (404) e ajustar o `catch` de `AuthController.java:70-75` | **executado**: 500 |
| BE-45 | `dto/request/CriarJogoRequest.java:23-25`, `DuplicarJogoRequest.java:8-10` x `model/Jogo.java:34-35` | Criar jogo com nome de 1 ou 2 letras dá 500 | A entidade exige 3 a 200 caracteres; os DTOs não têm esse mínimo e `ConstraintViolationException` não é tratada | `@Size(min=3, max=200)` nos dois DTOs, como em `EditarJogoRequest` | **executado**: 500 em criar; duplicar: lido |
| BE-43 | `application.properties` e `application-dev.properties` (sem `spring.servlet.multipart.*`), `service/FichaImagemService.java` | Imagem acima de 1 MB falha com 500, embora o limite anunciado seja 10 MB | Vale o padrão de 1 MB do Spring | `spring.servlet.multipart.max-file-size=10MB` e `max-request-size=11MB` | lido: nenhum arquivo de `resources` define multipart |
| BE-44 | `service/FichaImagemService.java` | Sem Cloudinary configurado, enviar imagem dá 500 | Só `IOException` é capturada | Capturar também `RuntimeException` do cliente e responder erro de negócio claro | lido |

## P2: cosmético ou dívida

| ID | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por |
|---|---|---|---|---|---|
| BE-50 | `AptidaoConfiguracaoService.java:81`, `ClasseConfiguracaoService.java:97`, `DadoProspeccaoConfiguracaoService.java:66`, `GeneroConfiguracaoService.java:65`, `IndoleConfiguracaoService.java:65`, `PresencaConfiguracaoService.java:65`, `RacaConfiguracaoService.java:94`, `TipoAptidaoConfiguracaoService.java:64` | Corrigir só maiúsculas do nome ("guerreiro" → "Guerreiro") dá 409 | Compara com `equals`, mas a busca ignora maiúsculas e acha o próprio registro | `equalsIgnoreCase`, como em `AtributoConfiguracaoService.java:87` | lido |
| BE-51 | `MembroCorpoConfiguracaoService.java:23-60` | Nome de membro repetido dá mensagem genérica | Falta validação de nome no service | Validar como nas demais configurações | lido |
| BE-52 | `ItemConfigService.java:106-135`, `HabilidadeConfigService.java:68-79`, `NpcDificuldadeConfiguracaoService.java:81-92` | Não dá para apagar descrição, valor ou durabilidade de um item já salvo | Nulo é ignorado na atualização | Decidir a semântica do PUT com o front antes de mudar | lido |
| BE-53 | `RaridadeItemConfigService.java:81-86` | Editar raridade aceita cor inválida e mínimo maior que máximo | As regras do cadastro não rodam na edição | Extrair a validação e chamar nos dois | lido |

## A confirmar

- **C-03:** `FichaItemRepository.java:35-42` (`findEquipadosWithEfeitos`): dois itens equipados iguais podem somar o efeito em dobro.
- **C-05:** colunas `NOT NULL` sem default e colunas que passaram a aceitar nulo (`vantagem_pre_requisitos.vantagem_requisito_id`), além de CHECK de enums: `ddl-auto=update` não corrige banco existente. Falta cruzar com o histórico do git.

## Decisões pendentes

- **D-01:** o que significa `base` em fórmula de bônus?
- **D-02:** vantagem terá um campo "custo base"? Hoje `custo_base` é sempre 0.
- **D-03:** ao mudar a configuração, as fichas recalculam sozinhas ou por um botão do Mestre?
- **D-04:** ao excluir configuração em uso: bloquear (409) ou permitir e manter nas fichas antigas?
- **D-05:** `aumentarNivel` (`FichaVantagemService.java:142-148`) troca `custoPago` pelo custo do novo nível, sem somar os anteriores. A fórmula dá o custo total ou o do nível?
- **D-06:** jogador pode editar o próprio XP (`FichaService.java:329-338`) e a própria quantidade de dados de prospecção (`FichaVidaService.java:157-170`)? Decisões anteriores dizem que só o Mestre concede.
- **D-08:** quais atributos alimentam vida, essência e carga quando o Mestre não usa `VIG`, `SAB` e `FOR`? Antes foi aceito fixo no MVP; contraria a prioridade nova. Sugestão: escolher o papel no cadastro do atributo.
- **D-07:** Insólitus pode ser comprado pela rota comum? `FichaVantagemService.comprar:71-107` não olha o tipo.

## Falta ler

- `dto/request/configuracao`, `dto/response` (parte), `dto/defaults`
- `config/defaults` (só níveis e bônus vistos)
- `META-INF/native-image`

Já lidos por completo: `config` (exceto defaults), `filter`, `exception`, `repository`, entidades de `model`, `service`, `service/configuracao`, `controller` (todos), `mapper` (todos), `model/enums`, `dto/request` (raiz), `application.properties`, `application-dev.properties`.

## Pacotes

A escrever no fim da leitura.

## Fora do escopo (segurança, por decisão do dono)

- Usuário banido mantém a sessão aberta até expirar (`RefreshAuthoritiesFilter`).
- Jogador removido do jogo ainda acessa a própria ficha (checagens só por `jogadorId`).
- `FichaService.listarComFiltros:248-278` não confere participação no jogo.
- `FichaService.criar:119-122` aceita `jogadorId` que não participa do jogo.
- CSRF ignorado em `/api/**`; limite de requisições não cobre o login.
