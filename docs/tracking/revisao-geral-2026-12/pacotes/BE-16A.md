# PACOTE BE-16A · Gastar item, fórmula e dado em item, efeito próprio e requisitos

Ficha: [BE-16](BE-16.md) (F11, F10, F5; F4 autorizado no grupo de itens). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** de BE-13, BE-10, BE-17A, BE-14A e BE-20 C integrados. Branch `fix/be-itens-uso`, worktree própria.
Um commit por item (A, B, C, D), teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway, coluna nova sempre anulável. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** usar um item baixa 1 uma única vez e pode ser desfeito; fórmula e dado de item passam a valer; o Mestre põe efeitos com sinal num item de um personagem.

**Não mudar:** como `BONUS_*` de item entra na conta; peso, carga, durabilidade e raridade; kit (BE-14A); dinheiro (BE-15A); ações de vida, essência e membro do BE-10; o cadastro de requisitos; o kit do BE-14A.

## Como é hoje
- `model/FichaItem.quantidade`: nenhum endpoint altera. `FichaItemService` escreve sem a trava do BE-10.
- `ItemEfeitoService.resolverAlvo`: `FORMULA_CUSTOMIZADA` e `EFEITO_DADO` ficam sem alvo; a fórmula é validada com `total`, `nivel`, `base`, que não têm sentido num item; `EFEITO_DADO` exige um `valorFixo` que ninguém lê.
- `FichaCalculationService.aplicarEfeitosItens`: `default -> {}` para os dois; item sem catálogo é pulado.
- `FichaItemRepository.findEquipadosWithEfeitos`: `JOIN FETCH fi.itemConfig` deixa o item customizado fora.

## A. Usar e repor (F11)
Entra no lote de ações do BE-10: mesma trava, mesmo "vale uma vez", mesmo DESFAZER.
1. `AcoesSessaoRequest`: `TipoAcaoSessao.ITEM`; campo `Long itemId` no fim do record. `valor` ≠ 0 entre −999 e 999 (negativo usa, positivo repõe).
2. `FichaAcaoSessao`: `@Column(name="item_id") Long itemId; @Column(name="item_valor") Integer itemValor;` (anuláveis).
3. `FichaVidaService.aplicar`: `ITEM` → item da própria ficha; `real = clamp(quantidade + valor, 0, 9999) − quantidade`; grava quantidade e efeito. Recusas (`motivo`, sem 4xx): "Esse item não está mais na mochila.", "Acabou: não há mais <nome>." (real 0 ao usar), "Este personagem ainda é rascunho." (RASCUNHO; o kit acertaria a quantidade de volta). `DESFAZER` devolve `−itemValor`, com o mesmo corte e a recusa do item removido.
4. Dono da ficha e Mestre usam e repõem (regra `verificarAcessoEscrita` que já existe). `RESTAURAR` não mexe em item.
5. `ResultadoAcaoResponse` ganha `itemId`, `item` (efeito real) no fim.
6. Quantidade **não** muda conta nenhuma e não desequipa. Em 0 o item fica na mochila até ser removido; peso já é `peso × quantidade`.
7. `FichaItem` ganha `@DynamicUpdate`; `equiparItem`, `desequiparItem`, `decrementarDurabilidade` e `removerItem` começam por `fichaRepository.findByIdParaAlterar(fichaId)`, antes de qualquer leitura.
8. `FichaEstadoCombateResponse` ganha `itens: [{id, nome, quantidade}]`: só os **consumíveis** = categoria `CONSUMIVEL`, ou subcategoria `MUNICAO`, ou sem catálogo; vazio em rascunho. Inclui quantidade 0.

## B. Fórmula e dado em item (F10)
1. `ItemEfeito`: `alvo_formula` (`@Enumerated(STRING)` `AlvoEfeito`, length 10, só `VIDA`|`ESSENCIA`), `dado_nome` (60), `dado_faces` (Integer), `dado_quantidade` (Integer). Anuláveis. Request, response, mapper: campos `alvoFormula`, `dadoNome`, `dadoFaces`, `dadoQuantidade`.
2. `ItemEfeitoService`:
   - `FORMULA_CUSTOMIZADA`: exatamente um alvo entre `atributoAlvoId`, `aptidaoAlvoId`, `bonusAlvoId`, `alvoFormula` (senão 422 "Escolha onde a fórmula soma."). Validar com `validarFormula(formula, {"nivel"} ∪ abreviações dos atributos do jogo)`; erro = 422 com a mensagem do avaliador. `nivel` = nível do personagem.
   - `EFEITO_DADO`: `dadoFaces` 2 a 100 obrigatório, `dadoQuantidade` 1 a 20 (nulo = 1), `dadoNome` opcional; `valorFixo` deixa de ser exigido.
   - Campos de um tipo ficam nulos nos outros.
