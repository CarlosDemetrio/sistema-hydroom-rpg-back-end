# PACOTE BE-17A · Efeito com sinal, ajuste do Mestre, piso zero e dado por vantagem

Ficha: [BE-17](BE-17.md). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-13 e do BE-10 integrados. Branch `fix/be-ajuste-dado`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre soma ou tira valor com nome de qualquer número da ficha sem o recálculo apagar, e cada vantagem de dado mostra o dado atual e o próximo.

**Não mudar:** como raça, classe, vantagem e item são aplicados; campos `outros`, `gloria`, `titulos`, `itens`; `FichaProspeccao`; contrato de `PUT /aptidoes` (a Sorte, F8, já é aceita do Mestre: nada a fazer no back).

## O mecanismo (vale para BE-17 e BE-19; desvantagem do BE-20 C não usa)
Um efeito temporário é `(alvo, alvoConfigId, valor com sinal, origem, nome)`. Toda fonte temporária entra por uma porta só e soma numa coluna própria, `ajuste`, zerada e refeita a cada recálculo. Desvantagem é permanente: é `VantagemEfeito` negativo, já aplicado.

- `model/enums/AlvoEfeito { ATRIBUTO, APTIDAO, BONUS, VIDA, ESSENCIA, AMEACA }`. `alvoConfigId` obrigatório nos três primeiros, nulo nos outros.
- `service/EfeitoTemporario`: `record(AlvoEfeito alvo, Long alvoConfigId, int valor, TipoOrigem origem, String nome)`.
- `service/FonteEfeitosTemporarios`: `interface { List<EfeitoTemporario> daFicha(Long fichaId); }`.
- `service/EfeitosTemporariosService`: recebe `List<FonteEfeitosTemporarios>` e concatena. Hoje uma fonte (ajustes); o BE-19 acrescenta a das condições sem mexer no cálculo.

## Mudanças
1. **Coluna `ajuste`** em `FichaAtributo`, `FichaAptidao`, `FichaBonus`, `FichaVida`, `FichaEssencia`, `FichaAmeaca`:
   `@Builder.Default @Column(name="ajuste") private Integer ajuste = 0;` **anulável**, sem `@Min`, nulo vale 0. Entra nos `recalcularTotal()` de atributo, aptidão, bônus e essência.
2. **`FichaCalculationService`**
   - Manter a assinatura atual de `recalcular` delegando para a nova, que recebe `List<EfeitoTemporario>` no fim (assim os testes atuais não mudam).
   - Depois do passo 5 (itens) e antes dos totais: zerar todos os `ajuste`; para cada efeito, somar no alvo (mapas por `configId`, como nos itens) e `origens.adicionar(alvo, efeito.origem(), efeito.nome(), efeito.valor())`. Alvo que a ficha não tem: ignorar. `AMEACA` soma em `FichaAmeaca.ajuste`.
   - `calcularVidaTotal`, `calcularEssenciaTotal`, `calcularAmeacaTotal`: somar `ajuste`.
   - **Piso zero** em vida total, essência total, ameaça e vida de membro (`Math.max(0, …)`). Quando o piso agir em vida, essência ou ameaça, registrar origem `OUTROS` "Mínimo zero" com o quanto faltava, para a soma fechar. Atributo, aptidão e bônus podem ficar negativos.
   - **Vida atual não muda por penalidade temporária.** `ajustarAtual` fora do rascunho passa a ser `min(atual, teto)`, com `teto` = o total que a ficha teria sem os efeitos temporários **negativos**:
     - vida: `total − min(0, vida.ajuste) − min(0, ajuste do atributo VIG)`;
     - essência: `total − min(0, essencia.ajuste) + floor((vig − min(0,aVig) + sab − min(0,aSab))/2) − floor((vig+sab)/2)`.
     Bônus temporário que acaba continua cortando o atual. Rascunho fica como está.
