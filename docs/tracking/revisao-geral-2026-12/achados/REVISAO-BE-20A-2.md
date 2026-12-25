# Reconferência do BE-20A · 81c588c7 · Alicate

**AJUSTES: uma linha.** Os itens 1, 2 e 3 estão resolvidos, e a trava vale no PostgreSQL. Mas o conserto da trava deixou passar algo que antes era recusado.

Provado na junção de `fix/revisao-geral` (dfaad081, já com o 3102660d) com 81c588c7, em cópia minha, PostgreSQL 18. Juntou sem conflito.

## Bloqueia
**Concluir ficha com raça, classe ou gênero excluído agora passa.** `service/FichaService.java:582`

| Concluir com... | Sem a linha nova | Com a linha nova |
|---|---|---|
| raça excluída | 400 | **200, ficha ATIVA** |
| classe excluída | 400 | **200, ficha ATIVA** |
| gênero excluído | 400 | **200, ficha ATIVA** |

- **Causa:** o `refresh` deixa na ficha a referência ao que foi excluído, e a leitura seguinte não a troca por vazio. A conferência de "obrigatório" olha só se está vazio. Índole e presença usam a mesma conferência; não testei.
- **Na raça há um efeito a mais:** sem raça, a aparência não tem limite. Uma ficha fora da faixa conclui.
- **Alcance:** jogos antigos. Hoje a API recusa excluir raça, classe ou gênero em uso por ficha (li no código).
- **Conserto que provei:** trocar `entityManager::refresh` por `entityManager::detach` nessa linha. A leitura seguinte vem inteira do banco, já com a trava. Os três casos voltam a 400 e todas as disputas abaixo dão o mesmo resultado. Falta um teste de conclusão com raça excluída. Não rodei os testes do projeto com essa troca.

## Item 1 · trava do concluir, no PostgreSQL: resolvido
| Aberto primeiro | Chega depois | Resultado |
|---|---|---|
| concluir | gravar altura 300 | espera, 422; ATIVA com 170 |
| concluir | apagar tudo | espera, 422; ATIVA com 170 |
| gravar altura 300 | concluir | espera, 400; segue RASCUNHO |
| concluir | concluir de novo | espera, 200; ATIVA |

Controle: tirando a linha da trava, o terceiro caso termina em **ATIVA com altura 300**. A prova pega o defeito.
O teste de concorrência do autor fixa o H2 e não roda no PostgreSQL; no H2 passa.

## Item 2 · importação: resolvido
- Mínimo maior que máximo, altura negativa, peso 5000 e cor de 5.000 letras: 422 "Aparência da raça Editada inválida", com o campo; nada gravado.
- Cor nula, em branco, repetida ou com quebra de linha: entra limpa.
- Arquivo antigo, com bloco nulo ou vazio: entra, e a raça fica livre.

## Item 3 · apagar depois de concluída: resolvido
- Dono: 422 em altura, idade, olhos e cabelo, inclusive só com espaços; vale também em ficha morta ou abandonada. Peso e pele podem ser apagados. No rascunho, tudo pode.
- Mestre apaga, na ficha e no NPC.
- Ficha ativa que nunca teve os valores: o dono grava a origem e pode preencher; depois de preencher, não apaga mais.

Acesso e queda da exceção: repetidos, iguais ao parecer anterior.

## Gênero dos textos: certo
"Altura", "Idade", "Cor dos olhos" e "Cor do cabelo" pedem "apagada", e é o que está escrito. Só falta uniformizar: ao concluir, a mensagem diz "**Cabelo** é obrigatório"; ao apagar, "**Cor do cabelo** não pode ser apagada". Sugiro "Cabelo não pode ser apagado depois de concluída a ficha" (`FichaAparenciaService.java`, `obrigatoriosApagados`). Não bloqueia.

## BE-30 · ordem no mesmo nível (3102660d): certa
No mesmo PostgreSQL, com as linhas embaralhadas no banco: 17 empates em classes e 15 em raças, nenhum fora de ordem. O pacote de regras e a lista de cada classe ou raça saem iguais.

## Testes
- Do projeto, na junção (H2): 5 classes, 60 testes, 0 falhas. Suíte geral não rodada.
- Logs: `/private/tmp/claude-501/s/097339375182/scratchpad/be20b-pg.log`, `/private/tmp/claude-501/s/097339375182/scratchpad/be20b-controle.log`, `/private/tmp/claude-501/s/097339375182/scratchpad/be20b-h2.log`, `/private/tmp/claude-501/s/097339375182/scratchpad/r-atual.log`, `/private/tmp/claude-501/s/097339375182/scratchpad/r-semlinha.log`, `/private/tmp/claude-501/s/097339375182/scratchpad/r-detach.log`.
- Sonda: `/private/tmp/claude-501/s/097339375182/scratchpad/copiaE/src/test/java/br/com/hydroom/rpg/fichacontrolador/controller/SondaAparenciaTest.java`.
