# PACOTE BE-3
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be3 (branch fix/be-config-em-uso, criada sobre o BE-2, que ainda está em revisão). Trabalhe só nela, por caminho absoluto.
Detalhe de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/BE.md. Raiz do código: src/main/java/br/com/hydroom/rpg/fichacontrolador.
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate e o que mudou de contrato para o front.

### BE-3 · Configuração alterada ou excluída (complementa o existente)
Objetivo: excluir ou editar configuração nunca derruba uma tela.
Não mudar: respostas de sucesso, fórmulas, configuração padrão.
Mudanças:
- `service/configuracao/AbstractConfiguracaoService.java:82-91` (BE-26) → soltar o objeto recebido da sessão antes de buscar o atual:
  ```java
  if (entityManager.contains(configuracaoAtualizada)) entityManager.detach(configuracaoAtualizada);
  T configuracao = buscarPorId(id);
  ```
  Correção ainda não testada. **Cuidado:** hoje um campo esquecido em `atualizarCampos` é salvo por acidente, por ser a mesma instância. Conferir, service a service, se `atualizarCampos` copia tudo o que o mapper altera.
- `AbstractConfiguracaoService.java:96-101` e os `deletar` próprios (BE-09, BE-10) → método `validarAntesExcluir(T)`, 409 dizendo onde está em uso, conforme a tabela:

  | Excluir | Checar |
  |---|---|
  | Atributo | `RacaBonusAtributo`, `VantagemEfeito`, `ItemEfeito`, `VantagemPreRequisito`, `NpcDificuldadeAtributo`, sigla em `BonusConfig.formulaBase`, `FichaAtributo` |
  | Aptidão | `ClasseAptidaoBonus`, `VantagemEfeito`, `ItemEfeito`, `VantagemPreRequisito`, `FichaAptidao` |
  | Bônus | `ClasseBonus`, `VantagemEfeito`, `ItemEfeito`, `FichaBonus` |
  | Vantagem | `ClasseVantagemPreDefinida`, `RacaVantagemPreDefinida`, `VantagemPreRequisito`, `FichaVantagem` |
  | Classe | `Ficha`, `RacaClassePermitida`, `VantagemPreRequisito` |
  | Raça | `Ficha`, `VantagemPreRequisito` |
  | Tipo de aptidão, categoria de vantagem | `AptidaoConfig`, `VantagemConfig` |
  | Membro do corpo | `VantagemEfeito`, `FichaVidaMembro` |
  | Dado | `FichaProspeccao` |
  | Item | `ClasseEquipamentoInicial`, `FichaItem` |
  | Gênero, índole, presença | `Ficha` |

  `FichaAtributo`, `FichaAptidao`, `FichaBonus`, `FichaVidaMembro` e `FichaProspeccao` existem em TODA ficha, mesmo zerados. Contar só linha com valor distribuído; senão nada mais poderia ser excluído (D-09).
- `AtributoConfiguracaoService.java:103-135` (BE-11) → mudança de sigla usada em fórmula: 409 com a lista de bônus.
- Cadastro com nome, sigla ou nível de item excluído (BE-18, BE-22) → restaurar o registro excluído com os dados novos.
- `VantagemConfiguracaoService.java:331-334` (BE-23) → `.filter(p -> p.getRequisito() != null)` antes do `map`.
- `NpcDificuldadeConfiguracaoService.java:107-109` (BE-28) → atualizar as linhas por atributo em vez de `clear()` + `addAll()`.
- BE-16 → após mudança que afeta cálculo, recalcular as fichas do jogo com `FichaService.recalcularFicha`.
- BE-50, BE-51, BE-53 conforme a tabela de P2.

Teste primeiro: teste HTTP com MockMvc (o teste só de service não reproduz o BE-26): dado bônus `BBA`, quando edita a sigla de Força para `BBA`, então 409. Dado categoria usada por vantagem, quando exclui, então 409 e `GET /vantagens` responde 200.

CT-25: vantagem Insólitus não exige formulaCusto. A resposta da alteração não muda; informe a quantidade de fichas recalculadas no header X-Fichas-Recalculadas (expor no CORS).

## Acréscimos do contrato (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/CONTRATO.md)
Este pacote é o único dono dos mappers de configuração, dos `Update*Request` e dos services de configuração para os itens abaixo.

