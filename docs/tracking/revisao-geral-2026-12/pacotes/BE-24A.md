# PACOTE BE-24A · Partes do jogo que o Mestre liga e desliga (servidor)

Ficha: [BE-24](BE-24.md). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo). Tela: [FE-45](FE-45.md).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-13 e do BE-10 integrados. Branch `fix/be-partes`, worktree própria.
Um commit por item (A, B, C), teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre desliga uma parte e ela some das respostas, recusa ações e para de contar; religar traz tudo igual.

**Não mudar:** resultado de jogo sem nada desligado (todo teste atual passa sem alteração); nada é apagado nem zerado no banco por causa de uma chave; cadastros da configuração (`/configuracoes/**` continua lendo e gravando, para o Mestre preparar antes de religar); atributos, vida, nível, raça, classe, bônus e vantagens não têm chave.

## Chaves deste pacote
| Chave | Nome na tela | Desligada |
|---|---|---|
| `PESO_CARGA` | Peso e carga | sem peso, capacidade nem sobrecarga |
| `DURABILIDADE` | Desgaste dos itens | item não gasta nem quebra |
| `DANO_MEMBRO` | Dano por membro do corpo | só vida total |
| `ESSENCIA` | Essência | sem essência |
| `AMEACA` | Ameaça | sem o número de ameaça |
| `PROSPECCAO` | Dados de prospecção | sem dados guardados nem usos |
| `APTIDOES` | Aptidões | sem aptidões nem os testes delas |
| `HABILIDADES` | Habilidades | sem o cadastro no menu (a ficha ganha no BE-22A) |

As outras chaves (`DINHEIRO`, `CONDICOES`, `APARENCIA_RACA`, `DESVANTAGENS`, `TITULOS`, `MURAL`) entram **no pacote que cria a função** (tabela no fim). Não declarar agora.

## A. Chaves e ponto único
1. `model/enums/ParteDoJogo`: as 8 acima, cada uma com a frase de recusa ("A prospecção está desligada neste jogo.", "O desgaste dos itens está desligado neste jogo." etc.).
2. `model/RegrasJogo extends BaseEntity`, tabela `regras_jogo`, `jogo` OneToOne lazy único: `@Column(name="partes_desligadas", columnDefinition="TEXT")` com `AttributeConverter<Set<String>,String>` (vírgula; nulo = nada desligado; nome desconhecido é ignorado) e `@Column(name="dano_membro_afeta_vida") Boolean danoMembroAfetaVidaTotal` (nulo = true). Uma coluna só: chave nova não muda o schema e nasce ligada. **Sem linha = tudo ligado**; a linha só nasce no primeiro PUT. O BE-6 acrescenta as colunas dele nesta tabela.
3. `service/PartesDoJogoService` (só repositório, sem depender de `FichaService`): `boolean ligada(Long jogoId, ParteDoJogo)`, `PartesDoJogo doJogo(Long jogoId)` (record com `ligada(p)` e `danoMembroAfetaVidaTotal()`; `PartesDoJogo.TUDO`), `void exigir(Long jogoId, ParteDoJogo)` → `BusinessException` (422) com a frase. **Ninguém mais lê `RegrasJogo` para decidir se algo está ligado.** Numa listagem, carregar uma vez por jogo.
4. `RegrasSessaoService.doJogo` (BE-10): só o corpo, lendo deste serviço.
5. `controller/RegrasJogoController`, `service/RegrasJogoService`:

| Endpoint | Quem (`@authz`) | Faz |
|---|---|---|
| `GET /api/v1/jogos/{id}/regras` | participante do jogo | `{"usaDanoPorMembro":true,"danoMembroAfetaVidaTotal":true,"partes":{"PESO_CARGA":true,…}}` |
| `PUT /api/v1/jogos/{id}/regras` | Mestre do jogo | `{"partes":{"ESSENCIA":false},"danoMembroAfetaVidaTotal":true}`; só muda o que veio; devolve o GET |
| `GET /api/v1/jogos/{id}/regras/efeito?parte=ESSENCIA` | Mestre do jogo | `{"parte","personagens":3,"mensagem":"3 personagens usam. …"}` |

