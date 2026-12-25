# QA - Vigia · leva completa (P7) · telas 980434a (:4211), servidor :8091, ficha_p3 · 390 px, amostra 1440 e três temas

## BLOQUEIA
**Item 1: no Safari/iPhone o número ainda se junta em campo que o diálogo já abre em foco.**
Ficha > Histórico de XP > "Corrigir" > tocar no campo > digitar.
Esperado: o digitado substitui. Visto (WebKit, toque emulado de iPhone 13): −50 + digitar -50 = **-5050**; no portal, −100 + digitar 50 = **-10050**. No Chromium dá certo (o builder só provou nele).
Causa medida: `shared/selecionar-numero.ts` chama `select()` no clique com o campo já todo selecionado; o WebKit desfaz a seleção depois do clique (0-4 → 4-4). Sugestão não testada: selecionar de novo depois do clique.
Só fui até a prévia; nada gravado. Sem iPhone físico. Prints: 01-corrigir-iphone-webkit.png, 01-corrigir-toque-digitar.png.

## AJUSTE
1. Item 6/12: a 390, "Editar Vantagem" com efeito "Fórmula Customizada" passa da largura (465 num espaço de 388): campos e botões do efeito cortados, a janela desliza de lado. 12-efeito-formula-390.png
2. Item 2: deitado (844x390), se a condição zera a vida, a frase de aviso empurra − e + para baixo da barra (metade coberta). Sem a frase ficam à vista. 02-deitado-condicoes.png
3. Item 3/12: no Histórico de XP os negativos usam hífen ("-150 XP"); na folha e nas condições é "−".
4. Item 10: raridade com mínimo maior que máximo avisa "bonusAtributoMin não pode ser maior que bonusAtributoMax" (nome interno). É texto do servidor.

## Por item
| # | Resultado | Conferido (gravado) |
|---|---|---|
| 1 Números | **FALHOU** no caso acima | Dar XP abre vazio, "Repetir 3.000"; digitar 100 gravou 100. Condição −50, ajuste −100→−50 gravados −50; efeito de item −100→−50 no campo (não salvei); dano, XP, sessão, carteira, valor do item substituem |
| 2 Deitado | PASSOU com ajuste 2 | Vida antes das Condições; − e + em y 233–279 com Caído + Atordoado |
| 3 PDF | PASSOU | Duas fichas, 2 páginas, sem corte e sem menu; título = nome e volta; prospecção sai. PDF do Chromium, não do Safari. 03-ficha-1.pdf, 10-ficha-prospeccao.pdf |
| 4 Painel | PASSOU | Dano, cura, gastar e devolver essência: um envio por toque duplo; jogador viu 1/2 → 0/2 ao vivo |
| 5 Custo | PASSOU | Total: mostrado 2 = cobrado 2; subir grátis. Por nível: 2 = 2 e 3 = 3 (7→5→3→0). Modo voltou a total |
| 6 Fórmula | PASSOU (ajuste 1) | `nivel_vantagem * 2`: FOR 9 no nível 4 (1 + 8), origem certa; Esquiva por `nivel_vantagem + nivel` = 5; três fórmulas erradas recusadas com motivo |
| 7 Dificuldades | PASSOU | Jogo novo 10; criar, editar (FOR 25), excluir; NPC mudado gravou FOR 30; jogo antigo vazio e o link leva à tela |
| 8 Atributos | PASSOU | Pergunta antes; Bran 3→4; criação (Vida 4) e subida de nível (5→7) iguais ao gravado; voltar devolveu os números exatos; excluir o escolhido: 409 com o motivo na tela |
| 9 Duplicar | PASSOU | Um POST no toque duplo; cópia abre, no seletor e na lista; regras, condições, moedas, 10 dificuldades; 0 fichas e NPCs |
| 10 FE-80 | PASSOU (ajuste 4) | Resposta inválida: "Não deu para ler a resposta"; um POST em tipos, raridades, itens; "Confira os campos marcados"; um aviso na ordem recusada; "6 fichas foram recalculadas"; alvos de aptidão/essência somem; categorias sem rótulo repetido; botões do guia 44 px; folha |
| 11 Fumaça | PASSOU | jogador2: pediu, aprovado, criou "Fumaca P7", dano 2, cura 1, habilidade, Saque Rápido por 3, gastou 5 Prata, Adaga, mural |
| 12 Olhar | ajustes 1 e 3 | Escama, Runa, Animus a 390 claro; Runa e Animus escuro; Escama claro 1440 (m-*.png). Sem rolagem lateral na página |

## Como foi feito
Portal "QA Vigia"/"Vigia Mestre"/"Vigia Admin" e Playwright próprio (WebKit e Chromium) para toque de iPhone e várias sessões. Falhas de resposta (itens 10.1 e 10.4) simuladas interceptando no navegador. Nenhuma suíte ou build.

## Banco (ficha_p3)
Restaurado: atributos e modo de custo do VIGIA P3, essência do P7, XP da Ayla (0, com 2 lançamentos no histórico), condições do Bran, Envenenado −5, item Anel da Força (nível mínimo 5), efeitos e vantagens de teste, segundo jogador de volta a BANIDO (estava assim; reativei para o item 11).
Ficou: jogos "VIGIA P7", "VIGIA P3 (cópia)", "VIGIA P7 (cópia)"; ficha "Fumaca P7" (nível 2) e o jogador2 participante do P3; NPCs no P7; "P7 Duplo" (tipo, raridade, item) no P7; dificuldade Chefe (Físico) excluída no P7; 1 dado d3 de prospecção na Ayla; VIGIA P3 B sem mudança.


