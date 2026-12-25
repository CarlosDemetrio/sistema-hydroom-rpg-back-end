# Entrega BE-22A · Builder Clarim

Branch `fix/be-habilidades` (worktree wt-be-habil), base 44c19429, sem push.
- `1bf38529` A · custo de essência no cadastro
- `b0ed50a5` B · habilidades na ficha (inclui a sua resposta A sobre o 409)
- `186ab399` C · usar na Sessão
27 arquivos, +1222 −17.

## Provas
- Rodada final, uma execução: **286 testes, 0 falhas, 2 pulados** (em ListasDoBancoMigrationTest). Não existe classe `FichaSessao*`; a Sessão está em `FichaAcoesSessao*`.
- PostgreSQL 16 meu, banco criado pelo `qa-p4.jar`: o jar novo subiu sem ERROR, criou `ficha_habilidades` e `habilidade_config.custo_essencia`; usar, repetir, recusar, desfazer, duplicar ficha e jogo OK. Container, app e login falso derrubados.
- Sem valor novo de enum no banco; nenhuma gravação de configuração nova (VersaoDasRegras intacto).
- `jev-decide gate`: COMPLETE 0,92 (scope_creep 0,59, security 0,64). `jev-gate`: **PRONTO REVISAO=OPUS RISCOS=permissao** (o 1º disparo deu RETRY porque o log não tinha os nomes dos testes).

## Contrato para a tela (FE-43)
`GET /api/v1/fichas/{fichaId}/habilidades` (POST 201, PUT /{id} 200, DELETE /{id} 204)
```json
[{"id":1,"habilidadeConfigId":1,"propria":false,"nome":"Giro antigo","danoEfeito":"2D6+FOR","descricao":null,"custoEssencia":3},
 {"id":2,"habilidadeConfigId":null,"propria":true,"nome":"Grito","danoEfeito":"medo","descricao":"Assusta","custoEssencia":1}]
```
POST: `{"habilidadeConfigId":3}` **ou** `{"nome","danoEfeito","descricao","custoEssencia"}`. PUT só nas próprias e troca os quatro campos.

`estado-combate` ganha no fim:
```json
"habilidades":[{"id":1,"nome":"Giro antigo","danoEfeito":"2D6+FOR","descricao":null,"custoEssencia":3}]
```
Ação: `{"id":"...","tipo":"HABILIDADE","habilidadeId":1}` (`valor` ignorado). Uso recusado:
```json
{"id":"uso-pg-0002","vida":0,"essencia":0,"membroId":null,"membro":0,"motivo":"Falta essência: Giro antigo custa 3 e você tem 1.","restauracaoId":null,"itemId":null,"item":0}
```
Cadastro do jogo: `custoEssencia` (0 a 999) no request, response, export e import.
409 ao excluir habilidade em uso: Mestre/ADMIN com nomes; demais "Não é possível excluir: esta habilidade está em uso em fichas do jogo. Peça ao Mestre."

## Atenção na tela
- PUT do cadastro sem `custoEssencia` (ou null) **apaga** o custo: publicar junto com o FE-43.
- Essência desligada: a lista mantém o custo e `essenciaAtual` vem nulo; esconder "Usar".
- Habilidades desligadas: GET e estado vêm vazios; POST/PUT/DELETE dão 422; o uso é recusado.
- Ao vivo: pôr, mudar e tirar avisam com parte `ficha`; o uso, com parte `estado`. A Sessão deve reler o estado-combate ao voltar (já previsto no FE-43).

## Sugestões (não fiz)
- O aviso ao desligar Habilidades conta só o cadastro; não conta habilidades próprias das fichas.

## Revisão do Orquestrador (25/12, 04:11)
APROVADO 186ab399.
