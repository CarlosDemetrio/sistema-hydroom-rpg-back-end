# PACOTE BE-2
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be2 (branch fix/be-pontos, a partir do BE-1 ainda em revisão). Trabalhe só nela, por caminho absoluto.
Detalhe de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/BE.md. Raiz do código: src/main/java/br/com/hydroom/rpg/fichacontrolador.
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate e o que mudou de contrato para o front.

### BE-2 · Pontos, vida e vantagens (complementa o existente)
Objetivo: o saldo de pontos é um só em toda a aplicação e a ficha sempre salva.
Não mudar: fórmulas dos totais, configuração padrão, formato das respostas.
Mudanças:
- `repository/NivelConfigRepository.java` → `findByJogoIdAndNivelLessThanEqual(Long jogoId, Integer nivel)`.
- Novo `service/PontosFichaService.java` → totais de atributo, aptidão e vantagem: soma de `NivelConfig` até `ficha.nivel`, mais classe e raça (aptidão: só `NivelConfig`). Mover para cá o cálculo de `FichaResumoService.java:88-139`.
- `service/FichaResumoService.java:92-139` (BE-33) → usar `PontosFichaService`. Hoje: `nivelConfigRepository.findByJogoIdAndNivel(jogoId, nivelAtual)`, só o nível atual.
- `service/FichaValidationService.java:38-54,81-98` (BE-03) → receber o total calculado, não o `NivelConfig`. O limitador por atributo continua vindo do `NivelConfig` de `ficha.nivel`.
- `service/FichaService.java:1076-1096` (BE-03) → buscar o nível por `ficha.getNivel()`, não por XP. `atualizarAtributos` e `atualizarAptidoes` (BE-34) → validar saldo, 422.
- `service/FichaService.java` `recalcular` (BE-17) → antes de carregar as listas, criar os sub-registros que faltam, reusando a lógica de `inicializarSubRegistros:776-857`.
- `service/FichaService.java:317-392` (BE-05) → classe ou raça inexistente vira nula antes de salvar.
- `service/FichaService.java:423-471` (BE-36) → copiar itens, descrição, descrição física e `outros` das aptidões.
- `service/FichaCalculationService.java:167,208` (BE-32) → só `null` significa não inicializado; limitar atual ao total; em ficha `RASCUNHO`, atual acompanha o total (D-10):
  ```java
  if (vida.getVidaAtual() == null || vida.getVidaAtual() == 0) { vida.setVidaAtual(vidaTotal); } // hoje
  ```
  `:500-520` (BE-35) → zerar `classe` das aptidões antes de aplicar. `buildVariaveisAtributos` (BE-12) → incluir `nivel`.
- `service/FichaVantagemService.java` → BE-20 (restaurar linha excluída), BE-31 (saldo, 422), BE-30 (chamar `FichaService.recalcularFicha(fichaId)` após comprar, subir, conceder e revogar). Conferir dependência circular entre os dois services; se houver, PARE.
- `service/FichaItemService.java:281` (BE-37) → 422 com durabilidade nula.
- `repository/FichaItemRepository.java:34-42` (BE-39) → remover `JOIN FETCH ic.efeitos`; conferir que todos os chamadores estão em transação.

Teste primeiro: `FichaServiceIntegrationTest`: dado nível 1 com 3 pontos distribuídos, quando renomeia, então salva. `FichaCalculationItemEfeitoIntegrationTest`: dado dois anéis de +1, então FOR soma 2.

Insólitus não pode ser comprado (D-07): recusar com 422. Expor custoProximoNivel na resposta de vantagem (J41).

Decisão do Orquestrador: NPC não valida saldo de pontos nem o limitador do nível, em nenhum caminho (atributos, aptidões, salvar ficha); os modelos de dificuldade passam do saldo do nível. Teste: aplicar dificuldade alta a um NPC responde sucesso. Ficha de jogador continua validando.

Acréscimo (achado do BE-5): vantagens do jogo padrão têm custo com `nivel` ("nivel", "nivel * N"), mas calcularCustoVantagem (FormulaEvaluatorService) só conhece custo_base e nivel_vantagem. Confirmado por leitura, falta provar. Em fórmula de custo, aceite `nivel` como sinônimo de nivel_vantagem, na validação do cadastro e no cálculo, sem mudar os dados padrão nem os outros tipos de fórmula. BE-4 já está integrado, então esse arquivo é do BE-2 agora.
Teste primeiro: para TODA vantagem do jogo padrão, o custo do nível 1 até o máximo calcula sem erro e fica acima de 0; e comprar uma com `nivel` responde sucesso.
QA-25 (P0): a tela já ensina `nivel`, e a recusa está em `VantagemConfiguracaoService:348`; a padrão "Riqueza" usa `nivel * 5` (`DefaultVantagensProvider:433`) e hoje não se edita nem se compra. Aceite: salvar `nivel * 2` responde sucesso; comprar Riqueza no nível 1 custa 5.

