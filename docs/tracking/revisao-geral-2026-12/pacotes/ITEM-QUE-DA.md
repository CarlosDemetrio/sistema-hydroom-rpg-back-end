# PACOTE ITEM-QUE-DA (BE-117 / FE-189) · Item que dá vantagem, condição e habilidade

28/12/2026. Análise do Surucuá, só com leitura do código: nada foi construído nem testado.
Bases lidas: servidor `wt-be-mesa` (7fa2ff68), telas `wt-fe-juncao` (ba477280).
Maquete: `../maquetes/item-que-da.html` (menu no topo troca a tela e o escuro). A maquete manda na aparência; este arquivo manda no comportamento.

## Para o dono

1. **O que o anel empresta serve de requisito para comprar outra vantagem ou usar outro item?**
   Recomendo que não: ao tirar o anel, a outra ficaria irregular. *Sem resposta: não serve.*
2. **O personagem já está Enfurecido e equipa um item que também deixa Enfurecido. Soma?**
   Recomendo que não: vale uma vez só. *Sem resposta: não soma.*
3. **O Mestre pode pôr esses efeitos em item Comum que ele mesmo criar?**
   Recomendo que sim. Os itens prontos continuam com efeito especial só de Incomum para cima. *Sem resposta: pode.*
4. **Os itens prontos que hoje têm o efeito só escrito passam a dar a vantagem ou a habilidade de verdade?**
   Recomendo que sim, numa etapa depois desta, com uma amostra para você aprovar. *Sem resposta: ficam como estão.*

A construção pode começar sem as respostas. Só a 1, a 2 e a 3 mexem neste pacote, cada uma em um ponto.

## 0. Leia antes

### Quatro partes
| Parte | Entrega | Depende de |
|---|---|---|
| **S1** servidor | Regra, cálculo, ficha, vantagem só por item, segredo, liga e desliga | base do servidor |
| **S2** servidor | Efeito só naquele exemplar, exportar e importar, copiar jogo, duplicar ficha, passar item, IA | S1 |
| **T1** telas | Cadastro do item, cadastro da vantagem, Regras do jogo | contrato da S1 |
| **T2** telas | Ficha, Sessão, painel do Mestre, gaveta do item, impressão | contrato da S1 e S2 |

Publicar **S1 e S2 juntas**, depois as telas. Só com a S1, exportar ou copiar um jogo perderia os efeitos novos sem avisar.
**Voltar de versão:** depois que alguém cadastrar um efeito novo, a versão antiga do servidor não sabe ler aquele tipo. Dizer isso na entrega.

### O que já existe
- O item já dá atributo, aptidão, bônus, vida, essência, carga, dado e fórmula, com valor positivo ou negativo. Buff e debuff numéricos **já funcionam**.
- O Mestre já dá um efeito numérico só àquele exemplar ("Dar efeito"), na tabela `ficha_item_efeitos`.
- Equipar, desequipar, quebrar, passar, gastar e apagar já recalculam a ficha.
- `ListasDoBancoMigration` já alarga sozinho, no PostgreSQL, a lista de valores aceitos de um enum. Tipo novo não pede nada a mais.
- **Falta:** emprestar vantagem, condição ou habilidade, e marcar uma vantagem como só por item.

### Decidido
| Assunto | Regra |
|---|---|
| Como guardar | **Nada é gravado na ficha.** O emprestado é calculado na leitura, a partir dos itens equipados. Tirou o item, sumiu; não há o que limpar |
| Quando vale | Item equipado e inteiro (durabilidade 0 só conta como quebrado com a parte DURABILIDADE ligada), e a parte nova ligada |
| Já tem a vantagem | Vale o maior nível, sem somar. Ao tirar, volta ao nível comprado |
| Dois itens com a mesma coisa | Uma vez só, no maior nível, com o nome dos dois |
| Nível | De 1 ao máximo da vantagem. Se o máximo baixar depois, vale o máximo |
| Pontos | Não gasta, não devolve, não conta no total gasto |
| Pela ficha | Não sobe, não baixa, não revoga, não edita, não remove |
| Requisito | A vantagem emprestada não cumpre requisito. O item também não se habilita pelos bônus do que ele mesmo empresta |
| Tipos aceitos | Vantagem, Desvantagem e Insólitus. **Título não**: tem regra própria, junto do nome |
| Condição | Entra e sai com o item. Não conta rodada, não sai no descanso, não tem Retirar. A mesma posta à mão fica intacta e não soma |
| Habilidade | Da lista do jogo **ou** escrita só naquele item. Gasta essência como as outras. Não conta no limite da ficha nem na evolução |
| "Uma vez por cena" ou "por dia" | Fica no texto. O sistema não conta usos de habilidade nenhuma hoje |
| Condição no alvo do golpe | Não é este efeito: "Dá condição" é em quem usa o item. No alvo, escrever uma habilidade só do item |
| NPC e companheiro | Igual. Quem só vê nome e imagem do NPC não recebe nada novo |
| Apagar do cadastro | Recusado enquanto algum item dá aquilo, dizendo qual |
| Vantagem só por item | Fora da loja e da criação. Chega por item ou pelo Mestre, de graça |