3. Acompanhar os campos novos em `ItemEfeitoDefault` (construtor curto continua), `GameConfigInitializerService`, `ConfigExportResponse.ItemEfeitoExport`, `ConfigExportImportService` (arquivo antigo importa; a validação de :1037 passa a usar a regra do item 2) e `JogoDuplicacaoService` (:512).
4. Efeito gravado antes e incompleto (fórmula sem alvo ou com `total`/`base`; dado sem faces): não calcula, não derruba, `log.warn`, e a resposta do efeito traz `problema` (texto): "Falta escolher onde a fórmula soma." / "A fórmula usa uma sigla que não existe." / "Falta informar as faces do dado.".

## C. Efeito próprio do item (F5)
1. `model/FichaItemEfeito extends BaseEntity`, tabela `ficha_item_efeitos`: `fichaItem` (ManyToOne), `alvo` (`AlvoEfeito`, STRING 12), `alvo_config_id` (nulo em VIDA/ESSENCIA/AMEACA), `valor` int, `nome` varchar(80). Em `FichaItem`: `@OneToMany(mappedBy="fichaItem") @BatchSize(size=50) List<FichaItemEfeito> efeitosProprios` (`@Builder.Default`, lazy, fora de `toString`/`equals`). Sem join fetch (a lista duplicaria).
2. `POST /api/v1/fichas/{fichaId}/itens/{itemId}/efeitos`, `PUT .../{efeitoId}`, `DELETE .../{efeitoId}`: **só Mestre** do jogo; trava; ficha MORTA/ABANDONADA → 422; alvo de outro jogo ou excluído → 422; `valor` ≠ 0 entre −999 e 999; `nome` obrigatório; até 20 por item. Vale para item do catálogo e customizado; nunca toca no `ItemConfig`. Manter a coleção do `FichaItem` atualizada em memória antes de `recalcularFicha` (cache L1).
3. `FichaService.copiarSubRegistros`: ao duplicar, copiar os efeitos de cada item.

## D. Requisito só bloqueia equipar (F4)
1. `FichaItemService`: apagar `validarRequisitos` e a chamada em `adicionarItem`. Receber é sempre permitido (a regra de raridade do jogador continua). `forcarAdicao` segue aceito no request e é ignorado.
2. `equiparItem`: item já equipado devolve como está, sem avaliar. Senão, com catálogo, `avaliadorRequisitosItem.motivos(itemConfig, ficha)` **antes** de marcar `equipado` (o item não se habilita com o próprio bônus). Motivos não vazios → 422 "Não dá para equipar <nome>: <motivos separados por '; '>". Vale para jogador e Mestre, como no kit. Customizado não tem requisito.
3. Item equipado que deixou de atender **não** é tirado nem perde efeito: só aviso. Nada no recálculo chama o avaliador.
4. `FichaItemResponse` ganha `podeEquipar` e `motivos` (lista nunca nula), também nos equipados, avaliados sobre os totais atuais. Na listagem, avaliar em lote (uma carga por chamada, como o BE-14A prevê).

Testes, em `service/FichaItemRequisitoIntegrationTest`: adicionar item de nível acima funciona; equipar dá 422 com o motivo e nenhum total muda (jogador e Mestre); atendendo, equipa; item que dá o atributo exigido não se equipa sozinho; baixar o atributo com o item equipado mantém equipado e o bônus, com `motivos`; equipar de novo um já equipado não dá erro. Ajustar os testes atuais que esperam recusa ao adicionar.

## Cálculo (B e C)
1. `findEquipadosWithEfeitos` vira `LEFT JOIN FETCH fi.itemConfig`.
2. `aplicarEfeitosItens`: item equipado e não quebrado aplica os efeitos do catálogo **se houver catálogo** e depois os próprios. Próprios: ATRIBUTO/APTIDAO → `outros`; BONUS → `itens`; VIDA/ESSENCIA → `itens`; AMEACA → `FichaAmeaca.itens` (zerar em `zerarContribuicoesItens`; ninguém mais escreve nele). Alvo que a ficha não tem: ignorar. Origem `ITEM`, nome `"<item> · <efeito>"`; efeito do catálogo continua com o nome do item. Valor por linha, sem multiplicar pela quantidade.
3. Fórmulas (passo novo entre o 6 e o 7):
   - fase 1, alvo atributo: avaliar **todas** com uma foto dos totais tirada antes de somar qualquer uma; somar em `outros`; recalcular os atributos;
   - fase 2, demais alvos: usar os totais finais.
   Variáveis: `nivel` e as abreviações. Resultado `Math.round` (como `recalcularBonus`). Erro ou não finito: 0 e `log.warn`. Parcela `ITEM` com o nome do item e o campo `formula` preenchido.
4. Preview e leitura usam o mesmo caminho: não há segundo cálculo.

