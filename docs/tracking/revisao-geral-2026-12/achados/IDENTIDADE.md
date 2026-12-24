# Identidade visual do Klayrah: três direções (FE-23, etapa 1)

## Recomendação
1. **Cereja.** É a que melhor responde ao "zero hierarquia": na sessão, a vida é um bloco de cor e nada mais na tela disputa com ela.
2. Dano (cereja escuro) e salvar (latão claro) se separam pela claridade, não só pelo tom, então continuam distintos para daltônicos; o dourado que o tema escuro já tinha fica.
3. Se o que mais pesar for personalidade em todas as telas, e não só na sessão, escolha **Feltro**; **Marcador** é a mais sóbria.

## Ver
| Direção | Celular (claro em cima, escuro embaixo) | Lista do Mestre a 1440 px |
|---|---|---|
| Feltro | `png/1-feltro.png` | `png/1-feltro-1440.png` |
| Marcador | `png/2-marcador.png` | `png/2-marcador-1440.png` |
| Cereja | `png/3-cereja.png` | `png/3-cereja-1440.png` |

Páginas em `telas/` (abrir no navegador, sem servidor). O HTML é o mesmo nas três; mudam só `css/<direção>.css` e `css/<direção>.cores.css`. `sessaoLonga` é o teste com nome comprido e vida 128/180.

## Regras que valem nas três
- O vermelho fala de perda: vida, dano, membro perdido, excluir. Nunca de "salvar". Verde só em sucesso ou ganho. Aviso sempre com ícone e texto.
- Uma ação principal por tela. Nível, papel, sigla e aba ativa deixam de ser etiqueta colorida.
- Dano e cura levam sempre − e + e o nome escrito.
- O que domina: na sessão, a vida atual; na criação, os pontos que sobram; na lista, os nomes e "Novo atributo".
- Espaços: 12 px na lateral da tela e dentro do cartão, 10 px entre cartões, 8 px entre botões; linhas de 64 a 70 px; toque de pelo menos 44 px no celular.

## 1. Feltro
A bandeja de dados. O verde emoldura a tela em cima e embaixo, o botão principal é marfim como um dado, e a vida é contada ficha por ficha. Só dano e cura são redondos.
- Fonte: Alegreya Sans 500 e 800 (34 kB). Vida 76 px, saldo 64, essência 44, título 26, nome 19, texto 17, apoio 14 a 16.
- Cantos: cartão 16, botão 12.
- Cuidado: com vermelho sobre verde, o botão de dano se destaca pouco do fundo para parte dos daltônicos. Forma, sinal e texto seguram.

| Papel | Claro | Escuro |
|---|---|---|
| Fundo da tela (`fundo`) | #DCE6DF | #10201A |
| Cartão, menu, tabela (`cartao`) | #F9FCF9 | #193027 |
| Botão secundário, item ativo do menu (`apoio`) | #E1EBE4 | #274539 |
| Linha divisória (`linha`) | #BFD0C5 | #335546 |
| Texto, passo atual, barra de pontos (`texto`) | #13241C | #F3F4EA |
| Texto de apoio (`apagado`) | #476053 | #ABC2B5 |
| Ação principal (fora da barra) (`acao`) | #1B4D3A | #F6EED9 |
| Texto da ação principal (`sobreAcao`) | #FBF6E8 | #13241C |
| Topo e barra fixa (`barra`) | #1B4D3A | #0B1813 |
| Texto na barra (`textoBarra`) | #FBF6E8 | #F3F4EA |
| Texto de apoio na barra (`apagadoBarra`) | #C2D6CA | #ABC2B5 |
| Ação principal na barra (`acaoBarra`) | #F6EED9 | #F6EED9 |
| Texto da ação na barra (`sobreAcaoBarra`) | #13241C | #13241C |
| Vida (`vida`) | #BE3527 | #F47C6C |
| Essência (`essencia`) | #1D6F88 | #86CCE0 |
| Trilho das barras (`trilho`) | #CBD9CF | #2C4B3E |
| Dano, excluir, etiqueta Perdido (`dano`) | #B93122 | #C63A2A |
| Texto sobre dano (`sobreDano`) | #FFFFFF | #FFFFFF |
| Texto de perda ou erro (`perda`) | #A82A1C | #FF9F91 |
| Sucesso e ganho (`sucesso`) | #1D6B3C | #93DDA6 |
| Aviso (texto) (`aviso`) | #855000 | #F4BE55 |
| Aviso (fundo) (`fundoAviso`) | #F9E7BF | #40381C |