## Vantagens disponíveis para a ficha (pedido do desenho, TELAS.md 1.7)
Fazer depois dos itens de `PontosFichaService` e `FichaVantagemService` acima. A tela precisa separar o que dá e o que não dá para comprar; custo e pré-requisito são configuráveis e o front não avalia fórmula.
- `controller/FichaController.java` (junto de `GET /api/v1/fichas/{id}/vantagens`) → `GET /api/v1/fichas/{id}/vantagens/disponiveis`.
- Novo `dto/response/VantagemDisponivelResponse.java`: `record(Long vantagemConfigId, Integer nivelAtual, Integer nivelMaximo, Integer custoProximoNivel, boolean podeComprar, List<String> motivos)`.
- `service/FichaVantagemService.java` → um item para cada `VantagemConfig` do jogo (`findByJogoIdOrderByOrdemExibicao`), menos as `INSOLITUS`. Mesma permissão de leitura da ficha (`verificarAcessoLeitura`).
  - Não comprada: `nivelAtual` 0, custo do nível 1.
  - Comprada: custo = custo(nível + 1) − `custoPago` (J41). No nível máximo: custo nulo, `podeComprar` falso, motivo "Já está no nível máximo".
  - `motivos` em português, um por grupo não atendido ("Requer Força 5 (você tem 3)", OU dentro do tipo, E entre tipos) e "Faltam 2 pontos". Reusar a verificação de `verificarPreRequisitosPolimorficos` (extrair, sem duplicar regra).
  - Saldo pelo `PontosFichaService`, o mesmo da compra. Fórmula inválida: custo nulo, `podeComprar` falso, motivo "Fórmula de custo inválida"; a lista nunca responde erro por causa de uma vantagem.
  - NPC não valida saldo (decisão abaixo): não entra motivo de pontos.
- Teste primeiro (`FichaVantagemServiceIntegrationTest`, um caso por vez): sem saldo; pré-requisito OU do mesmo tipo e E entre tipos; fórmula com `nivel`; comprada abaixo e no máximo; fórmula quebrada; Insólitus fora; jogador em ficha alheia 403. E: todo item com `podeComprar` verdadeiro compra com sucesso.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-40 (P1, mas afeta todas as fichas):** `mapper/FichaMapper.java`, `toResponse`. A resposta sai sempre com `isNpc: false` (o `FichaMapperImpl` gerado tem `boolean isNpc = false;`: a propriedade da entidade é `npc`, o campo do record é `isNpc`). Acrescentar `@Mapping(target = "isNpc", source = "npc")`. Aceite: criar NPC, `GET /fichas/{id}` e `GET /jogos/{id}/npcs` trazem `isNpc: true`; ficha de jogador, `false`. O status inicial do NPC não muda (continua rascunho até `completar`).
- **QA-64 (P2):** `service/FichaItemService.java:158,200` grava o e-mail em `adicionadoPor`, e a tela o mostra. Gravar o nome do usuário nos registros novos; registros antigos ficam. Se algum código comparar esse campo com o e-mail, PARE. Aceite: item recém-adicionado traz o nome, sem `@`.

Acréscimo do dono (24/12), regra de dano: dano em um membro também sai da vida atual da ficha; dano que alcança a vida do membro deixa o membro perdido (campo calculado `perdido` na resposta, sem coluna nova). Aplicar pela DIFERENÇA do dano do membro: aumentar 5 tira 5 da vida atual, desfazer 5 devolve 5, sem passar da vida total. Salvar o mesmo estado duas vezes não desconta duas vezes. Se a requisição de hoje manda vida atual e danos juntos, proponha o contrato ao Orquestrador antes de construir. Vale para NPC. Teste primeiro. Último item do pacote.

Contrato de dano (PUT /fichas/{id}/vida), decidido: vidaAtual e essenciaAtual opcionais; ausente = não mexe no que está gravado. vidaAtual PRESENTE = valor final, sem desconto por cima. vidaAtual AUSENTE = gravada menos a soma de (danoNovo - danoGravado) dos membros enviados, entre 0 e a vida total. Membro não enviado não muda. A resposta traz os valores finais. estado-combate: cada membro ganha perdido = vida > 0 e danoRecebido >= vida.

Regra do dono (24/12): vantagem pode ser exclusiva de uma classe, de uma raça, ou de raça + classe. Já é representada por pré-requisitos RACA e CLASSE (OU dentro do tipo, E entre tipos: Elfo + Mago exige os dois).
No GET vantagens/disponiveis: devolver `exclusivaDe` {racas[], classes[]} (nomes) e `foraDoPerfil` = true quando a raça ou a classe da ficha não atende. Compra fora do perfil é recusada com motivo claro, inclusive com raça ou classe ainda não escolhida. Se a ficha em rascunho trocar de raça ou classe tendo vantagem que deixou de atender, não apagar: a resposta de disponíveis marca `irregular` = true e concluir a ficha é recusado com o nome da vantagem. Vantagem concedida pelo Mestre ou pré-definida da classe ou raça não conta como irregular. Testes: só raça, só classe, raça + classe com um dos dois errado, e com os dois certos.
