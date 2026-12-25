# BE-39 · NPC visível (`98222229`) — PERMISSÃO APROVADA, 1 ajuste já decidido

Não achei caminho por onde o Jogador veja mais que nome e imagem de NPC travado, nem dado de NPC escondido ou de outro jogo.

## Falta para fechar
1. **Trocar o avatar avisa quem vê o NPC** (sua decisão 3, ainda não está no commit). `Eventos.java`, `mudancaNaFicha`: hoje só `FICHA` e `ESTADO` chegam ao Jogador. Avisar **só quando a imagem é AVATAR**, sem texto: se a galeria também avisar, o Jogador descobre que o Mestre mexeu nela.

## Recomendo na mesma volta (não bloqueia; já era assim antes)
2. **A lista do Jogador ainda faz 2 consultas por NPC.** O avatar sai numa consulta só, como pedido, mas `enriquecerComVisibilidade` (`FichaController.java`) chama `temAcessoUsuarioAtual` a cada NPC. Medido: 1 NPC = 9 consultas, 5 = 17, **20 = 47**. Na lista de NPCs do Mestre são 5 em qualquer tamanho. Saída: buscar de uma vez os ids liberados ao jogador.
3. **O 403 de NPC escondido confirma que ele existe:** "você não tem acesso às estatísticas deste NPC", até para quem é de outro jogo; id inexistente dá 404. Não sai nome nem dado. Fechar isso é responder 404 ou uma mensagem neutra.
4. `NpcVisivelIntegrationTest.gravar` escreve JSON na pasta temporária a cada execução. Serviu à entrega; tirar do teste.

## O que conferi
- **Varredura como Jogador:** 786 pedidos cobrindo as rotas da API e todos os métodos, com NPC travado e escondido, procurando descrição, nome do escondido e título de imagem. Nada vazou. Nas rotas da ficha, só `GET /fichas/{id}` do travado responde 2xx. Ficaram fora da varredura: eventos, logout e as duas rotas de sair do jogo. O corpo era genérico, então parte das gravações pode ter parado na validação; nas de ficha, conferi a permissão no código.
- **Imagens do travado:** avatar e miniatura 200; galeria 403; avatar do escondido pedido pela ficha do travado 403.
- **Pendente, banido e Mestre de outro jogo:** 403 em ficha e imagem; lista vazia.
- **Mudança de estado:** retirar a liberação volta a travar; esconder fecha ficha e avatar; excluir dá 404.
- **Filtros da lista** não revelam raça nem nível: o NPC aparece com qualquer filtro (já era assim).
- **Avisos ao vivo e exportação (leitura do código):** o aviso leva ids e tipo, sem nome nem número; exportar é só do Mestre e não leva fichas.
- **Kit inicial**, que entrou depois da base do autor: usa a leitura do inventário, que recusa NPC ao Jogador.
- Os 5 testes do autor passam. Junta sem conflito com `fix/revisao-geral` e com `fix/be-itens-uso`.

## Para saber
- Administrador que não participa do jogo passa a abrir o NPC travado (nome e imagem); antes era 403.
- Publicar só com o FE-64, como você já decidiu.

Sonda: `pendulo-PenduloNpcTest.java.txt`.
