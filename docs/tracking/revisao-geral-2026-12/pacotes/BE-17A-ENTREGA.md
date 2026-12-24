# BE-17A entregue · fix/be-ajuste-dado (worktree wt-be17), sem push

Gate: `COMPLETE conf=0.96 scope_creep=0.33 security=0.9`

## Antes de integrar
1. **Um conflito com a fix/be-tempo-real** (simulado com 5fee350): `FichaVidaService.atualizarVida`. Ficar com o `vidaAtualAposGravar` da Sineta, passando `Math.min(ouZero(vida atual), vidaTotal)` como atual. Sem isso, com penalidade ativa o dano em membro se perde.
2. **Eventos do ajuste não existem** (a base não tem `Eventos`). No merge, em `FichaAjusteService` (criar, atualizar, retirar): `eventos.ficha(ficha, Parte.FICHA, "mudou um ajuste")`. Sem o nome do ajuste, para não vazar NPC.
3. Testes da be-tempo-real que montem `FichaVantagemResponse`, `FichaEstadoCombateResponse` ou previews podem precisar dos campos novos; a simulação de merge não compila nada.
4. **Revisão 3a, olhar o acesso de `/ajustes`**: o gate deu security 0.9. Não abri subagente (só o Orquestrador cria agente). O `jev-decide classify` do início deu HIGH 0.64; segui eu mesma.

## Releitura depois da trava (REVISAO-BE-9C)
`FichaAjusteService.travarParaGravar` trava, faz `refresh` e só então confere e calcula. Não mexi em `completarSubRegistros` nem em `concederXp` (são da Sineta). Não escrevi teste concorrente para o ajuste.

## Checks (não rodei a suíte geral)
- Classes afetadas: 323 testes; 3 falhas de concorrência porque o spy usava a assinatura antiga; corrigido, 6/6.
- Relacionadas (JogoService, FichaService, controllers de ficha, Vantagem*, RegrasJogo, NPC etc.): 201 testes; 5 falhas da guarda `ForaDoJogoIntegrationTest` (rotas novas sem registro); cadastrado, 12/12.
- PostgreSQL (banco `be17a` no rpg-qa-postgres, porta 8097): povoado com a base acfaa53, subiu a versão nova por cima sem erro. `ajuste` nas 6 tabelas (anulável), `ficha_ajustes` criada, `dado_nome`/`dado_faces`/`dado_reinicia` criadas. Banco apagado e processos parados.
- Testes primeiro só nos itens 8 e 9; nos demais vieram junto ou depois do código.

## Commits (acfaa53..a2f0f7b, 48 arquivos, +1662 −70)
- 5cc699a efeito temporário, coluna ajuste, piso zero, origens (itens 1, 2, 5, parte do 6)
- ea52199 leitura cortada no total; ação sem efeito não grava (3, 4)
- 3adc90b preview e origens; duplicar leva ajustes (6, 7)
- 75da923 CRUD de ajustes (8)
- a48bcda teste · 562c3ef refresh depois da trava
- cd461fb dado por vantagem (9) · 01451b8 padrão de jogo novo (10)
- c0d322c, a2f0f7b testes

## Para o FE-34
- `TipoOrigem` novos: `GLORIA`, `AJUSTE`, `CONDICAO`.
- `origens.ameaca` é novo e vem nulo com ameaça desligada.
- `vidaAtual`/`essenciaAtual` lidos já vêm cortados no total; o gravado pode ser maior.
- Falta de `alvo`, `valor` ou `nome` dá 400; valor, alvo ou ficha encerrada dão 422.
- Jogo já criado: o dado usa os dados do jogo e o nome da vantagem.

## Comportamentos para o dono saber (sugestões, não mudei)
- Duplicar ficha com penalidade ativa: a cópia nasce com a vida atual já reduzida e não volta sozinha ao retirar.
- "Restaurar tudo" com penalidade ativa enche só até o total reduzido; retirada a penalidade, fica faltando essa diferença.
- A Glória gravada no bônus (`gloria`) continua aparecendo como `OUTROS`.

## JSON
`GET /api/v1/fichas/1/ajustes`
```json
[{"id":1,"alvo":"ATRIBUTO","alvoConfigId":3,"alvoNome":"Vigor","valor":2,"nome":"Bênção do templo","categoria":"GLORIA","criadoPor":"admin@qa.local.test","criadoEm":"2026-12-24T19:50:43.152584"},
 {"id":2,"alvo":"VIDA","alvoConfigId":null,"alvoNome":"Vida","valor":-1,"nome":"Veneno","categoria":"OUTROS","criadoPor":"admin@qa.local.test","criadoEm":"2026-12-24T19:50:43.40623"}]
```
`dados` em `GET /fichas/{id}/estado-combate` (jogo novo)
```json
"dados":[{"nome":"Dano ofensivo","dado":"1D3","proximoDado":"1D4","proximoNivel":2,"proximaVantagem":"Treinamento em Combate Ofensivo"},
         {"nome":"Força máxima","dado":"1D4","proximoDado":"1D5","proximoNivel":2,"proximaVantagem":"Domínio de Força"}]
```
Em `GET /fichas/{id}/vantagens`, cada vantagem traz a mesma estrutura em `dados` (lista vazia sem dado).
