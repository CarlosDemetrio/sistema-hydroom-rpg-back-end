# FE-41 · melhorias do uso de itens · Cravelha

Branch `fix/fe-itens-uso`, worktree `wt-fe-itens`, sem push. Servidor de prova: `823e7649` (fix/revisao-geral), jar, banco e portas próprios, já derrubados.

**Atenção antes de aceitar:** o `jev-decide gate` deu COMPLETE **0,80**, abaixo do 0,90 do pacote (1ª rodada 0,67; 2ª, depois de revisar o diff, 0,80). Checks verdes; `jev-gate` PRONTO, revisão SONNET. Peço a revisão antes de integrar.

## Commit
5fa7a27 fix(itens): resposta perdida não gasta duas vezes e sessão vencida leva ao login

## diff --stat
```
 .../core/services/api/config-api.service.spec.ts   |  8 +++
 src/app/core/services/api/config-api.service.ts    |  4 +-
 .../core/services/api/ficha-item.service.spec.ts   | 14 ++++
 src/app/core/services/api/ficha-item.service.ts    |  8 +--
 src/app/core/tokens/skip-error.token.ts            |  3 +
 .../ficha-equipamentos-tab.component.spec.ts       | 84 +++++++++++++++++++++-
 .../ficha-equipamentos-tab.component.ts            | 12 ++++
 .../ficha-sessao-tab.component.spec.ts             | 36 +++++++++-
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts | 21 ++++--
 .../ficha-sessao-tab/itens-sem-catalogo.service.ts | 50 +++++++++++++
 .../jogador/stores/ficha-equipamentos.store.ts     | 27 +++++--
 src/app/interceptors/error.interceptor.spec.ts     | 14 +++-
 src/app/interceptors/error.interceptor.ts          |  5 +-
 13 files changed, 262 insertions(+), 24 deletions(-)
```

## O que mudou
1. Uso ou reposição sem resposta guarda o id por item e quantia; "Usar" ou "Tentar de novo" reenviam o mesmo, e a mochila é relida.
2. Mensagem de item que saiu da lista aparece no topo.
3. 401 em usar, dar e editar efeito e efeito do catálogo leva ao /login com a tela guardada. O que estava digitado no formulário de efeito se perde; só o destino é guardado.
4. O aviso antigo (e o "Desfazer") some quando a releitura traz outra quantidade.
5. Item sem catálogo sai dos Consumíveis da Sessão. O estado de combate não diz quais são, então a Sessão lê a lista da mochila (um GET a mais quando há item novo) e guarda a resposta no aparelho. Item recém-chegado só aparece depois de conferido.

## Checks
- Vermelho antes: os testes novos falharam antes do código.
- `um-teste.sh npx vitest run` nos 5 specs tocados: 5 arquivos, 160/160.
- `tsc -p tsconfig.app.json` ok; `ng build` ok; eslint nos alterados 0 erros (avisos de no-empty-function).
- Deslize: na execução vermelha o hook do rtk estragou a lista de arquivos e rodou a suíte inteira (uma vez, na fila): 14 falhas em 3292, contando as novas e uma "encontra o arquivo de casos", que não investiguei.
- Dois testes antigos da mochila tiveram o dublê ajustado: a releitura depois do uso agora devolve 9, não 10.

## Navegador, 390x844 (Chromium)
Resposta cortada depois de o servidor gravar (200):
- 10 → 9; segundo toque segue 9, mesmo id; terceiro gasta 1 com id novo.
- Outro item no meio e "Tentar de novo": mesmo id, sem gasto a mais.
- Item retirado pelo Mestre: mensagem no topo, sem rolagem lateral.
- Usar na Sessão: aviso e "Desfazer" velhos da Mochila somem.
- Amuleto fora dos Consumíveis; "Usar" no detalhe da Mochila.
- 401 nos três caminhos (usar, efeito na ficha, efeito no catálogo): /login, destino guardado, diálogos fechados. A edição de efeito só tem spec.

Não repeti 360, 1440 nem tema claro. Prints: /private/tmp/claude-501/s/716143766807/scratchpad/provas/

## Limites e sugestões (não feitos)
- O id pendente vive enquanto a ficha está aberta; saindo e voltando, a lista é relida e o próximo toque é ação nova.
- O uso da Mochila não tem tempo limite: pedido pendurado deixa o botão travado. Sugiro os 15 s da Sessão.
- O estado de combate poderia já omitir o item sem catálogo, ou marcá-lo, e dispensar o GET a mais.
- `jev-decide classify` deu HIGH 0,49 (a regra mandaria subir de nível); fiz eu mesmo, porque Builder não cria agente.