### Não mudar
- Efeitos atuais dos itens, conta de pontos, preço, compra, renascimento, títulos e evolução de habilidade.
- Ficha sem item desse tipo: números, textos e ordem das listas idênticos aos de hoje.
- Itens prontos e o texto deles. Nenhum item pronto ganha efeito novo aqui.
- Rotas e campos que existem: só se acrescenta.

### Regras da construção
- Trabalhe só na sua worktree e na sua branch.
- Testes **só** por `/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/testar.sh <classes ou specs>`. Nunca `mvnw test` nem `npm test` direto, nunca a suíte inteira.
- Commits em português, semânticos, `git add` por caminho, sem coautor nem nome de modelo, sem push. Nenhum nome de pessoa ou de personagem da campanha.
- Banco: Hibernate `ddl-auto=update`, sem Flyway. Toda coluna nova aceita nulo. Tem de servir ao H2 e ao PostgreSQL 18.
- Se algo não bater com o pacote, **PARE e relate**. Ideia boa vira sugestão na entrega, não código.
- No fim, `jev-gate`. Entrega curta em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/<codinome>-HHMM-<parte>.md`: hash, `diff --stat`, testes, linha do jev-gate. Nunca `maestri ask "Claude Code"`.

Os números de linha são das bases acima; confira pelo nome da função.

---

## S1 · Servidor: a regra e a ficha

**Objetivo:** com o item equipado, a ficha tem a vantagem, a condição ou a habilidade escolhida no cadastro dele; ao tirar, sai.
Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador/`.

### Teste a escrever primeiro
`service/ItensQueDaoIntegrationTest`:
1. **Dado** um item que dá uma vantagem de +1 B.B.A por nível, no nível 2, **quando** equipa, **então** o B.B.A sobe 2 e a lista de vantagens traz a linha com `pelosItens = ["Anel de teste"]`; **quando** desequipa, tudo volta ao que era e nenhuma linha foi gravada em `ficha_vantagens`.
2. Comprada no nível 1 e item no nível 3: vale 3. Ao tirar, volta a 1, com o mesmo `custoPago`.
3. Comprada no nível 4 e item no nível 2: vale 4.
4. Dois itens dão a mesma: vale uma vez, no maior nível, com os dois nomes. Tirar um mantém o outro.
5. Os pontos de vantagem disponíveis são iguais antes, durante e depois.
6. Quebrado, passado, gasto até acabar e apagado: some em cada caso. Com DURABILIDADE desligada, durabilidade 0 não tira.
7. Vantagem emprestada não cumpre requisito de vantagem nem de item. Item que exige B.B.A e empresta a vantagem que dá B.B.A não se habilita sozinho.
8. Condição: os efeitos entram na conta uma vez, mesmo já posta à mão. Retirar a posta à mão deixa a do item. Descanso e avanço de rodada não a tiram.
9. Habilidade da lista e só do item: aparecem, gastam essência ao usar, e a ação é recusada depois de tirar o item.
10. Parte desligada: nada é emprestado. Ligar de novo devolve.
11. NPC e companheiro: casos 1 e 9.

### Mudanças

**1. Guardar o efeito**
- `model/enums/TipoItemEfeito`: acrescentar `DA_VANTAGEM`, `DA_CONDICAO`, `DA_HABILIDADE`.
- Novo `model/Dadiva` (`@Embeddable`), usado aqui e no exemplar (S2). Todos os campos aceitam nulo:

| Campo | Coluna |
|---|---|
| `vantagemAlvo` (ManyToOne LAZY) | `vantagem_alvo_id` |
| `vantagemNivel` | `vantagem_nivel` |
| `condicaoAlvo` (ManyToOne LAZY) | `condicao_alvo_id` |
| `habilidadeAlvo` (ManyToOne LAZY) | `habilidade_alvo_id` |
| `habilidadeNome` (100), `habilidadeDano` (500), `habilidadeDescricao` (1000), `habilidadeCusto` | mesmo nome em snake_case |

- `model/ItemEfeito`: `@Embedded Dadiva dadiva`. O Hibernate devolve nulo quando todas as colunas são nulas: leia sempre por um método que trate isso.
- A habilidade só do item mora no próprio efeito. **Não** criar linha em `habilidade_config`: assim nenhuma lista geral precisa de filtro.
- `model/AlvoAtivo`: três constantes no mesmo molde, para `vantagem_config`, `condicoes_config` e `habilidade_config`. Acrescentar ao `@SQLRestriction` de `ItemEfeito`, e três linhas em `EfeitosSemAlvo.tirarDoItem`.

**2. Cadastrar o efeito**
- `ItemEfeitoRequest`, `ItemEfeitoResponse` e `ItemEfeitoMapper`: acrescentar `vantagemAlvoId`, `vantagemNivel`, `condicaoAlvoId`, `habilidadeAlvoId`, `habilidadeNome`, `habilidadeDano`, `habilidadeDescricao`, `habilidadeCusto`. Na resposta, também `vantagemAlvoNome`, `condicaoAlvoNome` e `habilidadeAlvoNome`. Manter o construtor curto do request.
- `ItemEfeitoService.resolverAlvo` e `validarCamposObrigatorios`:
  - o alvo tem de ser **do mesmo jogo**; de outro jogo responde como inexistente;
  - trocar de tipo limpa os campos do tipo anterior;
  - o `default`, que exige `valorFixo`, não pode alcançar os três tipos novos;
  - recusar o mesmo alvo duas vezes no mesmo item.

| Caso | Mensagem |
|---|---|
| Sem vantagem | "Escolha a vantagem que o item dá." |
| Nível fora da faixa | "O nível vai de 1 a N." |
| Título | "Título não pode vir de item." |
| Sem condição | "Escolha a condição que o item dá." |
| Habilidade: nem da lista nem com nome, ou as duas | "Escolha uma habilidade da lista ou escreva uma só deste item." |
| Custo negativo | "O custo de essência não pode ser negativo." |
| Alvo repetido | "Este item já dá isso." |

- Cobrir os três tipos em todo `switch`: `TextoEfeitoItem.descrever`, `FichaCalculationService` (~1160-1216, junto de `EFEITO_DADO, BONUS_CARGA -> {}`), `AvaliadorRequisitosItem`, `MontagemDeItem.efeito`, `RegraEfeitoItem.problema`.
- Textos de `TextoEfeitoItem`: "Dá a vantagem Força Bruta, nível 2"; "Dá a condição Enfurecido"; "Dá a habilidade Punho de Pedra: 2D8 de dano, 3 de essência" (sem as partes vazias).

**3. Descobrir o que está valendo**
Novo `service/ItensQueDao`, só leitura e o **único** lugar com essa regra:
- `vantagens(fichaId)`: por vantagem, o nível (já no máximo permitido) e os nomes dos itens.
- `condicoes(fichaId)` e `condicoesDoJogo(jogoId)`: a segunda em **uma** consulta, para o painel.
- `habilidades(fichaId)`.
- `valendo(fichaId, List<FichaVantagem> gravadas)`: devolve lista nova com as gravadas e as emprestadas.

Cuidados:
- `FichaVantagem` ganha `@Transient List<String> pelosItens`. Para a vantagem elevada ou emprestada, crie uma **cópia** com `builder()`. **Nunca** mude `nivelAtual` de uma linha gerenciada nem salve a cópia: o Hibernate gravaria o nível emprestado como comprado. O teste 2 prova isso, com `flush` e `clear`.
- Sem item desse tipo, devolva a própria lista recebida.
- Os efeitos da vantagem precisam vir carregados. Sem uma ida ao banco por vantagem.
- Partes: `ITENS_QUE_DAO` cala tudo; `CONDICOES` e `HABILIDADES` desligadas calam a parte delas.

