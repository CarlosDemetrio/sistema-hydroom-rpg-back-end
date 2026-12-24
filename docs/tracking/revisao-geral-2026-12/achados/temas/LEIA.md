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

## Vantagens na criação: "Ainda não" e "Minhas" (`../png/escama-4b-ainda-nao-*.png`, `escama-4c-minhas-*.png`)
1. "Ainda não" agrupa pelo motivo, não por categoria: Faltam pontos, Falta requisito, O Mestre concede. Grupo vazio não aparece. Com dois motivos, entra em Falta requisito e mostra os dois.
2. O motivo vem logo abaixo do nome, com cadeado, antes da descrição. Usar o texto de `motivos` do servidor. "Você tem 0" só se o dado existir; o servidor hoje manda só "Requer …".
3. O Mestre concede: sem preço e sem botão. As de outras raças e classes ficam atrás do botão no fim.
4. "Minhas": Compradas, Desvantagens, Da classe, Da raça. "Subir" com o custo; sem saldo, desabilitado e com o motivo escrito embaixo.
5. Compra não se desfaz aqui: só o Mestre revoga. "Retirar" existe só na desvantagem que o jogador escolheu, em rascunho.

## A ficha aberta (`../png/ficha-*.png`)
Abas de TELAS-2: Sessão, Ficha (o Resumo), Vantagens, Mochila (Equipamentos), Diário (não desenhado).

**Três níveis**
| Nível | O que | Onde |
|---|---|---|
| 1. Sempre à vista | vida, essência, dado, total de atributo e bônus | número de 24 a 48 px, no topo de cada aba |
| 2. A um toque | membros, aptidões em 0, histórico de XP, detalhe da vantagem | linha com seta ou botão |
| 3. A conta | de onde vem e onde conta | gaveta ao tocar no número |

**Topo**
1. Nome em Almendra 30, título embaixo em Source Sans 16; no computador 48 e 20. O título quebra linha, o nome não é cortado. Sem título, a linha some.
2. No celular, vida e essência entram numa terceira linha, menos na Sessão, que já as mostra grandes. Não fica preso.
3. O nível é número em Source Sans. Nunca número em Almendra: o 1 parece um I.

**Sessão**
1. A 390x844 cabem sem rolar vida, essência, os oito botões e Meus dados.
   "Outro valor" não tem botão no cartão: fica em "Aplicar dano" e "Curar" da barra (FE-22); essência em "Mais".
2. Vermelho só em perder vida. Gastar essência é secundário com borda.
3. "Para rolar" (os bônus) vem aberto, antes dos membros. **Muda TELAS-2, que deixava "Números de combate" recolhido no fim.**
4. Condições (FE-36) entram acima da vida e só quando existem; aí Meus dados desce.
5. Membro com dano: número em `--app-perda` e "Dano 6" escrito. Perdido: `p-tag danger`.

**Ficha**
1. Ordem no celular: pontos a usar, atributos, bônus, vida e essência, aptidões, desvantagens e ajustes, experiência, títulos, quem é.
2. Desvantagem ou ajuste negativo aparece embaixo do próprio atributo ("Corpo Fraco −2"), além do cartão próprio.
3. Bônus: no celular, parcelas pelo nome; no computador, colunas. Coluna sem valor em nenhuma linha não aparece.
4. Aptidões: só as que têm valor; "Ver as outras 19, todas em 0" abre o resto com busca.
5. Títulos com `p-radiobutton` e "Nenhum" (FE-38). Para o Mestre: "Dar título" e "Dar ajuste" na linha do título do cartão.
6. O jogador sem desvantagem nem ajuste não vê esse cartão.

**Vantagens**
1. O dado é o maior elemento depois do nome: 30 px, com o nome dele e "no nível 2 vira 1D4". Sem próximo dado, a linha some.
2. Grupos: Vantagens, Insólitus, Desvantagens. O nome do grupo faz o papel da etiqueta do FE-37. Títulos ficam só na aba Ficha.
3. A gaveta compara o nível de agora com o próximo. "Subir" leva o custo; sem saldo, desabilitado com o motivo.

