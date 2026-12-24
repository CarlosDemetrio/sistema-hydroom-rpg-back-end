# PACOTE BE-8 · Padrões de fábrica e completar jogo existente
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo) e achados/PADROES.md. Worktree: a criar pelo Orquestrador. Depende de: BE-2, BE-3, BE-4, BE-5 e BE-6.
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate, exemplos de JSON.

Objetivo: o jogo nasce com dificuldades de NPC, e um jogo que já existe recebe o que falta sem nada do Mestre ser alterado.
Não mudar: valores padrão que já existem; registro existente (nome, valor, ordem); fichas.
Raiz: src/main/java/br/com/hydroom/rpg/fichacontrolador.

1. Novo `config/defaults/DefaultNpcDificuldadesProvider.java` e DTO em `dto/defaults`; expor em `config/GameDefaultConfigProvider.java` e `DefaultGameConfigProviderImpl.java`; criar em `service/GameConfigInitializerService.java` depois dos atributos. 10 modelos, nome "Fácil (físico)" … "Chefe (mágico)", valores da seção 4 do PADROES.md, por abreviação; sigla ausente é pulada. Comentário no provider: "valores sugeridos, sem fonte no glossário".
2. `service/configuracao/AtributoConfiguracaoService.java`: valor de modelo de NPC não bloqueia a exclusão do atributo; as linhas `NpcDificuldadeAtributo` saem junto. Os demais bloqueios do BE-3 continuam.
3. `service/FichaService.java`: ficha NPC não valida saldo de pontos em `atualizarAtributos`. Se o BE-2 já isentou, só o teste.
4. Novo `controller/configuracao/ConfiguracaoPadraoController.java` (MESTRE), com a lógica no `GameConfigInitializerService`:
   - GET /api/v1/jogos/{id}/configuracoes/padrao-faltante → `[{tipo, quantidade, nomes[]}]` (só prévia).
   - POST /api/v1/jogos/{id}/configuracoes/completar `{tipos:[...]}` → `{criados:[{tipo, quantidade}], pulados:[{tipo, nome, motivo}]}`.
   Regra de "falta", nesta ordem:
   a. tipo sem nenhum registro ativo: cria o padrão daquele tipo, na ordem do initializer. Nome que só existe excluído: restaurar com os dados do padrão (mesma regra do BE-18/22).
   b. tipo com algum registro: não cria nada (item apagado ou renomeado pelo Mestre não volta).
   c. exceção `VANTAGENS_DE_CLASSE`: classe com o nome padrão e **nenhuma** vantagem predefinida recebe as padrão cujas vantagens existem pela sigla.
   - Referência que não existe (bônus, atributo, aptidão renomeados) ou sigla/abreviação já usada no jogo: pular e listar em `pulados`, nunca falhar o lote.
   - Recalcular fichas e devolver `X-Fichas-Recalculadas` (mecanismo do BE-3).

Teste primeiro (`ConfiguracaoPadraoIntegrationTest`): jogo novo tem 10 dificuldades e prévia vazia; jogo com as raças todas excluídas completa e volta a ter 6; jogo com 1 classe criada pelo Mestre não ganha classes; chamar duas vezes não duplica; excluir o atributo AST num jogo com modelos funciona.
Conferir também em PostgreSQL (rpg-qa-postgres, database próprio).

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-71 (P2), parte do back:** criar `PUT /reordenar?jogoId=` (MESTRE), pelo `ReordenacaoService`, para habilidades, categorias de vantagem, tipos de item, raridades e itens, no padrão de `VantagemController`. Só esses cinco controllers e o que o `ReordenacaoService` exigir. Aceite: inverter a ordem de dois registros e listar de novo traz a ordem nova; registro de outro jogo é recusado. A tela é do FE-17.
