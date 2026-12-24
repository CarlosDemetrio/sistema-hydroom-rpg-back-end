# PACOTE BE-1 · Contrato que o front precisa para funcionar
Objetivo: as ações de tela que hoje sempre falham por culpa do back passam a responder como o front espera.
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be1 (branch fix/be-contrato). Trabalhe SÓ nela, com caminho absoluto.
Base: /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/CONTRATO.md (IDs CT-*). BE = src/main/java/br/com/hydroom/rpg/fichacontrolador.
Não mudar: cálculo da ficha, configuração padrão, demais endpoints e nomes de campos existentes. Não endurecer segurança (fora do escopo).

Um commit por item, teste de integração primeiro:
1. CT-02 Recriar em ClasseController e RacaController os endpoints removidos no commit ba52d29 (use `git show ba52d29^:<arquivo>` como base), mantendo os de hoje: GET/POST/DELETE de classes/{id}/bonus, classes/{id}/aptidao-bonus, racas/{id}/bonus-atributos, racas/{id}/classes-permitidas; PUT classes/reordenar e racas/reordenar?jogoId= via ReordenacaoService. Nomes dos campos: os DTOs do back (bonusId, aptidaoId, atributoId). Teste via MockMvc.
2. CT-04 CreateCategoriaVantagemRequest e CreatePontosVantagemRequest: jogoId deixa de ser obrigatório no corpo; vale o do path.
3. CT-05 e CT-21 Preencher meuRole nas respostas de jogo (listar, buscar, ativo, criar, atualizar, ativar). Com dois papéis no jogo, MESTRE vence. totalParticipantes conta só JOGADOR com status APROVADO.
4. CT-07 RefreshAuthoritiesFilter usa a mesma regra do login (tipoUsuario ADMIN vira ROLE_ADMIN), em método único compartilhado com CustomOAuth2UserService.
5. CT-14 Usuário MESTRE e JOGADOR no mesmo jogo não pode causar 500 em meu-status, minha-solicitacao e onde mais se use o Optional de duas linhas.
6. CT-15 GlobalExceptionHandler: 400 para JSON inválido, parâmetro ausente e tipo errado; 404 para rota inexistente; 405 para verbo errado. Corpo no formato de erro que já existe.
7. CT-17 e J12 UpdateFichaRequest aceita descricao e o service salva; null mantém o valor atual.
8. CT-19 PUT de jogo só altera campo enviado (datas e imagem não são apagadas quando ausentes).
9. CT-20 Login não sobrescreve o nome que o usuário editou no perfil.
10. J45 GET /api/v1/fichas/{id}/prospeccao: lista das quantidades por dado (use FichaVidaService.listarProspeccoes), mesma permissão de leitura do resumo.
11. CT-06 GET /api/v1/jogos/publicos: jogos não excluídos em que o usuário atual não tem participação, com id, nome, descricao, nome do mestre e total de jogadores aprovados. A entrada continua pelo endpoint solicitar, com aprovação do Mestre.

Verificação: ./mvnw -q test -Dtest=<suas classes> a cada item. Não rode a suíte inteira nem processos simultâneos: ver "Testes: um por vez" na FICHA.md. O Orquestrador roda a suíte.
Se algo não bater com o pacote: PARE e reporte.
Commits: português, semânticos, git add por caminho, sem Co-Authored-By. Sem push.
Entrega: hashes, diff --stat, totais dos testes, veredito do jev-decide gate e exemplo de JSON de cada resposta nova ou alterada (o front vai consumir).

## Atenção à suíte dividida
-Dtest=Classe NÃO roda as classes @Nested (a divisão perde uns 395 testes sem avisar). Use "Classe,Classe$*" para cada classe e confira a soma: a base tem 923 testes; a entrega precisa ter 923 mais os seus.

## Acréscimos (relatório final do backend, detalhe em achados/BE.md)
### BE-1 · acréscimos ao pacote existente
Objetivo: telas de administrador, entrada no jogo e criação de jogo param de falhar.
Não mudar: cálculo da ficha, configuração padrão.
Mudanças:
- `repository/UsuarioRepository.java:25-30` e `service/UsuarioAdminService.java:28-30` (BE-06) → montar `padrao` no service e trocar a condição por `LOWER(u.nome) LIKE :padrao OR LOWER(u.email) LIKE :padrao`:
  ```java
  String padrao = (search == null || search.isBlank()) ? "%" : "%" + search.toLowerCase() + "%";
  ```
- `service/JogoService.java:178-181` (BE-42) → `ResourceNotFoundException`; ajustar o `catch` de `controller/AuthController.java:70-75`.
- `dto/request/CriarJogoRequest.java:23-25` e `DuplicarJogoRequest.java:8-10` (BE-45) → `@Size(min = 3, max = 200)`.
- `service/JogoParticipanteService.java:205-240` (BE-21) → restaurar a linha JOGADOR excluída antes de inserir. O filtro de excluídos a esconde: buscar por query nativa.
- `exception/GlobalExceptionHandler.java:38` (BE-41) → tratar `ObjectError` que não é `FieldError`.

Teste primeiro: `UsuarioAdminControllerIntegrationTest`: dado um ADMIN com `RefreshAuthoritiesFilter` ativo, quando lista sem busca, então 200. **O erro do BE-06 só aparece em PostgreSQL**: rodar também contra `rpg-qa-postgres`.