### CT-40 / DP-4 · Referência já excluída aparece como "(excluído)"
O 409 impede casos novos. Jogos que já excluíram algo em uso continuam com 500: a leitura precisa tolerar a referência ausente. Não restaurar o item nem apagar a referência.
- Novo `mapper/ReferenciaExcluida.java`:
  ```java
  public final class ReferenciaExcluida {
      public static final String TEXTO = "(excluído)";
      private ReferenciaExcluida() {}
      public static <T> String ler(T referencia, Function<T, String> campo) {
          if (referencia == null) return null;
          try { return campo.apply(referencia); }
          catch (EntityNotFoundException | ObjectNotFoundException e) { return TEXTO; }
      }
  }
  ```
- Usar com `expression` nos nomes e abreviações de `AptidaoConfigMapper`, `VantagemEfeitoMapper`, `VantagemConfigMapper` (categoria e pré-requisitos), `ClassePersonagemMapper`, `ClasseVantagemPreDefinidaMapper`, `ClasseEquipamentoInicialMapper`, `RacaMapper`, `RacaVantagemPreDefinidaMapper` e `NpcDificuldadeConfigMapper`. Exemplo, com `imports = {ReferenciaExcluida.class, TipoAptidao.class}` no `@Mapper`:
  ```java
  @Mapping(target = "tipoAptidaoNome", expression = "java(ReferenciaExcluida.ler(entity.getTipoAptidao(), TipoAptidao::getNome))")
  ```
  O id da referência continua na resposta. Em `ClasseEquipamentoInicialMapper`, raridade, cor e categoria do item excluído saem nulas.
- **Só o mapper não basta em Classes:** a consulta falha antes dele. `ConfiguracaoClasseRepository.java:39-40,51-52` busca `cb.bonus` e `ab.aptidao` com `LEFT JOIN FETCH` e lança `FetchNotFoundException`. Tirar só esses dois fetches internos (manter `c.bonusConfig` e `c.aptidaoBonus`); o nome passa a ser lido pelo mapper. Mesmo ajuste em `ConfiguracaoRacaRepository.java:39-40` (`ba.atributo`, `cp.classe`) e `NpcDificuldadeConfigRepository.java:40` (`va.atributoConfig`). Conferir quem usa essas consultas fora de transação.
- `ClasseEquipamentoInicialRepository.java:22-24`: o `JOIN FETCH c.itemConfig` faz a linha sumir da aba. Tirar os três fetches para ela aparecer como "(excluído)" e poder ser removida.
- **Não mexer** nas consultas do cálculo (`RacaBonusAtributoRepository`, `ClasseBonusRepository`, `ClasseAptidaoBonusRepository`): referência excluída não soma na ficha, como hoje.

Teste primeiro (MockMvc): criar a referência, excluir o item direto pelo repositório (`entity.delete()` e `save`, porque a API passa a recusar), limpar a sessão e pedir a lista. Um caso por linha, todos com 200 e "(excluído)": categoria em vantagem; tipo em aptidão; atributo em efeito, em bônus de raça e em dificuldade de NPC; aptidão e bônus em classe e em efeito; membro em efeito; vantagem pré-definida em classe e em raça; item no equipamento inicial. Em cada sub-registro, conferir também que o DELETE dele funciona. Se ler o id disparar a mesma exceção, PARE e reporte.

### CT-43 / DP-3 · Texto vazio apaga, nulo mantém
- Novo `mapper/TextoOpcional.java`, com `@Named("vazioApaga") static String vazioApaga(String s) { return s == null || s.isBlank() ? null : s; }`. Em cada `updateEntity`, usar `qualifiedByName = "vazioApaga"` SÓ nos textos opcionais. O `NullValuePropertyMappingStrategy.IGNORE` fica: ele olha o valor recebido, então nulo continua mantendo.
- Campos: `descricao` em todas as configurações que a têm; `descricaoImpeto` e `formulaImpeto` (atributo); `formulaBase` (bônus); `sigla` e `descricaoEfeito` (vantagem); `cor` (categoria); `danoEfeito` (habilidade); `propriedades` (item). Antes de incluir cada um, conferir que a coluna aceita nulo; se não aceitar, PARE e reporte.
- **Nunca** em nome, abreviação de atributo, sigla de bônus, cor de raridade ou fórmula de custo de vantagem comum: vazio nesses campos responde 400 ou 422 com mensagem clara.
- `UpdateVantagemRequest.sigla` tem `@Size(min = 2, max = 5)` e recusa `''`: trocar por `@Pattern(regexp = "^$|^.{2,5}$")`, com a mesma mensagem.
- `HabilidadeConfigService`, `ItemConfigService`, `RaridadeItemConfigService`, `TipoItemConfigService` e `NpcDificuldadeConfiguracaoService` filtram nulo ao copiar campos: deixar o texto apagado chegar à entidade.
- Número opcional de item, tipo e raridade: vale a seção "Limpar campo opcional", mais abaixo. Nos demais, fica como está.