Usar `valendo` em:
- `FichaService` (~1902), `FichaPreviewService` (~166) e `DadosVantagemService` (~68), sempre depois de `findByFichaIdWithEfeitos`. A chave de `DadosVantagemService` é `fichaVantagem.getId()`: ver os ids no item 4.
- `FichaController.listarVantagens`.

**Não** usar em pontos, compra, requisitos, renascimento, títulos e duplicação.

Origem do número em `FichaCalculationService.formulaDeVantagem` e `parcelaDeVantagem`: com `pelosItens`, o nome vira `"Força Bruta · Anel da Força"`. É o padrão que os efeitos próprios já usam.

**4. Identificador do que não está gravado**
Id **negativo e estável**, para não mudar o contrato:

| O quê | Id |
|---|---|
| Vantagem só do item | `-vantagemConfigId` |
| Condição só do item | `-condicaoId` |
| Habilidade | `-(id * 4 + k)`: k=0 da lista (id da habilidade), k=1 própria do efeito do catálogo (id do efeito), k=2 própria do exemplar (id da linha da S2) |

Vantagem, condição ou habilidade que também está gravada mantém o id dela. Subir, baixar, revogar, editar, remover ou retirar com id negativo responde 400: "Isso vem do item. Desequipe para tirar."

**5. Respostas (só acrescentar)**
- `FichaVantagemResponse`: `pelosItens` (lista, vazia por padrão) e `nivelComprado` (nulo quando só do item). `nivelAtual` é o que vale. Só do item: `custoPago` 0, sem custo nem dado do próximo nível, `concedidaPor` nulo. Elevada: o custo do próximo nível parte do **comprado**.
- `FichaHabilidadeResponse`, `HabilidadeEstadoResponse` e `FichaCondicaoResponse`: `pelosItens`. Na condição só do item, `podeRemover=false` e `rodadasRestantes` nulo.
- Se a habilidade já está na ficha, não repete a linha: só preenche `pelosItens`.

**6. Condições**
- `CondicoesDaFichaFonte.daFicha`: somar os efeitos das condições dos itens, menos as que já estão postas à mão. É por aqui que a carga e os totais recebem o efeito.
- `CondicoesDaFicha.daFicha` e `FichaCondicaoService.ativas`: incluir na lista. `aplicaveis` não muda: ainda se pode pôr à mão.
- `avancar`: não conta rodada da do item, mas avisa o `danoPorRodada` dela, uma vez.
- `encerrarComODescanso`: não muda, porque só mexe em linha gravada.

**7. Habilidades**
- `FichaHabilidadeService.listar` e `FichaVidaService.habilidades` (268): incluir as dos itens.
- `FichaVidaService.usarHabilidade` (489): id negativo se resolve por `ItensQueDao`, com a mesma trava, o mesmo gasto e a mesma recusa que já existe ("Essa habilidade não está mais na ficha.").
- `MAXIMO_POR_FICHA` e `progressao`: não contam as emprestadas.

**8. Requisitos**
`AvaliadorRequisitosItem.situacao(ficha, desconsiderar)`: hoje desconta só os bônus diretos do item. Descontar também o que vem da vantagem e da condição que **só ele** empresta. Se a vantagem está comprada em nível menor, descontar só a diferença.

**9. Vantagem só por item**
- `VantagemConfig.soDeItem` (`so_de_item`, Boolean, nulo = não), nos DTOs de criar, editar e responder. **Dois lugares montam `VantagemResponse` à mão:** `PacoteRegrasController` (~174) e `VisibilidadeDeVantagens.Visao.resposta`.
- `FichaVantagemService.listarDisponiveis`: tirar da lista do jogador, menos a que ele já tem gravada. O Mestre continua vendo.
- `comprar`: jogador recebe "Esta vantagem só vem de um item ou do Mestre.". Pelo Mestre, o mesmo caminho do título e da desvantagem: custo 0, sem conferir requisito, `origem=MESTRE`. Subir nível: só o Mestre, custo 0.
- Quem comprou antes da marca fica com ela e com os pontos como estavam.
- Raça e classe que já dão a vantagem continuam dando.

