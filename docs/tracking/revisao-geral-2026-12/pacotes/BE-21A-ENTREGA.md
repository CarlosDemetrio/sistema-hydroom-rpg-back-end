# Almenara · BE-21A Mural do grupo no servidor · pronto para revisão

Worktree wt-be-mural, branch fix/be-mural, base 60ebb4e7 (o merge das sobras de erros entrou na branch logo que comecei). Sem push.

## Commits
- 1c6dc7e8 feat(mural): o Mestre publica avisos para os participantes do jogo
- 735d1d96 feat(mural): cada participante sabe o que ainda não viu

`git diff --stat 60ebb4e7`: 18 arquivos, +847. Existentes tocados: JogoParticipante (coluna), JogoParticipanteRepository (2 consultas), Eventos (método `mural`), ValidationMessages.

## Verificação
- `um-teste.sh ./mvnw -B test -Dtest=MuralIntegrationTest,LigacaoMuralTest,JogoParticipante*Test,ParticipanteSecurityServiceTest,VersaoDasRegrasTest,ForaDoJogoIntegrationTest,ErroForaDosControllersIntegrationTest` → `Tests run: 97, Failures: 0, Errors: 0, Skipped: 0` · BUILD SUCCESS
- Vermelho antes: A 7/7 (404), B 5 de 12.
- PostgreSQL 16 próprio: povoado pelo jar de 3fb25578 (sem tabela nem coluna), depois o jar novo por cima. Criados mural_avisos, idx_mural_aviso_jogo e jogo_participantes.mural_lido_em (6 casas, anulável), sem ERROR no log. Publicar → novo=true, total 1 → marcar lido → novo=false, total 0; o publicado depois volta a contar. Container, app e login falso derrubados.
- `jev-gate`: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao (as 1ªs passadas deram RETRY: base errada e, depois, o log com ERRORs esperados dos testes lido como falha)
- `jev-decide gate`: COMPLETE conf=0.99 scope_creep=0.30 security=0.52
- `jev-decide classify` deu ESCALATE conf=0.76; fiz eu mesma a tarefa, sem subagente. A revisão Opus cobre.
- Não rodei: suíte completa, LigacaoEventosTest, build nativo.

## Contrato (base /api/v1/jogos/{jogoId}/mural)
```json
{
  "GET ''":            {"quem": "participante aprovado", "200": {"avisos": [{"id": 1, "titulo": "Sábado", "conteudo": "<p>Próxima sessão às 19h</p>", "fixado": false, "autorNome": "Mestre QA", "criadoEm": "2026-12-25T03:52:38.075153", "publicadoEm": "2026-12-25T03:52:38.073", "novo": true}]}},
  "GET /novos":        {"quem": "participante aprovado", "200": {"total": 1}},
  "POST /lido":        {"quem": "participante aprovado", "body": {"ate": "2026-12-25T03:52:38.073"}, "204": null},
  "POST ''":           {"quem": "Mestre", "body": {"titulo": "até 200", "conteudo": "até 20000", "fixado": false}, "201": "aviso (novo=false)"},
  "PUT /{id}":         {"quem": "Mestre", "body": {"titulo": "", "conteudo": ""}, "200": "aviso"},
  "PUT /{id}/fixado":  {"quem": "Mestre", "body": {"fixado": true}, "200": "aviso"},
  "DELETE /{id}":      {"quem": "Mestre", "204": null},
  "erros":             {"400": "campo vazio ou acima do limite", "403": "não participa ou não é Mestre", "404": "aviso de outro jogo", "422": "O mural já tem 200 avisos. Apague um antigo para publicar."},
  "evento":            {"tipo": "jogo", "parte": "mural", "quando": "publicar, editar, fixar, desafixar, apagar; depois do commit; salvar igual não avisa"}
}
```
Para o FE-44: os exemplos são de um GET real; mandar em `ate` o `publicadoEm` exatamente como veio (sem `Z`). Ordem do GET: fixados, depois publicadoEm mais recente. Ordene o "maior publicadoEm" sobre todos os avisos, não pegue o primeiro.

## Decisões minhas
- Jogo excluído: participantes recebem 403 (participações já são encerradas); ADMIN recebe 404. Os avisos não são apagados um a um, JogoService não mudou.

## Sugestão (não feita)
- POST /lido não emite evento: o número num segundo aparelho só baixa na próxima leitura.

## Revisão do Orquestrador (25/12, 03:58)
APROVADO 735d1d96: permissões, isolamento entre jogos e marca de leitura conferidos no código.
