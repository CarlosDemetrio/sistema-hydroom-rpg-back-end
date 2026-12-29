# UX-JOGADOR-2 · Pacotes de construção

Origem: `achados/UX-JOGADOR-2.md`. As Partes 1 e 2 estão liberadas: o dono aprovou a Parte 2 ("pode fazer todos").

**Base lida.** Servidor em `wt-be-juncao` (a pasta está em 7779c61f, que contém 78f73bc4). Telas em `wt-fe-juncao` (9b622f4a). Tudo aqui foi lido no código. Só foram provados com o servidor no ar: ficha morta aceita trocar nome, atributos e pôr item; ficha ativa aceita redistribuir pontos.

## 1. Ordem e divisão

São 5 pacotes de servidor (S) e 6 de telas (T). Nenhum arquivo pertence a dois pacotes que andem juntos.

| Pacote | O que entrega | Começa depois de | Tamanho |
| --- | --- | --- | --- |
| S0 | As 6 regras novas gravadas, exportadas, importadas e copiadas | nada | médio |
| S1 | Ficha encerrada, redistribuir pontos, número da sorte, curar tudo, favoritas, texto das condições | S0 | grande |
| S2 | Itens e dinheiro: Comprei ou Ganhei, somar dinheiro, esconder itens | S0 | grande |
| S3 | Usar como retrato, "Para quê?" da prospecção | S0 | pequeno |
| S4 | Requisito por bônus e requisitos do texto | S0 e S1 | grande |
| T0 | Modelos, Regras do jogo e todos os textos de ajuda | S0, t2a, t2b | médio |
| T1 | Sessão | T0, S1 | grande |
| T2 | Mochila: adicionar, passar, dinheiro | T0, S2 | grande |
| T3 | Ficha aberta, habilidades, assistente | T0, S1 | grande |
| T4 | Imagens e prospecção | T0, S3 | médio |
| T5 | Requisito por bônus e "aplicar com um toque" | T0, S4 | médio |

- S1, S2 e S3 andam juntos. T1 a T5 andam juntos.
- **Um dono por arquivo comum.** `ajuda.textos.ts`, `ficha.model.ts`, `condicao.model.ts` e `partes-jogo.service.ts` são só do T0. Os outros usam o que ele deixou pronto.
- Servidor no ar antes das telas. Todo campo novo é opcional na tela: com servidor antigo, a tela fica como hoje.

### Onde cruza com `feat/fe-189-t2a-ficha` e `feat/fe-189-t2b-sessao`

Nenhum T começa antes de as duas entrarem na base. Cada T parte da base já com elas.

| Arquivo | Quem mexe lá | Nosso pacote |
| --- | --- | --- |
| `ajuda.textos.ts` | as duas | T0 |
| `ficha-sessao-tab.component.ts` | t2b | T1 |
| `ficha-item-adicionar-dialog.component.ts` | t2a (já criou `soPeloMestre`, `podeAdicionarItem` e o cadeado) | T2 |
| `ficha-equipamentos-tab`, `ficha-item.model.ts`, `ficha-item.service.ts` | t2b | T2 |
| `ficha-detail.component.ts` | as duas | T3 |
| `ficha-habilidades.component.ts` | t2a (`soDoItem`, `pelosItens`: manter) | T3 |
| `ficha-wizard.component.ts` | t2a | T3 |
| `dashboard-mestre.component.ts` | t2b | T4 |

Não cruzam: galeria, prospecção, passar item, carteira, corpo, Glória, faixa da mesa, NPC travado, Regras do jogo.

## 2. Vale para todos

**Repo, branch e worktree:** uma worktree por pacote, criada pelo Orquestrador. `wt-be-juncao` e `wt-fe-juncao` não se editam.

**Não mudar:** nada fora do pacote. Rolagem no aplicativo não muda ficha. XP é do Mestre. Vantagem só se desfaz no rascunho. De NPC, o jogador vê só nome e imagens. Ficha não se apaga.

**Banco sem migração manual:** coluna nova é sempre anulável, com comentário "Nulo é X", e X é o comportamento de hoje. Valor novo em enum já gravado é aceito por `ListasDoBancoMigration`, que atualiza a lista sozinha. Não escrever SQL.

**Verificação do servidor** (um por vez, na fila; repetir com as classes do pacote):
```
scripts/qa/testar.sh NomeDaClasse OutraClasse
scripts/qa/um-teste.sh ./mvnw -q test        # suíte, só no fim
```
**Verificação das telas:**
```
scripts/qa/testar.sh src/app/caminho/arquivo.spec.ts
npm run lint
scripts/qa/um-teste.sh npx ng build > build.log   # sozinho, nunca dentro de sh -c
```
Se a worktree de telas não tiver `scripts/qa`, usar o caminho completo do script do servidor.

**Pronto quando:** testes verdes e `jev-decide gate` COMPLETE ≥ 0,90. Tela aceita em 390 px antes do computador, toques de 44 px, e conferida com `PADROES-UI.md`.

**Se algo não bater com o pacote: PARE e reporte. Não improvise.**

**Entrega:** hash, `diff --stat`, saída dos comandos e veredito do gate.

---

## 3. Rotas de escrita da ficha com ficha morta ou abandonada

Raiz: `/api/v1/fichas/{id}`. "Hoje" é o que o código faz.

### Aceitam do jogador hoje: passam a recusar só o jogador

| Rota | Função | Pacote |
| --- | --- | --- |
| `PUT /` (a descrição vai à parte, ver abaixo) | `FichaService.atualizar` | S1 |
| `PUT /atributos` | `FichaService.atualizarAtributos` | S1 |
| `PUT /aptidoes` | `FichaService.atualizarAptidoes` | S1 |
| `PUT /numero-sorte` | `FichaService.definirNumeroSorte` | S1 |
| `PUT /completar` | `FichaService.completar`: **se nada faltar, grava ATIVA. O jogador traz o personagem morto de volta.** Lido, não testado | S1 |
| `PUT /aparencia` | `FichaAparenciaService.salvar` | S1 |
| `PUT /vida` | `FichaVidaService.atualizarVida` | S1 |
| `POST /vantagens`, `PUT /vantagens/{vid}` | `FichaVantagemService` | S1 |
| `PUT /titulos/exibido` | `FichaTituloService.exibir` | S1 |
| `POST /itens`, `POST /itens/kit`, equipar, desequipar, `DELETE /itens/{iid}` | `FichaItemService` | S2 |
| `POST /prospeccao/usar`, `DELETE /prospeccao/ganhos/{gid}` | `ProspeccaoService` | S3 |

### Ficam abertas ao jogador, porque são do Diário

Anotações (criar, mudar, excluir), imagens (enviar, mudar, excluir) e a descrição, que aparece dentro de Anotações (`FichaService.atualizarDescricao`).

### Já recusam hoje, Mestre incluído: não mexer

Ações da Sessão (cada uma volta recusada, sem derrubar o lote), dinheiro e troca de moedas, habilidades, gastar item e desfazer o gasto, "Tirei 20", aplicar condição, ajuste de Glória, XP, renascimento e ascensão, efeito próprio de item, reabrir criação, mudar status. Passar item: jogador recusado na origem encerrada; destino encerrado recusado para todos. Retirar condição: o jogador não pode, o Mestre pode. Mesa: exige ficha ativa.

### Só do Mestre: ficam como estão

Insólitus, tags, visibilidade, saldo de prospecção, conceder, confirmar e reverter, restaurar estado, item customizado, desgaste, dádivas de item, criar e excluir título, criar companheiro, excluir NPC, dano pela mesa.

### Não gravam nesta ficha

`POST /preview`. `POST /duplicar` cria outra ficha, em rascunho, e a original não muda: continua permitido.

"O Mestre continua podendo tudo" quer dizer **tudo o que ele pode hoje**. O que hoje também o recusa não foi liberado.