**10. Segredo do Insólitus**
- `VantagemConfigRepository.findVisibilidade`: também vê o Insólitus quem tem, em ficha sua, um item no inventário que o dê.
- Quem não vê: `ItemConfigController.buscar` e `listarEfeitos`, textos de `FichaItemDetalhes` e `KitInicialFichaService` (~152) não podem trazer nome nem id. Texto: "Uma vantagem que só o Mestre concede." (as telas já usam).
- Ampliar `SegredoDeVantagemVarreduraTest` com um item que dá o Insólitus secreto.

**11. Liga e desliga**
- `ParteDoJogo.ITENS_QUE_DAO("Itens que dão vantagem, condição ou habilidade estão desligados neste jogo.")`. Nasce ligada: sem item cadastrado, nada muda.
- **Não** entra em `SEM_RECALCULO` do `RegrasJogoService`: ligar ou desligar recalcula o jogo. Os efeitos cadastrados ficam guardados.
- Com a parte desligada, criar efeito novo é recusado e editar o item continua possível, como nas outras partes.

**12. Em uso e avisos**
- `UsoConfiguracaoService`: `efeitoDeItem(...)` em Vantagem, Condição e Habilidade. A mensagem de habilidade para o jogador segue sem nomes (`Habilidade.EM_USO_SEM_NOMES`).
- Mudar a vantagem ou a condição no cadastro já recalcula o jogo: confirme com teste que alcança quem só a tem por item.
- Nenhuma rota nova na S1. Se criar alguma, ela entra nos testes de segurança e na `VersaoDasRegrasTest`.

### Verificação
`testar.sh ItensQueDaoIntegrationTest ItemEfeitoServiceIntegrationTest FichaCalculationItemEfeitoIntegrationTest FichaVantagemServiceIntegrationTest FichaVantagemCriacaoIntegrationTest FichaPreviewServiceIntegrationTest DadosVantagemServiceIntegrationTest FichaCondicaoIntegrationTest FichaHabilidadeIntegrationTest FichaHabilidadeUsoIntegrationTest FichaVidaServiceIntegrationTest SegredoDeVantagemVarreduraTest SegredoDeVantagemMvcTest PartesDoJogoIntegrationTest ListasDoBancoIntegrationTest VersaoDasRegrasTest`

**Pronto quando:** os 11 casos passam, essas classes passam e o `jev-gate` dá PRONTO. Se a S1 passar de um dia de trabalho, entregue primeiro os itens 1 a 5 e 11 em um commit.

---

## S2 · Servidor: o exemplar e tudo que copia

**Objetivo:** o Mestre dá vantagem, condição ou habilidade a um único exemplar, e nenhum jeito de copiar ou levar embora perde os efeitos.

### Teste a escrever primeiro
`service/FichaItemDadivaIntegrationTest`: **dado** um item comum na ficha, **quando** o Mestre dá a ele uma vantagem de nível 1, **então** só esse exemplar a empresta; o mesmo item em outra ficha, não. Passar o item inteiro, passar parte da pilha e duplicar a ficha levam. Jogador recebe 403.

### Mudanças
**1. Tabela nova** `ficha_item_dadivas`: `model/FichaItemDadiva` (BaseEntity, soft delete), com `fichaItem`, `tipo` (TipoItemEfeito, só os três novos) e a `Dadiva` da S1, com o mesmo filtro de alvo excluído. Em `FichaItem`, coleção `dadivas` com `@BatchSize(50)`, ao lado de `efeitosProprios`. Não reaproveitar `ficha_item_efeitos`: lá alvo, valor e nome são obrigatórios.

**2. Rotas** em `FichaItemController`, no molde das de `/{itemId}/efeitos` (221-242):

| Rota | Quem |
|---|---|
| `POST /api/v1/fichas/{fichaId}/itens/{itemId}/dadivas` | Mestre do jogo |
| `PUT .../dadivas/{dadivaId}` | Mestre do jogo |
| `DELETE .../dadivas/{dadivaId}` | Mestre do jogo |

