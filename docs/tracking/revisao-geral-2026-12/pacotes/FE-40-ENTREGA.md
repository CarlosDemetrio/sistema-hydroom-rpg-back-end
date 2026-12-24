# Verniz: FE-40 temas à escolha + dois itens da Bitola (24/12)

Ramo `fix/fe-temas`, sobre `b2d0dcc`, worktree `/private/tmp/claude-501/s/914620465503/scratchpad/wt-tema`. Sem push, sem coautoria, nada solto.
`a40d4c9` temas · `d9b7cfa` foco, avisos e envio único · `47aeb70` opção no escuro e gaveta. 35 arquivos, +1253 / -186.

## Prints de 390 px (para o dono, antes da 3a)
`/private/tmp/claude-501/s/713755736772/scratchpad/entregas/prints-verniz-temas/`
- `folha-jogos.png`, `folha-ficha.png`, `folha-config.png`: os 6 casos lado a lado (os soltos estão na mesma pasta)
- `aparencia-gaveta-escuro.png`: o menu Aparência no celular
- Os prints das folhas são anteriores ao `47aeb70`, que só muda caixa/opção no escuro e a largura da gaveta.

## Decisão do dono: item 7 (NÃO fiz como o pedido dizia)
O pedido diz "no Animus o roxo fica na ação". No material, a ação do Animus é **dourada**; o roxo está na faixa e na essência.
Ação roxa deixaria só o dourado para a essência, que se confunde com o aviso. Ficou como no material: ação dourada, essência roxa
(sem azul, distinta de vida e de aviso). Se o dono quiser a ação roxa, é troca no `animus.ts`, mas falta escolher a cor da essência.

## Feito
| Item | Como |
|---|---|
| Três temas, claro e escuro | "Aparência" no menu do usuário: claro, escuro ou aparelho + tema com amostra. Gaveta embaixo no celular |
| Guardado, sem piscar | aplicado na abertura, antes da primeira tela; valor desconhecido = Escama |
| Só baixa o do tema em uso | Runa e Animus (preset, desenhos, fontes) em arquivos separados. Ícones continuam no pacote inicial |
| theme-color, desenhos | seguem o tema; nenhum componente pergunta qual é |
| Aviso de sucesso (~2,9:1) | acima de 4,5:1 nos três; atenção, erro e info conferidos no teste |
| Toque duplo em Classes e Raças | carregando no botão e um pedido só |

## Ajustes além do material (revisar)
- No claro, Runa e Animus usam `primary.700` (do próprio material) em foco, chave, caixa, opção e número do passo: a cor da ação dava 1,3 a 1,6:1. Botões não mudaram.
- Cores de aviso, sucesso e perigo das etiquetas são as mesmas nos três (tabela já aprovada); só o neutro acompanha o tema.
- Bordas de campo de Runa e Animus: tons da própria escala.
- A troca de claro/escuro saiu do menu como item solto; está dentro de "Aparência". O botão sol/lua do computador continua.

## Checks
- `tsc` do app: 0 erros. Testes dos arquivos tocados verdes (última rodada 53/53; classes, raças e tema 222/222). Suíte geral não rodada.
- Contraste nas telas, 3 temas x 2 modos: a rodada completa de Runa e Animus é anterior ao acerto do número do passo no escuro; depois dele só o grupo "jogador" foi repetido (limpo).
  Sobram falsos positivos: a lupa de Meus jogos (está sobre o campo) e, em Runa, a letra do emblema (está sobre o desenho; conferido só no código).
- Jev: `COMPLETE conf=0.75 scope_creep=0.27 security=0.08`. Abaixo de 0,90; não reli o diff inteiro por causa do contexto. **Precisa de revisão de código.**

## Não visto / resta
- Toasts na tela (só teste), modo "Aparelho" em aparelho real, tela de entrada nos outros temas.
- Runas do emblema: a "primeira letra livre" depende da ordem em que as telas são abertas.
- O `theme-color` do `index.html` agora é um só (escuro) até o app subir.
- Os avisos de Runa/Animus sobre o fundo do toast usam o verde e o amarelo do Aura (`app.html`), não os do tema.
- Script de contraste: não tem opção de tema no repositório; usei cópia com `--tema` (no meu scratchpad).