Os dois campos do topo são o contrato que o FE-6A já lê (`fila-sessao.service.ts`): manter os nomes; `usaDanoPorMembro` = `partes.DANO_MEMBRO`. Chave desconhecida: 400.
O PUT que muda algo chama `recalculoFichasService.recalcular(jogoId)` (mortas e abandonadas ficam como estão).

Efeito (conta fichas não excluídas, sem MORTA nem ABANDONADA; com 0 a mensagem é "Ninguém usa ainda."):

| Parte | Conta quem tem | Frase depois de "N personagens usam." |
|---|---|---|
| PESO_CARGA | item com peso | "Ninguém mais fica sobrecarregado." |
| DURABILIDADE | item com durabilidade | "Itens quebrados voltam a valer enquanto equipados." |
| DANO_MEMBRO | dano em algum membro | "O dano por membro some; a vida total fica como está." |
| ESSENCIA | essência total > 0 | "A essência some da ficha e da Sessão." |
| AMEACA | ameaça > 0 | "O número de ameaça some." |
| PROSPECCAO | dado guardado ou uso pendente | "Dados e pedidos pendentes ficam guardados." |
| APTIDOES | ponto gasto em aptidão | "Os testes de aptidão somem." |
| HABILIDADES | (conta habilidades cadastradas) "N habilidades cadastradas." | "Elas somem do menu." |

## B. O servidor manda
Regra geral: **leitura devolve vazio ou nulo, sem erro; escrita própria da parte dá 422 com a frase; campo da parte dentro de uma escrita maior é ignorado.**

| Parte | Onde | Desligada |
|---|---|---|
| PESO_CARGA | `FichaItemController` (inventário e item) | `pesoTotal`, `capacidadeCarga` e `peso` nulos; `sobrecarregado=false` |
| DURABILIDADE | `POST /itens/{id}/durabilidade` | 422 |
| | respostas de item | `duracaoAtual`, `duracaoPadrao` nulos |
| | cálculo, passo dos itens | durabilidade 0 não tira o efeito |
| DANO_MEMBRO | `estado-combate`, resumo, preview, leitura da ficha | `membros: []` |
| | `PUT /vida`, ações `MEMBRO` e `DESFAZER` | como o BE-10 e o BE-6 já definem (ignora o membro, sem erro, para a fila do celular não travar) |
| ESSENCIA | `estado-combate`, resumo, preview | `essenciaAtual`, `essenciaTotal` nulos (`int` vira `Integer`); sem origens |
| | ação `ESSENCIA` e o DESFAZER dela | 200 com `motivo` = frase, nada muda |
| | `PUT /vida`, `RESTAURAR`, `resetar-estado` | não tocam na essência gravada |
| AMEACA | resumo, preview, leitura | `ameacaTotal` nulo; `ameaca` nula; sem origens |
| PROSPECCAO | `GET` de prospecção, usos e pendentes | listas vazias |
| | `PUT`, `conceder`, `usar`, `confirmar`, `reverter` | 422 |
| APTIDOES | `GET /aptidoes`, preview, resumo | lista vazia; `pontosAptidaoDisponiveis: 0` |
| | `PUT /aptidoes` | 422 |
| | `completar` e `validarTudo` | não conferem pontos de aptidão |
| | pré-requisito de vantagem do tipo APTIDAO | conta como atendido (senão ninguém compra) |

Essência, ameaça e aptidões **continuam sendo calculadas e gravadas**: nenhum outro número depende delas, então basta não devolver. Assim religar não precisa refazer nada.

## Contar ou não contar
`FichaCalculationService.recalcular` ganha uma sobrecarga com `PartesDoJogo` no fim (a atual delega com `TUDO`; o BE-17A acrescenta os efeitos depois). `FichaService` e `FichaPreviewService` passam as do jogo da ficha. Hoje só a durabilidade muda a conta. Chaves futuras que mudam números filtram **a entrada** (lista de vantagens, fonte de condições), nunca com `if` espalhado pelo cálculo.