- Corpo: `tipo` e os oito campos da S1. Mesma validação e mesmas mensagens: extraia a conferência para um lugar só.
- Mesma trava, recálculo e aviso (`Parte.ITENS`) do `FichaItemEfeitoService`. O limite de 20 por item soma efeitos próprios e dádivas.
- As três entram nos testes de segurança (sem login, jogador, Mestre de outro jogo) e na `VersaoDasRegrasTest`.
- `FichaItemResponse`: `dadivas`, com id, tipo, texto pronto e os campos para editar. Insólitus secreto segue a regra 10 da S1.
- `ItensQueDao`, `findVisibilidade`, `UsoConfiguracaoService` e a limpeza de alvo excluído passam a olhar também esta tabela.

**3. Copiar**
- `PassarEGastarItemService.copiar` (266) e a duplicação em `FichaService` (~1697): copiar `dadivas` junto de `efeitosProprios`, pondo-as também na coleção em memória.
- `JogoDuplicacaoService`: hoje `copiarEfeitosERequisitosDeItens` (168) roda **antes** de `copiarHabilidades` (172) e `copiarCondicoes` (179). Passar para depois das duas. `copiarCondicoes` devolve `void`: devolver o mapa de id antigo para novo. Copiar `soDeItem`.

**4. Exportar e importar** (`ConfigExportImportService`)
- `ItemEfeitoExport`: `vantagemNome`, `vantagemNivel`, `condicaoNome`, `habilidadeNome` (da lista) e `habilidadePropria` (`nome`, `dano`, `descricao`, `custo`). `VantagemExport`: `soDeItem`. Tudo opcional: arquivo antigo continua entrando.
- Hoje `importarSubRecursosDeItem` (~838) roda antes de habilidades (842) e condições (861). Passar para depois das duas.
- `conferirEfeitoImportado` (~2152): alvo que não existe segue o aviso que já existe para atributo ausente; a importação não para.

**5. Assistente de IA**
- `ItemExecutor.gravarListas` e `chave(...)`: ler e gravar os três tipos. Vantagem e habilidade pelo `TipoCadastroIa`. Condição **não** está nesse enum: procurar pelo nome no repositório de condições, sem criar tipo novo.
- `conferirPartes`: exigir `ITENS_QUE_DAO`. `VantagemExecutor`: aceitar `soDeItem`.
- Teste: proposta que muda só a descrição de um item não apaga os efeitos novos dele.

### Verificação
`testar.sh FichaItemDadivaIntegrationTest FichaItemEfeitoIntegrationTest ItensQueDaoIntegrationTest PassarEGastarItemIntegrationTest FichaDuplicacaoIntegrationTest JogoDuplicacaoServiceIntegrationTest ConfigExportImportServiceIntegrationTest PropostaCompostosIntegrationTest PropostaNaoMudaOutraCoisaIntegrationTest SegredoDeVantagemVarreduraTest VersaoDasRegrasTest`

**Pronto quando:** exportar um jogo com os três tipos e importar em jogo vazio dá os mesmos efeitos; idem copiar o jogo; idem um arquivo antigo, sem os campos novos.

---

## T1 · Telas: cadastro

**Objetivo:** o Mestre escolhe no cadastro do item o que ele dá, e marca vantagem como só por item.
Raiz: `src/app/`. Maquete: "Cadastro do item", "Habilidade só deste item" e "Vantagem só por item e regra do jogo".

### Teste a escrever primeiro
`itens-config.component.spec.ts`: **dado** um item novo, ainda não salvo, **quando** se adiciona "Dá vantagem", nível 2, e salva, **então** o pedido leva `tipoEfeito: 'DA_VANTAGEM'`, `vantagemAlvoId` e `vantagemNivel: 2`.

