# 3a · casca da criação (FE-27), 2c35dbc: AJUSTES

Testado numa cópia minha, com navegador a 390 px e API simulada. A worktree não foi editada.

## 1. BLOQUEIA · sessão que cai com pontos por gravar vira laço sem fim
`ficha-wizard.component.ts:1066-1083` (podeSair) e `sair-da-criacao.guard.ts:4-6`.
O 401 faz o interceptor ir para /login; o guard chama podeSair, que grava de novo, leva outro 401, navega de novo e cancela a navegação anterior. Medido: **3165 PUT /fichas/42/atributos em 5 s**, tela presa em `criar?fichaId=42&passo=2`, nunca chega ao login.
O teste "sessão expirada não prende" passa porque o mock não navega.

## 2. BLOQUEIA · sessão que cai antes de criar prende no diálogo
`:1070`. POST 401 → abre "Sair da criação? Este personagem ainda não foi guardado" por cima da sessão morta, sem chegar ao login.

**Correção de 1 e 2, testada** (`sair-da-criacao.guard.ts`):
```ts
(criacao, _rota, _atual, destino) => destino.url.startsWith('/login') || criacao.podeSair()
```
Depois: A = 1 PUT e /login; B = 1 POST e /login, sem diálogo.

## 3. BLOQUEIA · depois do login volta para um formulário em branco (rascunho duplicado)
`interceptors/error.interceptor.ts:37`. Usa `router.url`, que não sabe dos `Location.go` da casca. Destino guardado: `/jogador/fichas/criar`, sem fichaId nem passo, mesmo com a ficha 42 já criada. A pessoa preenche de novo e nasce outro rascunho.
**Correção testada:** trocar `?? router.url` por `?? injector.get(Location).path()`. Destino passa a `criar?fichaId=42&passo=2`.

## 4. MÉDIO · "Continuar aqui" e voltar de novo sai do app sem perguntar
`:1095-1109`. Ficha nova no passo 1: voltar → diálogo → Continuar aqui → voltar. O router em modo 'replace' sobrescreve a entrada anterior (Minhas fichas), e devolverEndereco não a repõe. No roteiro o segundo voltar foi para about:blank, e o que estava digitado se perdeu (no iPhone não há beforeunload). Se antes houver outra tela do app, ela volta duas em vez de uma. Não testei correção.

## 5. BAIXO · menu durante a compra sai sem esperar
`:1066-1073`: podeSair não olha `comprando()` (lido no código, não reproduzido). O pedido é abortado pelo takeUntilDestroyed. O voltar do passo 4 está coberto.

## O que falta provar (sabotagens que sobreviveram, specs da casca e do passo 4)
1. Guard sempre devolve true: passa.
2. Rotas sem canDeactivate: passa.
3. podeSair sem ficha sai sem perguntar (`:1070`): passa.
4. Sem `beforeunload` no host (`:157`): passa (o teste chama aoFechar direto).
5. Histórico ignora gravação em curso (`:1175`, sem `ocupado()`): passa.
6. Concluir sem `liberado = true` (`:1472`): passa.
7. Sem `registrarPasso` após criar (`:1397`): passa. Testar com o PUT da descrição falhando depois do POST: o endereço tem de levar o fichaId.

E um teste do 401 com o interceptor e o Router de verdade (conta os PUTs e chega a /login).
Mortas, ou seja, provadas: compra em curso no voltar, voltar da tela durante gravação, voltar do histórico gravando antes.

## Conferido e certo
Voltar e avançar do navegador andam um passo e mantêm o digitado; voltar duas vezes rápido sai gravado; 1 só POST no percurso. Recarregar no passo e gravação recusada não avançar: cobertos pelos testes.

## Sugestão (não é exigência)
Com a sessão caída, os pontos do passo atual, e a ficha ainda não criada, continuam se perdendo no login. Guardar o rascunho no sessionStorage resolveria o "perdi o que preenchi".

Roteiros: /private/tmp/claude-501/s/157428780902/scratchpad/roteiro/ (rodar.sh sessao.mjs) e .../sab/mut.py
