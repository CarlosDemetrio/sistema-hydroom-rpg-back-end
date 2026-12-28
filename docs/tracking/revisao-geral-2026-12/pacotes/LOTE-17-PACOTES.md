# LOTE 17 · Pacotes de construção do balanceamento

Ficha: `LOTE-17-BALANCEAMENTO.md`. Números: `../BALANCEAMENTO.md`.
Lido no servidor em `ensaio-13` e na tela em `fix/fe-juncao-13`. Nenhum teste foi rodado nesta análise.

**Ordem:** BE-17A → BE-17B (parte do commit do A) → FE-17. A e B não dividem arquivo de produção.
**A e B sobem juntos.** Só com o A, cada ficha mudaria de número no dia em que alguém mexesse nela.
O FE-17 pode começar junto com o A, pelo contrato abaixo.

## Decisões desta análise (o Orquestrador confirma antes de construir)
| # | Assunto | Decisão | Motivo |
|---|---|---|---|
| D1 | C-2, o que é limitado | A diferença entre os **bônus** (ataque − defesa) para em 10, para mais ou para menos; os dois d20 somam depois. O mesmo número decide acerto e dano | Contei as 400 combinações de dados: dá 81,75%, e a simulação aprovada diz 81%. Limitar depois dos dados não mudaria o acerto |
| D2 | A-7, vida atual | Quem estava com a vida cheia continua cheio. Quem estava ferido fica com o número que tinha | Sem isso, quem tem 0 de 0 ficaria com 0 de 8, caído sem ter apanhado |
| D3 | A-7 e B-4, quem recebe | Toda ficha: jogador, NPC e companheiro | A proposta diz "todas". **Companheiro não é citado: confirmar com o dono** |
| D4 | B-1, parte fixa | A célula da tabela mostra o total do NPC Médio, já com a parte fixa. A porcentagem da dificuldade só multiplica o resto | Mantém o sentido que a tela já escreve e deixa editar célula a célula |
| D5 | B-1, os +20 de bônus | Entram na Glória da tabela e do NPC | A tela já grava um lançamento de Glória por bônus; não precisa de caminho novo |
| D6 | A-4 em jogo atual | Só muda se B.B.M ainda for 1 **e** Raciocínio ainda for 2 | Mudar só um dos dois deixaria a classe pior ou melhor do que o aprovado |

## Contrato novo (servidor → tela)
| Onde | Campo | Faixa | Vazio no banco vale |
|---|---|---|---|
| `GET/PUT /jogos/{id}/regras` | `vidaInicial` | 0 a 999 | 15 |
| `GET/PUT /jogos/{id}/regras/escada` | `ameacaPorRenascimento`, `ameacaPorAscensao` | 0 a 99 | 5 e 2 |
| idem | `npcAtributosPorRenascimento`, `npcBonusPorRenascimento` | 0 a 999 | 25 e 20 |
| regras da luta (`config`) | `limiteDiferenca` | 0 a 100; 0 desliga | 10 |
| relato da luta (cada lance) | `limitada` (verdadeiro ou falso) | – | ausente em luta antiga |
| `GET .../npc-valores` | `vidaInicial`, `ameaca` | – | – |

Vazio já é o valor novo, como nas outras regras do jogo. Por isso A-7, B-1, B-4, B-6 e C-2 não gravam nada nos jogos atuais; só precisam do recálculo, que o B faz.

---

## PACOTE BE-17A · Regras, cálculo, tabela de NPC e luta
**Objetivo:** vida inicial, ameaça por etapa, NPC por renascimento e limite da diferença valem no cálculo e o Mestre os edita.
**Não mudar:** essência, XP, dado do renascer, ajuste do Mestre, teste de preparo da magia, 20 e 1 naturais, dificuldade com porcentagem 0 (valores fixos), fichas mortas e abandonadas.
**Repo:** servidor, worktree nova a partir de `ensaio-13`. Caminhos abaixo de `src/main/java/br/com/hydroom/rpg/fichacontrolador/`.