| Texto sobre fundo (mínimo 4,5) | Claro | Escuro |
|---|---|---|
| `texto` sobre `cartao` | 15,7 | 12,7 |
| `texto` sobre `fundo` | 12,7 | 15,2 |
| `texto` sobre `apoio` | 13,3 | 9,5 |
| `apagado` sobre `cartao` | 6,6 | 7,4 |
| `apagado` sobre `fundo` | 5,4 | 8,9 |
| `apagado` sobre `trilho` | 4,7 | 5,1 |
| `sobreAcao` sobre `acao` | 9,0 | 14,0 |
| `textoBarra` sobre `barra` | 9,0 | 16,4 |
| `apagadoBarra` sobre `barra` | 6,3 | 9,6 |
| `sobreAcaoBarra` sobre `acaoBarra` | 14,0 | 14,0 |
| `sobreDano` sobre `dano` | 6,0 | 5,2 |
| `perda` sobre `cartao` | 6,7 | 7,1 |
| `sucesso` sobre `cartao` | 6,3 | 8,8 |
| `aviso` sobre `fundoAviso` | 5,5 | 6,9 |
| **Diferença de claridade** | | |
| dano x ação principal na barra | 5,1 | 4,5 |
| botão de dano x barra | 1,6 | 3,5 |
| essência x trilho | 3,9 | 5,4 |
| vida x trilho | 3,9 | 3,6 |

## 2. Marcador
O tapete quadriculado e a caneta. Tudo é preto e branco; cor só entra para vida, essência, ganho ou problema. O número da vida é enorme e dano e cura têm um corte diagonal que nenhum outro botão tem.
- Fontes: Sofia Sans 400 e 700, Sofia Sans Condensed 800 nos números (47 kB). Vida 132 px (92 com três dígitos), saldo 84, essência 50, título 23, nome 17, texto 16, apoio 14.
- Cantos: 6 em tudo.
- Cuidado: é a mais fria das três.

| Papel | Claro | Escuro |
|---|---|---|
| Fundo da tela (`fundo`) | #E4E6E3 | #151718 |
| Cartão, menu, tabela (`cartao`) | #FFFFFF | #212426 |
| Botão secundário, item ativo do menu (`apoio`) | #ECEEEB | #33383A |
| Linha divisória (`linha`) | #C9CCC8 | #3E4446 |
| Texto, passo atual, barra de pontos (`texto`) | #16181A | #F5F6F4 |
| Texto de apoio (`apagado`) | #565B5D | #B2B8BA |
| Ação principal (fora da barra) (`acao`) | #16181A | #F5F6F4 |
| Texto da ação principal (`sobreAcao`) | #FFFFFF | #16181A |
| Topo e barra fixa (`barra`) | #FFFFFF | #212426 |
| Texto na barra (`textoBarra`) | #16181A | #F5F6F4 |
| Texto de apoio na barra (`apagadoBarra`) | #565B5D | #B2B8BA |
| Ação principal na barra (`acaoBarra`) | #16181A | #F5F6F4 |
| Texto da ação na barra (`sobreAcaoBarra`) | #FFFFFF | #16181A |
| Vida (`vida`) | #D22A20 | #FF6A5B |
| Essência (`essencia`) | #00747D | #4CCAD0 |
| Trilho das barras (`trilho`) | #DCDFDB | #363B3D |
| Dano, excluir, etiqueta Perdido (`dano`) | #CB2219 | #D12C22 |
| Texto sobre dano (`sobreDano`) | #FFFFFF | #FFFFFF |
| Texto de perda ou erro (`perda`) | #B81D15 | #FF9388 |
| Sucesso e ganho (`sucesso`) | #0B6E3A | #7BD99B |
| Aviso (texto) (`aviso`) | #8F4A00 | #FFB35C |
| Aviso (fundo) (`fundoAviso`) | #FFE6C7 | #43301A |

