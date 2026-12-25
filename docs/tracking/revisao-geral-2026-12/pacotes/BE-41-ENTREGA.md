# BE-41 · sorte de aptidão com limite — PRONTO

Commit `083db756`, branch `fix/be-sorte-limite` (de fix/revisao-geral), sem push. 0bf74a3a intocado.

PUT /fichas/{id}/aptidoes com sorte fora de −999..999: **400**, "A sorte vai de −999 a 999", no formato das validações de campo. Nada é gravado.
Ficha com valor antigo fora da faixa abre, salva a base e aceita a correção. Quem reenviar o valor antigo no campo sorte é recusado (a tela só manda sorte na gaveta de sorte).

Vermelho antes: 200 em vez de 400. Verde: SorteDeAptidaoLimiteIntegrationTest 2 e Bloco3IntegrationTest 7, 0 falhas. Jev: COMPLETE conf=0.89 scope_creep=0.28 security=0.08.

## Outros números da ficha (só listados, nada mudado)
| Campo | Limite hoje |
| --- | --- |
| Ajuste do Mestre | tem: −999 a 999, sem zero |
| Atributo `outros`, aptidão `classe` | não se aplica: calculados, o valor recebido é ignorado |
| Atributo `base` | mínimo 0; teto do nível em personagem de jogador; NPC sem teto |
| Atributo `nivel` | mínimo 0, **sem máximo** |
| Aptidão `base` | mínimo 0; saldo de pontos em personagem de jogador; NPC sem teto |
| XP e renascimentos (edição da ficha) | **sem mínimo nem máximo**, no pedido e no service (só o Mestre muda) |
| Vida e essência atuais | mínimo 0; o service corta no total |
| Dano por membro | mínimo 0, **sem máximo** |
| XP concedido | mínimo 1, **sem máximo** |