### Mudanças
1. **`model/RegrasJogo.java`**: cinco `Integer` opcionais: `vida_inicial`, `ameaca_por_renascimento`, `ameaca_por_ascensao`, `npc_atributos_por_renascimento`, `npc_bonus_por_renascimento`. Comentário em cada um: "Nulo é N".
2. **`config/defaults/EscadaPadrao.java`**: constantes `VIDA_INICIAL = 15`, `AMEACA_POR_RENASCIMENTO = 5`, `AMEACA_POR_ASCENSAO = 2`, `NPC_ATRIBUTOS_POR_RENASCIMENTO = 25`, `NPC_BONUS_POR_RENASCIMENTO = 20`. Nenhum outro arquivo escreve esses números.
3. **`service/PartesDoJogo.java`** e **`PartesDoJogoService.retrato`**: `int vidaInicial, int ameacaPorRenascimento, int ameacaPorAscensao`, com `requireNonNullElse`. `TUDO` usa as constantes.
4. **`model/FichaVida.java`**: coluna opcional `inicial` (`Integer`, sem padrão). É refeita a cada recálculo, como `itens`.
5. **`service/FichaCalculationService.java`**
   - `recalcular` (a versão com `peloTotal`), primeira linha: `vida.setInicial(partes.vidaInicial());`
   - `vidaBruta`: somar `zeroSeNulo(vida.getInicial())`. O resumo da ficha usa esse método e acompanha sozinho.
   - Método novo:
     ```java
     public static int ameacaDasEtapas(int renascimentos, int ascensoes, int porRenascimento, int porAscensao) {
         return renascimentos * porRenascimento + ascensoes * porAscensao;
     }
     ```
   - `recalcularEstado` privado recebe `PartesDoJogo partes`; o passo 4 troca a soma de 1 em 1 por `ameacaDasEtapas(...)`. A versão pública passa `PartesDoJogo.TUDO`.
   - `registrarParcelasDaFicha`: parcela `"Vida inicial"` (`TipoOrigem.OUTROS`, `vida.getInicial()`).
   - `registrarParcelasDaAmeaca` recebe `partes`: "Renascimentos" e "Ascensões" levam o valor já multiplicado, senão a soma das origens não fecha.
6. **`dto/request/AtualizarRegrasJogoRequest.java`**, **`dto/response/RegrasJogoResponse.java`** e **`RegrasJogoService.atualizar/buscar`**: `vidaInicial`. Fora de 0 a 999: "A vida inicial vai de 0 a 999.". Mudou: grava e entra em `mudaCalculo`, que recalcula. Os construtores curtos do pedido passam nulo.
7. **`RenascimentoRegra.Escada`**, **`EscadaRequest`** e **`RegrasJogoService`** (`trocarEscada`, `voltarEscadaAoPadrao`): os quatro campos da escada, no molde de `renascerPontosOutros` (`conferirGanho` + `mudouGanho`). Entram na conta de `padrao`. Em `salvarEscada`, se um dos dois de **ameaça** mudou, chamar `recalculoFichasService.recalcular(jogoId)` depois do `saveAndFlush`. Corrigir o comentário "nenhuma ficha é recalculada".
8. **`ConfigExportResponse`** (`RegrasExport.vidaInicial` e os quatro em `RenascimentoExport`), **`ConfigExportImportService`** e `exportarEscada/importarEscada`: exportar e importar. Ausente no arquivo: fica como está.
9. **`model/ConfigConflito.java`**: último campo `Integer limiteDiferenca`. Precisa ser `Integer`: o JSON já gravado não tem o campo.
   ```java
   public ConfigConflito {
       // Regra gravada antes do limite, arquivo antigo e tela antiga não trazem o campo
       limiteDiferenca = limiteDiferenca == null ? 10 : limiteDiferenca;
   }
   ```
   `PADRAO` ganha `10`. **`RegrasConflitoService.conferir`**: exigir 0 a 100 ("O limite da diferença vai de 0 a 100; 0 desliga.") e repassar o campo.
10. **`service/conflito/MotorDeConflito.java`** e **`ConflitoService.lutar`**: `Regras` ganha `int limiteDiferenca`. Em `lance`, hoje `int diferenca = ataque - defesa;`, passa a:
    ```java
    int dosBonus = quem.ataque() - outro.defesa();
    int limite = regras.limiteDiferenca();
    int contada = limite == 0 ? dosBonus : Math.clamp(dosBonus, -limite, limite);
    int diferenca = d20Ataque - d20Defesa + contada;
    ```
    `metade` e o acerto seguem de `diferenca`, inclusive nos erros fatais. `ataque` e `defesa` do lance continuam as somas inteiras. `Lance` ganha `boolean limitada` no fim (`contada != dosBonus`); `semAlvo` e `SOLTA_MAGIA` passam falso.