**Mochila**
1. Carga primeiro. Acima do limite: número em `--app-perda` e aviso dizendo quanto passou. Dentro do limite: `p-progressbar`.
2. "O limite vem da Força" usa o nome do atributo de carga do jogo. Sem o dado, omitir a frase.
3. Tirar com borda, Equipar secundário cheio, só em item que se equipa.

**Peças**
1. Abas: `p-tabs`; no celular, fixas embaixo, ícone sobre o nome de 14 px, 56 px de altura, só com CSS de posição. Barra de ações do FE-22 acima delas.
2. Gaveta: `p-drawer` embaixo no celular (até 88% da altura), à direita no computador (448 px).
3. Botão danger com borda usa `--app-perda`; o do Aura dá 3,8:1 no claro. Já está em `temas/`.

**Exemplo meu:** Bênção do templo, a poção na mochila e "Vagante entre Mundos" em O Mestre concede. Corpo Fraco e os dois títulos são do BE-20B e BE-20C.
**Depende de:** BE-13 (nome das parcelas), BE-17A (dado e ajuste), BE-20A, B e C.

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

## Vazio, carregando e erro, para todas as telas (`../png/geral-1-estados-*.png`)
1. A faixa com o título aparece sempre, na hora. O estado ocupa só o conteúdo.
2. Carregando: `p-skeleton` com a forma do que vem; nunca roda girando sozinha. Se já há dado na tela, atualizar em silêncio.
3. Vazio: escudo de 64 px com o ícone da tela, título em Almendra 24, uma frase, um botão. Se a pessoa não pode agir, sem botão, dizendo quem resolve. É o `app-empty-state` com esta aparência.
4. No celular, tela com `app-barra-acoes`: o botão do vazio fica só na barra (PADROES 9).
5. Erro da tela inteira: "Tentar novamente", com `role="alert"`. Erro de um pedaço: uma linha dentro do cartão dele; o resto continua.
6. Sem conexão: aviso em cima, o que estava na tela fica, com a hora da última leitura. Nunca mostrar 0 no lugar do que não carregou.
7. Erro ao salvar: mensagem no topo do formulário, motivo embaixo do campo, nada digitado se perde.
8. Texto de apoio embaixo do título, nos quadros 2, 7 e 9, é explicação minha: não vai para a tela.
9. `p-message error` do Aura tinha 4,4:1 no claro e 4,2:1 no escuro; corrigido em `temas/`.

## Painel do Mestre (`../png/mestre-1-painel-*.png`, `mestre-2-gavetas-*.png`)
1. Faixa sem personagem: título em Almendra 30 (36 no computador), resumo embaixo, sem emblema nem escamas no fundo. Vale para toda tela que não é de um personagem.
2. "Esperando você" some quando não há nada e quando há seleção no celular.
3. Personagem: nome, jogador e nível; vida e essência com medidor; condições e membro perdido; ações. Vida abaixo de 30% em `--app-perda`.
4. "Mais": Dar XP, Aplicar condição, Abrir ficha. "Dano ou cura" fica fora por ser o mais usado.
5. Sem seleção, a barra tem "Dar XP ao grupo" e "Avançar rodada"; com seleção, "Dar XP a 2" e "Aplicar condição", com os nomes e "Limpar". No computador as mesmas ações ficam acima da lista.
6. Condição: quadrado de 12 px na cor do Mestre com contorno, nome e quanto falta. A cor nunca entra no texto nem no fundo. **O FE-36 pedia faixa na cor.**
7. Aplicar condição: efeitos à vista na escolha. "Rodadas" só quando a condição dura rodadas; já vem com o padrão dela. O resultado diz quem não recebeu e por quê.
8. Rodada avançada: primeiro o dano a aplicar, que o Mestre confirma, depois o que continua e o que acabou. Grupo vazio pode sumir.
9. Quatro dígitos: separar milhar (1.234). Testado com nome de 45 letras a 360.

## Condições na ficha, Sessão do jogador (`../png/ficha-6-condicoes-*.png`)
Cartão acima da vida, só quando há condição. Com uma condição, vida, essência e os oito botões ainda cabem a 390x844; Meus dados desce. A imagem não recalcula os números da ficha com a condição.