---

# SERVIDOR

Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

## PACOTE UXJ2-S0 · As seis regras novas

**Objetivo:** as Regras do jogo guardam, devolvem, exportam, importam e copiam seis escolhas novas, sem mudar nenhum jogo existente.

**Não mudar:** nenhum comportamento da ficha. Este pacote só guarda as escolhas. Ligar uma delas não recalcula ficha.

| Campo (igual em todos os lugares) | Tipo e coluna | Nulo (jogo existente) | Jogo novo |
| --- | --- | --- | --- |
| `jogadorRedistribuiPontos` | Boolean, `jogador_redistribui_pontos` | verdadeiro | **falso** |
| `modoPegarItem` | enum `ModoPegarItem { LIVRE, PAGANDO, SO_O_MESTRE }`, `modo_pegar_item`, length 20 | LIVRE | LIVRE |
| `jogadorSomaDinheiro` | Boolean, `jogador_soma_dinheiro` | verdadeiro | verdadeiro |
| `jogadorCuraTudo` | Boolean, `jogador_cura_tudo` | verdadeiro | verdadeiro |
| `jogadorVeItensDoMestre` | Boolean, `jogador_ve_itens_do_mestre` | verdadeiro | **falso** |
| `numeroSorteTravado` | Boolean, `numero_sorte_travado` | falso | falso |

**Mudanças.** O modelo a copiar é `jogadoresPassamItens`:
- `model/enums/ModoPegarItem.java`: criar.
- `model/RegrasJogo.java`: 6 campos anuláveis, com o comentário "Nulo é …".
- `service/PartesDoJogo.java`: 6 componentes **no fim** do record. Em `TUDO`: `true, ModoPegarItem.LIVRE, true, true, true, false`.
- `service/PartesDoJogoService.java` (~67): `!Boolean.FALSE.equals(...)` nos quatro que nascem verdadeiros, `Boolean.TRUE.equals(...)` na trava, e `LIVRE` se nulo no enum.
- `dto/request/AtualizarRegrasJogoRequest.java` e `dto/response/RegrasJogoResponse.java`: os 6 no fim. Na resposta, eles vêm antes de `aberta`; ajustar `comMesa`.
- `service/RegrasJogoService.java`: `buscar` devolve os 6. `atualizar` ganha um `mudaX` por campo, somado na condição do `if` grande, com o `set` dentro. **Não** somar em `mudaCalculo`.
- `dto/response/ConfigExportResponse.java`, record `RegrasExport` (~113): os 6 no fim, com "Nulo em arquivo antigo: a escolha do jogo fica como está". Ajustar o construtor curto, que ganha 6 `null`.
- `service/ConfigExportImportService.java`: exportar (~510) e importar (~1047).
- `service/JogoDuplicacaoService.java`, `copiarRegras` (~204): copiar os 6 como estão, **nulo continua nulo**.
- `service/GameConfigInitializerService.java`, `criarRegras` (~356):
```java
.jogadorRedistribuiPontos(false)
.jogadorVeItensDoMestre(false)
```
- `service/FichaVidaService.java`, junto de `recusaDeEncerrada` (~704), para S1, S2 e S3 usarem:
```java
/** Ficha morta ou abandonada é só leitura para o jogador; o Mestre segue podendo. */
static void exigirAbertaParaJogador(Ficha ficha, boolean mestre) {
    String recusa = mestre ? null : recusaDeEncerrada(ficha);
    if (recusa != null) {
        throw new BusinessException(recusa);
    }
}
```
- Os testes que chamam os construtores destes records só ganham os argumentos novos (`null`, ou o valor de `TUDO`).

**IA:** nada a construir. `consultar_cadastros` com tipo REGRAS e `explicar_jogo` leem a exportação, então os campos aparecem sozinhos. A IA continua sem poder mudar Regras do jogo, como hoje.

**Teste a escrever primeiro:** `PartesDoJogoIntegrationTest`
1. Dado um jogo sem linha de regras, quando busco, então vêm verdadeiro, LIVRE, verdadeiro, verdadeiro, verdadeiro, falso.
2. Dado um jogo recém-criado, então `jogadorRedistribuiPontos` e `jogadorVeItensDoMestre` são falsos.
3. Dado que gravo cada um dos 6, quando releio, então volta o gravado, e nenhuma ficha foi recalculada.

`ConfigExportImportServiceIntegrationTest`: exportar e importar leva os 6; arquivo sem os campos não muda nada. `JogoDuplicacaoServiceIntegrationTest`: copia os 6, e um nulo continua nulo.

**Verificação:** `testar.sh PartesDoJogoIntegrationTest ConfigExportImportServiceIntegrationTest JogoDuplicacaoServiceIntegrationTest`.

---

## PACOTE UXJ2-S1 · A ficha

**Objetivo:** o jogador não muda ficha encerrada, e as regras de pontos, sorte e cura valem no servidor.

**Não mudar:**
- O Mestre, em tudo.
- `verificarAcessoEscrita` de `FichaVidaService`: ações da Sessão, condições e habilidades passam por ela. Uma trava ali derrubaria o lote guardado sem internet.
- A leitura da aparência, que usa o mesmo `conferirAcesso`.

**Mudanças:**

1. **Ficha encerrada.** `FichaService.verificarAcessoEscrita(Ficha)` (~1763) hoje não devolve nada. Passa a devolver `boolean` (é o Mestre?). Chamar `FichaVidaService.exigirAbertaParaJogador(ficha, mestre)` logo depois dela em `atualizar`, `definirNumeroSorte`, `completar`, `atualizarAtributos` e `atualizarAptidoes`. **Não** chamar em `atualizarDescricao`.
   - `FichaVantagemService.verificarAcessoEscrita` (~902): só `comprar` (~116), `aumentarNivel` (~221) e o chamador ~477 a usam. A trava entra no fim dela, porque o Mestre já saiu com `return` antes.
   - `FichaTituloService.exigirEscrita` (~195): idem.
   - `FichaAparenciaService.salvar`: depois de `boolean mestre = conferirAcesso(ficha);` (~76).
   - `FichaVidaService.atualizarVida` (~122): depois de `verificarAcessoEscrita`, calculando o Mestre como em `podeEscrever`.
2. **Redistribuir pontos.** Vale quando: não é Mestre, status diferente de RASCUNHO e `!partes.jogadorRedistribuiPontos()`.
   - `atualizarAtributos`: guardar base e nível de cada linha antes do `set`. Se algum dos dois diminuir, `BusinessException("Neste jogo, só o Mestre tira pontos já distribuídos: Força.")`, com os nomes separados por vírgula.
   - `atualizarAptidoes`: o mesmo com `base`, usando o mapa `antes`, que já existe.
   - Subir continua como hoje. Quem está em rascunho ou teve a criação reaberta é livre.
3. **Número da sorte travado.** Em `definirNumeroSorte`, depois do teste de "mesmo número": se `numeroSorteTravado`, não é Mestre, status diferente de RASCUNHO e `ficha.getNumeroSorte() != null`, recusar com "Neste jogo, só o Mestre muda o número da sorte depois de escolhido." Vale para trocar e para tirar.
4. **Curar tudo.** Em `FichaVidaService.aplicar`, junto do teste de encerrada (~347): `CURAR_TUDO` de quem não é Mestre, com a regra desligada, devolve `recusada(acao, "Neste jogo, só o Mestre cura tudo.", combate.vida())`. Não lançar erro. Ação já gravada continua devolvendo o que gravou. Curar um valor e desfazer ficam livres.
   - `FichaEstadoCombateResponse`: `boolean podeCurarTudo` no fim.
