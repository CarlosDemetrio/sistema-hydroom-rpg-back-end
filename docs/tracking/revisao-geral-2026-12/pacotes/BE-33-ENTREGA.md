# Cadeado · BE-33: registro citado no corpo é do mesmo jogo

Branch fix/be-config-ids (de fix/be-config-acesso), worktree /private/tmp/claude-501/s/713755736772/scratchpad/wt-be31. Sem push.
Commit: b48761a fix(config): id citado no pedido tem de ser do mesmo jogo. 28 arquivos, +332 −102. BE-31 sem ajustes, nada a trazer por merge.

## Checks
- Classes mexidas numa execução só (um-teste.sh): 712 testes, 0 falhas. Log: /private/tmp/claude-501/s/500928890488/scratchpad/be33-depois.log
- Depois disso saíram 4 constantes de mensagem sem uso; rodei de novo o teste novo, o do BE-31, classe e raça: verde. Log: /private/tmp/claude-501/s/500928890488/scratchpad/be33-pos-limpeza.log
- Teste novo, antes do conserto, falhou nos 3 casos (log /private/tmp/claude-501/s/500928890488/scratchpad/be33-antes.log): controller/CitadoEDoMesmoJogoIntegrationTest.java
- Suíte geral não rodada.

## O que estava aberto (aceitava id de outro jogo)
- Configuração: categoria de vantagem, tipo de aptidão, atributo de dificuldade de NPC (os três da Ferrolho).
- Ficha: compra de vantagem, concessão de Insólitus, concessão de prospecção.
- Remover efeito de vantagem pelo endereço de outra vantagem.

## Como ficou
Uma conferência só (service/MesmoJogo.doJogo), usada como filtro da busca: o de outro jogo dá o mesmo 404 do inexistente.

## Mudança de código de resposta (o pacote pede 404)
Onde já havia recusa na configuração com 400 ou 422, agora é 404: raridade e tipo de item, efeitos de item e de vantagem, pré-requisitos, bônus e bônus de aptidão de classe, equipamento inicial, vantagens predefinidas, bônus de atributo e classes permitidas de raça. 9 testes antigos ajustados.

## Ids de ficha que já eram conferidos (não mudei; seguem com o código de antes)
- Raça, classe, gênero, índole, presença (criar, atualizar, NPC): 403.
- Item do catálogo e raridade de item customizado: 400.
- Pasta pai de anotação: mesma ficha. Visibilidade de NPC: participante aprovado.
- Atributo, aptidão, membro e prospecção em atualização: só acham linhas da própria ficha. Prévia: idem.
- Reordenar com item de outro jogo: 403, como o BE-31 deixou.

## Gates
- jev-gate (5 critérios): DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,85 a 0,96)
- jev-decide gate (resumo): RETRY conf=0.35 scope_creep=0.41 security=0.08. NÃO chegou ao COMPLETE ≥ 0,90; sigo o jev-gate e a revisão decide.

## Sugestões (não fiz)
- O Mestre cria ficha com qualquer jogadorId, sem conferir que participa do jogo.
- VantagemConfiguracaoService tem uma sobrecarga antiga de adicionarPreRequisito usada só por testes.
