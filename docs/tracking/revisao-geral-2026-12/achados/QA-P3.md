# QA - Vigia · último teste antes de publicar · tela c59b380 (:4211), servidor :8091 (banco novo) · 390 px

**Resultado: nada impede publicar.** Os seis itens passaram. Há um ponto em que o comportamento difere do pedido (entrada após aprovação) e uma melhoria.

Prints em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/ (vg-p3-*).

## Impede publicar
Nada encontrado.

## Para o dono decidir (não impede)
**A conta aprovada não entra sozinha.** Depois de o admin aprovar, a tela "aguardando liberação" ficou parada por 40 s; entra ao tocar em "Verificar de novo" (testado como Mestre e como Jogador). Pelo código, é proposital (sem relógio, para uma conta pendente não manter o servidor ligado) e a própria tela manda tocar no botão. Ela também confere ao voltar à aba depois de 5 min; isso li no código, não testei. Se a expectativa era entrar sem toque, é mudança de comportamento.

## Melhoria
**Altura em metros aceita "172" como 20,00 m.** Criação > passo 1. O campo mostra "de 1,50 a 2,00 m" e um aviso amarelo, a revisão repete "Fora do que a raça permite: altura", e "1,72" grava certo. Quem pensa em centímetros pode errar. Não testei se "Concluir" aceita o valor fora da faixa. vg-p3-altura.png

## Resultado por item
| # | Item | Resultado |
|---|---|---|
| 1 | Conta nova cai em "aguardando aprovação" | PASSOU |
| 1 | Admin aprova como Mestre e como Jogador | PASSOU; entra com um toque em "Verificar de novo" (ver acima) |
| 1 | Conta recusada é avisada (na tela aberta e no novo login) | PASSOU: "Sua conta foi bloqueada pelo administrador." |
| 2 | Mestre cria jogo, Jogador pede, Mestre aprova, ficha concluída com aparência | PASSOU; a tela do Jogador se atualiza na aprovação |
| 3 | QA-PESO-VOLTAR A (aviso de peso ao vivo) | PASSOU: aparece, some ao desligar, volta ao religar, acompanha −5 para −6 |
| 3 | B (voltar com menu ou lista abertos) | PASSOU: ações da ficha, do cartão, de pasta e de atributo, menu do usuário, menu lateral, seletor de jogo, lista de Raça, "Passo 1 de 5" |
| 3 | C (Diário, segundo voltar na pergunta de descartar) | PASSOU: cada voltar fecha uma camada, texto fica |
| 3 | D (lista dentro de diálogo) | PASSOU: Nova faixa e Adicionar item |
| 3 | Texto ao banir, com UM jogo | PASSOU: texto na tela, "Copiar" copia título e texto |
| 3 | Texto ao banir, com DOIS jogos | PASSOU |
| 3 | Conta bloqueada com "Nova anotação" aberta | PASSOU: vai ao login com o motivo, texto e "Copiar" |
| 3 | Vida antiga ao reabrir a Sessão | PASSOU: aparece com "Atualizando…" até o servidor responder; um −1 tocado nesse instante saiu certo |
| 4 | Menu de passos: 2, 4, 2, 5, 4, com e sem mudança por gravar | PASSOU |
| 4 | Voltar um passo por vez | PASSOU: 4 > 3 > 2 > 1 > Minhas fichas > Jogos (segue a ordem dos passos, não a das visitas) |
| 4 | Sair da criação com mudança por gravar | PASSOU: pergunta "Sair da criação?" |
| 5 | Vida e essência ao vivo entre Mestre e Jogador | PASSOU (até 2 s) |
| 5 | Peso e aviso ao vivo | PASSOU |
| 5 | Sem rede e de volta | PASSOU: "Sem conexão · 2 guardadas", fechei e reabri, chegaram uma vez só (0 > 2), fila vazia |
| 6 | Escama, Runa, Animus, claro e escuro | PASSOU: sem rolagem lateral nem texto abaixo de 4,5:1 nas telas medidas |

## Como testei e limites
- Contas do login falso: admin, mestre, jogador e jogador2, todas novas no banco. O admin agiu pela tela.
- O peso foi desligado e religado pela API (com o Mestre logado); o resto das ações de Mestre e admin foi pela tela. "Copiar" foi conferido interceptando a área de transferência.
- Rede lenta e sem rede por um repasse meu (:4212), já derrubado. Não é Wi-Fi de celular.
- "Voltar" é o do navegador do portal, não o gesto de um aparelho.
- Temas: medidas em Sessão, Ficha, Mochila, Diário, jogo do Mestre, Regras, Usuários, criação passo 1 e login. Diálogos abertos não foram medidos.
- Não testado: remover (em vez de banir) com diálogo aberto; F5 sem rede.
- Itens iniciais, desvantagens e NPC escondido: fora desta leva.

## Dados deixados no banco de teste
Jogos "VIGIA P3" (ficha "Ayla P3", Placa Completa na mochila, penalidade da faixa alta em −6) e "VIGIA P3 B". jogador2 ficou recusado. Portais criados por mim e abertos: "Vigia Mestre", "Vigia Admin", "Vigia Quatro".
