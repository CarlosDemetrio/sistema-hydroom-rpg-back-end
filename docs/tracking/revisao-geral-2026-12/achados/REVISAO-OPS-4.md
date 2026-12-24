# 3a · OPS-4 versão nativa · fix/ops-partida-4 (0400790) contra fix/revisao-geral

## Veredito: AJUSTES (o código de produção passa; faltam 3 itens para o merge)

## Obrigatórios
1. `src/test/java/.../config/SessaoNativaHintsTest.java:304`: falha depois do merge (`:106`, esperado 200, veio 401). O Google falso não manda `email_verified`, e a fix/revisao-geral agora recusa o login. Acrescentar `\"email_verified\":true` ao JSON do /userinfo. Testei na árvore mesclada: com isso passa.
2. `scripts/qa/fumaca-imagem.py`, mesma causa e mais uma (lido no código; a fumaça não foi rodada):
   - `MESTRE` e `JOGADOR` sem `"email_verified": True`: nenhum login completa.
   - A jogadora nasce PENDENTE (`CustomOAuth2UserService.criarNovoUsuario`) e o `RefreshAuthoritiesFilter` dá 403 no pedido de entrada. Aprovar antes de `solicitar`, de preferência por `PUT /api/v1/admin/usuarios/{id}/status`.
3. `.github/workflows/teste-nativo.yml`: único conflito do merge. Ficar com a versão do branch (só compila e guarda, sem teste nem lint). O `email_verified` que a revisao-geral pôs no yml antigo precisa ir para o script (item 2).

## Sugestões (não travam)
- `fumaca-imagem.py`, `mascarar`: ordena TODAS as listas, então ordem errada na nativa (ordemExibicao, níveis, fichas) passa como igual. Ordenar só onde há empate conhecido (bonusAtributos, raças) e comparar a ordem no resto.
- `fumaca-imagem.py`, fim: sem a imagem `api:jvm` local, roda só a nativa e sai 0, sem comparar schema nem respostas. Como a Actions agora só entrega a nativa, falhar se faltar uma das duas.

## Conferido
- JVM publicada: aprimoramento das entidades e remoção do `open-in-view=false` estão só no perfil native do pom; o `Dockerfile.cloudflare` não usa `-Pnative` e application.properties não define open-in-view.
- Campos tirados de Classe e Raça: os da classe mãe viraram protected, são os mesmos beans; sem mudança de comportamento.
- Registro por varredura: dto e model inteiros, só dicas de reflexão da compilação; não abrem nada pela rede. Entidades novas (RegrasJogo) entram pela varredura. Os records fora de dto/model são internos.
- Comparador: a troca para raças empatadas e ids de bônus é restrita a `bonusAtributos`.
- Testes, um por vez: CamposInjetadosSemRepeticaoTest passa (branch e mesclado); SessaoNativaHintsTest passa no branch e falha no mesclado (item 1).

## Não verificado
Compilação e execução nativas, fumaça, suíte inteira (os 1219 testes são o relato da Fagulha, anteriores ao merge).