Teste primeiro (MockMvc): bônus com fórmula, PUT com `formulaBase: ""`, então GET traz nulo; PUT com `formulaBase: null`, então mantém. Repetir os dois casos para descrição em cada configuração, e nome vazio, que não pode apagar o nome.

### Complemento do CT-25
`VantagemConfig.formula_custo` é `NOT NULL` e o `ddl-auto=update` não remove essa restrição. Insólitus sem fórmula (nula ou vazia) grava `"0"`; não gravar nulo. A concessão pelo Mestre já custa 0, então nada muda no saldo.

### DP-5 · Apoio ao FE-16
`NpcDificuldadeAtributoResponse` ganha `atributoAbreviacao`, que o front já declara e nunca recebe. É acréscimo: nenhum campo existente muda.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-30 (P1):** `AtributoConfiguracaoService` aceita `valorMinimo` 50 com `valorMaximo` 5. No criar e no atualizar, mínimo maior que máximo responde 422 com "O valor mínimo não pode ser maior que o máximo". Iguais são aceitos. Atributo já gravado invertido continua carregando.

Sugestão da revisão do BE-7: ReordenarItemRequest.ordemExibicao vira Integer com @NotNull e mensagem.

Confirmado por sonda na entrega do BE-1 (P0): excluir bônus ou aptidão usado por classe, ou atributo usado por raça, faz GET por id e a LISTA de classes e raças darem 500. Além do 409, tratar as linhas que já ficaram órfãs. Também: Content-Type errado e upload sem arquivo ainda dão 500 (devem ser 415 e 400).

Ligado ao BE-35 (BE-2): FichaAptidao.classe também é digitado à mão, então o recálculo não o zera. Ao REMOVER ou trocar a aptidão de um bônus de classe na configuração, zerar esse campo só nas fichas daquela classe e só naquela aptidão, antes de recalcular.

## Limpar campo opcional de item, tipo e raridade (revisão do FE-11)
Hoje o mapper de update ignora nulo, e a tela diz "atualizado" com o valor antigo no lugar.
- P1 ItemConfigController:108-118: `valor`, `duracaoPadrao` e nível mínimo (se opcional). Limpar Durabilidade = indestrutível.
- P2 TipoItemConfigController:82-85: `subcategoria` (Arma/Espada para Consumível mantém ESPADA).
- P2 RaridadeItemConfigController:82-85: faixas de bônus.
Nestes três PUT, só nesses campos opcionais, nulo = apagar: os formulários enviam sempre o registro inteiro (confira que nenhum outro ponto do front chama com parte dos campos; se houver, PARE e reporte). O resto do contrato não muda. Teste por campo: preencher, limpar, reler.

Do QA 3b (24/12, provado na tela): excluir a classe "Guerreiro", usada pela ficha "Aria QA", deu sucesso e a ficha ficou com `classeId: null`. Deve ser 409 dizendo quantas fichas usam. Mesmo teste para raça. Excluir tipo de aptidão com aptidões ligadas deixa `GET /configuracoes/aptidoes` em 500 para sempre no jogo: 409, e a leitura tolera os jogos já afetados.

## Saldo negativo (achado do FE-21)
`FichaResumoService` corta os três saldos com `Math.max(0, ...)`. Se o Mestre reduz os pontos de um nível, a ficha fica devendo e a tela mostra 0; ao devolver 1 ponto, mostraria 1 quando ainda deve. Devolver o valor real, negativo quando for o caso; gastar continua recusado. Conferir quem usa o saldo no back (concluir ficha, subir de nível) e testar.

## Sobras do BE-2 (entrega do Fole)
- P1: a regra de pré-requisito fica no BE-2 (ver achados/REVISAO-BE-2.md, item 1): só na compra e ao subir de nível. Aqui, só isto: vantagem comprada que ficou sem o requisito aparece `irregular` em disponíveis, com o nome do que falta; não bloqueia salvar. As de origem MESTRE e SISTEMA nunca ficam irregulares.
- `POST /configuracoes/vantagens` sem `tipoVantagem` responde 409: assumir VANTAGEM.

## Ordem de entrega (Orquestrador)
Avise com o hash ao fim de cada bloco, sem esperar o resto: 1) excluir e editar em uso (409), leitura com "(excluído)" e recálculo das fichas; 2) texto e campo opcional que apagam; 3) o restante. Mensagem do 409 é lida pelo Mestre: diz onde está em uso, quantas fichas e o que fazer.

