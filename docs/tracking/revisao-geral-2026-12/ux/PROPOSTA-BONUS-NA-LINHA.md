# Proposta: bônus, aptidões e vantagens na linha
Pedidos do dono (25/12): bônus em todo personagem e NPC, "nem que seja colapsáveis e fechado por padrão", com "o botãozinho dos bônus do d20"; e "as aptidões e vantagens têm de ser visíveis e facilmente acessadas, embora sejam menos usadas".
Para tocar: `demo-bonus-na-linha.html` (abre sozinho; em "opções": 390 e 1920 px, três temas, claro e escuro). Onde divergir do FE-147 e do FE-146, vale este desenho.

## 1. A linha fechada
```
☐ Bandido 01        Vida      6/14 ▬▬▬──     Bônus ⌄   + XP   [Dano ou cura]
  Nv 1              Essência   4/6 ▬▬▬▬─
```
- **"Bônus ⌄" vem antes de XP, em texto e com seta.** Só "Dano ou cura" tem contorno. A seta diz "abre aqui"; os outros dois abrem janela. No celular, "Bônus" fica sozinho à esquerda, logo acima do que abre.
- **Vida em cima de Essência**, com os números alinhados. A linha fica com 59 px (hoje 71) e sobra espaço para o número comparado.

## 2. A linha aberta
1. **Bônus:** blocos com número de 24 px e nome embaixo, na ordem do jogo. Os 9 do jogo padrão cabem numa linha em 1920 e em 3 por 3 no celular.
2. **"Aptidões (24) ⌄" e "Vantagens (25) ⌄"**, lado a lado, em texto, fechadas, com a quantidade à vista. Um toque abre embaixo; abrir uma fecha a outra.
   - **Aptidões:** nome à esquerda, número de 20 px à direita. Primeiro as que somam; "Ver as 24 aptidões" mostra as zeradas.
   - **Vantagens:** nome e, em uma linha, "Nível 2 de 5 · Insólitus · o que faz". Texto longo termina em reticências; tocar abre a descrição inteira ali mesmo.

**25 vantagens em 390 px:** busca, as 8 primeiras e "Ver as 25 vantagens". **Nenhuma:** o texto "Nenhuma vantagem" no lugar do botão.
**Vantagem secreta é o Insólitus.** O servidor já esconde do jogador os que ele não tem (BE-65); estas telas são só do Mestre, que vê todos, com a palavra "Insólitus".

## 3. O d20
O próprio número é o botão, com 44 px e um d20 de 16 px na cor de apoio. O número fica na cor do texto, então dez juntos se leem como números. Tocar abre a gaveta: "Bloqueio +5", embaixo **"Bandido 03"**, a tabela de 1 a 20 e de onde vem.

## 4. Duas colunas em 1920, sem buraco
**Duas listas independentes, metade em cada uma**, lidas de cima para baixo. Abrir uma linha empurra só as de baixo dela; a vizinha não se mexe. **Grupo de até 4 usa a largura toda**, com Vida e Essência lado a lado: com poucos, uma linha aberta deixaria a outra coluna vazia. Com 4 personagens, 20 NPCs fechados cabem na primeira tela.

## 5. Trinta NPCs no combate
- **"Mostrar em todos: Bloqueio".** Uma lista ao lado de "Todos" escolhe um bônus ou aptidão, e o número aparece em cada linha, já com o d20, sem abrir ninguém. Vale para personagens e NPCs. A ordem não muda.
- **Não há "Abrir todos":** 30 linhas abertas dariam várias telas de rolagem para achar um número. Com 2 ou mais abertas, aparece "Fechar os 3 abertos".

## 6. Estados
| Estado | O que aparece |
|---|---|
| Caído (vida 0) | Tudo igual; "Caído" ao lado do nível |
| Morto, em "Fora de jogo" | "Bônus" continua; sem XP e sem Dano ou cura |
| Resumo chegando | Linha cinza e "Bônus" desligado; o comparado vira bloco cinza |
| Resumo falhou | "Não carregou · Tentar de novo", como hoje; "Bônus" desligado |
| Vantagens falharam | Bônus e aptidões seguem; "Vantagens não carregaram · Tentar de novo" |
| Aptidões desligadas no jogo | Somem da linha e da lista "Mostrar em todos" |
| Dado desligado | Número pontilhado, sem d20; abre só "de onde vem" |
| Releitura | Nada fecha; os números mudam no lugar e a gaveta aberta avisa |
| Troca de jogo | Fecha tudo e limpa "Mostrar em todos" |

## 7. De onde vêm os dados (conferido no código)
- Bônus e aptidões: já vêm no resumo que o Painel lê (`bonusTotais`, `origens.bonus`, `origens.aptidoes`). Nenhum pedido novo.
- **Vantagens: não vêm no resumo.** Ler `GET /fichas/{id}/vantagens`, que já existe, ao abrir a linha. Ela não traz a descrição: essa vem de `GET /configuracoes/vantagens?jogoId=`, lida uma vez por jogo, na primeira linha aberta. Sem mudança no servidor.

