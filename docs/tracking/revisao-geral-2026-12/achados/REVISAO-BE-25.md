# Tramela · 3a do BE-25: APROVADO

fd64ee5 + merge 8f83e66 (fix/be-acesso-ficha). Nenhum ajuste para o Cancela.
Provas feitas em cópia minha, com a branch já unida à fix/revisao-geral (6a6e2d6, com as partes do jogo). O merge sai sem conflito.

## O que foi atacado
- **Rota que escapou: nenhuma.** O teste dele tira as rotas do Spring. Instrumentei a recusa: as 23 chamadas de exigirParticipacao, em todos os serviços, foram atingidas. As três listas usam participaDoJogo e voltam vazias.
- **Partes do jogo (BE-24A):** repeti os 12 testes dele com as oito partes desligadas, 12 verdes. Nos métodos em comum o acesso vem antes de `partesDoJogoService`: quem saiu recebe o 403, nunca "está desligado neste jogo".
- **Mestre:** todas as leituras da ficha de um banido dão 200. Mestre que também é jogador, com esse papel banido ou excluído, continua lendo e gravando a própria ficha.
- **Admin** dono da ficha e removido do jogo: todas as leituras dão 200, como antes.
- **NPC revelado:** quem saiu recebe 403 nas leituras; participando, 200.
- **Participante aprovado:** nenhuma das rotas abertas ao jogador deu 403.
- **Ordem das recusas:** em comprar e conceder Insólitus o acesso passou para antes do 409 "já possui". Correto: antes, quem não era dono descobria o que a ficha tinha.
- **Listas:** mesmas consultas com 1 e com 6 fichas (minhas 4; lista do jogador 8, do Mestre 4).
- **Escopo:** só o pacote. Os dois testes antigos mudaram como declarado.

## Testes sobre o merge (um por vez, fila)
ForaDoJogo 12, PartesDoJogo 15, RegrasJogoController 6, FichaContrato 3, DoisPapeis 3, AuthorizationService 23, FichaAcoesSessaoConcorrencia 6, FichaOrigens 9: todos verdes. Sondas minhas: 12 + 6, verdes.
A SondaPapeis falhou na primeira rodada por erro meu (mock do envio de imagem sem url); corrigida, passou.

## Limites
- Não rodei a suíte inteira; fica para a integração.
- Na sonda do aprovado, 7 rotas pararam em 404 ou 409 por causa dos dados da sonda (registro já apagado por ela, item inexistente, vantagem repetida) e completar deu 400. Ela prova que o acesso não barrou, não o sucesso dessas oito.

## Já era assim, fora do pacote (sugestões)
1. Visibilidade de NPC (GET, POST, DELETE e PATCH global) responde 400 "apenas para NPCs" antes de conferir o Mestre. Quem é Mestre em outro jogo descobre se um id é ficha de jogador. Não vaza conteúdo nem grava.
2. JogoService.listarMeus ainda mostra o jogo a quem saiu (o Cancela também apontou). Decisão do dono.
3. DELETE da ficha e PUT status recusam com "somente o Mestre pode conceder XP", texto errado para essas ações.
