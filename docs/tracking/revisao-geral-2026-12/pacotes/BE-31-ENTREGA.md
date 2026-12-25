# Cadeado · BE-31: configuração só para quem é do jogo

Branch fix/be-config-acesso, worktree /private/tmp/claude-501/s/713755736772/scratchpad/wt-be31. Sem push. Árvore limpa.
Construído por um subagente opus-escalation (classify = ESCALATE 0,97); conferi commits, log, autoria e rodei os gates.

## Commits
- d461612 fix(config): só o Mestre do jogo altera a configuração dele (itens 1 e 2)
- c7baff5 fix(config): só quem participa do jogo lê a configuração dele (itens 3, 4 e 5)
- cd6fcca merge de fix/be-xp-jogador (já com o 3b38e76 da Cancela, sem conflito; o 404 dos pré-requisitos ficou)

diff --stat fix/be-xp-jogador..HEAD: 34 arquivos, +615 −185 (351 linhas são o teste novo).

## Checks
um-teste.sh ./mvnw test -Dtest=<classes mexidas e de contrato HTTP>, depois do merge: 238 testes, 0 falhas, BUILD SUCCESS. Suíte geral não rodada.
- Antes do conserto, o teste novo: 26 testes, 23 falhas pelo motivo esperado.
- Logs: /private/tmp/claude-501/s/500928890488/scratchpad/be31-final.log · be31-antes.log · be31-commit1.log (mesma pasta)
- Teste: controller/ConfiguracaoSoDoJogoIntegrationTest.java (tira as rotas do Spring)
- Banco: 1 ida por pedido (estatísticas do Hibernate)

## Veredito dos gates
- jev-gate (7 critérios): DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao (critérios 0,86 a 0,95)
- jev-decide gate (resumo): VERIFY_MORE conf=0.36 scope_creep=0.38 security=0.92. NÃO chegou ao COMPLETE ≥ 0,90 do meu papel. Entrego para a revisão pelo PRONTO do jev-gate; a verificação que falta é a revisão e a suíte geral.

## Conferido no front (src/app)
- Entrar no jogo e pedido pendente usam /jogos, /jogos/publicos e meu-status (jogos-disponiveis.component.ts:382-411): nenhuma rota fechada.
- GET /jogos/{id} e /participantes: só telas do Mestre. Dificuldades de NPC: só npcs.component.ts:689 (rota do Mestre).

## Para o Orquestrador decidir
- ADMIN ficou como estava: fora do jogo continua 403 em GET /jogos/{id}, embora o item 4 cite ADMIN. "Não mudar" pesou mais.

## Onde o pacote era omisso
- Quem está fora recebe 403 mesmo com jogo errado no endereço; o 404 só vai para quem tem acesso.
- Leitura com jogo divergente no endereço segue respondendo a quem participa (a igualdade foi pedida só na escrita).
- Registro ou jogo inexistente/excluído: 404 na conferência (GET /jogos/{id} e POST com jogo inexistente: de 400 para 404).
- removerPreRequisito agora confere a vantagem do endereço (404); 2 testes ajustados. Remover efeito de outro jogo: de erro de validação para 404.

## Sugestões (não fiz; por leitura)
1. Mais importante: id no corpo não confere o jogo (categoriaVantagemId, tipoAptidaoId, raridadeId, tipoId, atributoId). A resposta pode mostrar o nome do registro alheio. Vale pacote pequeno.
2. Remover efeito não confere se ele é da vantagem do endereço, só se é do mesmo jogo.
3. GET /jogos ainda lista o resumo de jogos em que a pessoa está pendente ou banida; a tela depende disso.