| Texto sobre fundo (mínimo 4,5) | Claro | Escuro |
|---|---|---|
| `texto` sobre `cartao` | 17,8 | 14,4 |
| `texto` sobre `fundo` | 14,2 | 16,6 |
| `texto` sobre `apoio` | 15,3 | 11,0 |
| `apagado` sobre `cartao` | 6,9 | 7,8 |
| `apagado` sobre `fundo` | 5,5 | 9,0 |
| `apagado` sobre `trilho` | 5,1 | 5,7 |
| `sobreAcao` sobre `acao` | 17,8 | 16,4 |
| `textoBarra` sobre `barra` | 17,8 | 14,4 |
| `apagadoBarra` sobre `barra` | 6,9 | 7,8 |
| `sobreAcaoBarra` sobre `acaoBarra` | 17,8 | 16,4 |
| `sobreDano` sobre `dano` | 5,6 | 5,1 |
| `perda` sobre `cartao` | 6,5 | 7,3 |
| `sucesso` sobre `cartao` | 6,4 | 9,1 |
| `aviso` sobre `fundoAviso` | 5,5 | 7,1 |
| **Diferença de claridade** | | |
| dano x ação principal na barra | 3,2 | 4,7 |
| botão de dano x barra | 5,6 | 3,0 |
| essência x trilho | 4,1 | 5,8 |
| vida x trilho | 3,8 | 4,0 |

## 3. Cereja
A caixa do jogo. A vida é um bloco cereja de ponta a ponta, a ação é latão e o resto fica neutro.
- Fontes: Archivo 400 e 600, Archivo larga 800 nos números (43 kB). Vida 84 px (66 com três dígitos), saldo 54, essência 40, título 21, nome 16, texto 15,5, apoio 13,5 a 14.
- Cantos: cartão 10, botão 8, bloco de vida 0.
- Botões dentro do bloco de vida: preto a 26% sobre a cereja, texto branco.
- Cuidado: fora da sessão a cereja quase não aparece; na lista e na criação a identidade fica por conta do latão e da letra. No escuro, o botão de dano se destaca pouco do fundo da barra (2,3); o texto dentro dele passa com folga.

| Papel | Claro | Escuro |
|---|---|---|
| Fundo da tela (`fundo`) | #EBE8E8 | #181314 |
| Cartão, menu, tabela (`cartao`) | #FFFFFF | #251D1F |
| Botão secundário, item ativo do menu (`apoio`) | #F0ECEC | #3A2F31 |
| Linha divisória (`linha`) | #D6CFCF | #483B3E |
| Texto, passo atual, barra de pontos (`texto`) | #221719 | #F8F2F2 |
| Texto de apoio (`apagado`) | #665659 | #C4B4B7 |
| Ação principal (fora da barra) (`acao`) | #F2B52C | #F2B52C |
| Texto da ação principal (`sobreAcao`) | #221508 | #221508 |
| Topo e barra fixa (`barra`) | #FFFFFF | #251D1F |
| Texto na barra (`textoBarra`) | #221719 | #F8F2F2 |
| Texto de apoio na barra (`apagadoBarra`) | #665659 | #C4B4B7 |
| Ação principal na barra (`acaoBarra`) | #F2B52C | #F2B52C |
| Texto da ação na barra (`sobreAcaoBarra`) | #221508 | #221508 |
| Vida (`vida`) | #96173A | #83163A |
| Essência (`essencia`) | #1E5F73 | #82C6D8 |
| Trilho das barras (`trilho`) | #DDD5D5 | #483B3E |
| Dano, excluir, etiqueta Perdido (`dano`) | #96173A | #A81D45 |
| Texto sobre dano (`sobreDano`) | #FFFFFF | #FFFFFF |
| Texto de perda ou erro (`perda`) | #A3183C | #FF9DB2 |
| Sucesso e ganho (`sucesso`) | #1F6B45 | #8CD9AC |
| Aviso (texto) (`aviso`) | #7E5000 | #F2B52C |
| Aviso (fundo) (`fundoAviso`) | #FBE8BC | #43331A |

