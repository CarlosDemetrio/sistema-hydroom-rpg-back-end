# Direção Escama: o que construir

Imagens: `../png/direcao-2-escama-atributos.png` e `../png/direcao-2-escama-ficha.png`. Página que gerou as imagens: `../fonte-do-desenho/` (PrimeNG 21.1 real).

## Trocar de direção
Só três coisas mudam: `temas/<direção>.ts` (preset do PrimeNG), `temas/<direção>.css` (`--app-*` e fontes) e as fontes. Os componentes leem apenas `--app-*` e `--p-*`.
O desenho do emblema, da beira da faixa, do traço de título e do medidor fica num arquivo só, `desenhos.ts` (SVG pronto em `desenhos.md`). Ele entra no pacote de ícones e troca junto.

## Fontes (servidas por nós, licença SIL OFL, textos em `fontes/`)
| Uso | Fonte | Peso | KB |
|---|---|---|---|
| Título de tela, de seção e nome do personagem | Almendra | 700 | 11,3 |
| Todo o resto, inclusive números | Source Sans 3 | 400 e 600 | 30,6 |

Total: 42 KB. Números com `font-variant-numeric: tabular-nums` no `body`. Almendra nunca em número, botão, campo ou texto corrido.

## Cores
| Papel | Token | Claro | Escuro |
|---|---|---|---|
| Ação principal | `--p-primary-color` | #B4521E | #F19B64 |
| Texto da ação | `--p-primary-contrast-color` | #FFFFFF | #2A1206 |
| Fundo da página | `--app-fundo` | #E4ECE7 | #0B1914 |
| Cartão | `--p-content-background` | #FFFFFF | #152C23 |
| Linha | `--p-content-border-color` | #CBD8D0 | #315043 |
| Texto | `--p-text-color` | #2B3C34 | #FFFFFF |
| Texto de apoio | `--p-text-muted-color` | #52675D | #93AB9E |
| Faixa do personagem | `--app-faixa` | #114534 | #114534 |
| Texto na faixa | `--app-faixa-texto` | #F1F7F3 | #F1F7F3 |
| Apoio na faixa | `--app-faixa-apoio` | #B9D3C6 | #B9D3C6 |
| Traço das escamas | `--app-traco` | #F19B64 | #F19B64 |
| Barra: já veio | `--app-ja-veio` | #114534 | #698275 |
| Barra: seus pontos | `--app-pontos` | #D4722F | #FFE3CE |
| Perda, valor negativo | `--app-perda` | #B01E3C | #FF9CAB |
| Vida | `--app-vida` | #B01E3C | #FF9CAB |
| Essência | `--app-essencia` | #6B3FA0 | #D0B4F6 |
Vermelho é perda; o cobre é a ação principal e os pontos da pessoa; o verde da faixa é ambiente, nunca botão. Ganho usa o verde do Aura, com seta ou sinal.

## Ícones
`icones.ts` (16 KB antes de comprimir), de game-icons.net, licença CC BY 3.0: **exige crédito**. Pôr em "Sobre", no fim do menu: "Ícones: game-icons.net (Lorc, Delapouite e colaboradores), CC BY 3.0".
- Hoje atributo, raça e classe não têm campo de ícone. A tela procura pela sigla ou pelo nome em `icones.ts`; não achou, mostra a **primeira letra** em Almendra dentro da mesma escama. Funciona com qualquer jogo, sem cadastro novo.
- Personagem com foto na galeria: a foto entra no lugar do dragão, recortada na escama.
- Sugestão, fora deste pacote: campo de ícone escolhido pelo Mestre.

## Peças nossas (não são CSS sobre o PrimeNG)
| Peça | Medida |
|---|---|
| Faixa do personagem | fundo `--app-faixa`; padding 12/16 px no celular, 12/24 no computador |
| Emblema do personagem | 64 px no celular, 80 no computador; fundo `--app-traco`, desenho `--app-faixa` |
| Emblema do atributo | 40 px no celular, 44 no computador; fundo `--app-emblema`, desenho `--app-faixa-texto` |
| Beira de escamas | 18 px de altura, módulo de 26 px, traço 1,5 px `--app-traco` |
| Traço de título de seção | 14 px de altura, `--app-ornamento` |
| Medidor de vida e essência | 10 escamas; cheia `--app-vida` ou `--app-essencia`, vazia `--p-content-border-color`; número sempre escrito |

Desenho decorativo leva `aria-hidden="true"` e nunca fica atrás de texto.

