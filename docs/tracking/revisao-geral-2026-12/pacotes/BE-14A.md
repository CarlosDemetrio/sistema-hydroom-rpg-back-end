# PACOTE BE-14A · Kit inicial no servidor (classe e raça, com escolha)

Ficha: [BE-14](BE-14.md). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-3 bloco 3, do BE-10 e do BE-12 integrados. Branch `fix/be-kit-inicial`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o rascunho recebe os itens fixos da classe e da raça, guarda a escolha de cada grupo e o que começa equipado, sem nunca duplicar.

**Não mudar:** endpoints de `/fichas/{id}/itens` e a Mochila; `FichaCalculationService`; fichas que não são RASCUNHO; peso e raridade; contrato dos endpoints de equipamento inicial da classe.

## Como é hoje
- `model/ClasseEquipamentoInicial`: `classe`, `itemConfig`, `obrigatorio`, `grupoEscolha` (Integer, opcional), `quantidade` (1 a 99). CRUD em `/configuracoes/classes/{classeId}/equipamentos-iniciais`. Nenhum `Ficha*Service` usa: nada é entregue. Não há kit padrão. Não há nada para raça.
- `FichaCalculationService` (passo 5, antes dos totais): só item `equipado`, com `itemConfig` e durabilidade diferente de 0, aplica efeitos (`BONUS_DERIVADO` → `FichaBonus.itens`, `BONUS_VIDA`/`ESSENCIA` → `itens`, `BONUS_ATRIBUTO`/`APTIDAO` → `outros`). `quantidade` não multiplica.

## Regras
- **Fixo:** linha com `obrigatorio=true`. **Grupo:** `obrigatorio=false` com `grupoEscolha`; o grupo é por origem (grupo 1 da classe e grupo 1 da raça são dois). Grupo com uma opção só conta como fixo. `obrigatorio=false` sem grupo (dado antigo) não entra no kit.
- Kit não gasta pontos e ignora `podeJogadorAdicionar` da raridade.
- Requisito não atendido bloqueia equipar, não receber. `CONSUMIVEL` nunca é equipado.
- Entrega só em RASCUNHO. Item do Mestre (`origemKit` nulo) nunca é tocado.
- NPC: escolha não é obrigatória; o Mestre pode pular o kit inteiro.

## Mudanças
1. **Modelo** (tudo coluna **anulável**: `not null` sem default quebra o `ddl-auto` em tabela povoada)
   - `model/enums/OrigemKit { CLASSE, RACA }`.
   - `FichaItem`: `@Enumerated(STRING) @Column(name="origem_kit", length=10) OrigemKit origemKit;` e `@Column(name="kit_equipamento_id") Long kitEquipamentoId;` (sem FK: id da linha do kit).
   - `Ficha`: `@Column(name="kit_pulado") private Boolean kitPulado;`
2. **Kit da raça**, espelho exato do da classe: `model/RacaEquipamentoInicial` (tabela `raca_equipamentos_iniciais`, `raca_id`), repository, service, mapper, controller em `/api/v1/configuracoes/racas/{racaId}/equipamentos-iniciais` (GET MESTRE/JOGADOR, escrita MESTRE), DTOs (`RacaEquipamentoInicialRequest`, `...UpdateRequest`, `...Response` com `racaId`, `racaNome` no lugar de classe).
3. **Validação nos dois services:** `obrigatorio=false` sem `grupoEscolha` (ou < 1) → 422 "Informe o grupo de escolha"; `obrigatorio=true` grava `grupoEscolha=null` (no criar e no atualizar, inclusive quando o update vira fixo).
4. **A raça acompanha a classe em:**
   - `UsoConfiguracaoService`, lista de `ItemConfig.class`: `raca("RacaEquipamentoInicial", "itemConfig")`.
   - `RegistrosExcluidos.FILHOS`, `Raca.class`: `"raca_equipamentos_iniciais.raca_id"`.
   - `ConfigExportImportService`: `RacaExport` ganha `List<EquipamentoInicialExport> equipamentosIniciais` no fim; exportar, importar (como em `importarSubRecursosDeClasse`) e `SUB_REGISTROS` da `Raca`. Arquivo antigo sem o campo continua importando.
   - `JogoDuplicacaoService.copiarEquipamentoInicial`: copiar também o das raças.
   - `FichaService.copiarSubRegistros` (bloco `// FichaItem`): copiar `origemKit` e `kitEquipamentoId`; `duplicar`: copiar `kitPulado`.
