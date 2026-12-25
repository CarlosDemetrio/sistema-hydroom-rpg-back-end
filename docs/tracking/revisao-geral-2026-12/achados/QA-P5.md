# QA - Vigia · quinta leva · telas 4b76911 (:4211), servidor 186ab399 (:8091), banco ficha_p3 · 390 px

## Impede publicar
**Nada.** Os 12 itens passaram.

## Atenção na publicação (não são falha)
- Publicar telas e servidor juntos (o commit e467ab8 pede).
- A tela solta "Habilidades" do jogador saiu do menu; a rota antiga leva a Minhas fichas. É intencional (e467ab8).
- A conta ADMIN, sem participar do jogo, lê os avisos pela API (GET /api/v1/jogos/1/mural = 200), embora receba 403 no jogo. Jogador de fora recebe 403. Confirmar com o dono se o ADMIN deve ler.

## Por item
| # | Item | Resultado e prova |
|---|---|---|
| 1 | Mural, Mestre | PASSOU: publicar (toque duplo cria um), fixar, editar, apagar com confirmação |
| 2 | Mural, jogador | PASSOU: aviso ao vivo sem recarregar, "Novo", menu com 2 que some ao ler, sem ações de Mestre |
| 3 | Mural, rede lenta | PASSOU: sair antes de carregar mantém "1 aviso novo"; voltar durante o envio mantém o diálogo, sem "Descartar" |
| 4 | Outra conta, HTML | PASSOU: jogador de fora 403; HTML e script aparecem como texto (ver nota do ADMIN) |
| 5 | Habilidades na ficha | PASSOU: da lista, própria, editar a própria, tirar de cada tipo com confirmação |
| 6 | Usar na Sessão | PASSOU: toque duplo gasta uma vez; Desfazer devolve; "Falta essência, você tem 3"; sem rede e resposta perdida sobem uma vez só |
| 7 | Desligar partes | PASSOU: Habilidades some da ficha, Sessão (ao vivo) e cadastro no menu; Essência some da ficha, Sessão, painel e do custo; religar traz tudo |
| 8 | Cadastro do Mestre | PASSOU: custo grava; editar o dano não apaga o custo; Enter no Nome salva |
| 9 | Excluir em uso | PASSOU: Mestre vê "2 fichas (Bran P4 e Ogro Escondido)"; jogador recebe 409 sem nomes nem número, com o NPC escondido |
| 10 | Diário | PASSOU: jogador vê só a liberada e a dele (tela e API) |
| 11 | 844x390 | PASSOU: Vida 1/3 e a barra visíveis sem rolar. Os botões −/+ de Vida ficam abaixo, precisam rolar (11-deitado.png) |
| 12 | Fumaça | PASSOU: ficha nova até concluir, dano e cura, ganhar 1 Ouro, XP com nível 2 ao vivo |

## Limites
- Rede por repassador meu (:4212), derrubado. Nenhuma suíte rodada.
- Amostra a 1440 e tema claro: **não fiz** nesta rodada.
- Parte dos avisos usados para testar foi criada pela API como Mestre; o do NPC em item 9 também passou pela API na conferência do jogador.

## Banco (ficha_p3)
Partes todas ligadas e NPC "Ogro Escondido" visível de novo. Segundo Jogador foi desbanido para o item 4 e banido outra vez. Ficaram: avisos "P5", habilidades "Golpe/Cara/Livre P5" (Golpe e Cara no Bran, Golpe no Ogro), a própria "Propria dois" no Bran, anotações "Segredo P5" e "Liberada P5", ficha "Fumaca P5" (nível 2) e o rascunho "Rep P4".

Prints: achados/prints/3b/p5/

## Ensaio da troca (Orquestrador, 25/12, 04:55)
Banco PostgreSQL 16 criado por 033ab2f2 (a versão no ar) e aberto direto por 186ab399: ficha e jogo antigos respondem 200, conta nova entra PENDENTE, moedas padrão, mural e habilidades funcionam, uso repetido cobra uma vez, 0 ERROR no log, uma lista alargada sem falha.

Decisão: o ADMIN ler o mural fica como está; é a conta do dono do sistema.