### Mudanças
- `core/models/item-config.model.ts`: tipos, rótulos ("Dá vantagem", "Dá condição", "Dá habilidade") e campos da S1.
- `itens-config.component.ts`, aba Efeitos (750-965):
  - "Dá vantagem": seletor com busca, sem títulos, e Nível, de 1 ao máximo. Apoio: "Vai até N. Quem já tem fica com o maior nível: não soma."
  - "Dá condição": seletor com o quadrado de cor, 12 px, e o nome.
  - "Dá habilidade": "Da lista do jogo" ou "Só deste item". Na segunda: Nome, Dano ou efeito, Custo de essência, Descrição.
  - Uma linha de apoio: "Vale só com o item equipado." Na vantagem, também "Não gasta pontos."
  - `tipoEfeitoOptions` (~1331): esconder com `ITENS_QUE_DAO` desligada; condição e habilidade também com a parte delas. Efeito já salvo continua à vista com o aviso das outras partes.
  - `resetEfeitoForm`, `erroEfeito`, `descreverEfeito`, `oQueFaz` e `nomeDoAlvo` (~2045-2086): os três tipos.
  - Trocar de tipo limpa o que era do tipo anterior. Erro abaixo do campo, com a mensagem do servidor quando vier dele.
- Lista vazia: "Nenhuma condição cadastrada neste jogo." (e equivalentes), nunca um seletor vazio sem explicação.
- `shared/components/detalhe/detalhe-item.ts`: `textoDoEfeito`, `nomeDoAlvo` e `linhasDoEfeito`. Vantagem, condição e habilidade da lista abrem o detalhe delas. Insólitus que a pessoa não vê: a frase `SEGREDO` que já existe.
- `vantagens-config.component.ts` (~320, 913, 1024): interruptor "Só por item", no molde de `permiteEscolhaJogador`. Apoio: "Não aparece para o jogador comprar. Chega por item ou pelo Mestre." Fora dos tipos Insólitus e Título, que já são só do Mestre.
- `partes.catalogo.ts`: `ITENS_QUE_DAO`, grupo Itens, nome "Itens que dão algo", frase "Item equipado empresta vantagem, condição ou habilidade.". A tela de Regras a mostra sozinha; conferir o plural de "desligado" em `regras-config.component.ts:44`.
- `features/ia/comparar-proposta.ts` (~117) e `ajuda.textos.ts` (`config.item.efeitos`, cadastro da vantagem): os três tipos e a marca.

### Critérios na tela (390 primeiro, depois 1440; claro e escuro)
1. Em item novo, adicionar os três tipos antes de salvar; salvar, reabrir, e os três estão lá em frases.
2. Editar "Dá vantagem" para "Dá habilidade" e voltar não deixa sobra do tipo anterior.
3. Sem nome na habilidade só do item, o erro aparece abaixo do campo e nada é enviado.
4. A habilidade só do item não aparece na tela Habilidades.
5. Vantagem marcada "Só por item" some da loja e da criação do jogador, e o Mestre ainda a encontra.
6. Desligar "Itens que dão algo" tira os três tipos do seletor e mantém o que estava salvo.
7. Toque de 44 px, sem rolagem lateral, foco visível, teclado completo.

### Verificação
`testar.sh` com os specs de `itens-config` (os dois), `vantagens-config`, `detalhe-item`, `partes-jogo.service`, `config-telas` e `comparar-proposta`. Depois, tipagem e lint dos arquivos mexidos.

---

## T2 · Telas: ficha e Sessão

**Objetivo:** quem joga vê o que tem, de onde veio, e nenhum botão que não funciona.
Maquete: "Ficha: vantagens", "Ficha: condições e habilidades" e "Ficha: detalhe do item".

### Teste a escrever primeiro
`ficha-vantagens-tab.component.spec.ts`: **dado** uma vantagem com `id: -12` e `pelosItens: ['Anel da Força']`, **então** a linha mostra "Pelo item: Anel da Força" e não há botão de subir, baixar ou revogar.

### Mudanças
- Modelos `ficha.model.ts` (~374), `ficha-habilidade.model.ts`, `condicao.model.ts` e o estado da Sessão: `pelosItens`; na vantagem, `nivelComprado`; no item, `dadivas`.
- **Uma** função compartilhada para o texto: um item, "Pelo item: Anel da Força"; dois ou mais, "Pelos itens: Anel da Força e Botas Leves".
- `ficha-vantagens-tab.component.ts`:
  - `origem(linha)` (~1018) usa esse texto. Elevada: "Pelo item: Botas Leves. Você comprou o nível 1." Para o Mestre: "Comprado: nível 1."
  - Só do item: sem subir, baixar ou revogar. Elevada: os botões continuam e agem sobre o nível **comprado**.
  - Detalhe: "Sai da ficha quando o item for desequipado. Não gasta pontos e não cumpre requisito de outra vantagem ou item.", e o botão "Ver o item".
  - Total de pontos: não muda (custo 0).