3. **Leitura mostra o corte:** `FichaVidaService.getEstadoCombate` e `FichaResumoService` devolvem `min(atual, total)` para vida e essência (o gravado não muda).
4. **`FichaVidaService.aplicarAcoes` (BE-10):** quando o efeito real de `VIDA`, `ESSENCIA` ou `MEMBRO` for 0, não escrever o campo atual. Sem isso, um +1 com penalidade ativa grava o total reduzido por cima do atual.
5. **`model/enums/TipoOrigem`:** `PONTOS, NIVEL, RACA, CLASSE, VANTAGEM, ITEM, FORMULA, GLORIA, AJUSTE, CONDICAO, OUTROS`.
6. **Ameaça ganha origens:** `OrigensFichaResponse` ganha `Numero ameaca` no fim; `AmeacaPreview` ganha `origens`. Parcelas: Nível, Renascimentos, Itens, Títulos, Outros, ajustes. `FichaPreviewService.origensDosGravados` preenche.
7. **Preview:** `AtributoPreview`, `AptidaoPreview`, `BonusPreview`, `VidaPreview`, `EssenciaPreview`, `AmeacaPreview` ganham `ajuste` (campo novo no fim). `calcularEmMemoria` passa os efeitos temporários. `recalcular` do `FichaService` idem.
8. **Ajuste do Mestre**
   - `model/FichaAjuste extends BaseEntity`, tabela `ficha_ajustes`: `ficha` (ManyToOne), `alvo` (STRING 12), `alvo_config_id` nulo, `valor` int, `nome` varchar(80), `categoria` (STRING 10: `enum CategoriaAjuste { GLORIA, OUTROS }`).
   - `repository/FichaAjusteRepository`, `service/FichaAjusteService implements FonteEfeitosTemporarios` (origem `GLORIA` ou `AJUSTE` pela categoria).
   - Para não haver ciclo com `FichaService`, a fonte (leitura) fica em `AjustesDaFichaFonte` (só repositório) e o CRUD em `FichaAjusteService`, que chama `fichaService.recalcularFicha`.
   - `controller/FichaAjusteController`: `GET /api/v1/fichas/{id}/ajustes` (MESTRE/JOGADOR, mesma regra de leitura de `FichaItemService.verificarAcessoLeitura`); `POST`, `PUT /{ajusteId}`, `DELETE /{ajusteId}` só Mestre do jogo.
   - Escrita: `fichaRepository.findByIdParaAlterar` antes de qualquer leitura. Ficha MORTA ou ABANDONADA → 422 "Esta ficha está encerrada e não recebe ajustes.".
   - Request `{alvo, alvoConfigId, valor, nome, categoria}`: `valor` ≠ 0 entre −999 e 999; `nome` obrigatório até 80; `categoria` padrão OUTROS; alvo de outro jogo ou excluído → 422.
   - Response `{id, alvo, alvoConfigId, alvoNome, valor, nome, categoria, criadoPor, criadoEm}`; alvo excluído: `alvoNome` "(excluído)".
   - `FichaService.copiarSubRegistros`: copiar os ajustes ao duplicar.
9. **Dado por vantagem**
   - `VantagemEfeito`: `@Column(name="dado_nome", length=60) String dadoNome; @Column(name="dado_faces", length=100) String dadoFaces; @Column(name="dado_reinicia") Boolean dadoReinicia;` todos anuláveis.
   - Os três campos (nulos por padrão) em `CriarVantagemEfeitoRequest`, `VantagemEfeitoResponse`, `VantagemEfeitoDefault`, `VantagemEfeitoExport` (arquivo antigo continua importando), `VantagemEfeitoService.criar`, `ConfigExportImportService`, `JogoDuplicacaoService`, `GameConfigInitializerService.buildVantagemEfeito`.
   - Validação (só `DADO_UP`; nos outros tipos gravar nulo): `dadoFaces` = 1 a 20 inteiros de 2 a 100 separados por vírgula, senão 422.
   - Novo `service/DadosVantagemService.daFicha(Long fichaId)` (usa `findByFichaIdWithEfeitos`, nada gravado):
     - sequência = `dadoFaces`, ou, se nulo, as faces dos `DadoProspeccaoConfig` do jogo por `ordemExibicao` (comportamento de hoje); sem nenhuma, sem dado;
     - nível `n`, tamanho `L`: sem reinício `1D{seq[min(n,L)−1]}`; com reinício `voltas = (n−1)/L`, `resto = seq[(n−1)%L]`, texto `1D{resto}` se `voltas=0`, senão `{voltas}D{último} + 1D{resto}`;
     - `proximo`: o primeiro nível `> n` e `≤ nivelMaximo` cujo texto muda; nulo se não há;
     - `nome` = `dadoNome` ou o nome da vantagem. Vantagens com o mesmo `nome` (sem caixa) formam um dado só: vale o de maior soma de faces, com o `proximo` dele, e **todas** mostram esse.
   - `FichaVantagemResponse` ganha `dados: [{nome, dado, proximoDado, proximoNivel, proximaVantagem}]` (lista vazia sem dado). `FichaEstadoCombateResponse` ganha `dados` (um por nome).
