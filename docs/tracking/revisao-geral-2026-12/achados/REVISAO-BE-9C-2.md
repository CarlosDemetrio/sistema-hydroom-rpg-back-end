# Candelabro · 3a do tempo real, segunda volta · fix/be-tempo-real 5fee350

**APROVADO.** Pode ir para a suíte geral e a integração.

- Ajuste 1 (reler depois da trava, concederXp travando): correto, com testes de gravações realmente cruzadas.
- Ajuste 2 (visivelParaTodos): correto, com teste.
- Teto de 10 canais: correto; o mais antigo fecha e os outros dez seguem recebendo.
- Caminhos extras (comprar, subir, atualizar, refazerNivelPeloXp): mesmo defeito, correção certa.
- Merge fd990bb (BE-28): sem conflito e sem edição manual. A checagem de XP só do Mestre continua em atualizar.

## Ressalva, não bloqueia
Em **ficha antiga cuja raça ou classe foi excluída**, a recusa de uma vantagem exclusiva mudou:
- antes: "(raça ainda não escolhida)"
- agora: "(a ficha é **null**)"

Causa: FichaVantagemService.java:94 e :149. A trava carrega a ficha primeiro, e a busca seguinte já não esvazia a raça ou classe excluída. A recusa continua certa (400); comprar, subir, atributos, aptidões e salvar funcionam nessa ficha.
Pelo código, o saldo dessa compra também passa a contar os pontos da raça ou classe excluída (não testei).
Hoje raça ou classe em uso não pode ser excluída, então só atinge dado antigo. Sugestão, não testada: soltar a ficha (detach) depois da trava, antes da busca. Cabe num pacote seguinte.

## Testes (cópia minha, pela fila)
- 5fee350: 8 classes, 90 casos, 0 falhas (2 são meus, que só registram o comportamento da ressalva).
- Sem a trava nova em comprar e subir: a mensagem antiga volta, o que confirma a causa.
- **Não rodei:** suíte geral, PostgreSQL, build nativo.
Teste da ressalva: /private/tmp/claude-501/s/672105836574/scratchpad/Ataque3bTest.java.txt
