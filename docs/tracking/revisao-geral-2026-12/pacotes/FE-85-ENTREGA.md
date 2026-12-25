# Lista que fecha sozinha no Safari · Sabugueiro · 0959

**É real, no Safari 27 (iPhone com iOS 27). Corrigido.** Commit `68b0a67` em fix/fe-voltar-safari (sobre 5953b25), sem push.
Não vi num iPhone com iOS 27: não há um aqui. A conclusão vem do motor equivalente e das notas da Apple.

## Causa (medida)
O voltar-fecha não é o culpado: o `popstate` é consequência. Ordem registrada no WebKit do Playwright:
1. A lista abre (o voltar-fecha cria a entrada dela).
2. Uns 330 ms depois, o navegador avisa "rolou" na caixa do diálogo, que está no mesmo lugar (1477 antes e depois).
3. O PrimeNG fecha a lista em qualquer rolagem em volta.
4. Só então o voltar-fecha faz `go(-1)` para devolver a entrada, e chega o `popstate`.

Quem gera o aviso é a ancoragem de rolagem. Com `overflow-anchor: none`, os avisos somem e a lista fica aberta, 4 de 4.
As notas do Safari 27 dizem "Enabled scroll anchoring":
https://developer.apple.com/documentation/safari-release-notes/safari-27-release-notes.md

## Onde acontece: lista aberta 1,8 s depois
| Motor | Tem ancoragem | Antes | Depois |
|---|---|---|---|
| WebKit 626 do Playwright, iPhone 13 | sim | 0 de 4 | 4 de 4 |
| WebKit 624, o deste Mac (geração do Safari 26) | não | 4 de 4 | 4 de 4 |
| Safari do simulador, iPhone 16, iOS 18.3 | não | 4 de 4 | 4 de 4 |
| Chromium | sim, sem aviso falso | 3 de 3 | aberta em todas |

- Devagar ou rápido dá igual: falhou com pausas de 1,5 s e de 50 ms. Também sem emular iPhone e com clique por código.
- Menu Ações e depois o diálogo: sem defeito, já antes da correção.

## Correção
`src/app/shared/rolagem-parada.ts`, ligado uma vez em `app.ts`: o PrimeNG só fecha se a posição da caixa mudou.
Vale para lista, menu, balão, calendário e dica, em todas as telas. O voltar-fecha não foi tocado.
Ele altera um método da classe `ConnectedOverlayScrollHandler` do PrimeNG: conferir ao atualizar a biblioteca (o spec acusa).

## Prova depois da correção (WebKit 626 e Chromium)
- Voltar fecha só a lista; diálogo, endereço e texto digitado ficam.
- 6 escolhas seguidas, abrir e fechar 5 vezes, trocar de diálogo 3 vezes: certo, sem entrada sobrando no histórico.
- Rolar de verdade fecha a lista, como antes.
- Ficha (de NPC), Dar ajuste com lista aberta, voltar duplo a 60 e a 300 ms: fecha os dois e continua na ficha.
- Pacote de produção no WebKit 626: 4 de 4.

## Checks
- Vermelho antes: 3 dos 6 testes novos, pelo defeito. Depois, 6 arquivos (com os 2 do voltar-fecha): 201 verdes.
- tsc ok, eslint 0 erros, build ok. Não rodei a suíte inteira.
- jev-decide gate: COMPLETE conf=0,99 scope_creep=0,28. jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum.

## Limites
- No simulador e no WebKit deste Mac os cliques foram por código; o toque do driver virava toque longo.
- Se algo acima mudar de tamanho com a lista aberta e a caixa rolar de fato, a lista ainda fecha.
- Vale o QA conferir num iPhone com iOS 27.

Banco, portas, processos e simulador meus derrubados.