10. **Padrão de jogo novo** (`DefaultVantagensProvider`)

    | Vantagem | dadoNome | faces | reinicia |
    |---|---|---|---|
    | VTCO | Dano ofensivo | 3,4,5,6,7,8,9,10 | sim |
    | VTCD | RD natural (contusão) | 3,4,5,6,7,8,9,10 | sim |
    | VTM | Dano mágico | 3,4,5,6,7,8,9,10 | sim |
    | VCFM (efeito DADO_UP novo) | Força máxima | 3 | não |
    | VDM | Força máxima | 4,5,6,7,8,9 | não |
    | VTEN (efeito DADO_UP novo) | Tenacidade | 3 | não |
    | VDV | Tenacidade | 4,5 | não |

## Testes a escrever primeiro
`service/FichaAjusteIntegrationTest`:
1. +2 em Vigor → total do atributo +2, vida total +2, bônus que usa VIG refeito; recalcular três vezes dá o mesmo; `outros` igual a antes.
2. Um ajuste em cada um dos 6 alvos; a soma das origens fecha em todos, com o nome e GLORIA/AJUSTE; preview `{}` e resumo iguais.
3. Editar e retirar: os números voltam exatos.
4. Vida 18/18, −5 de vida: total 13, leitura 13/13, retirado volta a 18/18. O mesmo com −5 em VIG.
5. +5 de vida, atual 23, retirado: 18/18.
6. Penalidade maior que o total: vida 0, origens somam 0; atributo fica negativo.
7. `aplicarAcoes` +1 com penalidade e atual no teto: não grava.
8. Jogador cria → 403; lê o da própria ficha; não lê o de outro; ficha morta → 422.
9. Duplicar leva o ajuste.

`service/DadosVantagemServiceIntegrationTest`: VTCO nível 1 = 1D3, próximo 2 → 1D4; nível 8 = 1D10; nível 9 = 1D10 + 1D3; VCFM sozinha = 1D3; com VDM 1 = 1D4 nas duas; efeito sem faces usa os dados do jogo; nível máximo sem próximo.
Também: `VantagemEfeitoServiceIntegrationTest` (faces inválidas 422), exportar/importar e duplicar jogo levam os três campos.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as novas, `FichaCalculationServiceTest` (ou as classes `FichaCalculationService*`), `FichaPreviewServiceIntegrationTest`, `FichaOrigensIntegrationTest`, `FichaVidaService*`, `FichaAcoesSessao*`, `ConfigExportImportServiceIntegrationTest`, a de duplicação e a do `GameConfigInitializerService`. No `rpg-qa-postgres`, database próprio, subir sobre banco povoado e conferir colunas e tabela novas.

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de exemplo de ajustes e de `dados`.

## Ordem e conflitos
Ordem: BE-13 → BE-10 → **BE-17A** → BE-20 C (Heráldica) → BE-18A → BE-19A.

| Pacote | Onde | Como tratar |
|---|---|---|
| BE-13 | cálculo, preview, origens | base obrigatória |
| BE-10 | `FichaVidaService`, `findByIdParaAlterar` | base obrigatória (item 4) |
| BE-20 C | `FichaCalculationService`, `DefaultVantagensProvider`, `VantagemEfeito*` | depois deste. São do BE-20 C: `@Min(0)` de `FichaEssencia.vantagens`, `ClasseBonus`, `ClasseAptidaoBonus`, `TipoVantagem`. O piso zero é deste pacote |
| BE-6 | `FichaCalculationService`, `FichaVidaService` (VIG/SAB escolhíveis) | quem vier depois usa o atributo configurado no teto do item 2 |
| BE-14A | `ConfigExportImportService`, `JogoDuplicacaoService`, `FichaService.copiarSubRegistros` | rebase simples |

Publicar junto com o [FE-34](FE-34.md).

## Decisões tomadas (regra em dúvida; o dono pode trocar)
- "Reinicia no D3 após D10" = guarda o D10 e começa outro dado (nível 9 = 1D10 + 1D3). O glossário dá outro exemplo (d3, d4, d6, d8, d10); vale o texto das vantagens padrão, e o Mestre edita a sequência.
- Jogo já criado: efeitos sem sequência usam os dados do jogo, como hoje.
