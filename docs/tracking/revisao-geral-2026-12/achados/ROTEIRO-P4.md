# Roteiro do teste funcional da 4ª publicação (Vigia)

Servidor 6a92151c, telas da junção da 4ª, banco `ficha_p3` (os jogos da leva anterior já existiam: provam a troca de versão). Celular primeiro (390 px), os três temas por amostra, claro e escuro. Mestre e jogador em portais separados.

1. **Jogo antigo, sem moedas**: ficha antiga abre e salva; Mochila sem erro; em Moedas o Mestre cria as padrão com um toque.
2. **Moedas (Mestre)**: criar, renomear, mudar cor e valor, reordenar e desfazer (os valores voltam), excluir uma do meio (diz o que muda, em número) e uma em uso (recusa com motivo). Preço dos itens mostra a moeda certa.
3. **Dinheiro inicial**: em classe e raça; aviso ao fechar sem salvar. Ficha nova recebe; trocar de classe no rascunho não duplica.
4. **Carteira (jogador)**: ganhar, gastar, trocar, saldo insuficiente, "2,5" recusado, "1.000" aceito, extrato e páginas. Tocar em voltar durante o envio não conta duas vezes.
5. **Mestre dá e tira dinheiro** de vários ao mesmo tempo; o jogador vê sem recarregar.
6. **Usar item**: consumível e durabilidade, inclusive falhando e repetindo; nunca dizer que usou sem ter usado.
7. **Títulos**: dar do jogo e criar na hora (nome longo), escolher o que aparece, retirar; o Mestre vê no painel ao vivo. Seletores de classe e raça com a etiqueta "Título" e o texto "começa com o título". Título não aparece como vantagem comprável.
8. **Criação e login**: altura 172, 1,72 e 1.72 viram 1,72 m, também na faixa da raça e com Enter; dois toques rápidos no passo 3; login recusado com `?codigo=` mostra o código.
9. **Sem servidor**: tela comum mostra o erro em cerca de 15 s, com "Tentar novamente"; nada de "Erro 503" cru; o aviso não cobre botão.
10. **Não quebrou**: criar ficha do zero até o fim, subir de nível, comprar vantagem, sessão com vida e essência, NPC escondido e revelado, anotação, tema.

Entrega: por item, passou ou não, com print. Separar o que **impede publicar** do resto.
