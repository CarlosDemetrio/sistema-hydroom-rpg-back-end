# Sineta · BE-9 parte C, com o merge da revisão · hash 1b13417

Worktree wt-be9b, branch fix/be-tempo-real. Sem push. Pode rodar a suíte no **1b13417**.

**Portões, sem arredondar: não fecharam os dois no limiar.**
- `jev-gate`: `DECISAO=ESCOPO REVISAO=OPUS RISCOS=area_sensivel,permissao` (critérios 0,82 a 0,96; escopo=0,75)
- `jev-decide gate`: `COMPLETE conf=0.87 scope_creep=0.48 security=0.19` (abaixo dos 0,90)
Excesso que eu vejo, todo mantido: itens 1 a 4 de "Além do pacote". Sugiro revisão Opus no diff.

## Testes
- Uma execução: 43 classes (mexidas, tocadas pelo merge e dos services com conflito), 585 casos, **1 falha**: `PacoteRegrasIntegrationTest.versaoConhecida` (204 em vez de 200).
  Causa minha: a versão das regras passou a somar no commit e o teste roda em transação sem commit. Corrigi o teste (1b13417); a classe repetida deu 6/6.
- Relatórios depois do merge: 585 casos, 0 falhas.
- A regressão que você parou: 52 classes, 0 falhas (antes do merge).
- **Não rodei:** suíte completa, build nativo, aceite em PostgreSQL depois da parte C (o que fiz foi só na B).

## Commits desde a entrega B (e0dfa7c)
- a354826 fix(ficha): gravação de um não apaga a do outro na mesma ficha
- 40161ac feat(eventos): services avisam quem precisa a cada gravação
- a0dbcf1 test(calculo): casos de vida atual e membro perdido
- 524e377 merge: revisão geral (BE-24A, 25, 26, 29) no tempo real
- 0c64997 feat(eventos): ligar e desligar partes do jogo também avisa a mesa
- 1b13417 test(regras): versão do pacote não depende mais do aviso dentro da transação do teste

`git diff --shortstat fix/revisao-geral...HEAD` (B + C): 57 arquivos, +2451 −13.
A sua branch andou 4 commits de docs depois do meu merge (base 4a5c49f).

## Merge
Conflitos em 7 services (os dois lados acrescentavam; ficaram os dois) e em application.properties: ficou o seu **1500/min** (auth 60). Removi meu `LimiteGeralTest`, que cobrava 600; o `RateLimitFilterTest` cobre os valores novos.

## Bug achado e corrigido
Jogador salvava a descrição enquanto o Mestre dava XP e **o XP sumia** (teste vermelho: esperado 10, ficou 0). `Ficha` agora grava só as colunas mudadas (`@DynamicUpdate`).
Continua valendo "o último vence" quando os dois gravam o **mesmo** campo.

## Além do pacote
1. `@DynamicUpdate` em `Ficha` (exigido pelo teste de dois mexendo).
2. Regra da vida atual do PUT /vida virou `FichaCalculationService.vidaAtualAposGravar`, para o casos-calculo testar. Mesmo resultado; contador em branco agora vale zero em vez de erro.
3. `RegrasJogoService.atualizar` (BE-24A) avisa e soma a versão.
4. Aviso de regras sai **uma vez por gravação**, no commit (criar jogo e importar passavam centenas de vezes).
5. Frases dos eventos são minhas; o dono pode querer ajustar.

## Eventos (para o FE-20)
```json
{"tipo":"ficha","jogoId":1,"fichaId":4,"parte":"estado","v":1798140000000,"origem":"aba-1","autor":"MESTRE","resumo":"O Mestre deu 5 de dano"}
{"tipo":"ficha","jogoId":1,"fichaId":4,"parte":"vantagens","v":1798140000001,"autor":"JOGADOR","resumo":"O jogador comprou a vantagem Passo Leve"}
{"tipo":"fichas","jogoId":1,"v":1798140000002}
{"tipo":"participantes","jogoId":1,"v":1798140000003,"autor":"MESTRE","resumo":"O Mestre aprovou um jogador"}
{"tipo":"regras","jogoId":1,"v":7,"autor":"MESTRE","resumo":"O Mestre mudou as regras do jogo"}
```
- `origem` é o `X-Cliente-Id` de quem gravou: o front ignora o próprio.
- Ação repetida ou recusada não gera evento; um lote de ações gera um só.
- Recálculo por configuração manda só `regras`.
- NPC: sem resumo para quem não é Mestre. Anotação: nunca leva título; o dono só recebe se vê (ou via).
- O cliente fecha o canal com a tela escondida (o servidor dorme com 15 min parado) e busca tudo ao reabrir.
- Endpoints que gravam a ficha inteira: lista na entrega B (Sineta-1728.md); não mudei.

## Sugestões (não fiz)
- O pacote de regras não leva as partes ligadas/desligadas e ainda manda as habilidades com a parte desligada. Confirmar se o front busca `/regras` à parte.
- Seguem da entrega B: PUT /fichas/{id} deixa o jogador mudar o próprio XP (lido no código, não testado; vi "XP do Mestre em revisão" no registro) e GET de vantagens/efeitos mostra Insólitus a jogador.