11. **`service/TabelaNpcService.java`**
    - `Calculo` recebe `npcAtributos` e `npcBonus` da escada (0 com renascimento desligado).
    - `atributos(chave)`: `dosNiveis + ascensoes * pontosGuardadosPorCiclo() + renascimentos * npcAtributos`. Os 3 por renascimento saem; os da ascensão ficam.
    - `gloria(chave)`: somar `renascimentos * npcBonus` nos dois caminhos.
    - Em `valores`, trocar os dois `escalar(...)`:
      ```java
      private static long comParteFixa(int celula, int fixo, int percentual) {
          int parte = Math.min(celula, fixo);
          return parte + escalar(celula - parte, percentual);
      }
      ```
    - B-6: no lugar de `iguais`, todo o total vai para dois bônus: o ataque recebe `(total + 1) / 2` e a melhor defesa, `total / 2`. O ataque é `ataqueFisico` da regra da luta se o foco é `FISICO`; `ataqueMagico` se é `MAGICO` (nulo: o físico). A melhor defesa é, entre `defesas` da regra da luta, a maior soma de fórmula (atributos sugeridos e nível, por `FormulaEvaluatorService.calcularDerivado`) mais `valorPorNivel * nivel` da classe escolhida; empate fica com a primeira da lista. Sigla que o jogo não tem mais: dividir igualmente, como hoje.
    - `bonusAMais` sai do mesmo vetor. Injetar `RegrasConflitoService` (só `config(jogoId)`), `FormulaEvaluatorService` e `ClasseBonusRepository`.
12. **`dto/response/ValoresNpcResponse.java`**: `Integer vidaInicial` e `Integer ameaca` (nível + `ameacaDasEtapas`), nos três retornos.
13. **`model/Jogo.java`**: `balanceamentoEm` (`balanceamento_em`, `updatable = false`), no molde de `classesComunsRetiradasEm`. **`JogoRepository`**: `marcarBalanceamento` e `findSemBalanceamento`, cópias das duas de classes comuns.
14. **`service/JogoDuplicacaoService.java`**: copiar os cinco campos de `RegrasJogo` e `balanceamentoEm` da origem.
15. **`docs/glossario`** e **`docs/wiki`**: vida, ameaça (hoje sem ascensão) e regra da luta.

### Teste a escrever primeiro
`src/test/resources/calculos/casos-calculo.json` + `CasosCalculoTest`:
```json
{"nome":"bloqueio cresce com o nivel","tipo":"bonus","entrada":{"formula":"VIG / 3 + nivel * 1.5","valores":{"VIG":10,"nivel":35}},"esperado":56},
{"nome":"bloqueio no nivel 1 arredonda meio para cima","tipo":"bonus","entrada":{"formula":"VIG / 3 + nivel * 1.5","valores":{"VIG":3,"nivel":1}},"esperado":3},
{"nome":"bloqueio com vigor negativo","tipo":"bonus","entrada":{"formula":"VIG / 3 + nivel * 1.5","valores":{"VIG":-9,"nivel":1}},"esperado":-1},
{"nome":"vida com a vida inicial","tipo":"vida","entrada":{"vig":1,"nivel":1,"vt":0,"itens":0,"renascimentos":0,"outros":0,"inicial":15},"esperado":17},
{"nome":"vida inicial cobre a conta negativa","tipo":"vida","entrada":{"vig":-8,"nivel":1,"vt":0,"itens":0,"renascimentos":0,"outros":0,"inicial":15},"esperado":8},
{"nome":"ameaca das etapas","tipo":"ameacaEtapas","entrada":{"renascimentos":5,"ascensoes":4,"porRenascimento":5,"porAscensao":2},"esperado":33}
```
No Java, `inicial` só é lido se existir (`e.has("inicial")`), e entra o tipo `ameacaEtapas`. **A tela reprova o arquivo até ter o mesmo tipo (FE-17, item 1).**

