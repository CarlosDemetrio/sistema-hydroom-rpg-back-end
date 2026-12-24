# Ferrolho · 3a do BE-33 (b48761a) e do BE-34 (2c35ce8)

**APROVADO os dois.** Branch fix/be-config-ids. Nenhum ajuste obrigatório.

## Provas (cópia minha em 2c35ce8)
- Uma execução: 134 testes, 0 falhas. Log: /private/tmp/claude-501/s/812996225036/scratchpad/be33b.log
- Execução anterior, em b48761a, com 51 erros: culpa de um teste meu que gravava de verdade no H2 e quebrou a preparação de FichaVantagemServiceIntegrationTest e ProspeccaoServiceIntegrationTest. Sem ele, as duas passam (39 e 12). Log: be33.log, mesma pasta.
- Suíte geral não rodada. Os 712 e 538 testes são do Cadeado; conferi os totais nos logs dele, não repeti.

## BE-33
- **Id que escapou:** nenhum. Varri todos os DTOs de entrada e todas as buscas por id. Na ficha, 25 pedidos com id de outro jogo, todos recusados. Um deles (PUT prospeccao) caiu por corpo inválido no meu teste; nesse vale a leitura: FichaVidaService:447 só busca linha da própria ficha.
- **Nada gravado na recusa:** PUT de vantagem, aptidão, item e dificuldade de NPC muda o registro antes de conferir. Provei com cada pedido na própria transação: 404 e o nome não mudou. O teste do Cadeado não cobre isso, pois roda numa transação só.
- **Citado excluído, do próprio jogo:** 404 (categoria, tipo de aptidão, atributo).
- **Efeito pelo endereço de outra vantagem:** 404, efeito continua lá.
- **400/422 → 404 contra a tela:** nenhuma tela decide por 400 ou 422 nesses pedidos. O 422 que saiu (equipamento inicial) até ajuda: no FE-45 ele faria reler as partes à toa. Diferença visível: o aviso passa de erro por 15 s para alerta de tempo normal. Só aparece se o registro citado sumiu com a tela aberta.
- **Importar, duplicar, jogo novo:** passam. Importar e duplicar não usam as buscas alteradas.
- **Consulta a mais:** a conferência faz zero consultas (medido em 13 tipos).
- **Testes antigos ajustados:** só trocou a exceção esperada, coerente com o 404 pedido.

## BE-34
- 400 para: id inexistente, sem participação, aprovado só em outro jogo, aprovado e depois removido. Pendente, banido e rejeitado estão no teste do Cadeado, que passou aqui.
- Continuam 201: participante aprovado, NPC, sem jogador, ficha do próprio Mestre (também em jogo duplicado).
- Uma consulta a mais, só quando o Mestre informa jogador e não é NPC. Necessária.
- Nenhuma tela atual envia jogadorId ao criar ficha.
- Os testes antigos mudaram só na montagem.

## Para a integração
Conflito com a fix/revisao-geral (c896190) em 11 services, **todos só nas linhas de import**: manter os dois lados. Rodar a suíte depois.

## Miudezas, não bloqueiam
- Import sem uso: ClasseEquipamentoInicialService (BusinessException) e ItemConfigService (ValidationException).
- Linha em branco dupla: ClasseEquipamentoInicialService:72, ClasseVantagemPreDefinidaService:48, RacaVantagemPreDefinidaService:48.
- Id de outro jogo segue com 403 em raça, classe, gênero, índole e presença e 400 em item da ficha. O pacote só mandava consertar o que não era conferido.
- jev-decide do BE-33 ficou em RETRY 0,35; a revisão não achou motivo para voltar.