## Configuração do Mestre, molde (`../png/mestre-3-config-lista-*.png`, `mestre-4-config-formulario-*.png`)
**Lista**
1. Título na faixa, contagem embaixo, uma frase do que é e a ação principal. Nada de repetir o nome do jogo.
2. Celular: linha com nome 20, sigla ao lado, resumo de 14 px, "Ações". Emblema só em Atributos, Raças e Classes, onde o desenho ou a inicial ajuda a achar; nas outras, sem emblema.
3. Computador: `p-table` com até três colunas além do nome, largura máxima de 992 px. Arrastar para ordenar; "Subir" e "Descer" em Ações.
4. Menu de configurações: coluna de 272 px no computador; no celular, "Outras" abre a mesma lista em gaveta. Aviso com ícone e texto acessível.
**Formulário**
5. Ordem: identificação, o que a coisa faz, limites, "Mais opções" recolhido dizendo o que há dentro.
6. Nome e sigla na mesma linha (sigla 112 px), também a 360.
7. Seções com `sec` (título e escamas), sem cartão dentro do diálogo.
8. Fórmula: campo, botões de inserir de 44 px, e o resultado do exemplo em destaque. É a aparência do `app-formula-editor`; não muda o que ele faz.
9. **Lista dentro do formulário** (efeitos, bônus de raça, itens do kit): no computador uma linha por item; no celular a opção ocupa a linha inteira e o número vem embaixo. "Adicionar" no fim, e uma frase dizendo o que acontece vazio.
10. Rodapé no celular: principal na largura toda; Cancelar e "Criar e fazer outro" na linha de baixo. Economiza 52 px sobre os três em coluna do TELAS-2 7.3. Ao editar, só Cancelar e Salvar.
11. Diálogo em tela cheia sem canto arredondado. O título do diálogo fica na fonte de texto, padrão do PrimeNG.

## Regras do jogo, as chaves (`../png/mestre-5-regras-*.png`)
1. Molde de configuração: faixa com título e resumo ("Tudo ligado" ou "Tudo ligado, menos 2 partes"). É a primeira do menu, no grupo "Jogo", sem contagem.
2. Grupos com `sec`, linhas direto na página, 736 px no máximo no computador, para a chave não ficar longe do nome. A linha inteira é o `<label>`.
3. A sub-opção fica recuada 20 px, sem linha separando da chave de que depende.
4. Sem barra embaixo: grava no toque. A confirmação começa com o foco em "Manter ligada", e "Desligar" usa a cor principal, não a de perigo: é reversível e nada se apaga.

## Diálogos (`../png/mestre-6-dano-xp-*.png`, `mestre-5-regras-*.png`)
1. **Quantidade ou decisão:** no celular encosta embaixo (`position="bottom"`), largura toda, cantos arredondados só em cima; no computador, 448 px no centro.
2. **Escrever ou preencher:** no celular, tela cheia sem canto arredondado.
3. Dois botões: metade para cada um no celular, o principal à direita. Três: a regra do molde de formulário.
4. O botão diz o que faz, com o número: "Dano de 5", "Dar 1.200 XP a 2", "Banir Caio".
5. **Dano ou cura:** quantidade em 28 px; "Com 5 de dano" mostra antes e depois. "Onde" começa em "Geral" e some com Dano por membro desligado; [Vida | Essência] some com Essência desligada. Em Essência os botões são "Gastar 5" e "Recuperar 5", sem vermelho. É o mesmo diálogo de "Aplicar dano" e "Curar" da Sessão do jogador.
6. **XP:** quem recebe, com antes e depois. "Sobe para o nível 2" sai da tabela de níveis do jogo. Não calcular com valor fixo.
7. `p-selectbutton [fluid]="true"`: não pôr a classe `block` do PrimeFlex junto. Ela anula o `flex` e empilha as opções.

## Habilidades (`../png/ficha-1-sessao-*.png`, `ficha-2-resumo-*.png`, `ficha-7-habilidade-*.png`)
1. Ficha: nome 18, dano e custo na linha de baixo, "Criada por você" em apoio. Chama e número para o custo, sempre com "de essência" escrito.
2. Sessão: o nome pequeno e o dano grande, porque é o dano que se lê na mesa. A seta ao lado do nome abre a descrição.
3. Sem custo não há "Usar". Sem essência, o botão fica desligado e o motivo escrito em `--app-perda`.
4. Diálogo: na lista, dano e custo da escolhida em 36 px, para comparar.

