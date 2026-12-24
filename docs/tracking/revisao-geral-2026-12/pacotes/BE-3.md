# PACOTE BE-3
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: a criar pelo Orquestrador depois do BE-2. Trabalhe só nela, por caminho absoluto.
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
