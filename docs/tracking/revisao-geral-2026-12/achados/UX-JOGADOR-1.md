# UX do jogador, parte 1: entrar, criar, conta, dados, mural, impressão e companheiro

Analista japacanim, 28/12/2026. Telas f1014ec0, servidor 7fa2ff68. Usado como jogador comum, no celular (390, toque) e depois no computador (1440), com um Mestre no mesmo jogo.
Os números entre parênteses são os prints em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/ux1-prints/`.

## Para o dono

1. **Dá para copiar um personagem forte e jogar com a cópia.** Copiei um de nível 16 com 5 renascimentos e finalizei sem o Mestre: vieram nível, XP, renascimentos, vantagens e itens.
2. **O jogador consegue mexer em personagem morto.** Gastei ponto de atributo em um morto e salvou. Também dá para copiar o morto e começar outro igual.
3. **Não dá para sair de um jogo.** Depois de entrar, só o Mestre tira.
4. **Duas raças não têm classe para o jogador** (Karzarcryer e Anakarys). Ele só descobre depois de escolher.
5. **Gênero, índole e presença já vêm escolhidos.** É fácil terminar "Masculino, Bom, Bom" sem ter escolhido.
6. **"Editar" abre nos atributos.** Quem quer trocar o nome ou a aparência não vê onde.
7. **"Preencher pela raça" sorteia altura, idade, olhos e cabelo sem dizer que é sorteio**, e só funciona uma vez.
8. **A criação não fala de retrato.** O lugar existe, mas fica em Diário, Imagens.
9. **Tema e cor dos dados não acompanham a conta.** Em outro celular, volta tudo ao começo.
10. **A mão de dados some ao recarregar.** Quem rola sempre os mesmos dados monta tudo de novo.

## Tabela A: escolhas que faltam ao jogador

| # | Tela | Hoje | Deveria | Tamanho | Decisão do dono? |
|---|---|---|---|---|---|
| A1 | Jogos | Entrou, não sai. Só cancela pedido ainda pendente (05, 72). O servidor recusa cancelar depois de aprovado | "Sair do jogo", com confirmação. A ficha fica guardada com o Mestre | médio | Sim: o que acontece com a ficha e se pode voltar sozinho |
| A2 | Criar, Quem é | Gênero, índole e presença já preenchidos com o primeiro da lista; no celular, em uma linha recolhida com "Mudar" (16, 51) | Começar vazios e pedir a escolha | pequeno | Sim: o preenchimento foi feito de propósito, para ir mais rápido |
| A3 | Criar, aparência | "Preencher pela raça" sorteia e o botão some (20) | Dizer "Sortear pela raça" e deixar sortear de novo | pequeno | Não |
| A4 | Criar, aparência | Olhos e cabelo só da lista da raça (18); o Mestre pode escrever outro (só lido no código) | Dizer ali que outra cor se pede ao Mestre | pequeno | Não |
| A5 | Criar e depois | Nenhum passo fala de retrato. Ele se põe em Diário, Imagens (69) | Convite para pôr o retrato ao finalizar, e toque no escudo da ficha levando às imagens | pequeno | Não |
| A6 | Aparência e cor dos dados | Ficam só no aparelho: entrei com a mesma conta em outro e nada veio | Guardar na conta | médio | Não |
| A7 | Dados | A mão montada e as últimas rolagens somem ao recarregar (41) | Lembrar a última mão e guardar algumas com nome | pequeno a médio | Não |
| A8 | Companheiro | O jogador muda só nome, tipo e descrição (66) | Se o Mestre deixar, distribuir os pontos dele (ver B3) | médio | Sim |

## Tabela B: o que o Mestre deveria configurar ou desligar

Conferi as Regras do jogo e o código. Nenhum destes tem opção hoje.

| # | Tela | Hoje | Deveria | Padrão sugerido: jogo novo / jogo que já existe | Tamanho | Decisão do dono? |
|---|---|---|---|---|---|---|
| B1 | Ficha, Ações, Duplicar | O jogador copia o próprio personagem inteiro e finaliza sem o Mestre (67; ficha 7 do teste: nível 16, 210.000 XP, 5 renascimentos; copiei pela tela e finalizei direto no servidor, que aceitou) | "Jogador pode duplicar personagem" | desligado / ligado, como é hoje, com aviso ao Mestre | pequeno | Sim. Alternativa: a cópia do jogador nasce no nível 1, sem XP nem renascimento |
| B2 | Editar depois de finalizar | O jogador tira e recoloca pontos de atributo já gastos quando quiser (37). Vantagem trava, ponto não | "Jogador pode redistribuir pontos depois de finalizar". Desligado, só gasta ponto novo | desligado / ligado, como é hoje | médio | Sim |
| B3 | Companheiro | Só o Mestre cria e dá atributos (83) | "Jogador distribui os pontos do companheiro" | desligado / desligado | médio | Sim |
| B4 | Mural do grupo | Só o Mestre escreve; o jogador lê (47) | "Jogadores escrevem no mural" | desligado / desligado | médio | Sim. Prioridade baixa, porque a conversa já é no Discord |

## Tabela C: problemas de uso

| # | Tela | O que acontece | Conserto | Gravidade |
|---|---|---|---|---|
| C1 | Personagem morto | "Editar" segue disponível; o jogador gasta ponto e salva (68). O servidor aceita | Morto e abandonado só para leitura; bloquear também no servidor | alta |
| C2 | Criar, raça | Karzarcryer e Anakarys aparecem como as outras (84). Só depois de escolher surge "Nenhuma classe permitida para esta raça. Fale com o Mestre." (81). Estar sem classe já é decisão sua; o problema é não avisar | Marcar na lista "só com o Mestre", ou pôr no fim | alta |
| C3 | Editar | Abre em "Atributos", passo 2, vindo da lista e da ficha (34) | Abrir em "Quem é" | média |
| C4 | Revisão | O que impede finalizar e o que é só sobra de pontos têm a mesma cor e o mesmo peso (26). "Falta escolher: grupo 1 de Espadart" não diz que é a arma | Separar "Falta para finalizar" de "Pode deixar para depois"; dizer "Falta escolher a arma" | média |
| C5 | Criar, itens iniciais | O Espadart começa pesado demais (10,6 de 8 kg, Agilidade −2) e o desconto aparece no passo 2, antes de a pessoa ver os itens (27, 32). O peso já era conhecido | Explicar no passo 2 que vem dos itens iniciais e levar até eles | média |
| C6 | Duplicar | A janela fala de "atributos, aptidões e vantagens" (67), mas também vão nível, XP, renascimentos e itens | Dizer tudo o que vai | média |
| C7 | Início sem jogo e ajuda de Jogos | Dizem que o Mestre aprova o pedido (04), mas em jogo aberto a pessoa entra na hora | "Entre em um jogo. Alguns pedem aprovação do Mestre" | pequena |
| C8 | Minhas fichas | "Baixar ficha vazia" e "Ficha vazia do jogo" lado a lado, sem dizer a diferença (08, 60) | Um botão só, com a escolha dentro, ou nomes que expliquem | pequena |
| C9 | Minhas fichas, Ações | O menu só tem "Editar" (36); imprimir e duplicar só existem dentro da ficha | Trocar o menu por um botão "Editar", ou pôr as mesmas ações | pequena |
| C10 | Perfil | "Situação: Ativo" e "Última atualização" não servem ao jogador (35) | Tirar da tela dele | pequena |
| C11 | Jogos | "MEUS JOGOS" e "JOGOS ABERTOS" em maiúsculas (05), fora do padrão | "Meus jogos", "Jogos abertos" | pequena |

## O que está bom e não deve ser mexido

- Rascunho salvo sozinho: recarreguei no passo 1 e o nome e a raça continuaram.
- A ajuda "?" em cada passo, o resumo do que raça e classe dão e a prévia "3 → 4" ao comprar vantagem.
- Pedido recusado explica o que fazer e tem "Pedir de novo" (71). A aprovação aparece sozinha na tela (72).
- Trocar de jogo no topo volta para as fichas do jogo certo (73).
- Impressão com escolha do que sai e "Economizar tinta" (49). Renascimentos e ascensões aparecem na folha (56).
- Com dados, companheiros e renascimento desligados pelo Mestre, o menu Dados e o companheiro somem da lista (77).
- A busca na lista aparece quando há muitas fichas.

## O que não vi

- **Tema claro:** só a janela Aparência (45). O print 82 tem "clara" no nome, mas saiu escuro. Tema Animus não visto.
- **Conta e jogo:** jogador banido do jogo, conta banida, envio de uma foto de verdade no perfil e no retrato.
- **Falhas:** sem internet, servidor fora do ar e telas de carregando.
- **Renascimentos anteriores:** é tela só do Mestre; usei o servidor direto para preparar o personagem e não avaliei a tela. O jogador vê os ciclos na impressão.
- **Companheiro:** vi a janela de criar do Mestre, mas criei pelo servidor. Não vi modelos prontos, porque o jogo não tinha nenhum.
- **Maga:** só na impressão; lançar magia é da outra parte da revisão.
- **Computador:** não refiz a criação inteira, só o primeiro passo.
- **Papel e PDF:** vi a folha na tela, não o arquivo gerado.
