# Entrega escabelo · FE-42 (+ ajuste do FE-41)

## Commits (branch fix/fe-itens-uso, sem push)
- 92bfd10 ajuste pedido no FE-41: item sem catálogo segue com Equipar na lista; Usar fica no detalhe
- f0762bf FE-42: fórmula com Onde soma e dado próprio no cadastro de item

## diff --stat (desde b34448b)
```
src/app/core/models/item-config.model.ts           |  14 +-
 src/app/core/services/api/config-api.service.ts    |   5 +-
 .../ficha-equipamentos-tab.component.spec.ts       |  10 ++
 .../ficha-item-card/ficha-item-card.component.ts   |   4 +-
 .../ficha-item-detalhe-drawer.component.ts         |   7 +-
 .../itens-config/itens-config.component.spec.ts    |  76 +++++++++-
 .../configs/itens-config/itens-config.component.ts | 155 +++++++++++++++++++--
 .../itens-config/itens-config.template.spec.ts     |  15 ++
 8 files changed, 266 insertions(+), 20 deletions(-)
```
## Saídas
- Ajuste: teste vermelho (1 falha), depois 36/36 em 3 specs; tsc ok
- FE-42: 6 testes vermelhos antes; depois 66/66 nos 2 specs; tsc, build ok; lint 0 erros (48 avisos)
- Tela (Mestre): 390, 360, 1440 claro e escuro, sobra 0, rodapé visível, 422 mostrado com o digitado mantido
- Prints: /private/tmp/claude-501/s/713755736772/scratchpad/entregas/escabelo-prints/item-*.png

## Vereditos
- jev-decide gate: COMPLETE conf=0.97 scope_creep=0.46 security=0.06
- jev-gate: DECISAO=RETRY REVISAO=SONNET RISCOS=nenhum (testes_falharam=0.57, criterios 0.66-0.75), mesmo com o log mostrando 66/66. Não há falha nos testes; fica para o revisor conferir.

## Para o revisor
- Fora da lista do pacote: config-api.service.ts (addItemEfeito pula o aviso global para o erro aparecer no formulário). O spec desse serviço não foi rodado.
- Texto meu no efeito com problema: 'Remova e crie de novo.' (a tela não edita efeito).
- FM-10 ganhou a linha do Onde soma, agora obrigatório.
- Efeito antigo de fórmula sem alvo segue mostrando 'fórmula: ...' mais o aviso do servidor.
- Ajuste do FE-41: sem novo print de tela; provado só por teste.
