# PACOTE BE-20A · Aparência e origem no servidor

Ficha: [BE-20](BE-20.md), parte A (critérios 1 a 5). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do BE-3 bloco 3 (`fix/be-config-em-uso`) e do BE-10 (`fix/be-acoes-sessao`) integrados. Branch `fix/be-aparencia`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** a ficha guarda altura, idade, peso, olhos, cabelo, pele e origem; a raça guarda faixas e cores; rascunho fora da regra não conclui sem exceção do Mestre.

**Não mudar:** contratos existentes de `/fichas` e `/configuracoes/racas` (só entram campos na resposta da raça); `FichaCalculationService`; vantagens; fichas que já não são RASCUNHO; NPC.

## Como é hoje
- `model/FichaDescricaoFisica`: `altura` (Integer, **cm**), `peso` (BigDecimal 5,2), `idade`, `descricaoOlhos`, `descricaoCabelos`, `descricaoPele` (100). Criada vazia em `FichaService.completarSubRegistros` (:893) e copiada em `copiarSubRegistros` (:1036). Não há endpoint.
- `model/Raca`: só nome, descrição, ordem. `config/defaults/DefaultRacasProvider`: 6 raças; `GameConfigInitializerService.createRacas` (:486) monta a entidade.
- `FichaService.completar` retorna cedo para ATIVA/COMPLETA e chama `fichaValidationService.validarCompletude` (:177, mapa de erros → 422).

## Regras (decididas)
- Obrigatórios para concluir: **altura, idade, olhos, cabelo**. Peso, pele e origem são opcionais. NPC não exige nada.
- Origem é texto livre (200). Não vira configuração.
- Limite ou lista vazios na raça = livre. Cor compara sem caixa e sem acento.
- "Fora da raça" bloqueia só a conclusão de quem não tem exceção. O Mestre libera por ficha (`foraDaRacaLiberado`).
- A exceção cai quando a raça muda, ou quando quem não é Mestre muda altura, idade, peso, olhos, cabelo ou pele.
- Em RASCUNHO grava qualquer valor. Fora do rascunho, quem não é Mestre não grava valor **novo ou alterado** fora da raça (422); o que já estava fica.
- Trocar de raça não apaga valor nenhum.

## Mudanças
1. **Modelo** (tudo coluna anulável)
   - `FichaDescricaoFisica`: `@Size(max=200) @Column(name="origem", length=200) String origem;` e `@Column(name="fora_da_raca_liberado") Boolean foraDaRacaLiberado;`
   - `Raca`: `alturaMin`, `alturaMax`, `idadeMin`, `idadeMax` (Integer); `pesoMin`, `pesoMax` (`BigDecimal`, precision 5, scale 2); `coresOlhos`, `coresCabelo`, `coresPele` (`List<String>`, `@Convert(converter = ListaTextoConverter.class)`, `columnDefinition="TEXT"`).
   - Novo `model/ListaTextoConverter implements AttributeConverter<List<String>, String>`: junta com `\n`; nulo ou vazio grava `null`; `null` lê como lista vazia mutável.
2. **Aparência da raça**
   - `RacaResponse`: acrescentar no fim os 9 campos (listas nunca nulas). `RacaMapper`: `toEntity` e `updateEntity` com `@Mapping(ignore = true)` nos 9.
   - Novo `dto/request/configuracao/RacaAparenciaRequest` (os 9 campos) e `PUT /api/v1/configuracoes/racas/{id}/aparencia` (MESTRE), que **substitui** o estado todo (nulo limpa) e devolve `RacaResponse`. Endpoint à parte porque o `PUT /{id}` ignora nulo e não conseguiria limpar um limite.
   - `RacaConfiguracaoService.atualizarAparencia`: altura 1 a 2000, idade 0 a 100000, peso 0,01 a 999,99, mínimo ≤ máximo; cada lista até 30 cores de até 100 caracteres, aparadas, sem vazias nem repetidas. Erro = 422 com a chave do campo.