5. **`service/AvaliadorRequisitosItem`** (novo, o BE-16 reaproveita): `List<String> motivos(ItemConfig, Ficha)`; vazio = atende. Carrega atributos, bônus, aptidões e vantagens ativas uma vez por chamada em lote.
   - `item.nivelMinimo > ficha.nivel` ou `NIVEL` (`valorMinimo`, padrão 1): "Precisa do nível N".
   - `ATRIBUTO` (abreviação ou nome), `BONUS` (sigla ou nome), `APTIDAO` (nome): total ≥ `valorMinimo` (padrão 1): "Precisa de Força 15".
   - `VANTAGEM` (nome ou sigla): a ficha tem, com `nivelAtual` ≥ `valorMinimo` (padrão 1).
   - `CLASSE` / `RACA` (nome): vários do mesmo tipo são alternativas (basta um); tipos diferentes somam.
   - Comparar sem caixa e sem acento. Alvo que não existe no jogo: não atende, "Requisito não reconhecido: <alvo>. Fale com o Mestre."
6. **`service/KitInicialService`** (não depende de `FichaService`, para não criar ciclo)
   - `reconciliar(Ficha)`: só em RASCUNHO. Conjunto certo = fixos da classe e raça atuais + escolhas já feitas cujas linhas continuam no kit. `kitPulado` → conjunto vazio. Cria o que falta (`equipado=false`, `nome`, `quantidade` da linha, `duracaoAtual = duracaoPadrao`, `adicionadoPor = "Kit da classe X"` / `"Kit da raça Y"`), faz soft delete do que tem `origemKit` e saiu do conjunto (e das repetidas do mesmo par), acerta a quantidade. Chave de tudo: `(origemKit, kitEquipamentoId)`. Linha com item excluído é ignorada.
   - `aplicarEquipados(Ficha, Set<chave> desejados, Runnable recalcular)`: marca todos os itens do kit como não equipados, recalcula, avalia cada desejado sobre esse estado (assim a ordem não importa), equipa os aprovados, recalcula.
   - `pendencias(Ficha)`: grupos sem escolha.
7. **`FichaService`**
   - `criar`: `reconciliar` depois de `completarSubRegistros`, antes de `recalcular`.
   - `atualizar`: `reconciliar` antes de `validarERecalcular` (em RASCUNHO; troca de classe ou raça tira o antigo e dá o novo).
   - `completar`, antes de `validarCompletude`: `reconciliar`; `aplicarEquipados` com os que já estão equipados (tira o que deixou de atender); se `!npc` e não pulado e há pendência → `ValidationException` com uma entrada por grupo: `"kit.CLASSE.1": "Escolha um item do grupo 1 da classe Guerreiro"`. O `return` antecipado de ATIVA/COMPLETA continua antes.
8. **`controller/KitInicialController` + `service/KitInicialFichaService`** (usa `FichaService.recalcularFicha`)
   - `GET /api/v1/fichas/{id}/kit-inicial`: acesso de leitura igual ao de `FichaItemService.verificarAcessoLeitura`. Não grava.
   - `PUT /api/v1/fichas/{id}/kit-inicial`: escrita (dono ou Mestre; NPC só Mestre). Primeiro `fichaRepository.findByIdParaAlterar(id)` (trava do BE-10), antes de qualquer outra leitura.
   ```json
   {"pular": false,
    "escolhas":  [{"origem":"CLASSE","equipamentoId":7}],
    "equipados": [{"origem":"CLASSE","equipamentoId":7}]}
   ```
   É o estado inteiro (repetir não muda nada). `pular` nulo mantém; listas nulas mantêm o que está. Resposta = a do GET.
   - Erros: ficha fora de RASCUNHO 422; `pular=true` sem ser Mestre ou em ficha que não é NPC 403; escolha fora do kit atual ou duas no mesmo grupo 422; equipado que não está entregue 422. Equipado que não atende requisito **não** é erro: fica desequipado, com o motivo.
   - Resposta:
   ```json
   {"temKit":true, "editavel":true, "pulado":false, "podePular":false,
    "pendencias":[{"origem":"CLASSE","origemNome":"Guerreiro","grupo":1}],
    "fixos":[ITEM],
    "grupos":[{"origem":"CLASSE","origemNome":"Guerreiro","grupo":1,"escolhidoId":null,"opcoes":[ITEM]}]}
   ```
   `ITEM` = `origem, origemNome, equipamentoId, itemConfigId, fichaItemId (nulo se não entregue), nome, quantidade, descricao, propriedades, peso, categoria, raridadeNome, raridadeCor, efeitos (lista de texto: "+1 Defesa", "+5 de vida"), equipavel, podeEquipar, motivos, equipado`.
   `temKit` = há ao menos um fixo ou grupo para a classe e raça atuais (vale mesmo com `pulado`).