---

# QA - Vigia · item 1 (Números) repetido · telas 5953b25 (:4211), :8091, ficha_p3

**PASSOU.** A falha do Safari não se repete (Corrigir XP com o campo já focado: WebKit troca; portal −13 → 7, gravado 7).

| Campo | WebKit iPhone 13 (toque) | Chromium (toque) | Portal (clique) | Gravado e desfeito |
|---|---|---|---|---|
| Corrigir XP | ok | ok | ok | 7 → XP 0 |
| Dar XP | ok | ok | ok | 13 → 0 |
| Carteira (Ganhar) | ok, também após − e + | ok | ok | +14 (223→237→223) |
| Dinheiro no painel do Mestre | ok | ok | ok | +14 nas 4 fichas, devolvido |
| Ajuste | ok | ok | ok | Força +2, retirado |
| Custo de vantagem: "Exemplo" da fórmula | ok | ok | não medido* | não se grava |
| Vantagem: Nível máximo | ok | ok | ok | 12 → 10 |
| Quantidade de item (e Repor) | ok | ok | ok | 3 e +4 = 7; item removido |
| Atributos na criação, com − e + | ok | ok | ok | Força 3 (rascunho) |

Em cada campo (Playwright): já focado troca; sem foco troca; 1º toque seleciona tudo; 2º só põe o cursor e o dígito é inserido; colar substitui; Tab sai; voltar com Shift+Tab e digitar troca. No Exemplo e nos atributos a bateria foi menor (sem a volta por Shift+Tab).

**Dois pontos que são do navegador, não do app** (conferidos com campo de controle sem o código):
- WebKit: o 2º toque põe o cursor no começo ou no fim, não no meio. No Chromium vai ao meio.
- Chromium, só no Exemplo (type=number): o 2º toque mantém a seleção.
\* No portal, campo type=number junta o que a ferramenta digita ("1" + "12" = "112"), inclusive numa página de controle que seleciona tudo. No WebKit com toque esse campo troca.

**Limites:** sem iPhone físico. No portal só testei a troca ao digitar (o Tab dele não move o foco); gravação pelo portal só no Corrigir XP, desfeito pela API. Não há campo de preço na compra de vantagem, por isso "custo" foi medido no formulário da vantagem.

**Sobrou no banco:** rascunho "QA Safari webkit" (ficha 12) em VIGIA P7 (cópia); lançamentos no histórico de XP da Ayla (saldo 0) e no extrato das carteiras (saldos de antes).

**Sugestão, fora do item:** com a Ayla no nível 1 e 7 pontos sobrando, "Distribuir pontos" abre com o título "Ayla P3 chegou ao nível 1".


---

LIBERADO

# QA - Vigia · conferência final · telas em :4211, servidor :8091, ficha_p3

WebKit 26.6 do Playwright (revisão 2359) com iPhone 13, e Chromium 153 com toque. Sem iPhone físico. Sem suíte, build ou correção.

## 1. Listas (FE-85): passou nos dois
Aberta após 3 s, o voltar fecha só ela (janela e endereço ficam), rolar a janela fecha, a escolha fica no campo.
- Testadas nos dois: seletor do topo, menu Ações, Editar Vantagem (tipo de efeito, campo alvo), balão de ajuda, item (raridade), Novo NPC (raça, dificuldade), dano no painel e na ficha (onde acertou), condição, criação (raça, classe).
- Só WebKit: item (tipo), criação (presença).
- Gravado no WebKit e desfeito: efeito +7 em Força, item Comum / Espada Curta, NPC com raça e dificuldade, condição Envenenado, dano 1 no Braço Direito do Bran e cura, criação completa.
- Dano: a janela não tem o que rolar, então "rolar fecha" não se aplica ali.
- Condição é uma gaveta de botões, sem lista; abre, fica, e o voltar fecha só ela.
- Fora de janela (criação, menu Ações), rolar a página não fecha: a lista acompanha o campo. Não bloqueia; não comparei com a versão anterior.

## 2. FE-84: passou (WebKit)
- Efeito por fórmula a 390, fórmula de 191 caracteres: janela 388/388, página 390, nada fora.
- Deitado 844x390, Bran com vida 0: − e + terminam em 279, a barra começa em 286; "Sem vida" presente.
- Histórico de XP: "−200 XP" com sinal de menos; nenhum hífen antes de número; sem rolagem lateral.

## 3. Fumaça: passou
Entrar (Mestre e Jogador), criar e abrir ficha, dano 2 para 1, cura 1 para 2, comprar Treinamento em Percepção Mágica (pontos 7 para 5, Percepção 2).

## Banco
- Desfeito: efeito, item (Raro / Anel), NPC de teste (excluído), vida do Bran (1/3).
- **Ficou:** ficha "QA final Vigia" (id 14, VIGIA P3), marcada como abandonada porque ficha de jogador não se apaga; leva a vantagem comprada e +200 / −200 XP no histórico. Condição e dano do NPC saíram com ele.
