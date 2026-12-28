# PACOTE BE-150 / FE-220 · Do NPC, o jogador só vê nome e imagens
Dono, 28/12: "ao aparecer um npc numa cena, os players vêem apenas o nome e as imagens. jamais atributos ou qualquer coisa assim".
Hoje: por padrão sai nome e avatar (`FichaResponse.soNomeEImagem`). Mas (a) o Mestre pode liberar a ficha inteira a um jogador (`FichaVisibilidade`), e (b) a galeria do NPC é só do Mestre.

## Servidor (branch feat/be-npc-so-nome, a partir de ensaio-13)
1. A liberação deixa de abrir números: para quem não é Mestre do jogo nem ADMIN, NPC é sempre nome e imagens, com ou sem linha em `ficha_visibilidades`. A tabela e os dados ficam. A liberação individual passa a servir só para mostrar nome e imagens de um NPC escondido àquele jogador.
2. Além de nome e imagens, nada: sem título, nível, raça, classe, descrição, vida, estado, tags ou dono. Id e o que a tela precisa para funcionar (jogo, isNpc, em cena) podem ir.
3. Galeria: jogador que vê o NPC vê as imagens dele. Campo novo opcional em `FichaImagem`, `soDoMestre`, nulo = mostra. O Mestre marca por imagem; a marcada não sai em lista, arquivo, miniatura, contagem nem aviso de mudança. Texto da imagem (título) não vai ao jogador.
4. **Conferência por todos os caminhos**, com teste que percorre todas as rotas GET do sistema que recebem id de ficha, imagem, jogo ou conflito, como jogador, com um NPC visível de números marcados e únicos: nenhum desses valores pode aparecer no corpo. Inclua resumo, atributos, vantagens, habilidades, itens, histórico, lista de fichas, painel, cenas, conflitos, busca, anotações, exportação, companheiro, avisos em tempo real e mensagens de erro. O que vazar, feche e liste na entrega.
Exceção que fica: companheiro do PRÓPRIO jogador continua aberto a ele, como hoje.

## Telas (branch feat/fe-npc-so-nome, a partir de fix/fe-juncao-13)
1. Jogador, ao tocar no NPC: nome e as imagens, com ampliar e passar. Nenhum número, nenhuma aba vazia, nenhum "bloqueado".
2. Mestre: a janela de visibilidade troca "ver os números" por "quem vê o nome e as imagens"; na galeria do NPC, "Só para o Mestre" por imagem, com apoio curto. Ajuda ajustada só se o texto existente ficar errado.
3. `npcs/` está com o FE-17: não tocar ali; se precisar, pare e relate. 390 px, claro e escuro.

Não mudar: pôr e tirar de cena, esconder e mostrar NPC, conflito, o que o Mestre vê.