Do FE-9: ao editar vantagem, sigla repetida parece passar, porque a entidade é comparada com ela mesma (é o BE-26): incluir o caso da vantagem no teste, e o de limpar a sigla.

BE-23 virou P0: com "Quem pode ter" (FE-9), exigir como requisito uma vantagem exclusiva de raça ou classe dá 500 em verificarCiclo. Primeiro bloco, com teste pela API.

Do FE-12A (24/12): valorMinimo e valorMaximo de atributo entram na mesma regra de nulo = apagar no PUT, com teste por campo.

Da revisão do FE-9: recusar pré-requisito RACA ou CLASSE repetido na mesma vantagem (409), com teste pela API. Hoje o back aceita duplicata.

## Do bloco 1 (Esteio, a49f900), entra no bloco 2
- Excluir raridade usada direto num item de ficha: 409, como as outras em uso.
- Mudar NivelConfig (xp necessária, pontos, limitador, criar ou excluir nível): recalcular as fichas do jogo, refazer o nível pelo XP e devolver X-Fichas-Recalculadas. Ficha que ficar devendo pontos não quebra: saldo negativo (bloco 3) e segue salvando. Se mexer no nível de ficha MORTA ou ABANDONADA, deixar como está.
- Recadastrar item (ou outra configuração) com o nome de um excluído não traz de volta efeitos, bônus e requisitos antigos. Teste.
- Exportar e duplicar jogo com referência apagada: não dá 500. Teste.
O merge do BE-2 (186d43c) já está neste ramo: o bloco 3 pode tocar FichaService, FichaValidationService, FichaVantagemService e FichaResumoService.

## Entram primeiro no bloco 2 (24/12)
- Da conferência do BE-2: requisito nulo ou de vantagem excluída derruba GET vantagens/disponiveis (500 no jogo inteiro) e a compra da dependente. FichaVantagemService, verificarPreRequisito e descrever, caso VANTAGEM: conta como não atendido, com o motivo "requisito excluído pelo Mestre", sem derrubar a lista. Teste excluindo o requisito direto pelo repositório.
- R15 do QA: o jogador não recebe NPC nenhum em GET /jogos/{id}/fichas. Tem de receber os visíveis para todos E os liberados para ele, uma vez cada, com jogadorTemAcessoStats certo, sem números quando não liberado. NPC nem visível nem liberado não aparece. Achar por que o caso do QA (NPC 21, jogo 8) falhou. Teste pela API com dois jogadores.

## Revisão 3a do bloco 1 (Bruma): ajustes, entram no bloco 2
1. P1 RegistrosExcluidos.java:81-85 e AbstractConfiguracaoService.java:62-65: recadastrar dificuldade de NPC com o nome de uma excluída responde 201 e descarta os valores de atributo novos. Aplicar copiarValores(restaurado, nova.getValoresAtributo()). Teste pela API: criar, excluir, recriar com outros valores. Conferir as outras coleções com o mesmo padrão.
2. RegistrosExcluidos.java:52-66: não reaproveitar registro quando só a SIGLA bate; só quando o nome bate.
3. UsoConfiguracaoService.java:136: o 409 cita até 3 nomes e "e mais N" ("Usada pelas fichas Aria, Brom e mais 2").
4. Decisão: o recálculo (RecalculoFichasService.java:31) não toca fichas MORTAS nem ABANDONADAS; X-Fichas-Recalculadas conta só as recalculadas.
Sem ajuste: custo com muitas fichas (60 fichas em 1,7 s; o grupo tem 5 pessoas).

## Roteiro do QA do bloco 1 (Mestre)
1. Excluir classe e raça usadas por ficha: recusa dizendo onde; a ficha mantém a classe.
2. Excluir gênero, índole, presença em ficha; atributo e aptidão com ponto distribuído: recusa. Atributo, aptidão e bônus sem uso, com fichas existentes: exclui; a ficha abre e salva.
3. Excluir categoria com vantagem e tipo de aptidão com aptidão: recusa; as listas continuam abrindo.
4. Excluir vantagem dada a ficha: recusa; revogar na ficha e excluir: ok.
5. Trocar sigla usada em fórmula de bônus: recusa com o nome do bônus. Sigla de atributo ou vantagem igual à de um bônus: recusa. Só mudar maiúscula do nome: salva.
6. Vantagem exclusiva de raça ou classe como requisito de outra: salva.
7. Mudar fórmula de bônus: a ficha mostra o valor novo sem editar a ficha.
8. Excluir gênero e recadastrar com o mesmo nome: salva. Dificuldade de NPC recadastrada: ficam os valores novos.