5. **Favoritas.** `model/FichaAptidao.java`: `Boolean favorita`, anulável, "Nulo é falso".
   - Rota `PUT /fichas/{id}/aptidoes/{aptidaoConfigId}/favorita`, corpo `{ "favorita": true }`, resposta 204, no controller das aptidões da ficha.
   - `FichaService.marcarAptidaoFavorita`: `findByIdParaAlterar`, acesso de escrita, trava de encerrada, parte APTIDOES ligada. **Sem** `exigirMestreEmCompanheiro` e **sem** recalcular. A quinta: "Você já tem 4 favoritas. Tire uma antes."
   - `FichaEstadoCombateResponse`: `List<Long> aptidoesFavoritas` (ids de `aptidaoConfig`), em ordem de id da linha.
   - `FichaService` (~1529), cópia da ficha: levar `favorita`.
6. **Condição antes de aplicar.** `CondicaoAplicavelResponse(condicaoId, nome)` ganha `descricao, duracaoTipo, duracaoRodadas, danoPorRodada, efeitos`, este do tipo `List<FichaCondicaoResponse.Efeito>`. Em `CondicoesDaFicha.aplicaveis` (~86), usar o `efeitos(c, 1, partes, nomes)` que já existe, com `nomes` de `NomesDosAlvos.doJogo(jogoId)`. `POST` de aplicar já aceita `duracaoTipo` e `rodadas`: não mexer.

**Teste a escrever primeiro:** `FichaEncerradaSoLeituraIntegrationTest` (novo). Dado um jogador dono de ficha MORTA (repetir com ABANDONADA), quando chama cada rota de S1 da seção 3, então recebe "Esta ficha está morta e não recebe mudanças." e nada mudou no banco. O mesmo com o Mestre passa. `completar` pelo jogador não devolve ATIVA. Descrição e anotação continuam gravando.

Depois:
- `FichaServiceIntegrationTest`: regra desligada, ficha ativa, tirar 1 de Força recusa e subir passa; em rascunho passa; Mestre passa; com a regra ligada, passa como hoje. Trava da sorte: a primeira escolha passa, a segunda não. Quinta favorita recusada. Cópia leva favoritas.
- `FichaAcoesSessaoIntegrationTest`: lote com dano + CURAR_TUDO, regra desligada: o dano vale, o curar volta recusado.
- `FichaCondicaoIntegrationTest`: aplicáveis trazem duração e efeitos com nome.

**Verificação:** `testar.sh FichaEncerradaSoLeituraIntegrationTest FichaServiceIntegrationTest FichaAcoesSessaoIntegrationTest FichaCondicaoIntegrationTest FichaVantagemCriacaoIntegrationTest FichaAparenciaIntegrationTest FichaTituloIntegrationTest FichaVidaServiceIntegrationTest`.

---

## PACOTE UXJ2-S2 · Itens e dinheiro

**Objetivo:** o jogador diz se comprou ou ganhou, a compra sai do dinheiro numa gravação só, e itens que só o Mestre dá podem ficar escondidos.

**Não mudar:** kit inicial da criação, item customizado, passar item, vender ou devolver (não existe e não entra), trocar moedas. O Mestre continua sem limite.

**Mudanças:**

1. **Ficha encerrada** em `FichaItemService`: chamar `exigirAbertaParaJogador` em `adicionarItem`, em `adicionarKit` e dentro de `verificarAcessoEscritaItem` (equipar, desequipar, excluir). **Não** pôr em `verificarAcessoEscrita`: a carteira e o kit inicial a usam, e a carteira precisa responder antes a pedido repetido.
2. **Comprei ou Ganhei.**
   - `model/enums/FormaDePegar { GANHEI, COMPREI }`.
   - `FichaItemAdicionarRequest` e o pedido do kit: `FormaDePegar forma` e `@Size(max = 40) String compraId`, opcionais, no fim.
   - Regra, só para quem não é Mestre:

| Modo | GANHEI ou sem forma | COMPREI |
| --- | --- | --- |
| LIVRE | entra, como hoje | desconta |
| PAGANDO | recusa: "Neste jogo, o jogador compra o item." | desconta |
| SO_O_MESTRE | recusa: "Neste jogo, só o Mestre entrega itens." | recusa igual |

   - O Mestre pode usar os dois em qualquer modo. Sem forma, é GANHEI.
   - As recusas de raridade e de "Só o Mestre entrega este item." continuam valendo antes.
   - Compra, tudo na mesma transação e **antes** de criar a linha: `findByIdParaAlterar`; se `compraId` já está em `ficha_moeda_movimentos`, `ConflictException("Esta compra já foi registrada.")`; achar a moeda com `precoCatalogo`; `lancamentos.travar`; conferir; `lancamentos.lancar(fichaId, moedaId, -total, TipoMovimentoMoeda.GASTO, compraId, "Comprou 2 Adaga", autor)`. O motivo é cortado em 200 letras.
   - Injetar `CarteiraLancamentos`, **não** `CarteiraService`, que já depende de `FichaItemService`.
   - Total = `valor × quantidade`, em `long`. No kit, a soma das peças.
   - Recusas: sem `compraId`, "Falta o número da compra."; jogo sem moeda de preço, "Este jogo não tem moeda para os preços."; item ou peça sem preço, "Adaga não tem preço. Peça ao Mestre."; sem saldo, **"Faltam 40 de Prata: custa 60 e você tem 20."** Preço zero entra sem lançamento.
   - Desconta só da moeda dos preços. Não troca moedas sozinho.
3. **Somar dinheiro.** `CarteiraService.movimentar`, depois de `exigirAberta`: item com `valor > 0`, sem ser Mestre e com a regra desligada → "Neste jogo, só o Mestre põe dinheiro." Gastar e trocar seguem livres. `CarteiraResponse` ganha `boolean podeSomar` no fim.
4. **Esconder o que só o Mestre dá.** Vale quando quem pede não é Mestre e `!jogadorVeItensDoMestre`. Escondido é o item de raridade com `podeJogadorAdicionar = false` **ou** com `soOMestreEntrega()`.
   - `ItemConfigRepository.findByJogoIdWithFilters`: dois parâmetros, `soDoJogador` e `escondidos`:
```
AND (:soDoJogador = false OR (r.podeJogadorAdicionar = true AND i.id NOT IN :escondidos))
```
   `escondidos` são os ids com `soOMestreEntrega()`, calculados no serviço; lista vazia vira `List.of(-1L)`. O filtro é na consulta, para a contagem e as páginas baterem.
   - `ItemConfigController`: `listar` usa o filtro. `buscar`, `listarEfeitos` e `listarRequisitos` respondem 404 ao jogador para item escondido, **menos** se alguma ficha dele no jogo (companheiro incluído) tem o item, ou se o item está no equipamento inicial de classe ou raça do jogo.
   - `KitConfigController` listar: some o kit que tenha alguma peça escondida.
   - A mochila responde pela ficha, e não pelo catálogo: não mexer.
   - Antes de terminar, procurar outra rota de leitura do jogador que devolva `ItemConfig` do catálogo. Se achar uma fora desta lista, PARE e reporte.

**Teste a escrever primeiro:** `ComprarItemIntegrationTest` (novo)
1. Dado 100 de Prata e item de 60, quando compro 1, então o item entra, sobram 40 e o Extrato tem GASTO de 60 com "Comprou 1 …".
2. Dado 20 de Prata, então recusa com a frase exata, sem item e sem lançamento.
3. O mesmo `compraId` duas vezes gera um item e um lançamento.
4. Cada célula da tabela de modos, e o Mestre em todos.
5. Kit: soma das peças; uma peça sem preço recusa tudo.

`ItensEscondidosIntegrationTest` (novo): a lista e o total não contam os escondidos; 404 no detalhe; quem tem o item na mochila abre o detalhe; o Mestre vê tudo; com a regra em sim, igual a hoje. `FichaItemServiceIntegrationTest`: ficha encerrada recusa o jogador nas cinco rotas. Dinheiro: somar recusado, gastar aceito.

