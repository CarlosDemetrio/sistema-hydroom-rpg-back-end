# Coruja · BE-19A condições temporárias (0555bfc5..cc59e31e) · AJUSTAR

Dois ajustes impedem integrar, os dois de corrida e pequenos. O resto está certo.
Prova: 17 cenários em PostgreSQL 16 meu, banco criado pela versão 0555bfc5 e reaberto com a nova.

## Impede integrar

**1. Lote e avançar rodada leem a condição e a chave da parte antes da trava.**
`FichaCondicaoService.java`, `aplicarEmLote` e `avancarRodada`: `exigir(...)` e `condicaoDoJogo(...)` vêm antes de `travar`. Se o pedido espera uma edição ou um desligamento, segue com o valor velho e grava número errado, sem erro.

| Enquanto isso... | Vigor gravado | Vigor certo |
|---|---|---|
| lote espera a edição de −5 para −2 | 10 | 13 |
| lote espera desligar CONDICOES | 10 | 15 |
| avançar rodada espera desligar CONDICOES | 10 | 15 |

Fica errado até o próximo recálculo da ficha. Com a parte desligada, a tela nem mostra a condição que causou. Aplicar em uma ficha só está certo (trava primeiro).
Correção: travar todas as fichas em ordem de id e só depois ler regras, condição e duração.

**2. Excluir a condição enquanto alguém a aplica: os dois passam.**
Nas duas ordens a exclusão responde OK e a ficha fica com vigor 10 em vez de 15, com uma condição que não aparece na lista e não se retira.
Correção: travar a linha da condição ao aplicar e ao excluir. A moeda já tem teste desse caso (`CarteiraConcorrenciaTest`, "Excluir a moeda espera quem a está lançando").

Pedir um teste de corrida para cada um; hoje não há nenhum nas condições.

## Decisão 1 da entrega: não manter como está

Provado: morta não volta (`atualizarStatus` recusa), retirar dá 422, descansar não tira, excluir dá 409 dizendo "Troque ou remova nesses lugares", o que é impossível. Com personagem de jogador é para sempre; com NPC, só excluindo o NPC. Além disso o estado de combate da morta traz `podeRemover: true`, e o botão daria 422.
Habilidade em ficha morta já tem o mesmo travamento, então não é regressão, mas condição em quem morre será comum.
Recomendo: o Mestre pode **retirar** de morta ou abandonada, sem recalcular (os números dela já ficam congelados); aplicar continua recusado; `podeRemover` falso para o jogador nesses casos. Não impede integrar, mas cabe na mesma rodada.

## Não impede

- **Id da rodada:** `acaoId-fichaId` cabe no formato das ações da sessão. Uma ação de outra ficha com esse id fez a rodada não avançar, em silêncio. Exige conhecer o `acaoId`, então o risco é baixo. Trocar o `-` por `:` resolve: a ação da sessão não aceita `:`.
- **Desligar e religar com bônus de vida:** com +30 de vida e curado, 46/46 → desliga 16/16 → religa 16/46. Os totais voltam, a vida atual extra não. Contraria "religar devolve tudo como estava"; dono decide se aceita.
- **Dano com penalidade (regra do BE-17A, não deste pacote):** 16/16, envenenado 11/11, 1 de dano 10/11, veneno sai 10/16. Um ponto de dano custou 6. Desfazer o dano devolve 16. Com condições isso passa a ser frequente; vale o dono confirmar.

## Conferido e certo

- Provado no PostgreSQL: retirar, desligar e religar com penalidade; editar durante aplicar ou retirar em uma ficha; duplicar ficha (a cópia nasce sem a condição, 16/16).
- 90 pedidos misturados em 8 linhas (lote em ordens opostas, rodada, dano, descanso, edição): nenhum erro nem impasse, e tudo voltou a 15 e 16/16.
- Banco existente: as 3 tabelas são criadas, a parte vem ligada, o padrão cria 8 e depois 0.
- Ativas do jogo: 6 consultas com 1, 4 ou 10 fichas. Lote de 10: 425 consultas, 120 ms (recálculo por ficha).
- Pela leitura do código e dos testes da entrega, sem teste meu: permissões do jogador, NPC escondido (404, e aviso ao vivo sem texto), ficha e condição de outro jogo, repetição do mesmo toque, vencer por rodadas, descanso, exportar/importar e duplicar jogo com alvo ausente.

Não rodei de novo a bateria da entrega. Worktree intacta; container derrubado.
Teste: /private/tmp/claude-501/s/920847280789/scratchpad/novo/src/test/java/br/com/hydroom/rpg/fichacontrolador/service/CorujaPgTest.java

## Decisões do Orquestrador (25/12, 05:47)
- Entram: 1 e 2 (com teste de corrida cada); retirar condição de ficha morta ou abandonada só pelo Mestre, sem recalcular, com `podeRemover` coerente; separador `:` no id da rodada.
- Desligar e religar com bônus de vida: fica. É a regra de todo bônus temporário que acaba (BE-17A): o atual é cortado e não volta sozinho.
- **Pergunta ao dono:** quem leva dano enquanto está com a vida máxima reduzida recupera a parte cortada quando a condição passa? Hoje não: 16/16, envenenado 11/11, 1 de dano 10/11, o veneno sai e fica 10/16.
