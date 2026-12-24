# PACOTE BE-7 · Campo opcional ausente não derruba a requisição
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: a criar pelo Orquestrador (branch fix/be-campos-opcionais). Trabalhe só nela, por caminho absoluto. Independe dos demais pacotes.
Detalhe em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/CONTRATO.md (CT-39 e CT-44).
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe de teste por comando, pela fila. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate.

Objetivo: omitir um campo opcional, ou mandá-lo nulo, usa o valor padrão em vez de responder 500 ou 409.
Não mudar: campos obrigatórios, regras de negócio, respostas, nomes de campos. Não tocar em services, mappers nem `Update*Request` (são do BE-3).

Mudanças, em `src/main/java/br/com/hydroom/rpg/fichacontrolador/dto/request`:
1. `boolean` vira `Boolean`, com padrão `false` no construtor compacto: `DuplicarFichaRequest.manterJogador`, `FichaItemAdicionarRequest.forcarAdicao`, `FichaItemDuracaoRequest.restaurar`, `AtualizarVisibilidadeRequest.substituir`, `configuracao/TipoItemConfigRequest.requerDuasMaos`.
2. `int` vira `Integer`, com padrão 1 no construtor compacto, mantendo `@Min` e `@Max`: `quantidade` em `FichaItemAdicionarRequest`, `FichaItemCustomizadoRequest` e `configuracao/ClasseEquipamentoInicialRequest`.
3. `configuracao/CreateNivelRequest.permitirRenascimento`: padrão `false` no construtor compacto (a coluna é obrigatória; nulo hoje dá 409).

Modelo:
```java
public record DuplicarFichaRequest(
    @NotBlank(message = "Novo nome é obrigatório") @Size(max = 100) String novoNome,
    Boolean manterJogador
) {
    public DuplicarFichaRequest {
        if (manterJogador == null) manterJogador = false;
    }
}
```

Teste primeiro: novo `RequestsOpcionaisTest`, com o ObjectMapper do contexto. Dado `{"novoNome":"X"}`, quando desserializa `DuplicarFichaRequest`, então `manterJogador` é false. Um caso ausente e um nulo por campo.

Verificação, uma por vez, com `/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest='<Classe>,<Classe>$*'`: `RequestsOpcionaisTest`, `FichaItemServiceIntegrationTest`, `FichaVisibilidadeServiceIntegrationTest`, `ClasseEquipamentoInicialServiceIntegrationTest`, `FichaCalculationItemEfeitoIntegrationTest`.
Pronto quando: testes verdes e jev gate COMPLETE ≥ 0,90.

Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-be7 (branch fix/be-campos-opcionais). Trabalhe só nela.
Acréscimo do Orquestrador: arquivo acima do limite de upload responde 413 com a mensagem "A imagem é grande demais. O limite é 10 MB." (MaxUploadSizeExceededException no GlobalExceptionHandler: só acrescente um método no fim, porque BE-1 e BE-4 mexem em outros trechos). O limite de 10 MB vem do BE-4; no teste, use propriedade própria. Commit separado.