Depois:
- `MotorDeConflitoTest`: bônus 100 contra 20, d20 5 contra 19 → limite 10 defende; limite 0 acerta. Bônus 100 contra 20, d20 10 contra 10 → entram 5 no dano. Naturais 20 e 1 iguais a hoje.
- `ConflitoIntegrationTest`: regra gravada sem o campo é lida com 10; 0 é aceito; 101 é recusado.
- `TabelaNpcServiceIntegrationTest`, números novos: (nível 10, 3º renascimento) 105 e 76; (35, 5º) 230 e 130; (20, 3ª ascensão) 194 e 156; (35, 5ª ascensão) 245 e 180; sem etapa não muda. Médio Físico no 20 com 3ª ascensão: atributos 37, 37, 37, 23, 23, 22, 22; Glória 78 no B.B.A e 78 no Bloqueio.
- `RenascimentoRegraIntegrationTest`: mudar a ameaça recalcula; voltar ao padrão limpa os quatro.
- `PartesDoJogoIntegrationTest`: `vidaInicial` 0 tira os 15; exportar, importar e duplicar levam os campos.

Testes que fixam vida sobem 15 e os que fixam ameaça de quem renasceu mudam: **só o número esperado muda**. Se outro valor mudar, PARE.

### Verificação
Um arquivo por vez, com `./mvnw test -Dtest=<Classe>`: `CasosCalculoTest`, `MotorDeConflitoTest`, `ConflitoIntegrationTest`, `TabelaNpcServiceIntegrationTest`, `RenascimentoRegraIntegrationTest`, `PartesDoJogoIntegrationTest`. No fim, `./mvnw test`.

---

## PACOTE BE-17B · Valores de fábrica e entrega aos jogos atuais
**Objetivo:** jogo novo nasce com os valores novos e cada jogo atual os recebe uma vez, sem perder o que o Mestre editou.
**Não mudar:** nome, custo de essência, nível, tags, classes e limite de uso das habilidades; golpes finais de vários ataques (Guerra Total, Partir a Lâmina, Nada Resiste ao Treino); magias.
**Repo:** servidor, sobre o commit do BE-17A.

### Valores de fábrica
| Proposta | Arquivo | De → para |
|---|---|---|
| C-1 | `config/defaults/DefaultBonusProvider.java` | Bloqueio `VIG / 3` → `VIG / 3 + nivel * 1.5`; Reflexo `AGI / 3` → `AGI / 3 + nivel * 1.5`. Descrição: "derivado do Vigor" → "derivado do Vigor e do nível"; "derivado da Agilidade" → "derivado da Agilidade e do nível" |
| A-5 | `config/defaults/DefaultPontosVantagemProvider.java` | níveis 25 e 35: 3 → 10 |
| V-3 | `config/defaults/DefaultVantagensProvider.java`, caso `VTCD` (linha 143) e cadastro (linha 417) | valor por nível `"1"` → `"2"`; "+1 Bloqueio por nível de vantagem" → "+2 Bloqueio por nível de vantagem"; "+1 em Bloqueio e 1 dado" → "+2 em Bloqueio e 1 dado" |
| A-4 | `resources/defaults/classes-prontas.json`, Tecnomancer | B.B.M 1 → 2; Raciocínio 2 → 1; Percepção fica em 2 |
| A-2 | `resources/defaults/habilidades-prontas.json` | tabela abaixo |

| Golpe final (nível 35) | Classe | `danoEfeito` | Trecho da descrição |
|---|---|---|---|
| Troféu | Caçador | `+5d10 de dano` → `+12d10 de dano` | `arma + 5d10` → `arma + 12d10` |
| Nenhum Dono | Liberun | idem | idem |
| Última Gota | Yliako | idem | idem |
| Obra de uma Vida | Tenart | idem | idem |
| Lufernion | Samurai | idem | idem |
| O Caminho de Alteruz | Dialteruz | idem | não cita o dado: não muda |
| Flecha da Última Fronteira | Kaymer | `+6d8 de dano` → `+12d10 de dano` | `arma + 6d8` → `arma + 12d10` |
| A Folha que Decide | Lonart | idem | idem |
| Ataque Letal | Batedor | `+5d10 de dano com 3 de Medida` → `+12d10 de dano com 3 de Medida` | `arma + 2d10` → `arma + 9d10`; o "1d10 por ponto de Medida" fica |

