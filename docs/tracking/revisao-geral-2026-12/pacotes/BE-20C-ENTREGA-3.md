# Estanho · BE-20C, reconferência

Hash: **d2f81bb5** em fix/be-desvantagens, sobre f8b1014b. Sem push, sem merge novo.

```
791807d1 fix(desvantagem): o jogador não escolhe a que a raça ou a classe já dão
4dbba569 fix(desvantagem): escolhida que vira da raça ou da classe volta ao nível 1
d2f81bb5 fix(desvantagem): a lista avisa quando subir deixaria o saldo negativo

 .../service/FichaVantagemService.java              | 36 +++++++++++++------
 .../service/VantagemAutoConcessaoService.java      | 30 ++++++++++------
 .../service/FichaDesvantagemIntegrationTest.java   | 41 ++++++++++++++++++++++
 3 files changed, 86 insertions(+), 21 deletions(-)
```

- Vermelho antes: 23 testes em FichaDesvantagem, 3 falhas (uma por item).
- Depois, uma execução na fila: FichaDesvantagem 23, VantagemAutoConcessao 8, FichaVantagemService 39; 0 falhas. Nada além dessas três; PostgreSQL não repetido (sem mudança de esquema).

## Para a tela
- 422 "Sua raça ou classe já dá esta desvantagem" (jogador); a lista mostra podeComprar=false com o mesmo motivo. O Mestre continua podendo dar.
- Na lista, quando subir deixaria o saldo negativo: podeComprar=false, motivo "Subir esta desvantagem deixaria o saldo de pontos negativo. Peça ao Mestre."
- A escolhida que vira da raça ou da classe volta ao nível 1.