**Verificação:** `testar.sh ComprarItemIntegrationTest ItensEscondidosIntegrationTest FichaItemServiceIntegrationTest KitConfigServiceIntegrationTest KitConfigContratoIntegrationTest AbrirKitIntegrationTest PassarEGastarItemIntegrationTest`, mais a classe que hoje testa `CarteiraService`.

---

## PACOTE UXJ2-S3 · Retrato e prospecção

**Objetivo:** uma imagem já enviada vira o retrato, e o uso do dado de prospecção guarda para que foi.

**Não mudar:** envio de imagem, limite de 20, quem vê imagem de NPC. Imagem continua aberta em ficha encerrada. `listarGanhos` é leitura: não travar.

**Mudanças:**
- `AtualizarImagemRequest`: `TipoImagem tipoImagem`, opcional, no fim, mantendo o construtor de 2. Trocar o comentário que diz que o tipo não muda.
- `FichaImagemMapper.atualizarEntidade`: `@Mapping(target = "tipoImagem", ignore = true)`.
- `FichaImagemService`: extrair de `adicionar` o bloco que rebaixa o AVATAR anterior para `private void rebaixarRetrato(Long fichaId)` e usar nos dois. Em `atualizar`, se veio AVATAR e a imagem não é o retrato: travar com `findByIdParaAlterar`, rebaixar, promover.
  - Só promove. `GALERIA` no pedido: "Escolha outra imagem como retrato."
  - Imagem de NPC com `soDoMestre`: "Mostre a imagem aos jogadores antes de usar como retrato."
  - `avisarImagens` também avisa quem vê o NPC quando o retrato muda.
- `model/ProspeccaoUso.java`: `String motivo`, length 100, anulável. `UsarProspeccaoRequest`: `@Size(max = 100) String motivo` no fim. `ProspeccaoUsoResponse`: `motivo` no fim. `ProspeccaoService.usar` grava sem espaços sobrando, e vazio vira nulo; `toResponse` devolve.
- `ProspeccaoService.usar` (~93) e `desfazerGanho` (~255): `exigirAbertaParaJogador` depois de `verificarDonoOuMestre`, que passa a devolver se é o Mestre. Não em `listarGanhos` (~240).

**Teste a escrever primeiro:** `FichaImagemServiceIntegrationTest`: dado um retrato A e uma imagem B, quando promovo B, então B é AVATAR, A é GALERIA e só há um AVATAR; mudar só o título não mexe no tipo; NPC com imagem escondida recusa. `ProspeccaoServiceIntegrationTest`: motivo volta no histórico e nos pendentes do Mestre; sem motivo, nulo; ficha morta recusa o jogador e aceita o Mestre.

**Verificação:** `testar.sh FichaImagemServiceIntegrationTest ProspeccaoServiceIntegrationTest ProspeccaoDaSessaoIntegrationTest`.

---

## PACOTE UXJ2-S4 · Requisitos das vantagens

**Objetivo:** nos jogos novos, o requisito escrito no texto vale; nos existentes, o Mestre vê a lista e aplica o que quiser.

**Por que um tipo novo:** `TipoPreRequisito` não tem bônus, e 12 dos textos pedem Raciocínio, B.B.A, B.B.M ou Reflexo.

**Não mudar:** requisitos já cadastrados; ficha que já tem a vantagem; vantagem dada por classe ou raça, que não passa por requisito; descrições; requisito de aptidão (continua sem bônus).

### Todas as vantagens de fábrica com requisito só no texto

São 20. As de "Vantagem de Renascimento" já têm o requisito cadastrado e ficam fora.

| Sigla | Vantagem | O texto diz | Passa a exigir |
| --- | --- | --- | --- |
| VTL | Treinamento Lógico | Raciocínio (B.RAC) 5+ | BONUS RAC 5 |
| VTMA | Treinamento em Manipulação | Bônus Base Mágico (B.B.M) 8+ | BONUS BBM 8 |
| VAA | Ataque Adicional | Bônus Ofensivo 15+ | BONUS BBA 15 ou BBM 15 |
| VAS | Ataque Sentai | Raciocínio 5+ | BONUS RAC 5 |
| VCA | Contra-Ataque | Bônus Base 10+ | BONUS BBA 10 ou BBM 10 |
| VITC | Interceptação | Bônus Base 10+ | BONUS BBA 10 ou BBM 10 |
| VIH | Instinto Heroico | Bônus Ofensivo 18+ | BONUS BBA 18 ou BBM 18 |
| VDH | Deflexão Heroica | Bônus Ofensivo 18+ | BONUS BBA 18 ou BBM 18 |
| VISB | Instinto de Sobrevivência | Base Reflexos 7+ | BONUS REF 7 |
| VRA | Reflexos Aprimorados | Base Reflexos 7+ | BONUS REF 7 |
| VIN | Inteligência de Nyck | Base de Raciocínio (RAC) 7+ | BONUS RAC 7 |
| VMF | Memória Fotográfica | Raciocínio 10+ | BONUS RAC 10 |
| VSAG | Sentidos Aguçados | Sabedoria 3+ | ATRIBUTO SAB 3 |
| VSFE | Saúde de Ferro | Vigor 3+ | ATRIBUTO VIG 3 |
| VSRQ | Saque Rápido | Agilidade 10+ | ATRIBUTO AGI 10 |
| VCFM | Capacidade de Força Máxima | Desbloqueada a cada 10 em Força | ATRIBUTO FOR 10 |
| VTEN | Tenacidade | Desbloqueada a cada 10 em Vigor | ATRIBUTO VIG 10 |
| VDF | Destreza Felina | Desbloqueada a cada 10 em Agilidade | ATRIBUTO AGI 10 |
| VSG | Sabedoria de Gamaiel | Desbloqueada a cada 10 em Sabedoria | ATRIBUTO SAB 10 |
| VRE | Reflexos Especiais | Reflexo (B.REF) ou P.MAG 30+ | **fica só no texto** |

VRE: nenhum bônus de fábrica se chama P.MAG. Exigir só Reflexo barraria quem o texto libera.

**Como o bônus é medido:** total da ficha menos `itens` e menos `ajuste`. Assim, equipar algo emprestado ou ganhar uma condição não libera a compra. Entram base, vantagens, classe, Glória e outros. Dois do mesmo tipo valem como "ou", como já é hoje.

**Mudanças:**
- `TipoPreRequisito`: `BONUS("Bônus", "Requer valor mínimo em um bônus")` no fim.
- `Requisito`: `BonusConfig getBonus()`. `VantagemPreRequisito`: coluna `bonus_id`, `@ManyToOne` LAZY, anulável. `AptidaoRequisito`: devolve nulo, sem coluna. `AptidaoRequisitoService` recusa BONUS: "Aptidão não exige bônus."
- `AvaliadorRequisitos`: `Situacao` ganha `Map<Long, Integer> bonus`, lido de `FichaBonus` na conta acima. Um caso BONUS em `descrever` ("Raciocínio 5 (você tem 3)"), `verificarPreRequisito`, `excluido` e `alternativa`. O compilador aponta os `switch` que faltarem.
- `FichaVantagemService.semOQueRecomeca` (~659): excluir também BONUS, porque ele cai com os atributos ao renascer.
- `VantagemPreRequisitoRequest`, `Response` e o mapper: `bonusId`, `bonusNome`, `bonusSigla`. `VantagemConfiguracaoService.adicionarPreRequisito`: caso BONUS igual ao ATRIBUTO, com o bônus do mesmo jogo.
- `PreRequisitoExport`: `bonusNome` no fim. `ConfigExportImportService`: exportar (~347), importar (~1941, com `perdeuAlvo`, e ignorar se `valorMinimo` for nulo). `JogoDuplicacaoService.copiarPreRequisitos` (~550): religar o bônus.
- **IA:** `VantagemExecutor.ALVOS_DO_PRE_REQUISITO` ganha `Alvo.de(TipoCadastroIa.BONUS, "bonusId")`. Os campos aceitos saem do record de exportação.
- `VantagemPreRequisitoDefault`: componente `alvoSigla` no fim, com o construtor de 2 mantido. `DefaultVantagensProvider.getPreRequisitos`: as 19 da tabela. `GameConfigInitializerService` (~1047): ATRIBUTO e BONUS procuram o alvo por sigla em `atributoMap` e `bonusMap`; sem alvo, `log.warn` e pula.
- **Aplicar no jogo existente.** `service/RequisitosDoTextoService.java`, copiando `RenascimentoVantagensService` (trava do jogo, simular, repetir não duplica, id de fora recusa tudo). Rota ao lado de `exigirRenascimento` em `RegrasJogoController` (~122), só do Mestre: `@PostMapping("/requisitos-do-texto")`, irmã de `/renascimento/vantagens`, corpo `{ simular, vantagemIds }`.
  - Entra na lista a vantagem com a sigla da tabela, cuja descrição **ainda contém** a frase de fábrica, com o alvo existindo no jogo e sem requisito daquele tipo.
  - Resposta por vantagem: `id, nome, antes` ("Só no texto: Bônus Base 10+"), `depois` ("B.B.A 10 ou B.B.M 10", com os nomes do jogo), `personagensQueTem`, `personagensQueNaoCumprem`.
  - Gravar chama `eventos.regras(jogoId)` e não toca em `FichaVantagem`.
  - A lista vem de `DefaultVantagensProvider`, para não haver duas tabelas.

