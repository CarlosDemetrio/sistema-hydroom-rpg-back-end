# UX do jogador, parte 2: a ficha aberta (28/12/2026)

Telas f1014ec0 e servidor 7fa2ff68, em banco próprio. Usei como jogador: celular de 390 com toque primeiro, depois 1440, com uma segunda sessão de Mestre no mesmo jogo.
Personagens: rascunho, nível 1, nível 16 com 5 renascimentos e 4 ascensões, maga, dono de companheiro, morto, NPC e ficha de colega.
Prints em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/ux2-prints/`; o nome do arquivo está em cada linha.

## Para o dono

1. Depois de finalizar, o jogador ainda pode tirar pontos de um atributo ou aptidão e pôr em outro, quando quiser. O Mestre não tem onde travar.
2. Pegar um item nunca mexe no dinheiro: com 0 de Ouro, peguei uma espada de 5 Ouro, e nada perguntou se comprei ou ganhei.
3. O Mestre não escolhe se o jogador pode pegar item, dar dinheiro a si mesmo ou curar tudo sozinho. Hoje pode sempre.
4. Personagem morto continua podendo ser editado e receber item.
5. Vantagem que diz "Requer Raciocínio 10+" é vendida a quem não tem isso.
6. Uma foto que já está na galeria não pode virar o retrato. É preciso enviar a mesma foto de novo.
7. Na lista de itens, 190 dos 302 são "Só o Mestre" e aparecem misturados aos que o jogador pode pegar.
8. O dano da arma, da magia e da habilidade é só texto: não dá para tocar e rolar.
9. O jogador não escolhe quais aptidões ficam à mão na Sessão.
10. Ao adicionar uma condição, só aparece o nome. O que ela faz, só se descobre depois de aplicar.

## Tabela A: escolhas do jogador que faltam

| Tela | Hoje | Deveria | Tamanho | Decisão do dono? |
| --- | --- | --- | --- | --- |
| Mochila, adicionar item (`m-escolhe`, `m-poe`) | O preço aparece, mas o item entra sem mexer no dinheiro. Só a aba Kits avisa "O dinheiro não é descontado" (`m-kits`) | Escolher "Comprei" (desconta e vai para o Extrato) ou "Ganhei". Sem saldo, dizer quanto falta | Médio | Sim |
| Diário, imagens (`img-aberta`) | "Avatar" só se escolhe ao enviar (`img-enviar-b`). Depois, a imagem só tem Excluir e Editar título | Botão "Usar como retrato" na imagem aberta | Pequeno a médio | Não |
| Sessão, Para rolar (`390-forte-sessao`, `1440-sessao`) | As aptidões à mão são as últimas usadas ou as maiores: 2 no celular, 4 no computador. A lista fica só naquele aparelho (só lido no código) | Marcar favoritas, guardadas na ficha. Sem favoritas, fica como hoje | Médio | Não |
| Sessão, dano (`390-novato-sessao`, `escuro-sessao`, `s-hab`) | "Dano mágico 1D3" e "2d6 de dano" são texto. Na mesa, com rolagem livre, a pessoa monta os dados à mão (`mesa-dados`) | Tocar no dano abre os dados já montados. O resultado continua sem mudar a ficha | Médio | Não |
| Sessão, adicionar condição (`s-cond`) | Só nomes. O toque já aplica, e o jogador não escolhe por quantas rodadas | Mostrar o que cada uma faz e quanto dura antes de aplicar, com a duração ajustável | Pequeno | Não |
| Prospecção, usar dado (`s-prosp-usar`) | Pergunta "Usar 1 d3?" e avisa que só o Mestre devolve | Campo opcional "Para quê?", que aparece no histórico | Pequeno | Não |
| Habilidades (`390-forte-sessao`, `p-hab-acoes`) | A ordem é fixa | Pôr as preferidas no alto. Fazer junto com ESCOLHA-HABILIDADES | Pequeno | Não |

## Tabela B: falta o Mestre configurar ou desligar

Conferi em Regras do jogo e no código: nenhuma destas opções existe. Em todas, jogo existente fica como está até o Mestre mudar.

| Tela | Hoje | Deveria | Tamanho | Padrão: jogo novo / existente | Decisão do dono? |
| --- | --- | --- | --- | --- | --- |
| Editar personagem (`ativa-editar`) | Em ficha ativa, a tela diz "Para subir um, diminua outro" e deixa. O servidor aceitou trocar 1 ponto de Força por Intuição e tirar 1 ponto de aptidão | "O jogador pode redistribuir pontos depois de finalizar": sim ou só o Mestre | Médio | Só o Mestre / livre | Sim |
| Adicionar item | A raridade é o único controle: ou o jogador pega de graça, ou não pega | "Como o jogador pega item": livre, pagando ou só o Mestre | Médio | Livre, com "Comprei ou Ganhei" / livre | Sim |
| Dinheiro (`m-ganhar`, `ganhou-ouro`) | O jogador soma qualquer moeda a si mesmo. Fica no Extrato | "O jogador pode somar dinheiro": sim ou não. Gastar e trocar continuam livres | Pequeno | Sim / sim | Sim |
| Curar e Curar tudo (`s-mais`, `curartudo`) | O jogador enche a própria vida a qualquer hora. A pergunta antes existe e é clara | "O jogador pode curar tudo": sim ou não. Curar um valor continua livre, porque a mesa precisa disso | Pequeno | Sim / sim | Sim |
| Itens "Só o Mestre" (`m-adicionar`) | O jogador lê nome, preço e efeito especial de todos os itens raros do jogo | "Mostrar aos jogadores os itens que só o Mestre dá": sim ou não | Pequeno | Não / sim | Sim |
| Número da sorte (`p-sorte`) | O jogador troca quando quiser | Trava opcional depois da primeira escolha | Pequeno | Livre / livre | Sim, prioridade baixa |

Já existe e funciona, não precisa criar: quem põe habilidade, passar itens entre jogadores, recuperar vida ao subir de nível, condição que o jogador pode aplicar, raridade que o jogador pode pegar, rolagem livre na mesa e desligar partes inteiras da ficha.

## Tabela C: problemas de uso

| Tela | O que acontece | Conserto | Gravidade |
| --- | --- | --- | --- |
| Personagem morto (`morto-acoes`, `morto-salvar`, `morto-mochila`) | Editar, Equipar, Usar e Adicionar item continuam lá. Direto no servidor, como jogador, consegui mudar nome e atributos e adicionar item. Pela tela, só abri a edição e toquei em Salvar sem mudar nada | Ficha morta ou abandonada só para leitura do jogador, na tela e no servidor. Diário continua aberto | Alta |
| Comprar vantagem (`v-uma`, `v-memoria`) | Memória Fotográfica diz "Requer Raciocínio 10+". A maga tem 5 e comprou por 10 pontos. Saque Rápido e Saúde de Ferro também têm o requisito só no texto | Cadastrar o requisito de verdade nas vantagens que o citam. Em jogo existente, avisar o Mestre em vez de mudar sozinho | Alta: depois de finalizar, só o Mestre desfaz |
| Adicionar item (`m-adicionar`) | 302 itens numa lista só, 190 trancados | Abrir em "Posso pegar", com "Todos" ao lado | Média |
| Adicionar habilidade (`hab-lista`) | Diz "Este personagem já tem todas as do jogo", mas a ficha mostra outras em "Próximas" | "Nenhuma disponível agora. As próximas chegam com o nível." | Média |
| Ficha, habilidades (`forte-personagem`, `p-hab-acoes`) | O texto inteiro de cada habilidade fica sempre aberto, e a tela fica muito comprida | Mostrar nome, efeito e custo. O texto abre no toque, como na Sessão | Média |
| Membros no nível 1 (`dano-previa`, `s-dano`) | Com vida 2, cinco dos sete membros mostram "0 de 0 · Sem vida própria" e tomam a tela | Juntar os sem vida própria numa linha só | Média |
| Passar item (`passar-padrao`, `passar-3`) | A quantidade já vem com tudo (3 de 3), e depois de passar não há desfazer | Começar em 1, com "Tudo" ao lado | Média |
| Ficha de colega (`colega`) | Aviso vermelho "Acesso negado" junto da tela que já explica | Deixar só a tela | Baixa |
| NPC sem imagem (`npc`) | Nome no alto e o resto da tela vazio | "O Mestre ainda não mostrou imagens." | Baixa |
| Faixa de baixo da Sessão (`390-novato-sessao`) | Com o cartão de Vida à vista, a essência fica solta, com um vazio à esquerda | Alinhar à esquerda | Baixa |
| Faixa da mesa no celular (`mesa-faixa`) | "Nenhuma jogad…" aparece cortado, com espaço sobrando à direita | Usar a largura toda | Baixa |
| Glória (`forte-gloria`) | "Nenhum feito neste ciclo." não diz como se ganha | Completar: "O Mestre registra os feitos." | Baixa |

## O que está bom e não deve ser mexido

- Tocar num número mostra de onde ele vem (`f-atributo`).
- A compra de vantagem mostra o antes e o depois (`v-uma`).
- Subir de nível em passos, com o que mudou no alto (`d1`, `d2`).
- Dano com o desenho do corpo e "−1 vida" para desfazer (`dano-feito`).
- Chamada do Mestre: aparece em qualquer aba, "Rolar" fica a um toque, e há dado físico, "Agora não" e "Ver a ficha" (`chamada-mochila`, `chamada-janela`, `chamada-resultado`).
- "Quero rolar", com cancelar (`quero-rolar`).
- "Já pode renascer. Quem faz isso é o Mestre." (`niv31-personagem`).
- "Tirei 20" com desfazer (`forte-20b`).
- Escolher qual título aparece, ou nenhum (`p-titulos`).
- Passar item: chegou ao outro personagem com a tela dele aberta (`colega-recebeu`).
- Em 360 de largura, Sessão, Ficha, Vantagens e Diário não rolam para o lado.

## O que não vi

- Renascer e ascender por dentro: quem faz é o Mestre. Vi só o que o jogador enxerga.
- Terceiro passo de subir de nível até o fim.
- Dano aplicado pelo Mestre na mesa, resultado de dado físico enviado e mesa com várias pessoas ao mesmo tempo.
- Glória com feitos, influência e condição posta pelo Mestre.
- Desfazer o uso de item, item próprio criado pelo Mestre e item quebrado.
- Habilidade própria salva e editada depois: vi só o formulário (`hab-criar`).
- Pastas do Diário com anotações dentro e troca de retrato já existente.
- Ficha impressa e uso sem internet. Na Mochila com falha, vi só o aviso de demora (`erro-mochila`), não a mensagem final.
- Janelas em 1440: vi as abas, não cada janela. No escuro, só a Sessão da maga.
- Jogador sem personagem: não tem ficha para abrir e ficou fora desta parte.
