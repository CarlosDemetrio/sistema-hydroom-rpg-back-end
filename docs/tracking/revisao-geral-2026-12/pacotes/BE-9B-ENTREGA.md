# Sineta · BE-9 parte B entregue (C começa agora)

Branch fix/be-tempo-real, base 0f01c91, sem push.

## Atenção antes de integrar
- **Gate não passou do mínimo.** `jev-decide gate`: COMPLETE 0,79, scope_creep 0,84, security 0,94. `jev-gate`: `DECISAO=ESCOPO REVISAO=OPUS RISCOS=area_sensivel,permissao` (critérios 0,87 a 0,97, escopo 0,63). Peço revisão 3a em Opus.
- Fora do texto do pacote, de propósito: (a) open-in-view desligado só em /api/v1/eventos (sem isso o aceite de pool 3 falha); (b) c5fba8b mexe em 3 mappers (vantagem excluída ainda apontada dava 500; só muda resposta que hoje é erro); (c) canal fechado pelo navegador deixa de virar ERROR no log; (d) autor/resumo no evento (pedido do dono).
- Uma revisão Opus (só leitura) rodou antes dos commits; corrigi o 500 do pacote e o primeiro pulso saindo pelo fio de envio. Ficou de fora: cliente muito lento pode atrasar o envio dos outros (fila única; aceitável nesta escala).

## Commits
3f2a3b4 chore(api): limite geral de 600 requisições por minuto
2cab7ab feat(eventos): canal SSE em GET /api/v1/eventos
e27fd0c feat(eventos): publicação depois do commit e versão das regras
c5fba8b fix(config): vantagem excluída ainda apontada não derruba a resposta
e0dfa7c feat(regras): pacote de regras do jogo numa chamada

24 files changed, 1380 insertions(+), 5 deletions(-)

## Testes (um por comando, um-teste.sh), todos exit 0, 35 casos, 0 falhas
LimiteGeralTest 1 · SecurityConfigIntegrationTest 4 · SessaoJdbcIntegrationTest 4 · PacoteRegrasIntegrationTest 6 · ReferenciaExcluidaIntegrationTest 6 · CanalEventosHttpTest 4 · EventosDestinatariosTest 10
Não rodei a suíte inteira nem build nativo.

PostgreSQL (database be9_tempo_real no rpg-qa-postgres), pool 3: coluna `versao_regras bigint default 0 not null` criada sobre banco povoado pela base; com 4 canais abertos há 30 s, GET /api/v1/jogos 200 em 0,01 a 0,07 s; desliga em 2 s; 0 ERROR e 0 vazamento no log.

**Achado:** o contrato dizia que bastava o endpoint não usar JPA. Não basta: o Spring Session grava a sessão no primeiro envio e, com open-in-view, a conexão ficava presa até o canal fechar.

## Para o FE-20
`GET /api/v1/eventos` (cookie de sessão), um `data:` por evento, sem `event:`:
{"tipo":"pulso"}   (ao abrir e a cada 25 s, junto do comentário ": ok")
{"tipo":"ficha","jogoId":1,"fichaId":7,"parte":"estado","v":1798070400123,"origem":"k3f9","autor":"MESTRE","resumo":"O Mestre deu 5 de dano"}
{"tipo":"regras","jogoId":1,"v":12,"autor":"MESTRE","resumo":"O Mestre mudou as regras do jogo"}
- `autor` e `resumo` são opcionais; NPC revelado chega ao jogador sem `resumo`.
- `origem` só aparece se a requisição mandar `X-Cliente-Id` (até 64 de A-Z a-z 0-9 _ -).
- **Fechar o canal com a tela escondida** (>30 s): canal aberto mantém o container ligado. Fechar também ao sair da conta: o logout não derruba o canal do servidor.
- Canal reaberto = recarregar o que está na tela (não há reenvio).

`GET /api/v1/jogos/{jogoId}/pacote-regras?conhecida=12` → 204, ou 200:
{"versao":13,"papel":"JOGADOR","atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"membrosCorpo":[],"classes":[],"classePontos":[],"classeVantagens":[],"racas":[],"racaPontos":[],"racaVantagens":[],"niveis":[],"pontosVantagem":[],"categoriasVantagem":[],"vantagens":[],"generos":[],"indoles":[],"presencas":[],"dadosProspeccao":[],"habilidades":[]}
Itens iguais aos dos endpoints de configuração. Sem "regras do jogo" (BE-6) nem partes ligadas/desligadas (BE-24A não está nesta base).

## Endpoints que gravam valor absoluto (tela velha pode apagar o que o Mestre fez)
| Endpoint | O que sobrescreve |
|---|---|
| PUT /fichas/{id} | cada campo enviado (nome, raça, classe, gênero, índole, presença, **xp**, renascimentos, descrição). Campo ausente fica |
| PUT /fichas/{id}/vida | vidaAtual, essenciaAtual e dano de cada membro enviado. O mais perigoso na sessão |
| PUT /fichas/{id}/atributos | base e nivel de cada atributo enviado |
| PUT /fichas/{id}/aptidoes | base (e sorte, se Mestre) de cada aptidão enviada |
| PUT /fichas/{id}/prospeccao | quantidade do dado |
| PUT anotações, pastas e imagens | título, texto e ordem do registro |
Já somam sobre o valor atual: POST /sessao/acoes, PUT /xp (concede), prospecção conceder/usar.
Para a mesa: o FE deve usar /sessao/acoes para vida e essência e mandar nos outros só o que mudou.

## Achados fora do escopo (li o código, não testei; não mudei)
1. PUT /fichas/{id} aceita `xp` e `renascimentos` de quem pode editar a ficha, inclusive o próprio Jogador. A decisão do PO é XP só leitura para ele.
2. GET de vantagens e de efeitos da configuração devolvem Insólitus ao Jogador e não conferem participação no jogo.