## C. Cópia do jogo
`ConfigExportResponse` e `ConfigImportRequest` ganham `regras {partesDesligadas, danoMembroAfetaVidaTotal}` anulável no fim; `ConfigExportImportService` exporta e importa (arquivo antigo, sem o campo, não mexe: jogo novo fica tudo ligado); `JogoDuplicacaoService` copia a linha.

## Testes a escrever primeiro
`service/PartesDoJogoIntegrationTest`:
1. Jogo sem linha e jogo novo: tudo `true`; resumo, preview e estado iguais aos de hoje.
2. PUT parcial não muda as outras; jogador e Mestre de outro jogo → 403; pendente ou banido não lê.
3. Cada chave: desligar, conferir a linha da tabela B, religar e comparar com a foto de antes (mesmos valores, inclusive essência atual, dano em membro, quantidade de dados e aptidões base).
4. Essência desligada: ação traz `motivo`, o resto do lote entra; RESTAURAR não muda a essência gravada.
5. Desgaste desligado: item com durabilidade 0 equipado soma o bônus; religar tira.
6. Aptidão desligada: ficha com pontos de aptidão conclui; vantagem com pré-requisito de aptidão pode ser comprada.
7. `efeito`: número certo, ficha morta não conta.
8. Exportar/importar e duplicar levam; arquivo antigo importa.

`controller/RegrasJogoControllerTest`: formato do JSON, 400, 403.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as duas novas, `FichaCalculationService*`, `FichaPreviewServiceIntegrationTest`, `FichaVidaService*`, `FichaAcoesSessao*`, `FichaItemServiceIntegrationTest`, `ConfigExportImportServiceIntegrationTest`, a de duplicação e a de prospecção. No `rpg-qa-postgres`, database próprio, subir sobre banco povoado e conferir a tabela nova.

Pronto quando: tudo verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, JSON do GET de regras, do efeito e de um `estado-combate` com essência desligada.

## Decisões tomadas (o dono pode trocar)
- **Sem chave:** requisitos de item, raridade, equipamento inicial e dado por vantagem (quem não usa não cadastra); insólitus (só existe se o Mestre der); vantagens e bônus (são o miolo da conta; bônus que não se usa se exclui); renascimento (não há tela que o preencha).
- **Aptidões têm chave:** são independentes do resto (regra de 04/04). Habilidades também.
- Aparência obrigatória e limites da raça viram **uma** chave só (BE-20A).
- "Dano no membro tira da vida total" é opção dentro de Dano por membro, não outra parte.
- Ficha morta ou abandonada não é recalculada; a parte desligada só some da tela dela.
- Só o Mestre troca as chaves; vale para o jogo todo, sem exceção por personagem.

## Sugestões (não fazer)
- Perguntar as partes na criação do jogo.
- Chave para o módulo de itens inteiro.

---

# Tabela: pacote > chave > o que muda
Vale para quem constrói cada pacote: junte à sua tarefa a linha dele e a da tela. No back, a chave nova é uma constante em `ParteDoJogo` com a frase, a linha do `efeito` e um teste "desligar, conferir, religar". Na tela, uma entrada no catálogo do [FE-45](FE-45.md) e `*appParte` ou `partes.ligada(...)`. **Se o pacote já estiver integrado quando o BE-24A entrar, a linha vira um ajuste: avisar o Orquestrador.**

