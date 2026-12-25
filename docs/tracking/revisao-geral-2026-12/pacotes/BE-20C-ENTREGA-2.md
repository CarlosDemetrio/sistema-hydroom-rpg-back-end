# Estanho · BE-20C, os quatro ajustes da revisão

Hash: **f8b1014b** (merge da fix/revisao-geral, parecer incluído, em fix/be-desvantagens). Sem push.

```
19491b44 fix(desvantagem): retirada pelo jogador não livra da desvantagem da raça ou da classe
ae457f8e fix(desvantagem): escolhida que a raça ou a classe também dá deixa de devolver pontos
4e9ec805 fix(desvantagem): subir exige que a escolha siga permitida e não deixa o saldo negativo
1ca9f6ef fix(desvantagem): a importação grava desvantagem sempre sem custo

 .../service/ConfigExportImportService.java         |   3 +-
 .../service/FichaVantagemService.java              |  28 +++-
 .../service/VantagemAutoConcessaoService.java      |  19 +++
 .../service/FichaDesvantagemIntegrationTest.java   | 155 +++++++++++++++++++++
 4 files changed, 199 insertions(+), 6 deletions(-)
```

## Verificação
- Sondas viradas em testes e vistas vermelhas: 21 testes, 6 falhas (ajustes 1 (duas), 2, 3 (duas) e 4).
- Depois, na árvore mesclada: 216 testes em 11 classes (inclui ExcessoDePeso, teto sem penalidade, auto-concessão e DoisMexendoJuntos), 0 falhas. Suíte geral não rodada.
- jev-decide gate: COMPLETE 0,92, scope_creep 0,38, security 0,13.
- PostgreSQL: não repeti; não há mudança de esquema nem de CHECK.
- Das sondas levei as que falhavam; sorteio, raça dá e tira, vida e essência, e os arquivos Http e Pg não trouxe.

## Como ficou
1. Jogador retira: a linha é apagada e a raça e a classe atuais concedem de novo. Retirada do Mestre continua marcada e não volta.
2. Troca de raça ou classe: a desvantagem escolhida que o perfil novo também dá vira SISTEMA com devolução 0; sai se o perfil seguinte não a der.
3. Subir, jogador: 422 "Só o Mestre pode dar esta desvantagem" se deixou de ser permitida (a lista também mostra podeComprar=false com esse motivo); 422 "Subir esta desvantagem deixaria o saldo de pontos negativo. Peça ao Mestre." **(mensagem nova, para a tela)**.
4. Importação grava custo "0" em DESVANTAGEM.

Leitura minha no 3: só recuso quando o nível novo devolve menos que o atual. Se o saldo já está negativo e subir melhora, passa.

## Visto e não mexido
- No caso do saldo do ajuste 3, a lista de disponíveis ainda mostra podeComprar=true.
- Se o Mestre retira a desvantagem da raça e o jogador (em rascunho) a escolhe de novo, ela volta como escolhida e devolve pontos, até a próxima troca de raça ou classe.
