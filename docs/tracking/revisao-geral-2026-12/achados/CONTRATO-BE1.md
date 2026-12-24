# Contrato do BE-1 para o front

Branch `fix/be-contrato`, merge com `fix/revisao-geral` em `9233f7e`. Os valores dos JSON são ilustrativos; os nomes dos campos são os dos DTOs.

## Para o front

- PUT ficha: null mantém; para apagar a descrição envie "".
- PUT jogo: campo ausente ou null mantém (datas não têm como ser limpas).
- meuRole vem preenchido também para participação PENDENTE/REJEITADA/BANIDA (CT-18 fora do pacote); use meu-status para o status.
- meu-status com dois papéis devolve JOGADOR; só Mestre devolve MESTRE. minha-solicitacao só atua no papel JOGADOR.
- Nomes: bonusId, aptidaoId, atributoId, classeId.

## JSON

- GET/POST classes/{id}/bonus: {"id":1,"bonusId":3,"bonusNome":"B.B.A","valorPorNivel":1.5} (GET = array; DELETE .../bonus/{id} = 204)
- GET/POST classes/{id}/aptidao-bonus: {"id":1,"aptidaoId":4,"aptidaoNome":"Furtividade","bonus":2}
- GET/POST racas/{id}/bonus-atributos: {"id":1,"atributoId":2,"atributoNome":"Força","bonus":-1}
- GET/POST racas/{id}/classes-permitidas: {"id":1,"classeId":5,"classeNome":"Guerreiro"}
- PUT classes|racas/reordenar?jogoId=1 corpo {"itens":[{"id":5,"ordemExibicao":0}]} = 204
- GET jogos: [{"id":1,"nome":"X","descricao":null,"totalParticipantes":1,"ativo":true,"meuRole":"MESTRE","criadoEm":"2026-12-24T10:00:00"}]
- GET jogos/{id}, /ativo, POST, PUT, ativar: {"id":1,"nome":"X","descricao":null,"dataInicio":null,"dataFim":null,"ativo":true,"totalParticipantes":1,"meuRole":"MESTRE"} (ativo sem jogo = 404)
- GET jogos/publicos: [{"id":1,"nome":"X","descricao":null,"nomeMestre":"Ana","totalJogadores":2}]
- GET fichas/{id}/prospeccao: [{"dadoProspeccaoConfigId":1,"dadoNome":"d6","numeroFaces":6,"quantidade":2}] (só dados já concedidos; dado excluído some)
- Erros 400/404/405: {"timestamp":"...","status":400,"message":"...","path":"/api/..."}
- Categoria e pontos de vantagem: só o corpo da requisição mudou (jogoId opcional).
