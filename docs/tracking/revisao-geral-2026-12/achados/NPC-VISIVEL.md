# Clepsidra · NPC visível a todos, sem estatísticas liberadas (fix/fe-juncao-4 + qa-r4.jar)

**"Ficha indisponível" não quebra a regra do nome: a ficha não abre de propósito. O que falta da regra do dono é a imagem (e "título" não existe no sistema).**

## O que o Jogador vê (reproduzido a 390 px)
| Onde | Resultado |
|---|---|
| Lista | Card "NPC Alfa", "NPC", "Humano · Guerreiro", cadeado "O Mestre ainda não liberou esta ficha". Sem imagem. |
| Toque no card | Nada: não é botão, nenhum pedido sai. |
| Link direto | "Ficha indisponível" + aviso "Acesso negado: você não tem acesso às estatísticas deste NPC." |

## Servidor ou tela
- **Link direto: 403 do servidor** em `/fichas/{id}` e `/fichas/{id}/resumo` (`FichaService.java:1217`, `FichaResumoService.java:167`). A tela só traduz (`ficha-detail.component.ts:955`).
- **Card travado: a tela**, de propósito (`fichas-list.component.ts:116` e `:297`, `jogadorTemAcessoStats === false`).
- **Imagem: servidor.** `/fichas/{id}/imagens` e o arquivo dão 403 a todo Jogador em NPC, **mesmo com as estatísticas liberadas** (`FichaImagemService.java:298-308`, usado por `localizarArquivo`, `:208`). Além disso `FichaResponse` não leva imagem (`FichaController.java:583`) e o card não desenha nenhuma (`fichas-list.component.ts:161`).
- **Título:** não há esse campo na ficha nem na resposta. Precisa o dono dizer o que é.

## Correção menor (não fiz)
Só para a imagem; o 403 da ficha e o card travado ficam como estão.
1. `FichaImagemService.localizarArquivo`: liberar ao Jogador que participa do jogo **só o arquivo do AVATAR** de NPC `visivelGlobalmente` ou com `FichaVisibilidade`. Lista, galeria e escrita continuam só do Mestre.
2. `FichaController.enriquecerComVisibilidade`: devolver o id do avatar (ex.: `avatarImagemId`) no `FichaResponse`.
3. `fichas-list.component.ts` (`#dados`): desenhar a miniatura quando houver.

Testes que provariam: Jogador baixa o avatar de NPC visível (200), não baixa imagem da galeria nem avatar de NPC escondido (403).

## Vale o dono saber
- A lista manda ao Jogador raça, classe, gênero, índole, presença e situação ("Rascunho" aparece no card) do NPC travado. A regra guardada é "só nome, título e imagem"; hoje sai mais que isso (`FichaController.java:583`, só zera nível, XP, renascimentos e descrição).
- Não testei com imagem de verdade (envio depende do armazenamento externo); o 403 foi medido na rota de listar, o do arquivo eu li no código.

Nada de código alterado. Meus processos e o container `clepsidra-pg` encerrados.