**Quem já comprou:** continua com a vantagem. Se não cumpre, aparece como irregular e não sobe de nível até cumprir, igual ao que já acontece no "Exigir renascimento".

**Teste a escrever primeiro:** `VantagemPreRequisitoPolimorficosIntegrationTest`: dado BONUS Raciocínio 5 e ficha com 3, comprar recusa com "Raciocínio 5 (você tem 3)"; com 5, compra; 3 mais 2 de item, recusa; B.B.A ou B.B.M, um basta.

Depois `RequisitosDoTextoIntegrationTest` (novo): jogo novo já exige as 19, e a simulação volta vazia; jogo com os requisitos removidos lista as 19 com antes e depois; simular não grava; aplicar duas vezes não duplica; descrição mudada pelo Mestre sai da lista; quem tinha a vantagem continua com ela; classe que dá Contra-Ataque continua dando. Exportar, importar, copiar jogo e proposta da IA levam o bônus.

**Verificação:** `testar.sh VantagemPreRequisitoPolimorficosIntegrationTest RequisitosDoTextoIntegrationTest VantagemPreRequisitoIntegrationTest ConfigExportImportServiceIntegrationTest JogoDuplicacaoServiceIntegrationTest PropostaCompostosIntegrationTest FichaVantagemCriacaoIntegrationTest`. A suíte inteira é obrigatória: testes que compram estas vantagens em jogo novo podem precisar de atributo maior. Ajustar o dado do teste, nunca a regra.

---

# TELAS

Raiz: `src/app`. `FD` = `features/jogador/pages/ficha-detail`.

## PACOTE UXJ2-T0 · Modelos, Regras do jogo e ajuda

**Objetivo:** o Mestre vê e muda as seis escolhas em Regras do jogo, cada uma com ajuda.

**Não mudar:** as regras que já estão na tela, a ordem delas e o texto delas.

**Mudanças:**
- `core/services/regras/partes-jogo.service.ts`: os 6 campos opcionais em `RegrasJogo` (~45), "servidor antigo não manda". Métodos por jogo, no molde de `subirRecupera(jogoId)`: `redistribui`, `modoPegarItem`, `numeroSorteTravado`. Sem resposta, valem os de jogo existente. Guardar em `Guardado`, para a ficha sem internet.
- `core/models/ficha.model.ts`: no estado de combate, `podeCurarTudo?: boolean` e `aptidoesFavoritas?: number[]`. Em `ProspeccaoUsoResponse`, `motivo?: string | null`.
- `core/models/condicao.model.ts`: `CondicaoAplicavel` ganha, opcionais, `descricao`, `duracaoTipo`, `duracaoRodadas`, `danoPorRodada`, `efeitos: { alvoNome; valor }[]`.
- `regras-config.component.ts`: no grupo "Na mesa", depois de "Jogadores passam itens entre si", com o mesmo desenho de `PASSAM`:

| Controle | Rótulo | Apoio |
| --- | --- | --- |
| interruptor | Jogador redistribui pontos | Desligado, depois de finalizar só o Mestre tira ponto de atributo ou aptidão. |
| três opções, no molde de `trocarModo` | Como o jogador pega item | Livre · Pagando · Só o Mestre |
| interruptor | Jogador põe dinheiro para si | Desligado, ele só gasta e troca. |
| interruptor | Jogador pode curar tudo | Desligado, ele ainda cura um valor por vez. |
| interruptor | Mostrar itens que só o Mestre dá | Desligado, eles somem do catálogo dos jogadores. |
| interruptor, só com o dado dos testes ligado | Travar o número da sorte | Ligado, depois de escolhido só o Mestre muda. |

  Campo ausente na resposta: o controle não aparece.
- `shared/ajuda/ajuda.textos.ts`: uma chave por controle (`config.regras.redistribuiPontos`, `.modoPegarItem`, `.somaDinheiro`, `.curaTudo`, `.itensDoMestre`, `.sorteTravada`), com título, texto e exemplo, no tamanho de `jogadoresPassamItens`. Mais: `ficha.item.comprei` (T2), `sessao.favoritas` (T1), `config.vantagens.requisitoBonus` (T5). Em `ficha.numeroSorte`, dizer que o Mestre pode travar.

**Teste a escrever primeiro:** `regras-config.component.spec.ts`: dado servidor que manda os 6, então aparecem 5 interruptores e 1 seletor com os valores; trocar cada um envia só aquele campo; erro volta ao valor de antes; servidor sem os campos não mostra nenhum. `partes-jogo.service.spec.ts`: padrões sem resposta. `ajuda.textos.spec.ts`: chaves novas.

**Critério na tela:** em 390 px, cada linha cabe sem cortar e o seletor de três opções não passa da largura.

---

## PACOTE UXJ2-T1 · Sessão

**Objetivo:** o jogador tem favoritas à mão, sabe o que a condição faz antes de aplicar, e toca no dano para abrir os dados montados.

**Não mudar:** a fila sem internet, os botões de vida e essência, a altura da barra de baixo, as "últimas usadas" de quem não tem favorita. A rolagem não muda ficha.

**Arquivos:** `FD/components/ficha-sessao-tab/ficha-sessao-tab.component.ts`, `shared/components/corpo/corpo.component.ts`, `shared/components/parcelas/gaveta-de-testes.component.ts`, `core/services/ultimas-aptidoes.service.ts`, `core/services/api/fichas-api.service.ts` e, novo, `core/calculo/dado-do-texto.ts`.

### 1. O dano abre os dados montados

**Só vira botão quando há um trecho de dado, e um só, sem conta com outra coisa.** O resto continua texto.

| Reconhece | Monta |
| --- | --- |
| `1D3`, `2d6`, `d8` | o próprio |
| `1D10 + 1D3` | os dois |
| `1d8+2`, `2d6 - 1` | com a soma |
| `2d6 de dano e impede recuperar vida`, `1D6 Corte`, `Recupera 3d6 de vida` | só o dado |
| `+1d4 de dano` | 1d4. O botão diz "Rolar 1d4"; o dano da arma é à parte |

