# PACOTE BE-20B · Títulos no servidor

Ficha: [BE-20](BE-20.md), parte B (critérios 6, 7 e 11). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do [BE-20C](BE-20C.md). Branch `fix/be-titulos`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre dá títulos (cadastrados ou criados na hora); o dono da ficha escolhe qual aparece junto do nome.

**Não mudar:** VANTAGEM, INSOLITUS, DESVANTAGEM; custo e saldo de pontos; contratos existentes (só campos novos no fim).

## Regras (decididas)
- Título cadastrado: `VantagemConfig` tipo `TITULO`, custo 0, 1 nível, com qualquer efeito (positivo, negativo, misto) ou nenhum. Só o Mestre dá e retira; não aparece para comprar.
- Título criado na hora: só nome e descrição, **sem efeito**, de um personagem só. Para ter efeito, cadastra-se o título (o diálogo da tela diz isso).
- O primeiro título recebido passa a aparecer; o dono ou o Mestre troca ou escolhe nenhum. Retirado o que aparecia, não aparece nenhum.
- O título é escrito como se lê depois da vírgula: "Dravok, o Matador de Dragões".

## Mudanças
1. `TipoVantagem`: `TITULO`. O CHECK já é removido pelo `ConstraintMigrationRunner` do BE-20C; provar no PostgreSQL.
2. `VantagemConfiguracaoService`: para TITULO, `formulaCusto = "0"`, `nivelMaximo = 1`, campos de desvantagem zerados; trocar o tipo de ou para TITULO com a vantagem em ficha → 409.
3. `FichaVantagemService`: `comprar` com TITULO exige Mestre (422 "Só o Mestre dá títulos"), sem pré-requisito e sem saldo, `custoPago = 0`, origem `MESTRE`; `listarDisponiveis` exclui TITULO.
4. Novo `model/FichaTitulo extends BaseEntity` (tabela `ficha_titulos`: `ficha_id`, `nome` 100 obrigatório, `descricao` 500), repositório.
5. `Ficha`: `titulo_exibido_vantagem_id` e `titulo_exibido_avulso_id` (`Long`, anuláveis, sem FK); no máximo um preenchido.
6. `FichaTituloService` + `FichaTituloController`:
   - `GET /api/v1/fichas/{id}/titulos` → `[{tipo: CADASTRADO|AVULSO, id, nome, descricao, exibido}]` (`id` = `FichaVantagem` ou `FichaTitulo`). Acesso de leitura da ficha.
   - `POST /fichas/{id}/titulos` (MESTRE: nome, descricao) cria o avulso; `DELETE /fichas/{id}/titulos/{tituloId}` (MESTRE). Cadastrado se dá e retira pelos endpoints de vantagem.
   - `PUT /fichas/{id}/titulos/exibido` `{tipo, id}` ou `{}` para nenhum (dono ou Mestre; o título tem de ser da ficha).
   - `nomesExibidos(List<Ficha>)` em lote (sem N+1); ponteiro para título retirado ou excluído = nenhum.
7. `titulo` (String, anulável) no fim de `FichaResponse` e `FichaResumoResponse`. `FichaMapper.toResponse(ficha)` ignora o campo; a `FichaController` preenche por um auxiliar único (`responder(ficha)` e `responder(lista)`), inclusive no construtor manual (:566) e nas listas de NPC.
8. Ficha duplicada: copia os avulsos e o ponteiro (ids novos).
9. Padrão do jogo novo: categoria "Título" (`#d4af37`, ordem 11) e, em `DefaultVantagensProvider` (tipo TITULO, fórmula "0", 1 nível):

| Sigla | Nome | Efeito |
|---|---|---|
| TMDR | o Matador de Dragões | +1 B.B.A |
| TAND | o Andarilho | nenhum |
| TPER | o Perjuro | -1 Reflexo |

Sigla que colidir: PARE. Export, import e duplicação de jogo já levam o tipo; conferir por teste. Jogos já criados não mudam.

## Testes a escrever primeiro
`service/FichaTituloIntegrationTest`:
1. Mestre dá cadastrado: saldo não muda, efeito entra, passa a aparecer; jogador não consegue dar.
2. Título negativo baixa o número; retirar devolve.
3. Avulso: Mestre cria; jogador → 403; não aparece em outra ficha nem na configuração.
4. Dono troca e tira o exibido; título de outra ficha → 422; ficha alheia → 403.
5. Retirar o exibido deixa `titulo` nulo.
6. `titulo` vem no GET da ficha, na lista, no resumo e nos NPCs.
7. Duplicar ficha leva títulos e escolha.

Também: configuração (força "0" e 1 nível), `listarDisponiveis` sem títulos, jogo novo com os três.

## Verificação
`um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez. No `rpg-qa-postgres`, banco povoado pela base do BE-20C: criar TITULO e a tabela nova.
Pronto quando: verde, prova no PostgreSQL e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte.
Entrega: hashes, `diff --stat`, saídas, veredito, um JSON de `/titulos`.

## Conflitos
| Pacote | Onde | Como tratar |
|---|---|---|
| BE-20C | `TipoVantagem`, `FichaVantagemService`, provider | Depois dele |
| BE-14A | `FichaController`, `copiarSubRegistros`, export | Um por vez; rebase simples |
| BE-17A, BE-18A, BE-19A | `FichaController`, respostas da ficha | Um por vez; campo novo no fim |
| BE-6 | `VantagemConfiguracaoService` | BE-20B antes; TITULO continua com fórmula "0" |
| BE-10, BE-12, BE-13, BE-3 bloco 3 | já na base | |

Publicar **junto** com o [FE-38](FE-38.md).
