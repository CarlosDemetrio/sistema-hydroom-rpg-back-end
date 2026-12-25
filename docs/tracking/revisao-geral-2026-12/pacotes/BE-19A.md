# PACOTE BE-19A · Condições temporárias

Ficha: [BE-17](BE-17.md) (seção BE-19). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-17A (mecanismo de efeito temporário), do BE-18A e do BE-10. Branch `fix/be-condicoes`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre configura condições, aplica a um ou vários, os números mudam na hora e voltam exatos quando acabam.

**Não mudar:** o cálculo (a condição é só mais uma `FonteEfeitosTemporarios`; `FichaCalculationService` não é tocado); condição nunca muda vida atual; regras de sessão do BE-10.

## Mudanças
1. **Configuração** `model/CondicaoConfig` (`BaseEntity` + `ConfiguracaoEntity`, único `(jogo_id, nome)`, passos do CLAUDE.md "Adding a new configuration entity"): `nome` 50, `descricao` 500, `cor` 7 (`#RRGGBB`), `duracaoTipo` (`enum DuracaoCondicao { RODADAS, ATE_DESCANSAR, ATE_RETIRAR }`), `duracaoRodadas` (1–99, só em RODADAS), `acumula`, `jogadorPodeAplicar` (false), `danoPorRodada` (0–999, nulo), `ordemExibicao`, `efeitos`: `@ElementCollection` de `model/EfeitoAlvo {AlvoEfeito alvo; Long alvoConfigId; int valor}`, tabela `condicao_efeitos`; o update substitui a lista inteira. Lista vazia vale. Mesmas validações do ajuste (BE-17A item 8).
   CRUD (service, DTOs, mapper, controller) como `AtributoController`; escrita só Mestre. Mudar `efeitos` chama `recalculoFichasService.recalcular(jogoId)`.
2. **Acompanhamentos:** `UsoConfiguracaoService` (condição aplicada em ficha não se exclui); `RegistrosExcluidos.FILHOS` (`condicao_efeitos.condicao_config_id`, `ficha_condicoes.condicao_config_id`); `ConfigExportImportService` (alvo por nome; arquivo antigo continua importando); `JogoDuplicacaoService` (alvos remapeados para o jogo novo).
3. **Aplicação** `model/FichaCondicao extends BaseEntity`, tabela `ficha_condicoes`: `ficha`, `condicao`, `duracaoTipo`, `rodadasRestantes`, `acumulos` (≥1), `aplicadaPor` 100. `duplicar` não copia.
4. `service/CondicoesDaFichaFonte implements FonteEfeitosTemporarios`: cada efeito × `acumulos`, origem `CONDICAO`, nome = condição (com " ×N" se N > 1).
5. **`service/FichaCondicaoService`** (trava `findByIdParaAlterar` antes de ler; várias fichas: travar em ordem crescente de id; depois `recalcularFicha`)
   - Só ficha ATIVA ou COMPLETA; senão 422 "Só dá para aplicar condição em personagem em jogo.".
   - Aplicar de novo: sem `acumula`, renova a duração (não duplica); com `acumula`, `acumulos+1` até 10 e fica a maior duração. Duração do pedido vence a padrão.
   - `GET /api/v1/fichas/{id}/condicoes` (leitura da ficha); `POST` mesma rota `{condicaoId, duracaoTipo, rodadas}` e `DELETE /{fichaCondicaoId}`: Mestre, ou dono se `jogadorPodeAplicar` (senão 403 "Só o Mestre aplica esta condição.").
   - `GET /api/v1/jogos/{jogoId}/condicoes/ativas` (Mestre): `[{fichaId, condicoes}]`, sem consulta por ficha.
   - `POST /api/v1/jogos/{jogoId}/condicoes/aplicar` (Mestre) `{fichaIds (1–50), condicaoId, duracaoTipo, rodadas}` → `[{fichaId, motivo}]`; ficha que não pode vem com motivo, as outras seguem.
   - `POST /api/v1/jogos/{jogoId}/condicoes/avancar-rodada` (Mestre) `{acaoId ([A-Za-z0-9-]{8,24}), fichaIds}`: cada RODADAS perde 1; chegou a 0, sai. Resposta `[{fichaId, sairam:[nome], avisos:["Sangrando: 2 de dano"]}]` (dano × acúmulos, das condições ativas antes de sair; **nada é descontado**). Toque repetido: gravar um `FichaAcaoSessao` com id `acaoId-fichaId` e zeros; já existe → não avança, devolve listas vazias.