## Respostas
- `FichaItemResponse` ganha no fim (além de `podeEquipar` e `motivos`, do item D): `categoria` (nulo no customizado), `consumivel`, `efeitos` (textos do catálogo, mesmo formato do kit no BE-14A: "+1 Defesa", "Defesa: nivel * 2", "Dado: 2D6 Fogo"), `efeitosProprios: [{id, alvo, alvoConfigId, alvoNome, valor, nome}]`, `dados: [{nome, dado}]`. Atualizar o construtor posicional de `FichaItemController.toResponseComPesoEfetivo`.
- Dado de item: texto `"{quantidade}D{faces}"`; `nome` = `dadoNome` ou o nome do item. **Um por efeito, sem somar** com dado de vantagem, mesmo com o mesmo nome.
- `FichaEstadoCombateResponse.dados` (BE-17A) passa a incluir os dos itens equipados e inteiros, depois dos de vantagem; cada entrada ganha `origem` (nome do item; nulo na vantagem), com os campos `proximo*` nulos.

## Testes a escrever primeiro
`service/FichaItemUsoIntegrationTest`:
1. 10 → usar → 9; repetir o mesmo id continua 9; DESFAZER → 10; desfazer de novo é recusado.
2. Usar em 0: motivo "Acabou", item continua listado; repor +5.
3. Jogador usa o próprio; na ficha de outro → 403; rascunho e morta → motivo; item removido → motivo.
4. Usar item equipado não muda nenhum total.
`service/FichaItemEfeitoIntegrationTest`:
5. "+1 B.B.A" em item do catálogo equipado: total +1, origem "Espada · Espada afiada"; desequipar e retirar voltam exatos; `ItemConfig` igual; outra ficha com o mesmo item não muda.
6. Item customizado com −2 em Vigor e +3 de ameaça; recalcular 3 vezes dá o mesmo; soma das origens fecha.
7. Fórmula `nivel * 2` num bônus, `FOR` numa vida, e duas fórmulas de atributo cruzadas (FOR+=AGI, AGI+=FOR) com resultado igual em qualquer ordem; subir de nível refaz.
8. Jogador cria efeito → 403; ficha morta → 422; duplicar leva os efeitos.
9. Dado aparece em `estado-combate` e no item só quando equipado e não quebrado.
Em `ItemEfeitoService*`: sem alvo, dois alvos, sigla inexistente, `total`, faces 1 → 422; registro antigo devolve `problema`. Exportar/importar e duplicar jogo levam os campos novos.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as novas, `FichaItemServiceIntegrationTest`, `FichaVidaService*`, `FichaAcoesSessao*`, `FichaCalculationService*`, `FichaPreviewServiceIntegrationTest`, `FichaOrigensIntegrationTest`, `KitInicialIntegrationTest`, `ConfigExportImportServiceIntegrationTest`, a de duplicação e a do `GameConfigInitializerService`. No `rpg-qa-postgres`, database próprio, subir sobre banco povoado e conferir colunas e tabela.

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de um item com efeitos e de `estado-combate`.

## Ordem e conflitos
Ordem do cálculo: BE-13 > BE-10 > BE-17A > BE-20 C > **BE-16A** > BE-18A > BE-19A. BE-14A antes (mesmos arquivos de item e cópia).

| Pacote | Onde | Como tratar |
|---|---|---|
| BE-17A | `AlvoEfeito`, `dados`, `FichaAmeaca`, `FichaCalculationService` | base obrigatória |
| BE-10 | `AcoesSessaoRequest`, `FichaVidaService`, `FichaAcaoSessao` | base obrigatória |
| BE-14A | `FichaService.copiarSubRegistros`, export, duplicação, inicializador | base obrigatória |
| BE-19A | `FichaVidaService`, `FichaEstadoCombateResponse` | depois deste |
| BE-6 | fórmula de **vantagem** usa as mesmas variáveis e a regra do "valor antes"; VIG/SAB | quem vier depois reaproveita a avaliação em vez de duplicar |
| BE-15A | export, duplicação, `FichaService` | rebase simples |

Publicar junto com [FE-41](FE-41.md) e [FE-42](FE-42.md): sem o FE-42 o diálogo de item não manda alvo nem faces e passa a receber 422 nesses dois tipos.

## Decisões tomadas (o dono pode trocar)
- Efeito de dado = o item tem o próprio dado ("2D6 Fogo"); não sobe o dado das vantagens.
- Fórmula de item usa `nivel` do personagem e siglas; `total` e `base` saem.
- Quantidade não multiplica nem desliga efeito.
- Efeito próprio é só número com sinal (sem fórmula nem dado).
- Repor é liberado ao dono, que já pode adicionar item.

## Sugestões (não fazer)
- Um "equipar mesmo assim" para o Mestre.
- O jogador pode tirar ou remover um item com efeito negativo (maldição). Travar seria regra nova.
- Poção que cura sozinha ao usar.
