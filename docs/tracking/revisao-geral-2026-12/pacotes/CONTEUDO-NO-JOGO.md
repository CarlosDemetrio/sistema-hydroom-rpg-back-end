# FICHA BE-131 / FE-203 · Pôr as classes, habilidades e linhagens no jogo
Pedido (dono, 26/12 18:15): "ficaram boas e pode aplicar conforme for vendo eu vou mexendo". Antes: "já pode subir nos jogos existentes essas habilidades e classes", "atualiza os jogos já existentes".

**Resultado:** jogo novo e os jogos 2 e 4 têm as 38 classes e 456 habilidades; o Mestre muda qualquer uma pelas telas que já existem. Nada do que ele mudar é desfeito depois.

## Decisões (padrões do Orquestrador, todos configuráveis; o dono ajusta ao usar)
1. **As 12 classes do clã voltam no lugar das 12 de hoje, com o mesmo registro.** As 5 fichas que usam Guerreiro, Necromante e Fauno continuam com a classe. O nome do registro só muda se for preciso. Grupo: "Clã" (editável até ele dizer o nome). Qualquer raça.
2. **Guerreiro aparece duas vezes** (Atlas e clã) e o jogo não aceita nome repetido: o do clã fica "Guerreiro"; o outro vira "Guerreiro Atlas", habilidades junto.
3. **Classe só da raça** (BE-126): as 16 do mundo e Tecnomancer/Samurai aparecem só para a raça delas. Karzarcryer e Anakarys seguem sem classe própria: podem escolher as do clã. Raça sem nenhuma classe pode finalizar a ficha sem classe.
4. **Insólita** (Spiritia, Tecnomancer, Samurai): só o Mestre concede, e soma com a classe normal. Elaya, Horror e Nimbuz só cadastradas, "Em elaboração".
5. **Habilidades livres** (60 de Spiritia): qualquer personagem, 1 a cada 5 níveis. O número é configurável e a trava desliga.
6. **As 156 habilidades antigas** foram recusadas por ele: saem dos jogos 2 e 4 (exclusão lógica) só se nenhuma ficha usa e se estão iguais às de fábrica. A que ele alterou ou alguém usa fica, e aparece no relatório.
7. **Linhagens** (8 conjuntos, 69 habilidades): só o Mestre concede, a qualquer personagem. **Conteúdo privado e repositório público:** nada delas em código, teste, commit ou padrão de jogo novo. O sistema ganha só o mecanismo; o conteúdo entra nos jogos dele por importação, a partir de `local/`. O que é só do Mestre (`local/linhagens-*-so-mestre.md`) nunca chega ao jogador.
8. Custo por grau, por rodada e virtudes ficam no texto, como hoje.

## Critérios de aceite
1. Dado um personagem Atlas novo no celular, ao escolher classe, então vê as 4 do Atlas e as 12 do clã, cada uma com descrição e habilidades por nível, e não vê insólitas nem as de outra raça.
2. Dada uma ficha que hoje é Guerreiro, depois da carga ela segue Guerreiro, com os mesmos atributos, vida e itens; o que muda nos bônus aparece no relatório do ensaio.
3. Dado o Mestre numa ficha, ele concede e tira uma classe insólita e uma linhagem; o jogador vê o resultado e não consegue fazer isso.
4. Dado um personagem de nível 10, ele escolhe 2 habilidades livres; a terceira é recusada com o motivo. O Mestre muda o número ou desliga.
5. Rodar a carga duas vezes não duplica nem desfaz edição do Mestre.
6. Ensaio numa cópia do banco com relatório antes e depois.

**Não mudar:** telas de cadastro, contas da ficha, fluxo de compra de vantagens. **Fora daqui:** Sangue Real (BE-128).
**Fontes:** `mundo-*.json`, `spiritia-*.json`, `cla-*.json` nesta pasta; `CLASSES-DO-MUNDO.md`; BE-126 e BE-129 (partes B e C); uso em produção no fim do BE-129.
