# FE-74 entregue (Pinça) · fix/fe-miudezas, base 248b41d, sem push

## Commits
- 70a7cc6 fix(ficha): separa as duas frases do aviso de jogo sem níveis
- 53bd55f fix(app): tira da lista do menu a rota de Habilidades que saiu
- 0c75b94 fix(ficha): título de subida de nível com nome longo fica em duas linhas
- d7ede2c fix(sessao): aviso de vida mudada não cobre o voltar nem o título no celular
- e6683e1 fix(sessao): celular deitado mostra − e + de Vida sem rolar
- dc5e237 fix(dinheiro): quantia com vírgula ou ponto decimal é recusada, não juntada
- a62ac18 fix(moedas): recusa ao excluir aparece em diálogo, sem parecer que excluiu

## Por item
1. Espaço entre as duas frases (passos Atributos e Aptidões).
2. Só o aviso "Sua vida mudou": no celular sai embaixo, acima das barras. Com diálogo ou gaveta aberta volta para cima. Deitado, encosta 3 px nas abas ou menos e cobre o cartão de Vida enquanto aparece (o toque atravessa).
3. Campo novo `app-campo-quantia` nas 3 telas que juntavam "1,5" em 15: dinheiro inicial, relação da moeda, valor do item. "1.500" = 1500; "1,5", "1.5", "1,500", "0.500" recusados com texto. Carteira e painel do Mestre já recusavam; agora recusam também "0.500".
4. A tela não tem o dado de uso: a recusa do servidor aparece em diálogo "A moeda não foi excluída", só com Fechar.
5. Só CSS no celular deitado (cartão mais justo, total menor, barra mais fina): − e + terminam em 279 px, barra em 286.
6. Rota removida da lista.
7. Nome encurta com reticências; "chegou ao nível N" inteiro na segunda linha.

## Checks
- Vermelho antes: 13 falhas esperadas (itens 1, 2, 3, 4, 6, 7). Item 5 é só CSS: prova no navegador (antes 317 px).
- Depois: vitest 23 arquivos, 500 testes, com voltar-fecha.cobertura; tsc app 0; ng build 0 (avisos antigos: NG8113, quill-delta).
- Depois do último ajuste no spec do dinheiro inicial: só esse spec, 10/10 (falha sem a correção).
- Mais de uma execução: vermelha, final, e repetições após consertos (teste antigo do valor do item, texto do erro, campo apagado).
- tsc do tsconfig.spec falha (step-aptidoes usa node:fs, ficha-business.service.spec); não são linhas minhas.
- Teste alterado: "valor... só aceitam inteiro" fixava o comportamento do bug no valor do item.
- jev-decide: classify MEDIUM 0,49; gate COMPLETE 0,85 -> revisão do diff achou o campo apagado virando "0" -> corrigido -> COMPLETE 0,95, scope_creep 0,32.

## Navegador (jar qa-p5, postgres e portas 5497/8298/8299/4297 meus, já derrubados)
390x844 e 844x390: itens 2, 3, 5 (deitado), 7 (só 390) e 4. A ficha de prova foi marcada ATIVA direto no meu banco.

## diff --stat
```
 src/app/app.html                                   | 10 +++
 src/app/core/services/api/config-api.service.ts    |  4 +-
 .../ficha-detail/components/carteira/envio.ts      | 10 +--
 .../ficha-sessao-tab.component.spec.ts             |  2 +
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts | 10 ++-
 .../level-up-dialog.component.spec.ts              |  6 +-
 .../level-up-dialog/level-up-dialog.component.ts   | 16 ++--
 .../step-aptidoes/step-aptidoes.component.spec.ts  |  5 ++
 .../steps/step-aptidoes/step-aptidoes.component.ts |  2 +-
 .../step-atributos.component.spec.ts               |  1 +
 .../step-atributos/step-atributos.component.ts     |  2 +-
 .../dinheiro-inicial.component.spec.ts             | 32 +++++++-
 .../dinheiro-inicial/dinheiro-inicial.component.ts | 33 +++++---
 .../configs/itens-config/itens-config.component.ts | 10 +--
 .../itens-config/itens-config.template.spec.ts     | 17 +++-
 .../moedas-config/moedas-config.component.spec.ts  | 18 ++++-
 .../moedas-config/moedas-config.component.ts       | 44 +++++++++--
 .../configs/moedas-config/moedas-exclusao.spec.ts  | 90 ++++++++++++++++++++++
 src/app/services/toast.service.ts                  |  4 +-
 .../campo-quantia/campo-quantia.component.ts       | 80 +++++++++++++++++++
 .../shared/components/campo-quantia/ler-quantia.ts | 14 ++++
 .../instalar/voltar-instalado.component.spec.ts    |  4 +
 .../instalar/voltar-instalado.component.ts         |  2 +-
 src/styles.css                                     |  8 ++
 24 files changed, 373 insertions(+), 51 deletions(-)
```