9. **Kits padrão** (jogo novo): novo `config/defaults/DefaultKitsProvider`; `GameConfigInitializerService.createItens` passa a devolver `Map<String, ItemConfig>` e um `createKits(classes, itens)` roda depois. Nome que não resolve: `log.warn` e segue. **Só classes**; raças nascem sem kit (o catálogo padrão não tem item racial). Só itens de nível mínimo 1. Usar os nomes como estiverem após o BE-12.
   Todos ganham `Kit de Aventureiro`, salvo Sacerdote e Ladrão.

   | Classe | Fixos | Grupo 1 | Grupo 2 |
   |---|---|---|---|
   | Guerreiro | Couro Batido | Espada Longa / Machado de Batalha / Martelo de Guerra | Escudo de Aco / Lanca |
   | Arqueiro | Arco Curto, Flecha Comum (20), Gibao de Couro | Adaga / Espada Curta | |
   | Monge | Pocao de Cura Menor ×2 | Cajado de Madeira / Lanca | |
   | Berserker | Gibao de Couro | Machado de Batalha / Machadinha ×2 | |
   | Assassino | Adaga ×2, Gibao de Couro | Espada Curta / Lanca | |
   | Fauno (Herdeiro) | Gibao de Couro | Lanca / Espada Curta | |
   | Mago | Cajado de Madeira, Tomo Arcano | Adaga / Lanterna Bullseye | |
   | Feiticeiro | Cajado de Madeira | Tomo Arcano / Adaga | |
   | Necromante | Tomo Arcano | Cajado de Madeira / Adaga | |
   | Sacerdote | Kit de Curandeiro, Gibao de Couro | Martelo de Guerra / Cajado de Madeira | |
   | Ladrão | Kit de Ladroa, Gibao de Couro | Adaga ×2 / Espada Curta | |
   | Negociante | Adaga, Lanterna Bullseye | Pocao de Cura / Lanca | |

## Testes a escrever primeiro
`service/KitInicialIntegrationTest`:
1. Criar ficha com classe e raça com fixos → itens entregues, desequipados, com origem.
2. PUT com escolha, repetido duas vezes → os mesmos ids de `FichaItem`; trocar a escolha remove o outro.
3. PUT equipando item com `BONUS_DERIVADO` → total do bônus sobe na hora; desequipando, volta.
4. Trocar de classe em rascunho → sai o kit antigo (bônus junto), entram os fixos novos; item dado pelo Mestre fica.
5. Concluir sem escolher → 422 com `kit.CLASSE.1`; escolhendo, conclui; concluir de novo não cria item.
6. NPC: conclui sem escolher; `pular` tira o kit e `completar` não devolve; `pular=false` devolve os fixos; jogador pulando → 403.
7. Requisito (um caso por tipo, mais alvo inexistente e item de nível 2) → entregue, `podeEquipar=false`, motivo; continua desequipado. Item que dá o próprio atributo exigido não se habilita sozinho.
8. Ficha ATIVA: PUT 422; `atualizar` e `completar` não criam item.
9. Jogo sem kit: `temKit=false`, concluir como hoje.
10. Jogador na ficha de outro e em NPC → 403.

Também: `RacaEquipamentoInicialServiceIntegrationTest` (espelho + as 422 do item 3); jogo novo tem os 12 kits e **todo** nome da tabela resolve; exportar/importar e duplicar jogo levam o kit da raça; excluir item usado no kit da raça é recusado.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as novas, `ClasseEquipamentoInicialServiceIntegrationTest`, `FichaServiceIntegrationTest`, `FichaItemServiceIntegrationTest`, `FichaPreviewServiceIntegrationTest`, `ConfigExportImportServiceIntegrationTest`, a de duplicação e a do `GameConfigInitializerService`. No `rpg-qa-postgres`, em database próprio: subir sobre banco já povoado e conferir colunas e tabela novas.

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, um JSON de exemplo do GET.

## Conflitos
| Pacote | Onde | Como tratar |
|---|---|---|
| BE-3 bloco 3 | `FichaService`, `UsoConfiguracaoService`, `RegistrosExcluidos`, export | Começar só depois de integrado |
| BE-10 | `FichaRepository.findByIdParaAlterar` | Depois dele; reaproveitar o método |
| BE-12 | nomes dos itens padrão | Depois dele; o teste dos nomes pega divergência |
| BE-13 | nenhum arquivo (não tocar no cálculo nem no preview) | Podem andar juntos; item do kit aparece como origem ITEM |
| BE-6 | `FichaService` | BE-14A primeiro, ou BE-6 rebaseia |
| FE-27 | nenhum | |

Publicar junto com o [FE-29](FE-29.md): sem a tela nova, rascunho de classe com grupo não conclui.

## Sugestões (não fazer)
Impedir o jogador de remover item fixo depois de concluir (TODO em `FichaItemService.removerItem`, RN-12 da spec 016).