## Atributos
Ordem no celular: faixa, título com saldo, bônus que mudaram, passo, lista, rodapé.
1. **Raiz em 16 px.** Hoje o app usa 14 px; o Aura foi feito para 16 e é o que dá os tamanhos das imagens. Aprovado para o app todo, no FE-28.
2. **Faixa:** nome em Almendra 30 px (48 no computador), raça e classe em 16, Vida e Essência em 24 (36 no computador).
3. **Saldo:** título 30 px, número 30 px semibold (48 no computador), "ponto para usar" e "de 4, até 10 em cada" em 14. No celular fica preso no topo com `position: sticky`.
4. **Bônus no celular:** na mesma faixa presa, só os que mudaram ("B.B.A 3 → 4"), no máximo dois. `p-button [text]` "Os 9 bônus" abre `p-drawer position="bottom"` com altura automática até 85vh. O 9 vem do jogo.
5. **Bônus no computador:** `p-card` de 448 px ao lado, tabela Bônus, Atributos, Classe, Vantagens, Total. Coluna sem nenhum valor não aparece; "Equipamentos" entra quando houver item. Zero em parcela vira "–".
6. **Linha do atributo:** `p-inputnumber [showButtons]="true" buttonLayout="horizontal"`, campo do meio com 40 px, botões de 44 px no toque. Total 28 px (32 no computador), nome 17 semibold, "Raça +24 · Conta em Defesa e Bloqueio" em 14. Atributo que não entra em fórmula não mostra "Conta em".
7. **Barra:** 8 px; primeiro o que já veio, depois os pontos da pessoa, com 2 px entre eles. Mesma escala em todas: limite + maior bônus. Negativo usa `--app-perda`. Legenda uma vez, no alto.
8. **Passos no computador:** `p-stepper` com títulos.
9. **Passos no celular:** `p-button [text]` "Passo 2 de 6" que abre `p-menu` com os passos, e `p-progressbar` de 6 px ao lado. Aguenta 5 ou 6 passos. **Troca as bolinhas de hoje; ir para um passo continua possível, pelo menu.**
10. **Rodapé:** `sticky`, Voltar secundário, Próximo principal, "Sair e continuar depois" em texto (no celular, dentro dos três pontos).

## Quem é (`../png/escama-1-quem-*.png`, vazio em `escama-1b-vazio-*.png`)
1. Ordem: nome e origem; raça e classe; aparência; jeito de ser. Cada grupo é um `p-card`, 16 px entre eles no computador e 8 no celular.
2. Raça e classe: emblema de 40 px, título em Almendra 24, `p-select size="large"`, descrição, o que dá, com o que começa. Ganho em verde com +, perda em `--app-perda` com −.
3. Aparência: 6 colunas no computador, 2 no celular. `p-inputnumber` com sufixo m, anos, kg; faixa da raça em 14 px embaixo. Olhos, cabelo e pele em `p-select` com as cores da raça; raça sem lista usa `pInputText`.
4. Sem raça: a faixa verde diz "Novo personagem", sem Vida e Essência; classe desabilitada com "Escolha a raça primeiro"; aparência explica o que falta.
5. **As faixas e cores da imagem são exemplo meu.** Os campos vêm do BE-20; até ele entrar, esconder origem e aparência.

## Vantagens (`../png/escama-4-vantagens-*.png`)
1. `p-selectbutton` Posso comprar, Ainda não, Minhas. `[fluid]` só no computador; no celular, largura natural, senão quebra linha.
2. Categorias em `p-accordion [multiple]="true"`, com a contagem à direita. Abertura e busca como no FE-27.
3. Vantagem sem cartão próprio dentro da categoria (seria cartão dentro de cartão): linha de 1 px entre elas. 2 colunas no computador.
4. Ordem: nome 20 semibold e custo 24; descrição 16; "O que dá" 14 e o efeito em semibold; explicação da sigla em 14; antes e depois.
5. Comprar `[outlined]`, Detalhes `[text]` secundário. Bloqueada: sem Comprar, com `p-message severity="secondary"` e cadeado dizendo o que falta.
6. "Vida 25 → 30" só com o dado do efeito na tela. Sem ele, não mostrar.
7. Computador: "Já são suas" ao lado. Celular: fica em Minhas.
8. A imagem mostra 3 das 4 vantagens de "Vantagem Geral" e 4 das 8 categorias.

## Equipamentos (`../png/escama-5-equipamentos-*.png`)
1. Só existe com kit. Primeiro o que a pessoa precisa escolher, depois o que já vem.
2. Escolha com `p-radiobutton`; a linha inteira é o rótulo, 56 px de altura.
3. "Em uso" com `p-toggleswitch`, e o rótulo faz parte do toque de 44 px. Item que não pode ser usado: chave desabilitada e o motivo em 14 px.
4. "O que muda": ao lado no computador, no fim no celular.
5. **O kit da imagem é exemplo meu**, com itens e bônus reais do jogo padrão.

## Aptidões (`../png/escama-3-aptidoes-*.png`)
1. `p-accordion` por tipo, com quantos pontos a pessoa pôs. 2 colunas no computador, 1 no celular.
2. Linha: nome semibold e "Classe +2" em 14; total 24; o mesmo campo de Atributos. Sem barra.

## Revisão (`../png/escama-6-revisao-*.png`)
1. Ordem: sobra de pontos, Quem é, Atributos, Bônus, Equipamento, Vantagens, Aptidões.
2. Bônus: tabela com parcelas no computador; no celular, total à direita e parcelas embaixo, sem precisar tocar.
3. Só aparecem aptidões com valor. Editar em `[text]` secundário leva ao passo.
4. `p-message warn` no claro usa `{yellow.800}`: o tom do Aura dá 2,8:1 no texto. Já está em `temas/`.

## Depende de dado
- Parcelas: `base`, `classe`, `vantagens` e `itens` do preview. Nome de cada origem só com o BE-13; até lá, "Outros".
- "Raça +24" em atributo: só quando a origem vier no dado; senão "Outros +24".
- "Falta 1 ponto para Esquiva subir": só com o cálculo local do FE-21; sem ele, não mostrar.
- "ataque físico" ao lado de B.B.A na gaveta é resumo meu. O jogo só tem a descrição longa: mostrar essa, cortada em uma linha.

## Contraste
Todo texto medido passa de 4,5:1, claro e escuro. Os dois trechos da barra têm 3:1 ou mais entre si e com o cartão. No claro, "seus pontos" contra o trilho vazio dá 2,3:1; por isso o número fica sempre escrito ao lado.
