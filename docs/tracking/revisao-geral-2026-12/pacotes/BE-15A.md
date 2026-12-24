# PACOTE BE-15A · Moedas e carteira no servidor

Ficha: [BE-15](BE-15.md). Regras: [FICHA](../FICHA.md).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do [BE-14A](BE-14A.md) integrado (e, portanto, do BE-3 e do BE-10). Branch `fix/be-dinheiro`, worktree própria. Um commit por item, teste primeiro, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway: só tabelas novas. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** moedas configuráveis por jogo, carteira por ficha que nunca fica negativa, extrato, troca e dinheiro inicial; cada movimento vale uma vez só.

**Não mudar:** cálculo da ficha, peso, itens, vantagens Riqueza e Herança (só texto), `ItemConfig.valor` (continua Integer).

## Mudanças
1. **`MoedaConfig`** (tabela `moedas_config`): CRUD igual ao das outras configurações (CLAUDE.md, "Adding a new configuration entity"), em `/api/v1/configuracoes/moedas`, único `(jogo_id, nome)`. Campos: `nome` (50), `cor` (7, como raridade), `ordemExibicao` (**da menor para a maior**), `Long relacao` (nulo = sem valor fixo; "1 desta = N da moeda com valor logo abaixo"), `Long valorBase` (só resposta), `Boolean precoCatalogo`. Sem sigla.
   - Depois de criar, editar, excluir ou reordenar: recalcular `valorBase` de todas as moedas do jogo. Primeira com `relacao`: `valorBase=1`, `relacao` gravada como 1; cada seguinte = `relacao × valorBase` da anterior com valor. `multiplyExact`; acima de 10^12 → 422 "Valor grande demais".
   - `precoCatalogo=true` desmarca as outras.
   - Nenhuma quantidade de ficha muda por isso.
2. **Padrão** (jogo novo, `GameConfigInitializerService`): Bronze (rel. 1), Prata (100), Ouro (100, `precoCatalogo`), Joia (1000) → valorBase 1, 100, 10.000, 10.000.000. Cores `#b08d57`, `#c0c0c0`, `#d4af37`, `#7b61c9`. Jogo antigo: `POST /configuracoes/moedas/padrao?jogoId=` (MESTRE), 409 se já há moeda.
3. **Exclusão** (`UsoConfiguracaoService`): 409 se alguma ficha tem quantidade > 0, se está em dinheiro inicial de classe ou raça, ou se é a `precoCatalogo` e há outra moeda ("escolha outra para o preço do catálogo").
4. **Carteira**, registros técnicos (não estendem `BaseEntity`; comentar a exceção):
   - `FichaMoeda` (`ficha_moedas`): `ficha_id`, `moeda_id`, `Long quantidade`, único `(ficha_id, moeda_id)`.
   - `FichaMoedaMovimento` (`ficha_moeda_movimentos`): id próprio, `movimento_id` varchar(40), `ficha_id`, `moeda_id` (colunas simples), `Long delta`, `Long saldoDepois`, `tipo` (GANHO, GASTO, TROCA, INICIAL), `motivo` (200), `autor` (nome), `criadoEm`. Único `(movimento_id, moeda_id)`, índice `(ficha_id, criado_em)`. **Nunca apagado.**
5. **Endpoints** `/api/v1/fichas/{id}/carteira` (ler: acesso de leitura do inventário; escrever: dono ou Mestre; NPC só Mestre):
   - `GET` → `{"moedas":[{moedaId,nome,cor,relacao,valorBase,precoCatalogo,quantidade}],"podeEditar":true}`. Todas as moedas do jogo, com 0 quando não há. Jogo sem moeda: lista vazia.
   - `POST /movimentos` `{"id":"...","motivo":"opcional","itens":[{"moedaId":3,"valor":-5}]}`
   - `POST /trocas` `{"id":"...","deMoedaId":1,"paraMoedaId":2,"quantidade":300}` (`quantidade` = quanto sai). Destino = `quantidade × valorBase(de) / valorBase(para)` em `BigInteger`; resto ≠ 0 → 422 "Informe um múltiplo de 100 Bronze"; moeda sem valor ou iguais → 422.
   - `GET /extrato?page=&size=20` → `movimentoId, tipo, moedaNome ("(excluída)" se for o caso), delta, saldoDepois, motivo, autor, criadoEm`, mais novo primeiro.
6. **Regras da escrita** (como o BE-10): `findByIdParaAlterar` antes de ler qualquer coisa. `id` já gravado nesta ficha → 200 com o estado atual, sem aplicar; em outra ficha → 422. `id` em `[A-Za-z0-9-]{8,40}`; `valor` ≠ 0, |valor| ≤ 10^12; saldo resultante ≤ 10^12. Algum saldo ficaria negativo → 422 "Você tem 3 de Prata e precisa de 5." e **nada** é aplicado. Ficha MORTA ou ABANDONADA → 422 com o mesmo texto do BE-10.
7. **Dinheiro inicial**: `DinheiroInicial` (`dinheiro_inicial`: `jogo_id`, `classe_id` ou `raca_id`, `moeda_id`, `Long quantidade`). `GET` e `PUT` (troca a lista toda; quantidade > 0, moeda do jogo) em `/configuracoes/classes/{id}/dinheiro-inicial` e `/racas/{id}/dinheiro-inicial`. Sem padrão por classe. Incluir em `RegistrosExcluidos.FILHOS`, export/import (moedas e dinheiro inicial, por nome) e duplicação de jogo.
8. **Junto do kit** (`KitInicialService.reconciliar`, só RASCUNHO): desejado = classe + raça (0 se `kitPulado`); diferença entre o desejado e a soma dos movimentos `INICIAL` da ficha vira novo movimento `INICIAL` (se o saldo ficaria negativo, tirar só o que há). Repetir não muda nada. `temKit` passa a valer também quando há dinheiro inicial; a resposta do kit ganha `"dinheiro":[{moedaId,nome,cor,quantidade,origem,origemNome}]`.
9. `FichaService.duplicar`: copiar saldos e movimentos `INICIAL` (com `movimento_id` novo).

## Testes a escrever primeiro
1. Jogo novo: 4 moedas com os valorBase acima; mudar Prata para 50 recalcula Ouro e Joia sem mexer nas carteiras.
2. Mesmo movimento duas vezes (e 10 threads com o mesmo id, sem `@Transactional`) conta uma; 20 threads com −1 não ficam negativas.
3. Gasto maior que o saldo em movimento de 2 moedas: nada muda.
4. Troca 300 Bronze → 3 Prata; 250 → 422; 215 Joias em Bronze sem estourar.
5. Extrato com autor e motivo; jogador em ficha alheia e em NPC 403; morta 422.
6. Kit: rascunho recebe; trocar de classe ajusta; concluir duas vezes não soma; pulado zera.
7. Excluir moeda em uso 409; export/import e duplicação.

## Verificação
Uma classe por vez pela fila: as novas, `KitInicialIntegrationTest`, export/import, duplicação, inicializador. Concorrência também no `rpg-qa-postgres` (database próprio). Pronto quando verde e gate ≥ 0,90. Se algo não bater, PARE e reporte.
Entrega: hashes, `diff --stat`, saídas, veredito, JSONs de exemplo.

## Conflitos
BE-14A: estende `KitInicialService`, depois dele. BE-3 bloco 3 e BE-10: já na base. BE-13: nenhum arquivo. FE-27: nenhum. BE-6: `FichaService.duplicar` e inicializador, combinar a ordem.