| Pacote e tela | Chave | O que muda |
|---|---|---|
| BE-13 (origens) | ESSENCIA, AMEACA, APTIDOES | já coberto aqui: sem origens do que está desligado |
| BE-23 (carga) | PESO_CARGA | já coberto: a fórmula continua no atributo; só não aparece |
| BE-10, FE-6A (Sessão) | DANO_MEMBRO, ESSENCIA, PROSPECCAO | a fila passa a ler o `PartesJogoService` no lugar da busca própria |
| BE-14A, FE-29, FE-30 (kit) | sem chave nova. PESO_CARGA, DURABILIDADE, APTIDOES | item do kit sem peso; requisito APTIDAO não bloqueia; telas sem peso |
| BE-15A, FE-31, FE-32 (dinheiro) | **nova `DINHEIRO`** | carteira `moedas: []`, `podeEditar=false`; movimento e troca 422; extrato vazio; kit sem `dinheiro` (o lançamento inicial continua sendo gravado, só não aparece); somem Moedas, dinheiro inicial e a carteira |
| BE-16A, FE-41, FE-42 (itens) | sem chave nova. DURABILIDADE, PESO_CARGA, APTIDOES, ESSENCIA, AMEACA | "item inteiro" ignora durabilidade quando desligada; requisito APTIDAO não bloqueia; efeito não oferece alvo desligado (422 se vier) |
| BE-17A, FE-34 (ajuste e dado) | sem chave nova. ESSENCIA, AMEACA, APTIDOES | ajuste recusa alvo desligado e não lista os antigos; Sorte some com aptidões; o dado por vantagem continua usando os dados do jogo mesmo com prospecção desligada |
| BE-18A, FE-35 (XP) | sem chave nova. APTIDOES | aviso de correção não fala de ponto de aptidão |
| BE-19A, FE-36 (condições) | **nova `CONDICOES`** | a fonte de efeitos devolve vazio (para de contar); aplicar, retirar e avançar rodada 422; `condicoes` e `aplicaveis` vazios; descansar não retira nada; somem cadastro, Sessão e painel |
| BE-20A, FE-33 (aparência) | **nova `APARENCIA_RACA`** ("Aparência dentro da raça") | campos continuam, todos opcionais; sem violação nem exceção do Mestre; some a parte de faixas e cores no cadastro de raça |
| BE-20B, FE-38 (títulos) | **nova `TITULOS`** | efeitos de TITULO saem do cálculo; `titulo` nulo; GET `[]`; dar, criar, exibir e retirar 422; somem do cadastro e da ficha |
| BE-20C, FE-37 (desvantagens) | **nova `DESVANTAGENS`** | efeitos e `pontosDevolvidos` não contam; somem das listas e do cadastro; comprar, subir e retirar 422. O saldo pode ficar negativo: o `efeito` diz quantos personagens, e a ficha continua editável |
| BE-21A, FE-44 (mural) | **nova `MURAL`** | avisos `[]`, `novos=0`, publicar e marcar lido 422; some a entrada do mural e o "Novo" |
| BE-22A, FE-43 (habilidades) | `HABILIDADES` (já existe) e ESSENCIA | GET `[]`, escrita 422, `estado-combate` sem habilidades, ação `HABILIDADE` com `motivo`. Essência desligada: habilidade aparece sem custo e sem "Usar" |
| FE-39 (imprimir) | todas | a folha não mostra parte desligada: sem título de seção, linha em branco nem rótulo (membros, essência, ameaça, aptidões, desvantagens, habilidades, títulos, peso, moedas); bloco com dado nulo ou vazio não sai |
| BE-6, FE-15 (regras e avisos) | usa a tabela daqui | BE-6 só acrescenta atributos de vida, essência e carga e o modo de custo; diagnóstico não cobra parte desligada (aptidão, membro, essência, carga). FE-15 entra na tela que o FE-45 cria, sem repetir as duas chaves de membro |
| BE-9B/9C, FE-20 (tempo real) | todas | PUT de regras dispara `jogo/regras`; FE-20 estende o `PartesJogoService` |
| FE-14 (painel) | DANO_MEMBRO, ESSENCIA, AMEACA, PROSPECCAO | painel não mostra o que está desligado |

## Decisões do Orquestrador (24/12)
Commit B aceito com as três interpretações: durabilidade desligada libera equipar item quebrado; prévia devolve essencia null; dano por membro desligado ignora os membros no PUT /vida.
