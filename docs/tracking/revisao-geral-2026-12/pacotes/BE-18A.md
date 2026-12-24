# PACOTE BE-18A · Histórico de XP com correção

Ficha: [BE-17](BE-17.md) (seção BE-18). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-17A. Branch `fix/be-historico-xp`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** todo XP fica registrado (quem, quando, quanto, motivo, total depois) e o Mestre corrige um erro com lançamento contrário, sem apagar.

**Não mudar:** contrato e resposta de `PUT /fichas/{id}/xp`; concessão nunca desce nível; cálculo; vantagens já concedidas ou compradas (nada é retirado sozinho).

## Mudanças
1. **Modelo** `model/FichaXpLancamento extends BaseEntity`, tabela `ficha_xp_lancamentos`, índice por `ficha_id`: `ficha` (ManyToOne), `tipo` (STRING 12: `enum TipoLancamentoXp { CONCESSAO, CORRECAO, EDICAO }`), `xp` bigint com sinal, `total_depois` bigint, `nivel_antes`, `nivel_depois` int, `motivo` varchar(500) nulo, `corrige_id` bigint nulo, `autor_nome` varchar(100). Sem endpoint de editar ou apagar. `repository/FichaXpLancamentoRepository`.
2. **Gravar**, na mesma transação:
   - `FichaService.concederXp`: `CONCESSAO`, com o motivo. Pegar a ficha com `findByIdParaAlterar` antes de qualquer leitura (duas concessões ao mesmo tempo não se perdem). Sai o `log.info` do motivo.
   - `FichaService.atualizar`, quando `request.xp()` é **diferente** do atual: `EDICAO`, `xp` = diferença.
3. **XP só o Mestre muda** (GAP-02: "XP read-only para Jogador"): em `atualizar`, `xp` diferente do atual por quem não é Mestre → 403 "Só o Mestre altera o XP.". Mesmo valor passa.
4. **`GET /api/v1/fichas/{id}/xp`** (MESTRE ou dono; NPC só Mestre): `{xp, nivel, xpSemRegistro, lancamentos:[{id, tipo, xp, totalDepois, nivelAntes, nivelDepois, motivo, autorNome, criadoEm, corrigeId, corrigido}]}`, do mais novo ao mais velho. `xpSemRegistro` = XP atual − soma dos lançamentos (fichas antigas e duplicadas).
5. **`POST /api/v1/fichas/{id}/xp/correcoes`** (Mestre do jogo), `{xp, motivo, corrigeId, simular}`:
   - `xp` ≠ 0, com sinal; `motivo` obrigatório (até 500); `corrigeId` opcional, da mesma ficha; `simular` padrão false.
   - 422: total ficaria abaixo de 0; ficha MORTA ou ABANDONADA; `corrigeId` já corrigido ou de um lançamento `CORRECAO`.
   - Trava (`findByIdParaAlterar`), soma no XP, **nível = o do XP novo** (`findNivelPorExperiencia`, mínimo 1; sem tabela, mantém), pode descer ou subir. Se subir, `concederVantagensParaNivel` para cada nível, como em `concederXp`. `recalcular`.
   - Resposta `{xp, nivelAntes, nivelDepois, avisos:[texto], lancamento}`.
   - `simular=true`: mesma resposta, nada gravado (`lancamento` nulo). Fazer em `@Transactional` com `TransactionAspectSupport.currentTransactionStatus().setRollbackOnly()`.
6. **Avisos** (só quando o nível desce), calculados com o nível novo:
   - "Sobram N pontos de atributo gastos a mais." / aptidão / vantagem: `pontosFichaService.calcularTotais(ficha)` menos o gasto, sem o `Math.max(0, …)` do resumo;
   - "Vigor passa do limite do nível N." (`fichaValidationService.atributosAcimaDoLimitador`);
   - "A vantagem X veio com o nível N e continua na ficha." (pré-definidas de classe e raça de níveis acima do novo que a ficha tem).
7. **Ficha com pontos a mais continua editável:** em `FichaService.atualizar`, chamar `validarERecalcular` só quando o request muda raça, classe ou XP; senão só `recalcular`. Sem isso, depois de uma correção nem o nome salva. A distribuição (`/atributos`, `/aptidoes`) continua validando: para mexer, a pessoa reduz até caber.
8. `RegistrosExcluidos`/`excluirNpc`: nada a fazer (soft delete da ficha). `duplicar`: não copiar histórico.

## Testes a escrever primeiro
`service/FichaXpHistoricoIntegrationTest`:
1. Conceder 500 com motivo → um lançamento com autor, total e níveis; duas concessões, ordem certa.
2. `atualizar` com XP novo pelo Mestre → `EDICAO` com a diferença; mesmo valor não grava; jogador mudando XP → 403.
3. Correção −500 que desce um nível: XP, nível, vida e pontos voltam; o lançamento original continua, marcado `corrigido`; avisos com os números certos.
4. `simular=true` não grava nada (XP, nível, histórico) e traz os mesmos avisos.
5. Corrigir duas vezes o mesmo → 422; total negativo → 422; ficha morta → 422; motivo vazio → 400.
6. Ficha ATIVA com pontos a mais: `atualizar` só o nome funciona.
7. Jogador lê o da própria; não lê o de outro nem de NPC; ficha antiga com XP e sem lançamento → `xpSemRegistro`.

## Verificação
`.../scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: a nova, `FichaServiceIntegrationTest` e as classes de XP e nível que existirem, `FichaResumoService*`. No `rpg-qa-postgres`, subir sobre banco povoado.
Pronto quando: tudo verde e gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de exemplo.

## Conflitos
`FichaService` (BE-17A antes; BE-14A e BE-6 rebaseiam), `FichaController`. BE-9 (tempo real): correção dispara o mesmo sinal da concessão. Publicar junto com o [FE-35](FE-35.md).

## Decisões tomadas (o dono pode trocar)
- O jogador vê o motivo.
- Correção usa o nível do XP novo, mesmo que desça; concessão continua sem descer.
- Item 3 (XP só pelo Mestre) fecha um furo do que já foi decidido; hoje o back aceita o jogador.
