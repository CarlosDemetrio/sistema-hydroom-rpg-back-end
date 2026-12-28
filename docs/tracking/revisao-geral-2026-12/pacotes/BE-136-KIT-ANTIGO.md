# PACOTE BE-136 / FE-208 · Kit antigo vira os itens de dentro, e gastar fica à vista

Queixa do dono (28/12): "hoje ele não consegue gastar nem uma ração".
Causa lida em produção: jogo criado antes dos kits (tabela `kit_config` vazia nele) tem o item de catálogo "Kit de Aventureiro", um item só, propriedades "mochila, ração 10 dias, corda, archote". A ficha tem 1 kit e nenhuma ração; "Gastar 1" jogaria o kit inteiro fora.

## Servidor (branch feat/be-kit-antigo, a partir de ensaio-13)
1. Carga única por jogo na subida, no molde de `ConteudoProntoRunner` (marca própria em `Jogo`, um jogo por transação, segunda subida não faz nada). Só em jogo que tem o item de catálogo com nome "Kit de Aventureiro", propriedades iguais às de fábrica (`kits-da-primeira-versao.json` e o que o acompanha) e não editado:
   a. jogo sem nenhum kit recebe os kits de `kits-padrao.json`, criando só item de catálogo que faltar;
   b. em cada ficha não excluída, o kit antigo sai e entram as peças: Mochila 1, Saco de Dormir 1, Pederneira 1, Cantil 1, Tocha 2 e Ração de Viagem **10** (é o que o item prometia), vezes a quantidade de kits. Corda só se o catálogo do jogo já tiver. Peça que a ficha já tem soma na quantidade, sem passar por cima de notas, desgaste ou efeito próprio: nesse caso cria outra linha. Kit com nota, efeito próprio ou nome mudado: não mexer;
   c. Mochila entra equipada se o kit estava equipado e não houver outra mochila em uso;
   d. kit inicial de classe que apontava para o item antigo passa a apontar para o KitConfig ou para as peças, como os jogos novos;
   e. o item antigo de catálogo sai (soft delete) só se nada mais o usar.
2. Ficha morta ou abandonada também recebe as peças (só troca a forma do que já tinha). Carga e peso recalculados. Log com contagem, sem nome de personagem.
3. Teste primeiro: os casos a a e, a segunda subida, o jogo novo intacto e o kit com nota intacto.

## Tela (branch feat/fe-gastar-a-vista, a partir de fix/fe-juncao-13)
1. No cartão da mochila (celular) e na linha (computador), item guardado com quantidade maior que 1 OU consumível mostra "Gastar 1" sem precisar abrir o detalhe. Se já houver "Usar" ali para consumível, manter um botão só. Com desfazer, como hoje. Rascunho, morta e quem não edita: não aparece. Rascunho: no detalhe, uma linha "Finalize a ficha para gastar itens." no lugar do sumiço calado.
2. Item com quantidade 1 que não é consumível continua só no detalhe (gastar uma espada por engano, não).
3. 390 px, alvo de 44 px, claro e escuro. Specs da mochila.

Não mudar: regras de gastar, passar e desgastar; jogos novos; textos fora daqui. Kit novo continua entrando pelo Adicionar.