6. **Descansar:** `FichaVidaService.resetarEstado` e `RESTAURAR` retiram as `ATE_DESCANSAR` e as `RODADAS`, recalculam e só então enchem. `ATE_RETIRAR` fica.
7. **`FichaEstadoCombateResponse`** ganha `condicoes: [{id, condicaoId, nome, cor, descricao, duracaoTipo, rodadasRestantes, acumulos, efeitos:[{alvoNome, valor}], danoPorRodada, podeRemover}]` e `aplicaveis: [{condicaoId, nome}]` (Mestre: todas; dono: as liberadas; morta: vazio). BE-9: aplicar, retirar e avançar disparam `ficha/estado`.
8. **Padrão** (`config/defaults/DefaultCondicoesProvider`, criado em `GameConfigInitializerService` depois de atributos e bônus; alvo que não existe é pulado com `log.warn`). `POST /api/v1/jogos/{jogoId}/configuracoes/condicoes/padrao` (Mestre) cria as que faltam pelo nome, para jogo já criado.

   | Nome | Efeitos | Duração | Acumula | Dano/rodada | Jogador aplica |
   |---|---|---|---|---|---|
   | Envenenado | Vigor −5 | 3 rodadas | sim | 1 | não |
   | Caído | Esquiva −2, Reflexo −2 | até retirar | não | | sim |
   | Atordoado | Iniciativa −3, Reflexo −3 | 1 rodada | não | | não |
   | Cego | Percepção −5, B.B.A −3, Esquiva −3 | até retirar | não | | não |
   | Amedrontado | B.B.A −2, B.B.M −2 | 3 rodadas | não | | não |
   | Sangrando | nenhum | até retirar | sim | 2 | sim |
   | Abençoado | B.B.A +2, B.B.M +2 | até descansar | não | | não |
   | Inspirado | Percepção +2, Raciocínio +2 | até descansar | não | | não |

## Testes a escrever primeiro
`service/CondicaoConfigServiceIntegrationTest extends BaseConfiguracaoServiceIntegrationTest`.
`service/FichaCondicaoIntegrationTest`:
1. Aplicar Envenenado: Vigor, vida total e bônus do Vigor mudam; origem com o nome; retirar volta tudo, inclusive a vida atual 18/18.
2. Acumular 2× dobra; sem acumular só renova.
3. Três avanços tiram a de 3 rodadas; repetir o mesmo `acaoId` não avança.
4. Avisos de dano e vida atual intacta.
5. Descansar tira rodadas e até descansar, mantém até retirar, e enche com o total já sem elas.
6. Jogador: aplica Caído na própria; não aplica Cego; não mexe na de outro; rascunho e morta → 422.
7. Lote com uma ficha morta: as outras recebem.
8. Editar o efeito da condição recalcula quem a tem; excluir condição em uso é recusado.
Também: jogo novo tem as 8; `padrao` não duplica; exportar/importar e duplicar.

## Verificação
`.../scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as novas, `FichaAjusteIntegrationTest`, `FichaVidaService*`, `FichaAcoesSessao*`, exportar/importar, duplicação, `GameConfigInitializerService`. No `rpg-qa-postgres`, subir sobre banco povoado e rodar o caso 3.
Pronto quando: tudo verde e gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON de `estado-combate` com condições.

## Conflitos
`FichaVidaService` (BE-10, BE-17A, BE-6), `ConfigExportImportService`, `JogoDuplicacaoService`, `GameConfigInitializerService` (BE-14A, BE-20). Em série, depois de BE-20 C. Publicar junto com o [FE-36](FE-36.md).

## Decisões tomadas (o dono pode trocar)
- "Se o jogo permitir" é por condição (`jogadorPodeAplicar`), não uma chave do jogo.
- Descansar também encerra as de rodadas.
- Os números do padrão são chute inicial para o Mestre ajustar.

## Atualização do Orquestrador (25/12, 05:12)
- **Parte desligável `CONDICOES`** (o dono quer tudo desligável), ligada por padrão, pelo mesmo mecanismo das outras: desligada, nenhuma condição conta no cálculo, as listas vêm vazias e escrever dá 422; religar devolve tudo como estava. Mudar a chave recalcula as fichas, como nas outras partes que mexem em números.
- NPC escondido: jogador não descobre nome nem quantidade por nenhuma rota nem recusa.
- Excluir ou editar condição, efeito e exportar/importar seguem os padrões atuais (versão das regras, travas, recusa por conflito, limites de valores).
- Avançar rodada em vários: travar as fichas em ordem de id. Repetir o mesmo `acaoId` não avança.
