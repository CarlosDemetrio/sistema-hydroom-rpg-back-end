# PACOTE BE-21A · Mural do grupo no servidor

Ficha: [BE-21](BE-21.md). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo). Tela: [FE-44](FE-44.md).
Repo: ficha-controlador. Base: `fix/revisao-geral`. Branch `fix/be-mural`, worktree própria.
Um commit por item (A, B), teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre publica avisos no jogo, os participantes aprovados leem, e cada um sabe o que ainda não viu, em qualquer aparelho.

**Não mudar:** anotações, pastas e imagens da ficha (inclusive `visivelParaTodos`, que segue sem efeito); entrada e aprovação de participantes; duplicação e export/import (aviso é da mesa, não é configuração: não vai junto).

Anotação da ficha não serve de base: exige `ficha_id` obrigatório, e o `ddl-auto` não solta NOT NULL. Por isso, tabela nova.

## A. Avisos
1. `model/Aviso extends BaseEntity`, tabela `mural_avisos`, índice em `jogo_id`: `jogo` (ManyToOne lazy, not null), `autor` (`Usuario`, lazy, not null), `titulo` (200), `conteudo` (TEXT), `fixado` (boolean, not null, false), `publicadoEm` (not null, truncado em milissegundos).
2. Repository (por jogo, ordem `fixado desc, publicadoEm desc, id desc`, com o autor; `findByIdAndJogoId`; `countByJogoId`), `MuralService`, `MuralController` e mapper (no controller), em `/api/v1/jogos/{jogoId}/mural`.

| Endpoint | Quem (`@authz`) | Faz |
|---|---|---|
| `GET` | `isParticipanteNoJogo` | `{"avisos":[{id, titulo, conteudo, fixado, autorNome, criadoEm, publicadoEm, novo}]}` |
| `POST` | `isMestreNoJogo` | `{"titulo","conteudo","fixado"}` |
| `PUT /{id}` | `isMestreNoJogo` | `{"titulo","conteudo"}` |
| `PUT /{id}/fixado` | `isMestreNoJogo` | `{"fixado":true}` |
| `DELETE /{id}` | `isMestreNoJogo` | soft delete |

Título e conteúdo obrigatórios; título até 200, conteúdo até 20.000 caracteres (400). Aviso de outro jogo → 404. Mais de 200 no jogo → 422 "O mural já tem 200 avisos. Apague um antigo para publicar.". `conteudo` é o HTML do editor, gravado como veio; quem limpa é a tela, como nas anotações.

**Editar o título ou o texto renova `publicadoEm`** (o aviso volta a ser novo para os jogadores). Salvar sem mudar nada, fixar e desafixar não renovam.

## B. O que é novo
1. `model/JogoParticipante`: `@Column(name = "mural_lido_em") LocalDateTime muralLidoEm` (anulável).
2. `novo` = quem pede **não é Mestre do jogo** e (`muralLidoEm` nulo ou `publicadoEm` depois dele).
3. `GET /novos` → `{"total":2}` (mesma regra de `novo`; Mestre recebe 0). Sem carregar o conteúdo.
4. `POST /lido` `{"ate":"<maior publicadoEm que a tela mostrou>"}` → 204. Grava `max(atual, min(ate, agora))` em todas as linhas ativas do usuário no jogo. Assim um aviso publicado entre o ler e o marcar continua novo. `GET` não marca nada.

## Testes a escrever primeiro
`service/MuralIntegrationTest`:
1. Mestre publica, edita, fixa e apaga; a ordem põe o fixado primeiro, depois o mais recente.
2. Jogador aprovado lê; pendente, banido e de outro jogo → 403; jogador não publica, edita, fixa nem apaga; aviso de outro jogo → 404.
3. Sem marcar, tudo novo e `novos` conta; marcar até o 2º deixa o 3º novo; `ate` antigo não volta atrás; `ate` no futuro não esconde o próximo.
4. Editar o texto volta a ser novo; fixar não.
5. Mestre não tem novos.
6. Sem título, sem texto ou acima do tamanho → 400.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: `MuralIntegrationTest` e a de participantes. No `rpg-qa-postgres`, database próprio, subir sobre banco povoado, conferir tabela e coluna, e repetir publicar > marcar lido > `novo=false` (a precisão da data é o que o H2 pode mascarar).

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de um `GET` com aviso novo.

## Ordem e conflitos
Não depende de nenhum pacote da fila do cálculo e não toca nos arquivos deles: pode ser construído a qualquer momento. Único arquivo existente tocado: `JogoParticipante` (uma coluna).
BE-9B/C (tempo real): quando ligar os eventos, incluir `jogo/mural` (publicar, editar, fixar, apagar).

## Decisões tomadas (o dono pode trocar)
- Editar o texto marca como novo de novo; fixar não.
- O Mestre é o único que publica (um Mestre por jogo, então "os dele" são todos).
- Sem histórico de quem leu.

## Sugestões (não fazer)
- O Mestre ver quem já leu.
