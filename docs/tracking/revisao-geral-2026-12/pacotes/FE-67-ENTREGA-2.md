# Linguete · FE-67, texto preservado vazando

**Commit `fbc0a9c`** em fix/fe-texto-preservado (sobre 0bb9dcd), sem push.

Entrou o que o fim do parecer manda (item 1 e sugestões 1, 3, 4) e o pageshow com persisted:
- texto apagado em pagehide e em pageshow persisted, com o desenho refeito na hora;
- conta bloqueada também avisa "Copie o texto antes…";
- "Atualizando…" não aparece junto de "Não salvou.";
- limpar() zera a aparência.

```
ficha-sessao-tab.component.spec.ts  | 17
ficha-sessao-tab.component.ts       |  4
ficha-detail.component.spec.ts      |  1
ficha-detail.component.ts           |  1
login.component.html                | 10
login.component.spec.ts             | 47
login.component.ts                  | 20
7 files changed, 92 insertions(+), 8 deletions(-)
```

## Checks
- Vermelho antes: 6 testes. Depois: 3 specs, 95/95, pela fila.
- tsc app: 0. Build: 0 (só o aviso antigo do quill-delta).
- tsc spec: já falhava (30 erros); o spec de login soma 3 (node:fs, node:path, __dirname), do mesmo tipo de outros specs.

## Navegador, 390, Chromium, página congelada confirmada nas quatro rodadas
| Código | Caso | Texto na entrada | Aviso de copiar | Depois de outra conta entrar e voltar |
|---|---|---|---|---|
| 0bb9dcd | sessão vencida | sim | sim | **vaza** |
| 0bb9dcd | conta bloqueada | sim | não | **vaza** |
| fbc0a9c | sessão vencida | sim | sim | não aparece |
| fbc0a9c | conta bloqueada | sim | sim | não aparece |

Prints e roteiro em entregas/linguete-provas/. Ambiente próprio (5763, 8691, 8699, 4691, 9691) derrubado.
Sessão vencida = cookies apagados; bloqueio feito pelo Admin. Safari não testado.

## Jev
Gate: **COMPLETE conf=0,61** scope_creep=0,19 security=0,17. **Abaixo do 0,90 da pipeline**; revisei o diff e não achei excesso.
Uma primeira rodada deu RETRY 0,73 / scope_creep 0,77 / security 0,88: o resumo não dizia que as sugestões 1, 3 e 4 tinham sido pedidas. Refiz com o pedido completo. Vale a revisão 3a antes de publicar.