## Do QA do BE-2 (24/12): PRIMEIRO de tudo no bloco 2
- R17 ALTA: PUT /fichas/{id}/atributos com `outros` negativo (raça com penalidade: Atlas, Inteligência -3) dá 500, e o front devolve o que recebeu. `outros` é calculado (raça, vantagens, itens): tirar o @Min e IGNORAR o valor recebido (FichaService.java:715). Campo continua aceito no corpo.
- R19 ALTA: PUT de aptidões grava `sorte` e `classe` vindos do jogador (FichaService.java:763-764). `classe` é calculada: ignorar sempre. `sorte` só o Mestre do jogo muda, inclusive para negativo; de jogador, ignorar e manter o que está. Tirar o @Min dos dois.
- R18 MÉDIA: HandlerMethodValidationException responde 500; tratar no GlobalExceptionHandler com 400 e o motivo, no formato dos outros erros de validação.
- Testes pela API: jogador com raça de penalidade manda de volta a lista que recebeu: 200, bônus preservado; jogador manda sorte=99 e classe=99: nada muda; Mestre muda a sorte: muda; base=-1: 400 com motivo.

## Do QA do BE-2, segunda leva (bloco 2, depois do R17 a R19)
- R21: vidaAtual e essenciaAtual acima do total: gravar o total, sem erro. Teste pela API (999 em 43 grava 43).
- R22: atributo, aptidão, bônus ou membro criado depois só aparece na ficha existente após uma gravação. Ao criar a configuração, completar e recalcular as fichas do jogo na mesma transação, pelo mesmo caminho do RecalculoFichasService (fora mortas e abandonadas). Teste: criar atributo e abrir a ficha sem gravar nada.

## Bloco 3, acréscimo (QA-64, achado no FE-7A)
Item do catálogo volta com raridadeId, raridadeNome e raridadeCor nulos: FichaItemMapper lê só item.raridade, que FichaItemService.adicionarItem não grava. O mapper usa item.raridade e, na falta, itemConfig.raridade (sem N+1: trazer no fetch). Teste pela API: item do catálogo com raridade, item customizado com e sem raridade.

## Bloco 3, condição e acréscimos da revisão 3a (Bruma)
- OBRIGATÓRIO (P1): Mestre sobe o XP de um nível e a ficha que já gastou os pontos cai de nível; aí PUT /fichas/{id} dá 422 "Pontos de atributo excedidos" até para renomear ou dar XP (FichaService, validarERecalcular, linhas 420 e 1150). Saldo negativo não bloqueia nada que não gaste mais. Provar com pontos gastos: renomear, mudar XP, e PUT de atributos e aptidões retirando parte.
- P2: renomear para o nome de um excluído estoura a restrição do banco na gravação (bônus, provável em todas): mesmo tratamento do cadastro. Teste com flush.
- P2, decidido: XP da tabela de níveis tem de crescer com o nível. Fora de ordem dá 422 dizendo entre quais valores pode ficar ("O XP do nível 2 deve ficar entre 1.000 e 3.000").
- P3 aceitos como estão: vida atual não volta ao desfazer o nível; Insólitus com custo vazio dá 400.

## Roteiro do QA, blocos 1 e 2 (acréscimo da revisão)
(a) gastar todos os pontos, Mestre sobe o XP do nível: renomear, dar XP, redistribuir, desfazer (só depois do bloco 3); (b) NPC liberado a um jogador aparece para ele com nível e não para outro; visível sem liberação aparece sem nível e não abre; (c) limpar valor, durabilidade, subcategoria, faixas e mínimo/máximo, reabrir; (d) editar item, tipo, raridade e atributo sem tocar nesses campos, e reordenar: nada some; (e) jogador com raça de penalidade salva atributos; sorte só o Mestre; (f) ficha morta não muda ao alterar nível ou criar atributo; (g) excluir raridade usada numa ficha: recusa com nomes.

- Bloco 3, do QA (R30, média; já existia antes do BE-3): POST /configuracoes/vantagens sem tipoVantagem grava nulo e dá 409 "Violação de integridade". O @Builder.Default da entidade se perde no mapper. Sem o campo, vale VANTAGEM, como diz a documentação do CreateVantagemRequest. Conferir por leitura se outro create tem o mesmo caso (campo com valor padrão na entidade, coluna not null e DTO opcional) e corrigir igual. Teste pela API com flush.