| Fica texto | Por quê |
| --- | --- |
| `2D8 + FOR`, `FOR + 2d8`, `1d6x2` | conta que o texto não resolve |
| `Dano da arma + 1d6` | falta o dado da arma |
| `Recupera 1d4 ou causa 2d6`, `4d6 de dano, recupera 1d6` | são duas rolagens |
| `1d8 por nível`, `1d10 de dano por ferido`, `+2d6 por golpe` | falta saber quantas vezes ("por rodada" e "por turno" podem) |
| `2d6 +2 em Esquiva` | o +2 é de outra coisa |
| mais de 30 dados, soma acima de 999, lados fora de 2 a 1000 | passa do que a tela Dados aceita |
| texto sem dado | nada a rolar |

Função pronta, já rodada nos textos de fábrica: montou 146 dos 167 com dado em `habilidades-prontas.json` e 65 dos 99 em `habilidades-padrao.json`. Copiar como está:
```ts
import type { Mao } from './sorteio';

const CADEIA = /(?<![\p{L}\d])(\d{0,2})d(\d{1,4})(?:\s*[+−-]\s*(?:\d{0,2}d\d{1,4}|\d{1,3}(?!\d|\s*(?:de|em)\s)))*(?![\p{L}\d])/giu;

/** A mão que o texto pede, ou nulo se não dá para montar com certeza. */
export function lerDado(texto: string | null | undefined): Mao | null {
  const t = (texto ?? '').trim();
  const achados = [...t.matchAll(CADEIA)];
  if (achados.length !== 1) return null;
  const [trecho] = achados[0];
  const antes = t.slice(0, achados[0].index);
  const depois = t.slice(achados[0].index! + trecho.length);
  if (/\barma\b/i.test(t) || /\bou\b/i.test(t) || /\bpor (?!rodada|turno)/i.test(t)) return null;
  if (/[\p{L}\d)]\s*[+−*/×-]\s*$/u.test(antes)) return null;
  if (/^\s*[+−*/×-]/.test(depois) || /[+*/×]\s*\p{L}/u.test(t)) return null;

  const grupos = new Map<number, number>();
  let soma = 0;
  for (const m of trecho.matchAll(/([+−-]?)\s*(?:(\d*)d(\d+)|(\d+))/giu)) {
    const menos = m[1] === '−' || m[1] === '-';
    if (m[3]) {
      if (menos) return null;
      grupos.set(+m[3], (grupos.get(+m[3]) ?? 0) + +(m[2] || 1));
    } else soma += menos ? -m[4] : +m[4];
  }
  const total = [...grupos.values()].reduce((a, b) => a + b, 0);
  if (!total || total > 30 || Math.abs(soma) > 999) return null;
  if ([...grupos].some(([faces, quantos]) => faces < 2 || faces > 1000 || quantos < 1)) return null;
  return {
    grupos: [...grupos].map(([faces, quantos]) => ({ faces, quantos })).sort((a, b) => a.faces - b.faces),
    soma,
    vale: 'todos',
  };
}
```
- Onde: `{{ d.dado }}` em "Meus dados" e `{{ h.danoEfeito }}` nas habilidades. Com mão e `partes.ligada('ROLAR_DADOS', jogoDaFicha())`, vira botão de 44 px com o mesmo texto e ícone de dado; leitor de tela ouve "Rolar 2d6, dano de Corte de Vidro". Senão, o texto de hoje.
- O toque faz `rolagens.mao.set(mao)`, `rolagens.ultima.set(null)` e navega para `/dados`. Não rola sozinho. Voltar cai na aba Sessão.
- A tela Dados não muda: já diz "o resultado não muda nada na ficha".

### 2. Favoritas
- `ultimas` passa a ser: favoritas do estado (`aptidoesFavoritas`) que ainda existem na ficha, até encher os lugares (2 no celular, 4 no computador), e o resto pelas últimas usadas, sem repetir. Sem favoritas, igual a hoje.
- `UltimasAptidoesService.ids(...)`: parâmetro opcional `primeiro: number[] = []`. `usar` não muda.
- Em `app-gaveta-de-testes`: entrada `favoritas` (nula: sem estrela) e saída `favoritar`. Estrela de 44 px à esquerda do nome, `aria-pressed`, "Marcar Furtividade como favorita". A Sessão chama a rota, muda a estrela na hora e desfaz se falhar, mostrando a frase do servidor. Sem internet ou só leitura: sem estrela.
- `fichas-api.service.ts`: `favoritarAptidao(fichaId, aptidaoConfigId, favorita)`.

### 3. Condição antes de aplicar
- Na gaveta "Adicionar condição", o toque no nome abre a condição ali mesmo, com voltar para a lista: descrição, o que muda ("Agilidade −2"), "3 de dano por rodada", e "Quanto dura": Por algumas rodadas (com quantas), Até descansar, Até retirar. Vem marcado o da condição.
- Botão "Aplicar Amedrontado". `aplicarCondicao(id, duracaoTipo, rodadas)` manda a duração só se foi mudada. Com rodadas vazias ou menores que 1, o botão espera e diz "Diga por quantas rodadas."
- Servidor antigo, sem `duracaoTipo`: o toque aplica direto, como hoje.

### 4. Curar tudo
Com `podeCurarTudo === false` e sem ser Mestre: some do menu (~1292) e dos botões do computador (~519). Ação recusada na volta da internet mostra a frase do servidor, como as outras.

### 5. Membros sem vida própria
`CorpoComponent`: membros com `vida <= 0` saem da lista de opções e viram uma linha: "Sem vida própria neste nível: Cabeça, Braço direito…". Tocar neles no desenho não escolhe. O escolhido continua na lista mesmo com vida 0. Com todos sem vida, só a linha e "Corpo todo", se houver.

### 6. Barra de baixo
O vazio à esquerda é a vida, que fica invisível quando o cartão está à vista. `.no-cartao` passa a `position: absolute; visibility: hidden`, e a `.linha` ganha a altura mínima que tem hoje. A mensagem fica à esquerda e **a altura não muda** quando a vida aparece.

**Teste a escrever primeiro:** `core/calculo/dado-do-texto.spec.ts` com todas as linhas das duas tabelas. Depois `ultimas-aptidoes.service.spec.ts` (favoritas primeiro, sem repetir, favorita que saiu do jogo ignorada), `corpo.component.spec.ts`, `gaveta-de-testes` e `ficha-sessao-tab` (abrir não aplica; aplicar com duração mudada; curar tudo some; botão do dano só com a parte ligada).

**Critério na tela (390 px):** marcar Furtividade põe ela no topo, e outro aparelho mostra igual. Tocar em "2d6 de dano" abre Dados com "Rolar 2d6". Ver o que a condição faz não aplica nada. No nível 1, a lista de membros não mostra "0 de 0". A barra não pula ao rolar.

---

## PACOTE UXJ2-T2 · Mochila

**Objetivo:** o jogador abre a lista no que pode pegar e diz se comprou ou ganhou.

**Não mudar:** kits e a conta do peso, item próprio do Mestre, o trancado da t2a. A janela do Mestre abre em "Todos", sem mudança.

**Arquivos:** `FD/components/ficha-equipamentos-tab/**`, `FD/components/carteira/**`, `core/models/ficha-item.model.ts`, `core/services/api/ficha-item.service.ts`, `features/jogador/stores/ficha-equipamentos.store.ts` e o modelo da carteira.

**Mudanças:**
- **Lista.** `ficha-item-adicionar-dialog`: sinal `soOsMeus = signal(true)` e, só para o jogador, `p-selectbutton` "Posso pegar" / "Todos" acima da busca. `itensFiltrados()` soma `(!soOsMeus() || isMestre() || podeAdicionarItem(item))`. Se a busca só acha trancados: "Nenhum que você possa pegar. 3 em Todos.", com botão que troca. Se não há trancado nenhum (servidor os escondeu), o seletor não aparece.
- **Comprei ou Ganhei**, na confirmação do item e no kit aberto:
  - Livre: "Ganhei" e "Comprei". Vem "Ganhei", que é o que acontece hoje.
  - Pagando: só a frase "Custa 60 de Prata. Você tem 100." e o botão "Comprar".
  - Só o Mestre: o jogador não vê "Adicionar item"; no lugar, "Neste jogo, o Mestre entrega os itens."
  - Em "Comprei", mostrar custo com a quantidade, o que tem e o que sobra. Sem saldo, o botão espera e diz "Faltam 40 de Prata." Sem preço ou sem moeda de preço, "Comprei" não aparece.
  - "O dinheiro não é descontado", na aba Kits, só aparece com "Ganhei".
  - O Mestre tem as mesmas duas opções, sempre com "Ganhei" marcado, escrito "Dar" e "Cobrar".