3. **Aparência da ficha**
   - `dto/request/AparenciaRequest(Integer altura, BigDecimal peso, Integer idade, String olhos, String cabelo, String pele, String origem, Boolean foraDaRacaLiberado)` com `@Size` 100/200 e as faixas do item 2.
   - `dto/response/AparenciaResponse`: os mesmos, mais `List<Violacao> foraDaRaca` (`campo`, `mensagem`).
   - `controller/FichaAparenciaController` e `service/FichaAparenciaService`: `GET` e `PUT /api/v1/fichas/{id}/aparencia`. Leitura e escrita com as regras de acesso de `FichaVantagemService.verificarAcessoLeitura` / `verificarAcessoEscrita` (NPC só Mestre). PUT é o **estado inteiro** (nulo ou texto em branco limpa); `foraDaRacaLiberado` nulo mantém, e de quem não é Mestre é ignorado. Linha ausente é criada.
4. **`service/AvaliadorAparencia`** (puro): `List<Violacao> violacoes(Raca, FichaDescricaoFisica)`. Campos: `altura`, `idade`, `peso`, `olhos`, `cabelo`, `pele`. Valor vazio não é violação. Raça nula ou excluída = nenhuma. Mensagens:
   - "Altura 1,90 m fora da faixa de Ikarúz: de 1,00 a 1,40 m" (só máximo: "até 1,40 m"; só mínimo: "a partir de 1,00 m"; o mesmo formato com "anos" e "kg")
   - "Olhos \"verdes\" não existe em Atlas. Opções: castanhos, cinzentos"
5. **Concluir** (`FichaValidationService.validarCompletude` recebe a `FichaDescricaoFisica`): para não NPC, somar ao mesmo mapa `aparencia.altura`, `aparencia.idade`, `aparencia.olhos`, `aparencia.cabelo` ("Altura é obrigatória para completar a ficha") e, se `foraDaRacaLiberado != true`, uma entrada `aparencia.<campo>` por violação.
6. **`FichaService`**
   - `atualizar`: se a raça mudou (`racaAnterior`), `foraDaRacaLiberado = false`.
   - `copiarSubRegistros`: copiar `origem` e `foraDaRacaLiberado`.
7. **Cópia do jogo:** `ConfigExportResponse.RacaExport` ganha `AparenciaRacaExport aparencia` no fim (nulo aceito: arquivo antigo importa); exportar em `ConfigExportImportService` (:221), aplicar no builder da raça (:518) e copiar a raça em `JogoDuplicacaoService`.
8. **Padrão do jogo novo:** `RacaConfigDTO` ganha os 9 campos, `createRacas` os passa, `DefaultRacasProvider` preenche (alturas em cm):

| Raça | Altura | Idade | Peso | Olhos | Cabelo | Pele |
|---|---|---|---|---|---|---|
| Humano | 150–200 | 16–90 | 45–120 | castanhos, pretos, azuis, verdes, cinzentos, âmbar | preto, castanho, loiro, ruivo, grisalho, branco | clara, morena, parda, negra, bronzeada |
| Karzarcryer | 180–230 | 20–300 | 90–200 | âmbar, dourados, vermelhos, laranja | preto, vermelho, cobre, cristas sem cabelo | escamas escarlates, escamas de cobre, escamas de bronze, escamas negras, escamas douradas |
| Ikarúz | 100–140 | 18–150 | 25–50 | azul-celeste, prateados, dourados, violeta | branco, prateado, loiro, azul-acinzentado | pálida, clara, dourada, azulada |
| Hankráz | 165–200 | 18–200 | 45–75 | violeta, prateados, negros, turquesa | preto, branco, azul, roxo | cinzenta, lilás, azulada, pálida |
| Atlas | 240–320 | 18–120 | 180–450 | castanhos, cinzentos, pretos, âmbar | preto, castanho, ruivo, raspado | bronzeada, parda, cinza-pedra, avermelhada |
| Anakarys | 160–195 | 15–80 | 50–100 | amarelos, verdes, âmbar, azul-gelo | preto, castanho, dourado, branco, malhado | morena, dourada, negra, parda |

