# Análise: requisitos para aptidão (2026-12-25)
Pedido do dono: "cadê as regras para por aptidao? por exemplo, só pode ter prestidigitacao se tiver x e agilidade ou vantagem x"

## Como está
- AptidaoConfig não tem requisito. VantagemPreRequisito e ItemRequisito têm (atributo, nível, classe, raça, vantagem, aptidão; item também bônus).
- Na vantagem, tipos iguais valem como OU e tipos diferentes como E (FichaVantagemService.motivosDePreRequisitos). "Agilidade 10 OU vantagem X" não é possível.

## O que se quer
- Requisito opcional na aptidão, com grupos: precisa atender a TODOS os grupos; dentro de um grupo, basta UM. Exemplo: [vantagem Y] E [Agilidade 10 OU vantagem X]. Na tela, em frase que o Mestre entenda, sem falar em grupo nem lógica.
- Os mesmos tipos das vantagens. Dizer se vale usar os grupos também em vantagens e itens com a mesma peça de tela. O que já está configurado tem de continuar com o mesmo resultado.
- Sem o requisito, o jogador não gasta ponto na aptidão, e a tela diz o que falta ("Requer Agilidade 10 ou Mãos Leves"). Vale na criação, na subida de nível e na edição; o servidor confere sempre.
- O Mestre pode passar por cima, com aviso, como nas vantagens.
- Quem já tinha pontos e perdeu o requisito (ou o Mestre criou a regra depois) não perde pontos: fica marcado, com aviso, e só não gasta mais. Conferir como a vantagem trata isso e fazer igual.
- Bônus de aptidão que vem de classe, raça ou vantagem não depende do requisito.
- Pode ser desligado; jogo novo e existente começam sem requisito nenhum. Os pontos de aptidão continuam vindo só do nível.
- Sem ciclo impossível (aptidão A pede B e B pede A); excluir algo usado como requisito segue a regra atual de "em uso".
- Requisito que cita algo secreto (Insólitus) não revela o nome ao jogador.
- Duplicar, exportar/importar, versão das regras e as varreduras de teste incluem o que for novo.
- Um requisito de atributo olha a base ou o total? Seguir o que a vantagem faz hoje e dizer qual é.

## Saída
BE-64 (servidor) e FE-92 (telas) em docs/tracking/revisao-geral-2026-12/pacotes, formato da seção 6 de ~/.claude/MAESTRI.md. ddl-auto=update sem Flyway. Celular primeiro. Dizer conflitos com BE-61/62/63, FE-87 a FE-91. Não escrever código do sistema.