- `AdicionarFichaItemRequest` e o pedido do kit: `forma` e `compraId`. O `compraId` vem de `novoId()` ao abrir a confirmação e **só muda** depois de resposta certa: repetir manda o mesmo.
- Resposta 409: tratar como feita, reler mochila e dinheiro, fechar.
- Depois de comprar, a carteira relê. Aviso: "Adaga comprada por 60 de Prata."
- **Passar item.** `passar-item-dialog`: `ngOnInit` hoje põe a quantidade inteira; passa a começar em 1, com botão "Tudo" ao lado do número. Com 1 na pilha, nada muda.
- **Dinheiro.** `carteira.component.ts`: `podeSomar?: boolean`. Falso: sem o botão "+" das moedas. Ausente: como hoje.
- **Encerrada.** O jogador recebe `podeEditar = false` do T3. Conferir que somem adicionar, equipar, excluir e gastar, que o detalhe abre e que o Mestre continua com os dele.

**Teste a escrever primeiro:** `ficha-item-adicionar-dialog.component.spec.ts`: jogador com 3 itens, 1 permitido: a lista abre com 1 e "Todos" mostra 3; o Mestre vê 3; cada modo mostra as opções certas; sem saldo não envia; repetir depois de falha usa o mesmo `compraId`. `passar-item-dialog`: abre em 1; "Tudo" põe a pilha. `carteira`: sem "+" quando `podeSomar` é falso.

**Critério na tela (390 px):** abrir Adicionar item mostra só o que dá para pegar. Comprar uma Adaga de 60 com 100 deixa 40, e o Extrato mostra a compra. Sem saldo, lê-se quanto falta antes de tocar. Passar 10 flechas começa em 1.

---

## PACOTE UXJ2-T3 · Ficha aberta, habilidades e assistente

**Objetivo:** o jogador só lê a ficha encerrada, e a ficha aberta diz a coisa certa em cada caso vazio.

**Não mudar:** o que o Mestre vê. Imprimir e Duplicar continuam para o dono de ficha encerrada. O Diário continua editável.

**Arquivos:** `FD/ficha-detail.component.ts`, `FD/components/{ficha-header,ficha-habilidades,ficha-numero-sorte,ficha-ajustes,ficha-resumo-tab,mesa-na-ficha,ficha-vantagens-tab}`, `core/services/business/ficha-business.service.ts` e `features/jogador/pages/ficha-form/{ficha-wizard.component.ts,steps/step-atributos,steps/step-aptidoes}`.

**Mudanças:**
1. **Só leitura.** `canEdit` **não muda**: Imprimir, a lista e a Sessão usam. Em `ficha-detail`:
```ts
protected readonly mexeNaFicha = computed(() => this.podeEditar() && (this.isMestre() || !this.encerrada()));
```
   - `[podeEditar]` passa a receber `mexeNaFicha()` em equipamentos, vantagens, habilidades e na aba Personagem. Habilidades continua fechada para os dois em ficha encerrada, como hoje.
   - `podeDuplicar` e a galeria seguem com `podeEditar()`.
   - `ficha-header`: entrada nova `mexe`; só o item "Editar" passa a usá-la. "Imprimir" e "Duplicar" ficam.
   - `ficha-resumo-tab` mostra o número da sorte só com `podeEditar()` (~214): manter à vista para o dono; o botão já some com `encerrada`.
   - A faixa de aviso, para o jogador: "Este personagem está marcado como morto. A ficha é só para leitura; o Diário continua aberto."
2. **Assistente.** Em `ficha-wizard`, ao carregar por `/fichas/:id/edit`: jogador e ficha MORTA ou ABANDONADA vai para a ficha, com `replaceUrl`, e o aviso "Este personagem não recebe mais mudanças."
3. **Redistribuir.** Com `partes.redistribui(jogoId)` falso, ficha fora do rascunho e sem ser Mestre: em `step-atributos` e `step-aptidoes`, o mínimo de cada linha é o valor gravado (`gravados`, nulo por padrão). O texto "Para subir um, diminua outro" vira "Neste jogo, só o Mestre tira pontos já distribuídos."
4. **Número da sorte.** Com `numeroSorteTravado`, número já escolhido, fora do rascunho e sem ser Mestre: sem "Mudar", com "Só o Mestre muda." embaixo. Ao escolher o primeiro, avisar "Depois de salvar, só o Mestre muda."
5. **Ficha de colega.** `loadFichaCompleta`: `getFicha` e `getFichaResumo` com `SEM_AVISO_DE_RECUSA`, como `juntosTolerandoRetirada` já faz. A página já diz "Ficha indisponível"; o aviso vermelho repetido some. Conta bloqueada, pendente e sessão vencida seguem iguais.
6. **Habilidades.** Nas listas "Nova habilidade disponível" e do personagem, a descrição começa fechada. Ficam nome, efeito e custo. Um botão com seta e `aria-expanded` abre o texto, um por vez, como na Sessão. O nome continua abrindo os detalhes.
   - `emptyMessage` do campo, quando o personagem não tem todas: "Nenhuma disponível agora. As próximas chegam com o nível." "Este personagem já tem todas as do jogo" só quando for verdade: catálogo não vazio e todas na ficha.
7. **Glória.** "Nenhum feito neste ciclo." ganha, para o jogador, "O Mestre registra os feitos."
8. **Faixa da mesa.** Em `mesa-na-ficha`, "Nenhuma jogad…" corta porque o texto não ocupa a largura e `.resto` tem teto de `100% - 4ch`. `.troca > span { flex: 1; min-width: 0; }`, e o teto de `.resto` só quando existe `.quem`.

**Teste a escrever primeiro:** `ficha-detail.component.spec.ts`: dono de ficha MORTA não vê "Editar", vê "Imprimir" e "Duplicar", as abas recebem `podeEditar` falso e a galeria deixa enviar; o Mestre vê "Editar". Depois: assistente redireciona; passos com mínimo gravado; número da sorte travado; 403 sem aviso no topo; habilidades fechadas e mensagem certa nos dois casos; faixa com "Nenhuma jogada ainda" inteira.

**Critério na tela (390 px):** ficha morta aberta pelo dono não tem botão que mude algo, fora do Diário. Digitar o endereço de edição volta para a ficha. Ficha de colega mostra uma mensagem só. "Nenhuma jogada ainda" aparece inteira.

---

## PACOTE UXJ2-T4 · Imagens e prospecção

**Objetivo:** a imagem aberta tem "Usar como retrato", e o dado de prospecção pergunta para que foi.

**Não mudar:** envio de imagem, título, excluir, quem vê a imagem de NPC, "Anular erro crítico" e "Tirei 20".

**Arquivos:** `FD/components/ficha-galeria-tab/**`, `FD/components/ficha-travada/**`, `FD/components/prospeccao/**`, `core/models/ficha-imagem.model.ts`, `core/services/api/prospeccao.api.service.ts` e `features/mestre/pages/dashboard/dashboard-mestre.component.ts`.