## Diário (`../png/ficha-8-diario-*.png`, `ficha-9-diario-escrever-*.png`)
1. As três opções cabem a 360. A ação da barra muda: "Nova anotação", "Adicionar imagem"; no Mural do jogador não há barra de ação.
2. Anotação: título 20, duas linhas do texto, autor e data. Uma etiqueta só, "Do Mestre". Sem "Todos leem" e sem o interruptor "Todos os participantes podem ler": a marca não tem efeito; para o grupo existe o mural (FE-7B). "Ações" só em quem pode mudar.
3. Computador: pastas em 256 px à esquerda; celular, `p-select` ao lado da busca.
4. Imagens: retrato na largura toda no celular, as outras em duas colunas; quatro colunas no computador. Proporção 4 por 3, com `object-fit: cover`. **Os desenhos verdes são lugar da foto**, não vão para o aplicativo.
5. A barra do editor na imagem é só representação do `p-editor` do FE-7B.

## Mural (`../png/mestre-7-mural-*.png` e a terceira tela de `ficha-8-diario-*.png`)
Um cartão por aviso. "Novo" só para quem lê; no do Mestre, "Ações" ocupa o lugar. Menu com `p-badge`: o tamanho padrão era 12 px, subiu para 14 em `temas/`. Largura máxima de 736 px.

## Detalhe do jogo (`../png/mestre-8-jogo-*.png`)
1. O pedido vem antes de tudo, com Aprovar e Recusar à vista; some quando não há. Depois os avisos, depois as abas.
2. Participante: nome da pessoa e, embaixo, personagem e nível.
3. Computador: abas à esquerda; pedido, avisos e "Configurar jogo" à direita, em 320 px.
4. Jogo novo: "Próximos passos" no lugar do pedido, até haver um jogador aprovado.

## Últimos quadros (`../png/geral-2-ultimos-*.png`)
1. **Avisos novos em Minhas fichas:** uma linha acima da lista, 48 px, fundo `--p-highlight-background`, inteira tocável, leva ao mural. Só aparece com aviso novo; "1 aviso novo" no singular. A ficha embaixo é só contexto: vale o desenho do FE-25.
2. **Imagem aberta:** tela cheia, sempre escura, nos dois modos (`app-dark` no contêiner). Título em cima, imagem inteira (`object-fit: contain`), ações embaixo só para quem pode. "Excluir" confirma. No computador, igual, com os botões na largura do texto, à direita. Sem título, escrever "Imagem".
3. **Consumíveis na Sessão:** depois de Habilidades. Quantidade em 28 px à esquerda, alinhada à direita na coluna, para comparar. Até quatro com quantidade; "Ver todos (6)" só quando há mais. Também em `ficha-1-sessao-*.png`.
4. **Jogo, aba Fichas:** a linha inteira abre a ficha. Mesma ordem de Participantes, com o personagem em cima. Vazia: "Nenhuma ficha neste jogo ainda."
5. **Jogo, aba Sobre:** descrição, datas e "Editar jogo". Campo vazio não aparece; sem data de fim, "Em andamento". No computador, a mesma coluna, texto com 736 px no máximo.

## Folga no fim da rolagem
Nas imagens a barra é `position: sticky`, no fluxo, e o último cartão termina acima dela. Se no aplicativo ela for `fixed`, a página precisa de `padding-bottom` igual à altura da barra mais 8 px, inclusive `env(safe-area-inset-bottom)`. Vale para toda tela com barra.

## Depende de dado
- Parcelas: `base`, `classe`, `vantagens` e `itens` do preview. Nome de cada origem só com o BE-13; até lá, "Outros".
- "Raça +24" em atributo: só quando a origem vier no dado; senão "Outros +24".
- "Falta 1 ponto para Esquiva subir": só com o cálculo local do FE-21; sem ele, não mostrar.
- "ataque físico" ao lado de B.B.A na gaveta é resumo meu. O jogo só tem a descrição longa: mostrar essa, cortada em uma linha.

## Contraste
Todo texto medido passa de 4,5:1, claro e escuro. Os dois trechos da barra têm 3:1 ou mais entre si e com o cartão. No claro, "seus pontos" contra o trilho vazio dá 2,3:1; por isso o número fica sempre escrito ao lado.