- **Quem mais lê a lista de vantagens da ficha** tem de tratar a emprestada como não comprada: `step-vantagens` (903, 1220), `ficha-wizard` (2390, 2974), `bonus-na-linha.service.ts:142` e `painel-leitura.service.ts:62`. Na criação, a vantagem do item não pode parecer comprada, nem ganhar os controles do cartão, nem entrar na comparação de troca de raça.
- `ficha-habilidades.component.ts`: linha de apoio com o texto; `acoesDe` sem Editar nem Tirar quando `id < 0`. Uma habilidade só do item não tem `habilidadeConfigId`: o detalhe usa os dados da própria linha.
- `ficha-sessao-tab.component.ts` (235-340), `dashboard-mestre.component.ts` (~1543), `companheiros.component.ts` (~142) e `painel-condicoes.component.ts`: condição do item mostra "Pelo item: Anel da Força. Sai ao desequipar.", sem Retirar e sem "Só o Mestre retira.". `naRodada` do painel não conta a do item por rodadas, só por `danoPorRodada`.
- `ficha-item-detalhe-drawer.component.ts` (136-186): dádivas em frases em "Só neste personagem", com Editar e Retirar para o Mestre.
- `ficha-item-efeito-dialog.component.ts`: antes de "Em quê", a escolha do que dar: "Bônus" (o de hoje, já marcado), "Vantagem", "Condição" ou "Habilidade". Mesmos campos e textos da T1: extrair o bloco de campos para um componente usado nos dois lugares.
- `ficha-imprimir/folha.ts` (138-251): vantagem, condição e habilidade com "pelo item Anel da Força". Imprime o que vale na hora.
- Ao equipar ou desequipar, em qualquer aparelho: Vantagens, Habilidades e Sessão se atualizam sem recarregar. **Conferir** em cada aba se o aviso da parte `itens` refaz a leitura.
- `tempo-real.service.ts`, `segredosMudaram()` (~166): hoje só ouve a parte `vantagens`. Ouvir também `itens`: receber um item que dá um Insólitus secreto muda o que a pessoa pode ver nas regras.
- `ajuda.textos.ts`: `vantagens.origem`, `ficha.habilidades`, `sessao.condicoes`.

### Critérios na tela (390 primeiro, depois 1440; claro e escuro)
1. Equipar o item: vantagem, condição e habilidade aparecem com o nome dele, e o B.B.A mostra a parcela "Força Bruta · Anel da Força".
2. Desequipar: tudo some e os números voltam, também com a ficha aberta em outro aparelho.
3. Com o nível 1 comprado e o item no nível 3: mostra 3 e diz que o comprado é 1. Subir compra o 2 e continua mostrando 3.
4. Usar a habilidade do item na Sessão gasta a essência certa. Tirar o item com a tela aberta em outro aparelho e tentar usar: recusa em uma frase.
5. A mesma condição pelo item e à mão: uma linha só. Retirar a posta à mão deixa a do item.
6. O Mestre dá uma vantagem só àquele exemplar; passar o item leva; quem recebeu só a tem ao equipar.
7. NPC e companheiro: critérios 1 e 2. Jogador que só vê nome e imagem do NPC não vê nada disso.
8. A ficha impressa diz "pelo item".
9. Ficha sem item desse tipo: igual a antes.

### Verificação
`testar.sh` com os specs de `ficha-vantagens-tab`, `ficha-habilidades`, `ficha-sessao-tab`, `fila-sessao.service`, `ficha-item-detalhe-drawer`, `step-vantagens` e do painel do Mestre. Depois, tipagem e lint dos arquivos mexidos.

---

## Fora deste pacote
- Trocar os textos dos itens prontos por efeito de verdade (pergunta 4). A coluna "Depois vira" de `ITENS-POR-RARIDADE.md` sugere 51 habilidades, 12 vantagens e 9 condições. Várias das condições atingem o alvo do golpe ou aliados, e essas viram habilidade só do item.
- Contar usos por cena ou por dia.
- Aplicar condição no alvo ao acertar.