**Mudanças:**
- `AtualizarImagemDto`: `tipoImagem?: 'AVATAR'`.
- `ficha-galeria-tab`: na imagem aberta, se é da galeria e `podeAdicionarImagem()`, botão "Usar como retrato". Ao salvar, a antiga vira GALERIA na lista local, como já faz `salvarImagem` (~476), e avisa "Retrato trocado." No retrato, o texto "É o retrato do personagem." Imagem "só do Mestre": botão desabilitado e "Mostre aos jogadores antes."
- Trocar "Avatar" por "Retrato" no título da seção e na escolha do envio. O valor enviado continua `AVATAR`.
- `ficha-travada`: sem falha, já carregado e sem imagens: "O Mestre ainda não mostrou imagens." Enquanto carrega, não mostrar a frase. Se não houver sinal de carregado, criar.
- `prospeccao.component.ts`, `pedirUso`: o `confirm` vira um `p-dialog` "Usar dado", com a mesma pergunta e o campo "Para quê? (opcional)" de até 100 letras, fonte 16 px, sem abrir o teclado sozinho. Enter confirma. `usar(...)` manda `motivo` só se houver. `pedirAnulacao` continua como está.
- Histórico: o motivo embaixo do nome do dado. No painel do Mestre (~484), nos pedidos à espera, também.
- Ficha encerrada: `status` já chega ao componente. Com MORTA ou ABANDONADA e sem ser Mestre, somem "Usar" e "Desfazer".

**Teste a escrever primeiro:** `ficha-galeria-tab.component.spec.ts`: abrir uma da galeria, tocar em "Usar como retrato" envia `{ tipoImagem: 'AVATAR' }` e só ela fica como retrato; quem não edita não vê o botão. `prospeccao.component.spec.ts`: usar com e sem motivo; cancelar não envia; histórico mostra. `ficha-travada`: vazia, com imagens e com falha.

**Critério na tela (390 px):** trocar o retrato muda o rosto no topo da ficha sem recarregar. Se o topo não mudar pelo evento de imagens que já existe, PARE e reporte: `ficha-detail` é do T3.

---

## PACOTE UXJ2-T5 · Requisito por bônus

**Objetivo:** o Mestre cadastra requisito de bônus e aplica, com um toque, os que estavam só no texto.

**Não mudar:** os outros tipos de requisito e o "Exigir o que a descrição já diz" do renascimento.

**Arquivos:** `core/models/vantagem-config.model.ts`, `features/mestre/pages/config/configs/vantagens-config/**`, `shared/components/detalhe/{pre-requisito.ts,detalhe-vantagem.ts}`, `shared/requisitos/requisitos.ts`, `features/jogador/pages/ficha-form/steps/step-vantagens/**`, `core/services/api/escada-api.service.ts` e, novo, `vantagens-config/requisitos-do-texto.component.ts`.

**Mudanças:**
- `TipoPreRequisito`: `'BONUS'`, com `bonusId`, `bonusNome` e `bonusSigla`.
- `vantagens-config.component.ts`: opção "Bônus" na lista de tipos (~737); bloco igual ao de ATRIBUTO (~553), com seletor dos bônus do jogo e valor mínimo; casos em ~868, ~897 e ~1287. Ajuda `config.vantagens.requisitoBonus`: itens equipados e efeitos passageiros não contam.
- `textoDoPreRequisito`: `Raciocínio ≥ 5`, e "(excluído)" sem nome. `requisitos.ts` só se o compilador pedir: o editor de aptidão **não** oferece bônus.
- `requisitos-do-texto.component.ts`: copiar `exigir-renascimento.component.ts`. Fica no alto de Vantagens, nas configurações. Botão "Requisitos que estão só no texto (19)", que some quando a lista volta vazia.
  - Linha: nome, "Hoje: só no texto, Bônus Base 10+", "Depois: B.B.A 10 ou B.B.M 10" e "2 personagens já têm, 1 não cumpre". Todas marcadas; dá para desmarcar.
  - Rodapé: "Quem já tem a vantagem continua com ela. Quem não cumpre só não sobe o nível dela até cumprir."
  - Botão "Exigir nas 19 vantagens". Abrir não grava.
- `step-vantagens`: a recusa vem pronta do servidor; conferir que "Requer Raciocínio 5 (você tem 3)" aparece inteira.

**Teste a escrever primeiro:** `requisitos-do-texto.component.spec.ts`: lista com antes e depois; desmarcar uma envia as outras; lista vazia esconde o botão; erro mantém a janela. `vantagens-config.component.spec.ts`: salvar requisito de bônus. `pre-requisito`: texto do BONUS.

**Critério na tela (390 px):** em jogo existente, o Mestre abre, lê, desmarca uma e aplica; a vantagem passa a mostrar o requisito; o jogador que já tinha continua com ela. Em jogo novo, o botão não aparece.

---

## 4. Decisões da Parte 2, regra por regra

Todas ficam em Regras do jogo, grupo "Na mesa", menos a última. Nenhum jogo existente muda sozinho.

| Escolha | Regra exata | Novo | Existente | Pacotes |
| --- | --- | --- | --- | --- |
| Redistribuir pontos | Desligada: fora do rascunho, o jogador não diminui base nem nível de atributo, nem base de aptidão. Subir segue igual | só o Mestre | livre | S0, S1, T0, T3 |
| Como o jogador pega item | Livre, Pagando ou Só o Mestre, para item e kit do catálogo | livre | livre | S0, S2, T0, T2 |
| Comprei ou Ganhei | Comprei tira da moeda dos preços e vai ao Extrato; sem saldo, diz quanto falta | sempre à mão | idem | S2, T2 |
| Somar dinheiro | Desligada: jogador não ganha moeda por conta própria; gasta e troca | sim | sim | S0, S2, T0, T2 |
| Curar tudo | Desligada: só o Mestre usa o botão; curar um valor é livre | sim | sim | S0, S1, T0, T1 |
| Mostrar itens que só o Mestre dá | Desligada: o servidor não os manda ao jogador, menos os que ele já tem e os do equipamento inicial | não | sim | S0, S2, T0, T2 |
| Travar número da sorte | Ligada: depois da primeira escolha, fora do rascunho, só o Mestre muda | livre | livre | S0, S1, T0, T3 |
| Requisitos do texto | 19 de fábrica passam a exigir; ficam em Vantagens, e não em Regras do jogo | valem | o Mestre aplica | S4, T5 |

### O que faltava decidir e foi escolhido pelo mais conservador

1. **"Comprei" não troca moeda sozinho.** Quem tem ouro e o preço é em prata troca na carteira antes.
2. **Vem marcado "Ganhei"** no modo livre, que é o que acontece hoje.
3. **"Bônus Base" e "Bônus Ofensivo"** aceitam B.B.A ou B.B.M, o que for maior.
4. **Bônus de item e efeito passageiro não contam** para o requisito.
5. **Reflexos Especiais fica só no texto**, porque P.MAG não existe entre os bônus de fábrica.
6. **"Desbloqueada a cada 10"** exige 10 para comprar. Os níveis 2 e 3 de Sabedoria de Gamaiel seguem só no texto.
7. **Até 4 favoritas** por ficha, o que cabe na tela do computador.
8. **Quem já tem vantagem e não cumpre** fica com ela, mas não sobe de nível, igual ao renascimento.
9. **A IA lê as regras novas, mas não as muda.** Hoje ela não muda nenhuma regra do jogo.
10. **`PUT /vida`** continua aceitando que o jogador grave a vida em ficha ativa. A regra de curar tudo vale só para a ação "Curar tudo".

## 5. Para o Orquestrador resolver

- **O Mestre também traz ficha morta de volta por `PUT /completar`**, embora mudar o status de morta seja recusado. Não mexi: o pedido é o Mestre continuar podendo tudo.
- **S4 pode quebrar testes** que compram estas vantagens em jogo novo. É esperado.
- **Fora daqui:** ordenar habilidades preferidas (Tabela A) segue com ESCOLHA-HABILIDADES, porque o pedido não a incluiu.