### Entrega aos jogos atuais
1. **`config/BalanceamentoRunner.java`** (novo): cópia de `ConteudoProntoRunner` com um laço só, sobre `findSemBalanceamento()`. Um jogo por transação; a falha de um vai para o log e ele tenta na próxima subida.
2. **`service/BalanceamentoService.java`** (novo), `@Transactional int aplicar(Long jogoId)`:
   1. `if (jogoRepository.marcarBalanceamento(jogoId) == 0) return 0;` A marca e a mudança valem juntas.
   2. **C-1:** bônus de sigla `BLO` e `REF` cuja fórmula, sem espaços e em maiúsculas, é `VIG/3` e `AGI/3`. A descrição só muda se for igual à antiga.
   3. **A-5:** `PontosVantagemConfig` dos níveis 25 e 35 com `pontosGanhos == 3`.
   4. **V-3:** vantagem de sigla `VTCD`, efeito `BONUS_DERIVADO` em Bloqueio com `valorPorNivel.compareTo(BigDecimal.ONE) == 0` → 2. Cada texto só muda se for igual ao antigo.
   5. **A-4:** classe de nome "Tecnomancer"; regra D6.
   6. **A-2:** para cada linha da tabela, a habilidade do jogo com o mesmo nome. Só muda se `danoEfeito` **e** descrição forem iguais aos antigos. A descrição antiga sai da nova: `pronta.descricao().replace(para, de)`.
   7. **Vida cheia (D2):** antes do recálculo, guardar os ids; depois, encher.
      ```java
      List<Long> cheias = em.createQuery("select v.id from FichaVida v where v.ficha.jogo.id = :jogo "
              + "and v.ficha.deletedAt is null and v.ficha.status not in (:fora) "
              + "and v.vidaAtual >= coalesce(v.teto, v.vidaTotal)", Long.class) // fora: MORTA, ABANDONADA, RASCUNHO
      recalculoFichas.recalcular(jogoId);
      em.flush();
      // só se a lista não estiver vazia
      em.createQuery("update FichaVida v set v.vidaAtual = coalesce(v.teto, v.vidaTotal) where v.id in :ids")
      ```
      Rascunho fica fora porque o cálculo já acompanha o máximo.
   8. `em.clear()`, `eventos.regras(jogoId)` e um log com a contagem de cada proposta e o que ficou como estava. Sem nome de personagem no log.
3. **`service/GameConfigInitializerService.java`**: `jogoRepository.marcarBalanceamento(jogoId)` ao lado das outras três marcas (linha 265).

Jogo que ainda não recebeu as classes prontas não depende da ordem: o arquivo de fábrica já traz os valores novos.

### Teste a escrever primeiro
`src/test/java/.../service/BalanceamentoIntegrationTest.java`, no molde de `ClassesComunsRetiradasIntegrationTest` (roda o runner; `jdbc` apaga a marca e devolve os valores antigos):
1. **Dado** um jogo com os valores antigos e fichas, **quando** o servidor sobe, **então** os cinco grupos ficam com o valor novo e as fichas saem recalculadas.
2. **Dado** Bloqueio `VIG / 2`, nível 25 com 5 pontos, um golpe final com texto próprio e Tecnomancer com B.B.M 3, **então** esses quatro ficam e o resto muda.
3. **Segunda subida:** nada muda, nem o que o Mestre voltou ao valor antigo depois da primeira; `versao_regras` não soma.
4. **Vida:** cheia continua cheia; 0 de 0 vira cheia; ferida fica com o número; morta não é tocada.
5. **Jogo novo** nasce marcado e com os valores novos.
6. **Falha num jogo** não impede o seguinte.

Atualizar os números em `DefaultGameConfigProviderImplTest`.

### Verificação
Um por vez: `BalanceamentoIntegrationTest`, `DefaultGameConfigProviderImplTest`, `ClassesComunsRetiradasIntegrationTest`, `ConteudoProntoIntegrationTest`, `PacotesProntosTest`. No fim, `./mvnw test`.

---

## PACOTE FE-17 · Telas do balanceamento
**Objetivo:** o Mestre acha e edita os números novos; a ficha e o NPC mostram a conta certa na hora.
**Não mudar:** a ordem dos blocos, o jeito de gravar de cada tela e os campos atuais. Servidor antigo não manda os campos novos: nesse caso, eles não aparecem.
**Repo:** tela, worktree nova a partir de `fix/fe-juncao-13`. Caminhos abaixo de `src/app/`.

1. **Conta em tempo real, `core/calculo/calculo-ficha.ts`**
   - `vidaTotal`: `inicial?: number | null`, somado com `?? 0`.
   - Nova `ameacaDasEtapas({ renascimentos, ascensoes, porRenascimento, porAscensao })`.
   - `calculo-ficha.casos.spec.ts`: `ameacaEtapas: ameacaDasEtapas`.
   - **`aplicarDistribuicao` não muda.** A vida parte do total do servidor e soma só a diferença do atributo; Bloqueio e Reflexo já recebem `nivel`, e a fórmula aceita `1.5`.
