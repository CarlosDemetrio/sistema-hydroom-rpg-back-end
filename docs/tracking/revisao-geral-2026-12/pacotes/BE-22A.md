# PACOTE BE-22A · Habilidades do personagem e "Usar" na Sessão

**Aprovado pelo dono em 24/12.**
Ficha: [BE-22](BE-22.md). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo). Tela: [FE-43](FE-43.md).
Repo: ficha-controlador. Base: `fix/revisao-geral` com BE-10 integrado (e, na ordem recomendada, BE-16A). Branch `fix/be-habilidades`, worktree própria.
Um commit por item (A, B, C), teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** a ficha tem habilidades (da lista do jogo ou próprias), e usar uma desconta a essência uma única vez, com desfazer.

**Não mudar:** fórmulas e cálculo (dano é texto); as ações de vida, essência, membro, item, desfazer e restaurar; vantagens; quem escreve no cadastro de habilidades do jogo.

## A. Custo no cadastro do jogo
Sem isto, habilidade da lista nunca teria "Usar".
1. `model/HabilidadeConfig`: `@Column(name = "custo_essencia") Integer custoEssencia` (anulável, 0 a 999; 0 grava nulo).
2. Levar o campo a `HabilidadeConfigRequest`, `HabilidadeConfigUpdateRequest`, `HabilidadeConfigResponse` e mapper. Em `HabilidadeConfigService.atualizarCampos`, atribuir direto, como `descricao` (nulo apaga).
3. Acompanhar em `ConfigExportResponse.HabilidadeExport`, `ConfigImportRequest`, `ConfigExportImportService` (:326 e :645; arquivo antigo importa) e `JogoDuplicacaoService.copiarHabilidades`.

## B. Habilidades na ficha
1. `model/FichaHabilidade extends BaseEntity`, tabela `ficha_habilidades`: `ficha` (ManyToOne lazy, not null), `habilidadeConfig` (ManyToOne lazy, nulo na própria), `nome` (100), `danoEfeito` (500), `descricao` (1000), `custoEssencia` (Integer). Os quatro últimos só na própria.
   Da lista é **referência, não cópia**: o que o Mestre corrigir vale em todas as fichas.
2. `UsoConfiguracaoService.USOS`: `Map.entry(HabilidadeConfig.class, List.of(ficha("FichaHabilidade", "e.habilidadeConfig.id = :id")))`. Excluir do jogo uma habilidade em uso dá 409 com os nomes das fichas, como nas outras configurações.
3. Repository (`findByFichaIdComConfig`, ordem por `id`, com `LEFT JOIN FETCH`; `findByIdAndFichaId`), service, `FichaHabilidadeController` e mapper (no controller):

| Endpoint | Faz |
|---|---|
| `GET /api/v1/fichas/{fichaId}/habilidades` | mesma regra de leitura da ficha (inclui NPC revelado) |
| `POST` | `{"habilidadeConfigId": 3}` **ou** `{"nome","danoEfeito","descricao","custoEssencia"}` |
| `PUT /{id}` | só as próprias |
| `DELETE /{id}` | tira da ficha (soft delete) |

Resposta: `{id, habilidadeConfigId, propria, nome, danoEfeito, descricao, custoEssencia}`, com os valores do cadastro quando é da lista.

Escrita: dono ou Mestre; NPC só Mestre (a regra de `FichaVidaService.verificarAcessoEscrita`).

| Recusa (422) | Texto |
|---|---|
| Ficha morta ou abandonada | os dois textos de "não recebe mudanças" do BE-10 |
| Os dois formatos juntos, ou nenhum; própria sem nome | "Escolha uma da lista ou dê um nome à sua." |
| Habilidade de outro jogo | "Essa habilidade não é deste jogo." |
| Da lista já na ficha, ou nome repetido na ficha (sem diferenciar maiúsculas) | "Essa habilidade já está na ficha." |
| `PUT` numa da lista | "Habilidade da lista se edita no cadastro do jogo." |
| Mais de 50 | "A ficha já tem 50 habilidades." |

Campos acima do tamanho ou custo fora de 0 a 999: 400.

4. `FichaService.copiarSubRegistros`: duplicar leva as habilidades.

