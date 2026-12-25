# BE-18A · histórico de XP com correção (branch fix/be-historico-xp, sem push)
Commits: c7a5940f registrar · 012bdc14 consultar · acbd4ad3 corrigir/simular · f3c04670 avisos
17 arquivos, +812 −4. Dúvidas: entregas/marcador-0501-duvida.md

Checks: um-teste.sh, 179 testes, 0 falhas (FichaXpHistorico, ConcederXp, XpEVantagem, VantagemAutoConcessao, FichaService*, FichaResumo*, FichaVida*, Duplicacao, ForaDoJogo, ErroForaDosControllers); package ok.
PostgreSQL 16 próprio (container marcador-pg, 5477; back 8178; login falso 8177; tudo derrubado): banco e ficha com 3000 XP criados pelo qa-p5.jar; jar novo subiu por cima, criou tabela e índice, xpSemRegistro=3000; simular não gravou; 8 concessões juntas sem perda; 6 correções do mesmo lançamento: 1×200, 5×422; 0 ERROR no log.
Jev: classify HIGH conf 0.57 (não abri subagente: builder não cria agente) · gate COMPLETE conf=0.96 scope_creep=0.35 security=0.16

## Contrato para a tela
PUT /api/v1/fichas/{id}/xp e sua resposta: sem mudança.

GET /api/v1/fichas/{id}/xp  (Mestre ou dono; NPC só Mestre; NPC escondido 404; outros 403). Do mais novo ao mais velho.
```json
{"xp":3000,"nivel":2,"xpSemRegistro":3000,"lancamentos":[
 {"id":2,"tipo":"CORRECAO","xp":-7000,"totalDepois":3000,"nivelAntes":4,"nivelDepois":2,"motivo":"engano",
  "autorNome":"Admin QA","criadoEm":"2026-12-25T05:01:38.78813","corrigeId":1,"corrigido":false}]}
```
tipo: CONCESSAO | CORRECAO | EDICAO (XP mudado na edição; motivo null). motivo pode ser null.

POST /api/v1/fichas/{id}/xp/correcoes  (Mestre do jogo)
```json
{"xp":-7000,"motivo":"engano","corrigeId":1,"simular":true}
```
xp com sinal, inteiro, != 0; motivo obrigatório (até 500); corrigeId opcional (o valor é livre, não precisa ser o oposto do original); simular padrão false.
```json
{"xp":3000,"nivelAntes":4,"nivelDepois":2,
 "avisos":["Sobram 6 pontos de atributo gastos a mais.","Sobra 1 ponto de aptidão gasto a mais.",
           "Força passa do limite do nível 1.","A vantagem X veio com o nível 3 e continua na ficha."],
 "lancamento":null}
```
Gravando, lancamento vem como no GET. avisos só quando o nível desce (título: "O título X veio com o nível N…").
Erros: 400 xp 0 ou acima de 999.999.999.999 (errors.xp), motivo vazio/longo (errors.motivo), decimal; 403 não Mestre; 404 ficha ou corrigeId de outra ficha;
422 {message}: "O XP da ficha ficaria abaixo de zero" · "Não se corrige o XP de ficha morta ou abandonada" · "Este lançamento já foi corrigido" · "Uma correção não se corrige: lance outra"; 409 choque de travas.
Na tela: botão "corrigir" só em tipo != CORRECAO e corrigido=false. Evento ao vivo: o mesmo da ficha ("O Mestre corrigiu o XP"); simulação não emite.

Sugestão (não fiz): XP aumentado pela edição (EDICAO) continua sem dar as vantagens dos níveis alcançados, diferente da concessão e da correção.

# BE-18A: pontos em que o pacote não bate com o código de hoje (nada ficou parado por eles)

1. Item 3 já existe (BE-28): jogador mudando XP leva 403 com "Somente o Mestre pode mudar o XP e os renascimentos da ficha." (admin passa).
   O pacote pede "Só o Mestre altera o XP.". **Mantive a mensagem atual.** Quer trocar?
2. Item 7 já existe: renomear ficha com pontos a mais salva (a dívida só é cobrada na troca de raça/classe). **Não mudei** `atualizar`; só entrou teste.
3. "Pontos que valem dinheiro ou itens iniciais": não achei regra ligando ponto ou nível a dinheiro/itens nesta base (64b15212).
   Kit e dinheiro inicial vêm de classe/raça e só no rascunho; a correção não mexe neles, como a concessão. Se é uma frente em outra branch, diga qual.
4. NPC: a correção não avisa sobra de pontos nem limite (NPC não valida saldo nem teto); só avisa vantagem/título do nível perdido. Ok?

## Revisão do Orquestrador (25/12, 05:06)
APROVADO f3c04670. Dúvidas: 1 mantém a mensagem atual; 2 e 3 ok, nada a fazer; 4 ok, NPC só avisa vantagem e título.