2. **Vida inicial, `regras-config.component.ts`** e `RegrasDoJogo` em `core/services/regras/partes-jogo.service.ts`: campo "Vida inicial" no topo de "Cálculos da ficha", no molde de `trocarLimite` (0 a 999, grava ao sair do campo). Vazio não grava e volta o número anterior. Antes de gravar, confirmar como nos papéis: "A vida de todas as fichas deste jogo é recalculada."
3. **Limite da diferença, `regras-conflito.component.ts`** e `core/models/conflito.model.ts` (`limiteDiferenca?: number`, `limitada?: boolean` em `Lance`)
   - Interruptor "Limitar a diferença entre ataque e defesa", depois dos dois que existem. Ligado: `limiteDiferenca > 0`. Desligar manda 0; ligar volta ao último valor, ou 10.
   - Ligado, mostra o número "Diferença máxima", de 1 a 100. Apoio: "Passou disso, vale isso. O dado soma depois."
   - `PADRAO_DA_LUTA` ganha 10.
   - `pages/conflitos/conflito.textos.ts`, `dados()`: com `limitada`, acrescentar " · diferença limitada". Sem isso, "105 contra 39" com "defendeu" parece erro.
4. **Escada, `escada.component.ts`** e `core/services/api/escada-api.service.ts`: quatro números novos.
   - Em `AO_RENASCER`: "Ameaça por renascimento" (padrão 5, até 99), "Atributos do NPC por renascimento" (25, até 999; ajuda: "Na tabela de NPC. A dificuldade não multiplica esta parte."), "Bônus do NPC por renascimento" (20, até 999; ajuda: "Metade no ataque e metade na melhor defesa.").
   - "Ameaça por ascensão" (2, até 99) vai fora desse bloco, que diz "Ascensão não conta": sob a lista das ascensões, só quando houver ascensão.
   - Completar a frase de "Voltar ao padrão" com ameaça e NPC.
5. **NPC, `pages/npcs/npcs.component.ts`, `resumoDoNpc`** e `ValoresNpc` em `npc-tabela-api.service.ts`: usar `resposta.ameaca` e somar `resposta.vidaInicial` à vida. Hoje a tela soma 1 por etapa, nos dois números. Sem os campos, a conta antiga.
6. **Ajuda, `shared/ajuda/ajuda.textos.ts`** e a lista de chaves do spec: nova `config.regras.vidaInicial`; atualizar `ficha.vida`, `ficha.ameaca`, `conflito.regras`, `config.regras.escada` e `config.npcDificuldade.tabela`.
7. **Busca das configurações, `config-telas.ts`**: em Regras do jogo, "vida inicial", "ameaça", "luta", "conflito", "diferença"; em Bônus, "bloqueio", "reflexo"; em Dificuldades de NPC, "glória", "renascimento".

**Teste a escrever primeiro:** `calculo-ficha.casos.spec.ts` com `CASOS_CALCULO` apontando para o arquivo da worktree do BE-17A. Depois, os specs das telas acima:
- desligar o limite manda 0 e religar manda 10; servidor sem o campo não mostra o interruptor;
- vida inicial recusa 1000 e volta ao anterior se o servidor falhar;
- resumo do NPC no 5º renascimento e 4ª ascensão, nível 15: ameaça 48;
- lance com `limitada` mostra o aviso; lance antigo não.

**Verificação:** `npm run test:arquivo -- <spec>` um por vez; `npm run lint`; `npm run build`. Conferir em 390 px antes do computador.
**Aceite na tela:** mudar a vida inicial muda a vida de uma ficha aberta; mexer num atributo mostra na hora o mesmo Bloqueio que o servidor grava.

**Pronto quando (os três pacotes):** testes verdes e portão do Jev. Entrega: hash, `diff --stat`, saída dos comandos e veredito. Se algo não bater com o pacote, PARE e reporte.

---

## Onde o Mestre edita isso
Tudo em Configurações do jogo.