Jogos já criados não mudam.

## Testes a escrever primeiro
`service/FichaAparenciaIntegrationTest`:
1. PUT grava e GET devolve os 7 campos; PUT com nulo limpa.
2. Raça sem limite: qualquer valor, sem violação. Com limite: violação com o texto certo; "Âmbar" = "ambar".
3. Concluir sem altura → 422 com `aparencia.altura`; peso, pele e origem vazios não impedem; NPC conclui vazio.
4. Fora da faixa: jogador não conclui; Mestre libera; conclui. `foraDaRacaLiberado` vindo do jogador é ignorado.
5. Exceção cai ao trocar de raça e quando o jogador muda a altura; os valores ficam.
6. Ficha ATIVA: jogador grava valor novo fora → 422; regravar o antigo fora → ok; Mestre grava.
7. Ficha alheia e NPC por jogador → 403.
8. Duplicar ficha leva tudo.

Também: `RacaConfiguracaoServiceIntegrationTest` (aparência: grava, limpa, mínimo > máximo → 422); jogo novo tem as 6 linhas da tabela; exportar/importar e duplicar jogo levam a aparência; arquivo antigo importa.

**Testes existentes que concluem ficha de personagem passam a precisar de altura, idade, olhos e cabelo** (`FichaRevisaoContratoIntegrationTest`, `JogoDuplicacaoServiceIntegrationTest`, `FichaServiceIntegrationTest`, `FichaVantagemServiceIntegrationTest`, `ConfigExportImportServiceIntegrationTest`, `ContagemConfiguracoes`): preencher no preparo, sem afrouxar a regra.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez: as novas e as tocadas. No `rpg-qa-postgres`, em database próprio: subir sobre banco já povoado e conferir as 11 colunas novas; criar jogo e conferir os acentos das cores.

Pronto quando: verde e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saída dos testes, veredito, um JSON do GET de aparência e um de raça.

## Conflitos
| Pacote | Onde | Como tratar |
|---|---|---|
| BE-3 bloco 3 | `FichaService`, `FichaValidationService`, export | Depois dele |
| BE-10 | nenhum método em comum | Depois dele, para não rebasear |
| BE-6 | `FichaValidationService`, export, duplicação | BE-20A primeiro; BE-6 rebaseia |
| BE-12, BE-13 | já integrados | |
| BE-15A (moedas) | `RacaExport`, export, `JogoDuplicacaoService`, `GameConfigInitializerService` | Um por vez; quem vier depois põe o campo dele no fim |
| BE-14A | `FichaService` (`completar`, `copiarSubRegistros`), `RacaExport`, `GameConfigInitializerService`, `JogoDuplicacaoService` | BE-20A primeiro (é o mínimo); BE-14A rebaseia e preenche a aparência nos testes dele |
| BE-20C, BE-20B | `ConfigExportImportService`, `GameConfigInitializerService` | Depois deste |

Publicar **junto** com o [FE-33](FE-33.md): sem a tela nova, personagem não conclui.

## Acréscimos do Orquestrador (24/12, 20:00; valem sobre o texto acima)
1. Base: `fix/revisao-geral` de hoje, com BE-25, BE-28, BE-31 e tempo real. As linhas citadas mudaram; ache pelo nome.
2. Acesso: a rota nova da ficha e a da raça entram nas varreduras de teste do BE-25 (quem saiu do jogo) e do BE-31 (configuração só do jogo).
3. Gravar aparência trava e relê a ficha antes de decidir, e avisa o tempo real como as outras partes da ficha.
4. Testes: juntar as classes mexidas numa execução só da fila (não mais uma por comando).
5. A tela é o FE-33 e publica junto: até lá, exigir aparência para concluir quebraria a criação. Entregar e esperar; não integro sem a tela.
6. O BE-17A (fix/be-ajuste-dado) mexe em FichaService e na resposta da ficha ao mesmo tempo: mexa o mínimo nesses arquivos.