## C. Usar na Sessão
Entra no lote do BE-10: mesma trava, mesmo "vale uma vez", mesmo DESFAZER.
1. `AcoesSessaoRequest`: `TipoAcaoSessao.HABILIDADE`; `Long habilidadeId` no fim do record (id da `FichaHabilidade`). `valor` é ignorado: **o custo quem lê é o servidor**.
2. `FichaVidaService.validarAcao`: sem `habilidadeId` → 422 "Informe a habilidade.".
3. `FichaVidaService.aplicar`:
```java
case HABILIDADE -> {
    // buscar por id + ficha
    if (habilidade == null) return recusada(acao, "Essa habilidade não está mais na ficha.");
    int custo = custoDe(habilidade); // do cadastro, se for da lista
    if (custo <= 0) return recusada(acao, nome + " não gasta essência.");
    int tem = Math.max(0, Math.min(essencia.getEssenciaAtual(), essencia.getTotal()));
    if (tem < custo) return recusada(acao, "Falta essência: " + nome + " custa " + custo + " e você tem " + tem + ".");
    efeito.setEssencia(somarEssencia(combate.essencia(), -custo));
}
```
   Ou gasta tudo ou nada. Sem coluna nova em `FichaAcaoSessao`: o `essencia` gravado já faz o DESFAZER e a repetição funcionarem, mesmo se a habilidade sair da ficha ou mudar de custo.
4. `FichaEstadoCombateResponse` ganha no fim `habilidades: [{id, nome, danoEfeito, descricao, custoEssencia}]`, para a Sessão funcionar sem sinal. `ResultadoAcaoResponse` não muda.

## Testes a escrever primeiro
`service/FichaHabilidadeIntegrationTest`:
1. Pôr da lista e criar própria; o Mestre muda o dano no cadastro e a ficha mostra o novo.
2. Repetida, de outro jogo, `PUT` na da lista, ficha morta → 422; jogador em ficha alheia ou NPC → 403.
3. Excluir do jogo habilidade em uso → 409; tirada da ficha, exclui.
4. Duplicar leva; duplicar jogo e exportar/importar levam o custo.

`service/FichaHabilidadeUsoIntegrationTest` (essência 4):
5. Custo 3 → 1; mesmo id de novo continua 1; DESFAZER → 4; desfazer outra vez é recusado.
6. Essência 2, custo 3: `motivo` com os dois números, nada muda, e o resto do lote entra.
7. Sem custo, tirada da ficha, de outra ficha, ficha morta → `motivo`.
8. Usar, tirar a habilidade, DESFAZER → a essência volta.
9. `estado-combate` traz as habilidades com o custo do cadastro.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as duas novas, `HabilidadeConfigServiceIntegrationTest`, `FichaVidaService*`, `FichaAcoesSessao*`, `ConfigExportImportServiceIntegrationTest`, a de duplicação e a do uso de configuração. No `rpg-qa-postgres`, database próprio, subir sobre banco povoado e conferir a tabela e a coluna.

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de `habilidades` e de um uso recusado.

## Ordem e conflitos
Só depende do BE-10. Recomendado: BE-13 > BE-10 > BE-17A > BE-20 C > BE-16A > **BE-22A** > BE-18A > BE-19A. Não toca no cálculo, então pode subir na fila se o dono pedir; aí o BE-16A faz o rebase.

| Pacote | Onde | Como tratar |
|---|---|---|
| BE-10 | `AcoesSessaoRequest`, `FichaVidaService` | base obrigatória |
| BE-16A | mesmos, `FichaEstadoCombateResponse`, `copiarSubRegistros` | depois dele: `habilidadeId` após `itemId`, `habilidades` após `itens` |
| BE-19A | `FichaVidaService`, `FichaEstadoCombateResponse` | depois deste |
| BE-14A, BE-15A | export, duplicação, `FichaService` | rebase simples |

Publicar junto com o FE-43: a tela antiga de cadastro não manda o custo e o apagaria ao salvar.

## Decisões tomadas (o dono pode trocar)
- O cadastro do jogo ganha "custo de essência" opcional.
- Habilidade da lista acompanha o cadastro; para variar numa ficha, cria-se uma própria.
- O Mestre não exclui do jogo uma habilidade que está em alguma ficha.
- Rascunho usa como as outras ações de essência do BE-10.

## Sugestões (não fazer)
- "Copiar para a minha" a partir de uma da lista.
- O Mestre promover uma habilidade própria para a lista do jogo.

## Decisão do Orquestrador (25/12, 04:01)
Excluir habilidade em uso: Mestre e ADMIN recebem 409 com os nomes; jogador recebe 409 sem nome e sem quantidade, porque o número também revela NPC escondido.
