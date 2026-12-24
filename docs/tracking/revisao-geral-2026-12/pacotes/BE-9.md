# PACOTE BE-9 · Tempo real, sessão, pacote de regras e casos de cálculo
Leia a [FICHA](../FICHA.md) (testes um por vez, pela fila) e [achados/TEMPO-REAL.md](../achados/TEMPO-REAL.md): o contrato está lá. Worktree da parte A: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be9a (branch fix/be-casos-calculo, criada sobre fix/be-pontos do BE-2). Partes B e C: a criar (branch fix/be-tempo-real). Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate, exemplos de JSON.
Não mudar: respostas atuais, fórmulas, configuração padrão. **Não editar `.github/workflows/`** (aguarda o dono). Raiz: src/main/java/br/com/hydroom/rpg/fichacontrolador.

Três partes, entregues e integradas em separado. Este pacote é o único dono dos arquivos novos.

## Parte A · casos de cálculo (pode começar já; libera o FE-21)
1. Novo `src/test/resources/calculos/casos-calculo.json` (formato em TEMPO-REAL d) e `src/test/java/.../service/CasosCalculoTest.java` (`@ParameterizedTest`, sem Spring: `new FichaCalculationService(new FormulaEvaluatorService())`). Cobrir: ímpeto (2 casas), bônus (meio para cima, negativo, erro vale 0, sigla em minúscula), vida, membro (29% de 100, 35% de 10, com bônus), essência ímpar, ameaça, total de atributo, aptidão e bônus, custo (para cima, `nivel` como sinônimo, BE-2). Modo POR_NIVEL entra com o BE-6.
2. `FichaPreviewServiceIntegrationTest`: `simular(id, {})` devolve os mesmos totais gravados (com raça, classe, vantagem e item equipado). Se divergir, PARE.

## Parte B · infraestrutura (depois do BE-3, que mexe no SecurityConfig)
Teste primeiro para cada item. Os testes de envio **não** podem ser `@Transactional` (com rollback nada é enviado); limpar no `@BeforeEach`.
3. `config/SecurityConfig.java`: tirar `.maximumSessions(1)`; `.dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()`; `X-Cliente-Id` em `allowedHeaders`.
4. `application.properties`: apagar `server.servlet.session.cookie.max-age`; `server.servlet.session.timeout=12h`; `app.rate-limit.general.capacity=600`. `application-prod.properties`: `timeout=12h`. O limite de login fica.
5. Novo `controller/EventoController.java`: `GET /api/v1/eventos` → `SseEmitter` (55 min), cabeçalhos `X-Accel-Buffering: no` e `Cache-Control: no-cache`. **Não toca em JPA** (open-in-view ligado, pool de 3): usa só o e-mail do principal. Sem `@authz`.
6. Novo `service/eventos/CanalEventos.java`: emissores por e-mail (mais de um por pessoa), remoção em completion, timeout e erro; `pulso` e comentário a cada 25 s por `ScheduledExecutorService`; envio em um fio próprio.
7. Novo `service/eventos/Eventos.java`: `ficha(Ficha, Parte)`, `fichas(Ficha)`, `participantes(jogoId, usuarioId)`, `jogo(jogoId)`, `regras(jogoId)` (soma `versaoRegras` e publica). Destinatários conforme a tabela, resolvidos na chamada; envio em `TransactionSynchronization.afterCommit`. `origem` = cabeçalho `X-Cliente-Id`, quando houver requisição.
8. `model/Jogo.java`: `versaoRegras` (`columnDefinition = "bigint default 0 not null"`). Conferir o ddl-auto sobre banco já povoado no `rpg-qa-postgres`, em database próprio.
9. Novo `controller/PacoteRegrasController.java`, `service/PacoteRegrasService.java`, `dto/response/PacoteRegrasResponse.java`: TEMPO-REAL c. Reusar os mappers e Response existentes (mapeamento na controller). Jogador não recebe Insólitus; não participante recebe 403.

Aceite B: dois usuários conectados, o não autorizado não recebe evento de ficha alheia nem de NPC oculto; transação desfeita não envia; com 4 canais abertos, `GET /api/v1/jogos` continua respondendo em PostgreSQL com pool 3.

## Parte C · ligar os eventos (depois do BE-8, que é o último a mexer nos services)
10. Uma linha `eventos.xxx(...)` em cada método da tabela "Quem dispara" de TEMPO-REAL, nos services (nunca na controller). Inclui os services criados pelo BE-6 e BE-8 (regras, completar com o padrão) e `ReordenacaoService` para os cinco reordenar do BE-8.
Teste primeiro: um caso por `tipo`/`parte`, e um que percorre os `service/configuracao/*` conferindo que criar, atualizar e excluir somam `versaoRegras` (sub-registros inclusive: bônus de classe, efeito, pré-requisito).

Com o BE-2 pronto: incluir no casos-calculo.json (BE-9A) os tipos vida atual e membro perdido (contrato do PUT /vida), lidos pelos dois lados.

Do BE-10, para a parte C: FichaVidaService.aplicarAcoes também dispara ficha/estado.


O `.maximumSessions(1)` do item 3 saiu antes, no BE-11 (24/12). Não refazer.

Banido com sessão aberta continua acessando (achado do BE-11): RefreshAuthoritiesFilter recarrega o usuário e não olha o status. Recusar BANIDO ali com 401, com teste. Baixa prioridade.

Mudança (24/12, OPS-A 5e17bf2): sessão no banco e cookie de 30 dias já feitos pelo Estaleiro. O item 4 daqui (apagar max-age e timeout 12h) NÃO vale mais; só o limite geral de pedidos continua. Banido com sessão aberta também sai daqui: o Estaleiro faz.

## Mudança de ordem (24/12, dono)
B e C começam já, sem esperar BE-6 e BE-8. Em C, ligar os eventos nos services que existem hoje; os pacotes seguintes acrescentam a linha deles. Já feito fora daqui: sessão no banco e 30 dias (OPS-A); não mexer em max-age nem timeout (item 4), conferir se maximumSessions ainda existe (item 3). O container dorme com 15 min sem pedido: canal aberto o mantém ligado, então o cliente fecha o canal com a tela escondida; prever isso no contrato do FE-20. O evento diz quem fez e o que mudou em palavras curtas ("O Mestre deu 5 de dano"), sem expor NPC oculto nem anotação do Mestre. Incluir o teste de dois mexendo ao mesmo tempo (FICHA, última seção) e listar os endpoints que hoje gravam a ficha inteira.