| Proposta | Tela | Campo | Existe hoje? |
|---|---|---|---|
| C-1 | Bônus → Bloqueio e Reflexo | Fórmula (o 1.5 está nela) | sim |
| C-2 | Regras do jogo → Conflito → Ajustar as regras da luta | Interruptor e Diferença máxima | **não: FE-17 item 3** |
| B-1, por célula | Dificuldades de NPC → Tabela por nível e etapa | Atributos e Glória | sim |
| B-1, os 25 e 20 | Regras do jogo → Renascimento → Ao renascer | Atributos e Bônus do NPC por renascimento | **não: FE-17 item 4** |
| B-6 | – | A divisão metade e metade | **sem onde editar** |
| A-7 | Regras do jogo → Cálculos da ficha | Vida inicial | **não: FE-17 item 2** |
| A-4 | Classes → Tecnomancer → bônus | Valor por nível | sim |
| A-2 | Habilidades → o golpe | Dano e descrição | sim |
| A-5 | Pontos de vantagem | Níveis 25 e 35 | sim |
| V-3 | Vantagens → Treinamento em Combate Defensivo → efeitos | Valor por nível | sim |
| B-4 | Regras do jogo → Renascimento | Ameaça por renascimento e por ascensão | **não: FE-17 item 4** |

**Sem onde editar, para o dono saber:**
- **B-6:** a divisão "metade e metade" é regra fixa. O Mestre muda o resultado bônus a bônus ao criar o NPC, e escolhe quais bônus são ataque e defesa nas regras da luta.
- **B-1:** "a dificuldade não multiplica a parte do renascimento" também é fixo.
- **As regras da luta só aparecem com a parte Conflito ligada.** Com ela desligada, a C-2 não vale para nada, então não há número escondido em uso.

## Riscos nas fichas que existem
| Ficha | O que muda | Risco |
|---|---|---|
| Jogador nível 1 | Vida +15; Bloqueio e Reflexo +1 ou +2, conforme o arredondamento | Baixo. Um golpe deixa de derrubar |
| Jogador nível 1 com conta negativa | Vida 0 → até 15, conforme a conta | Baixo, com a D2. Sem ela, apareceriam caídos |
| Ferido | Máximo +15, vida atual igual | Baixo. Parece mais ferido do que antes; avisar o Mestre |
| NPC sem renascimento | Vida +15; Bloqueio e Reflexo +1,5 por nível | Baixo. Os atributos e a Glória gravados não mudam |
| NPC nível 15, 5 renascimentos e 4 ascensões | Vida +15; Bloqueio e Reflexo +22 ou +23; ameaça das etapas 9 → 33 (com o nível, 24 → 48) | Médio: fica bem mais difícil de acertar, e o ataque não sobe |
| O mesmo NPC, tabela nova | **Não recebe** os +125 atributos nem os +100 de bônus: a tabela só preenche NPC novo | Fica fraco perto de um NPC novo da mesma etapa. O Mestre recria ou ajusta à mão |
| O mesmo NPC, pontos de vantagem | Até +126 no total (14 por ciclo × 9), se não houver pontos guardados | Baixo: só sobra; a trava de pontos não aperta |
| Tecnomancer | B.B.M +1 e Raciocínio −1 por nível | O único número que desce, já aprovado |
| Personagem que já renasceu | Pontos guardados de ciclos passados ficam como estão | Baixo. Os 10 e 10 valem do ciclo atual em diante |

**Outros riscos**
- **Célula da tabela de NPC editada antes:** o número fica, mas nas etapas de renascimento parte dele deixa de ser multiplicada pela dificuldade. Conferir no jogo real se há alguma, sem abrir ficha.
- **Fórmula trocada por outra equivalente** (`VIG * 1 / 3`) conta como editada e fica. O log mostra.
- **Mestre que voltar a vida inicial a 0:** o máximo desce 15 e quem estiver acima dele é cortado. É a regra de hoje para qualquer queda de máximo; a confirmação avisa.
- **Publicação:** cópia do banco antes. Desfazer o programa não desfaz fórmulas e textos já entregues.

## Fora destes pacotes
**Magos com mais habilidades e A-6 (grau do Hydroarcanis no nível 8).** Falta o texto, que depende de amostra aprovada pelo dono. Depois dela, vira um pacote só de conteúdo: `habilidades-prontas.json`, mais a entrega pelo nome com marca própria no jogo, no molde de `INICIAIS_NOVAS` em `ConteudoProntoService`. Não usar a marca `balanceamentoEm`: quem já a tiver não receberia as habilidades.

O teste que conta 314 habilidades em jogo novo muda nesse pacote, não aqui.
