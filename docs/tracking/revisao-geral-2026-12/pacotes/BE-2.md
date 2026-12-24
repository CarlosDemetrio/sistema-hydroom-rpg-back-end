# PACOTE BE-2
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: a criar pelo Orquestrador depois do BE-1. Trabalhe só nela, por caminho absoluto.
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

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-40 (P1, mas afeta todas as fichas):** `mapper/FichaMapper.java`, `toResponse`. A resposta sai sempre com `isNpc: false` (o `FichaMapperImpl` gerado tem `boolean isNpc = false;`: a propriedade da entidade é `npc`, o campo do record é `isNpc`). Acrescentar `@Mapping(target = "isNpc", source = "npc")`. Aceite: criar NPC, `GET /fichas/{id}` e `GET /jogos/{id}/npcs` trazem `isNpc: true`; ficha de jogador, `false`. O status inicial do NPC não muda (continua rascunho até `completar`).
- **QA-64 (P2):** `service/FichaItemService.java:158,200` grava o e-mail em `adicionadoPor`, e a tela o mostra. Gravar o nome do usuário nos registros novos; registros antigos ficam. Se algum código comparar esse campo com o e-mail, PARE. Aceite: item recém-adicionado traz o nome, sem `@`.