## 8. Onde falta
| Tela | Hoje | Decisão |
|---|---|---|
| Painel: personagens, NPCs, fora de jogo | Sem bônus | **Entra**, parte 2 |
| NPCs, tabela e celular | Sem bônus | **Entra**, parte 2 |
| Jogo, aba Fichas | Só nome e nível | **Entra**, parte 2 |
| Companheiros (FE-142) | Ainda não existe | Usa a mesma peça |
| Ficha aberta: Sessão e Ficha | Tem os números, sem o dado | FE-112, itens 6 e 7 |
| Minhas fichas, do jogador | Só nome, nível e XP | **Fica como está:** um toque no cartão já abre a Sessão |
| NPC liberado, visto pelo jogador | Números sem toque | Não muda |
| Criação da ficha e impressão | Já mostram bônus | Não muda |
| Prospecções pendentes; janelas de XP, dano, dinheiro e condição | Só o nome | Não entra: ali se confirma uma ação |

## 9. Ficha do jogador no celular: só o que falta
FE-120 (aptidões numa parte própria), FE-121 ("Para rolar" logo depois da Essência) e FE-113 (aptidões na Sessão) resolvem as aptidões. A aba Vantagens já está a um toque, na barra de baixo. Faltam três coisas:
1. **FE-113, primeira vez:** sem nenhuma aptidão usada, só aparece o botão. Preencher os 4 lugares com as de maior total; cada uma usada depois toma o lugar de uma dessas.
2. **Aba Vantagens em 390 px:** o saldo em 35 px empurra a lista mesmo quando é zero. Com saldo zero, uma linha só: "Pontos de vantagem: 0".
3. **Aba Vantagens, 25 itens:** Insólitus e Desvantagens ficam no fim. Pôr a quantidade no título de cada grupo ("Combate (9)") e, no alto, "Ir para Insólitus (2)" quando houver mais de 8 vantagens.

O 1 entra no FE-113. O 2 e o 3 são um pacote pequeno novo, em `ficha-vantagens-tab`.

## 10. O que muda no FE-147
**Parte 1 (Ourives)**, já enviada em três notas `micanga-*-pecas*.md`:
1. `app-bonus-da-ficha`: só os bônus à vista; botões "Aptidões (n)" e "Vantagens (n)", fechados, um por vez.
2. Grade dos bônus `auto-fit`, mínimo de 92 px no celular e 72 px de 768 px para cima.
3. Aptidões em linhas (mínimo de 168 px), só as que somam, com "Ver as 24 aptidões".
4. Entrada `vantagens` (lendo, erro, ok) e saída `lerVantagens`.
5. Peça nova `app-vantagens-da-ficha`.
6. `app-numero-de-teste`: número na cor do texto, d20 de 16 px em apoio, entrada `compacto`.
7. `app-gaveta-da-conta`: entrada `de`; trocar de pessoa não conta como "Mudou agora".

**Parte 2 (Escudeiro)**, no lugar dos itens 1 a 5:
1. **Listas (muda o FE-146, A1):** cada grupo com mais de 4 vira duas `<ul>`, a primeira metade e a segunda, num `div` com `repeat(auto-fit, minmax(min(100%, 44rem), 1fr))` e `align-items: start`. Até 4, uma `<ul>`. Sem medir a tela: quando não cabem duas, uma continua a outra.
2. **Linha:** Vida em cima de Essência no computador; lado a lado no celular e quando a lista passa de 1000 px (`@container`). Ações: "Bônus", XP, Dano ou cura.
3. **"Bônus":** texto, seta, `aria-expanded`, `aria-controls`, 44 px, em personagem, NPC e fora de jogo; várias abertas; a releitura não fecha; troca de jogo fecha. "Fechar os N abertos" no cabeçalho a partir de 2.
4. **"Mostrar em todos":** `p-select` com grupos Bônus e Aptidões e `[showClear]`, na linha do título "Personagens"; no celular, embaixo dele. Opções tiradas dos resumos já lidos. Número com o nome embaixo: depois do nome no computador, no canto direito no celular.
5. **Vantagens:** acrescentar as duas leituras ao `painel-leitura.service.ts`. Ler ao abrir a linha e em "Atualizar", nunca na releitura de 30 s. Mandar para a peça o efeito e, depois de uma linha em branco, a descrição. Tirar as de tipo `TITULO`. Mesma ordem da ficha: categorias, Insólitus, Desvantagens.
6. **Uma gaveta na tela**, com `de` = nome do personagem. Se a ficha sair da lista, fecha.
7. **`npcs.component.ts`:** "Bônus" antes de "Ver ficha" na tabela, com a linha expandida do próprio `p-table`; no celular, depois de "Ver ficha". Resumo e vantagens lidos ao abrir; carregando e erro no lugar da linha aberta.
8. **`jogo-detail.component.ts`, aba Fichas:** o mesmo. A linha inteira hoje é um botão; separar em nome (abre a ficha) e "Bônus".

**Testes a mais na parte 2:** 5 pessoas em duas listas e 4 em uma; "Mostrar em todos" põe o número em todas as linhas lidas e some ao trocar de jogo; vantagens pedidas só ao abrir e a configuração uma vez por jogo; falha nas vantagens não esconde os bônus; `TITULO` não aparece.
