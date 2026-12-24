# 3a do BE-24A · PARCIAL (parei por contexto; outro revisor termina)
Branch fix/be-partes, worktree /private/tmp/claude-501/s/713755736772/scratchpad/wt-be24a. Sem veredito final.
Lido: 74b2c62..b845c0b (main: serviços, controllers, modelo, cópia; NÃO li os testes novos). Não rodei teste nenhum (merge aberto na hora).

## AJUSTE obrigatório (já mandado ao Comporta; conferir se entrou)
- service/FichaService, validarSaldoDeAtributoEAptidao (usado por completar, ~linha 548): chama validarPontosAptidao sem olhar APTIDOES. Parte desligada + rascunho com aptidão acima do saldo não conclui, e PUT /aptidoes dá 422. Correção: só validar se partesDoJogoService.ligada(jogoId, APTIDOES). O Comporta já escrevia o teste; disse que faz em commit próprio, depois do merge.

## Conferido
- Jogo sem linha de regras: TUDO; sobrecarga de recalcular delega com TUDO; RegrasSessao segue true/true. Contas iguais.
- Desligar/religar: nada apagado pelas regras do pacote. recalcular() grava aptidões sempre (o List.of() é só em validarERecalcular, que é validação).
- Permissão: PUT e efeito com @authz.isMestreNoJogo; GET com participante APROVADO; importar confere Mestre do jogo dentro do serviço (verificarAcessoMestre).
- Exportar/importar/duplicar levam as regras; arquivo sem o campo não mexe; arquivo com tudo ligado religa (declarado na entrega).
- semParcelas trata essência nula.
- Front atual: com AMEACA desligada, ficha-header.component.ts:72 `resumo().ameacaTotal.toString()` quebra (fix/revisao-geral). fix/fe-ficha-casca não tem isso. Só desliga por API ou importando: publicar juntas.
- Observação (não pedida no pacote): RESTAURAR e resetar-estado zeram dano dos membros mesmo com DANO_MEMBRO desligado.

## Falta
1. Merge com fix/revisao-geral: conflito em service/FichaItemService.java (somar os dois campos: partesDoJogoService e formulaEvaluatorService). Conferir a resolução e se o que veio do merge (BE-3 bloco 3, carga BE-23) trouxe leitura de essência/aptidão/peso ou validação sem olhar a parte.
2. O Comporta vai retirar uma asserção antiga de teste (diz que o BE-3 passou a aceitar quem já devia pontos): conferir que não esconde defeito.
3. Ler os testes novos contra a lista do pacote (cada chave desliga e religa) e rodar um por vez por scripts/qa/um-teste.sh: PartesDoJogoIntegrationTest, RegrasJogoControllerTest, FichaItemServiceIntegrationTest, FichaServiceIntegrationTest.
4. Não conferido: leituras de ficha que devolvam ameaça/essência/membros fora de resumo, preview e estado-combate; 400 para chave desconhecida no PUT; DESFAZER de ação MEMBRO com DANO_MEMBRO desligado.