| Texto sobre fundo (mínimo 4,5) | Claro | Escuro |
|---|---|---|
| `texto` sobre `cartao` | 17,4 | 14,9 |
| `texto` sobre `fundo` | 14,3 | 16,6 |
| `texto` sobre `apoio` | 14,9 | 11,6 |
| `apagado` sobre `cartao` | 6,9 | 8,3 |
| `apagado` sobre `fundo` | 5,7 | 9,2 |
| `apagado` sobre `trilho` | 4,8 | 5,4 |
| `sobreAcao` sobre `acao` | 9,7 | 9,7 |
| `textoBarra` sobre `barra` | 17,4 | 14,9 |
| `apagadoBarra` sobre `barra` | 6,9 | 8,3 |
| `sobreAcaoBarra` sobre `acaoBarra` | 9,7 | 9,7 |
| `sobreDano` sobre `dano` | 8,5 | 7,2 |
| `perda` sobre `cartao` | 7,6 | 8,4 |
| `sucesso` sobre `cartao` | 6,5 | 9,9 |
| `aviso` sobre `fundoAviso` | 5,7 | 6,6 |
| **Diferença de claridade** | | |
| dano x ação principal na barra | 4,6 | 3,9 |
| botão de dano x barra | 8,5 | 2,3 |
| essência x trilho | 5,0 | 5,6 |
| branco x bloco de vida | 8,5 | 9,8 |

## Como foi conferido
- Contraste de todo texto visível medido no navegador, nas 18 telas de 390 px e nas 6 de 1440 px: nenhum abaixo de 4,5:1. Botões desabilitados ficam fora da conta.
- Sem rolagem lateral a 390 e a 1440 px. Teste com vida 128/180 a 360 px, no escuro: cabe nas três.
- Daltonismo simulado (deuteranopia e protanopia) nas barras de ação do tema claro.

## Para aplicar (etapa 2)
- Cores, cantos e fontes: `custom-preset.ts` (primary, surface, formField, progressbar, button, tag) e variáveis do `styles.css`. Ainda não testado dentro do app: aqui é HTML estático com nomes de classe do PrimeNG.
- Não é só CSS em quatro pontos: ícones − e + na barra de ações; classe para número de três dígitos; no Feltro, o total de pontos passado para a barra (acima de 30 ela vira contínua); botão de dano como variante própria na barra de ações.
- Fontes: guardar os arquivos no próprio app. Os tamanhos são do recorte latino.

## Não resolvido
- A estrutura é a já desenhada em TELAS e TELAS-2 (cabeçalho de uma linha, cinco abas embaixo, criação em cinco passos). O app de hoje ainda não está todo assim.
- Mudei na lista, e precisa de aceite: o ímpeto aparece (hoje são ordem, nome, sigla e descrição), e no celular a descrição sai e as ações viram um botão "Ações". Os textos "Falta criar" e o subtítulo da lista são propostas.
- Os números das telas são de exemplo, tirados dos desenhos.
- No Marcador, o corte diagonal também corta o contorno de foco do teclado: precisa de foco por dentro.
- Diálogos, gavetas, formulários, avisos e gráficos não foram desenhados. Raridade de item pede cores próprias, que ainda não existem.
