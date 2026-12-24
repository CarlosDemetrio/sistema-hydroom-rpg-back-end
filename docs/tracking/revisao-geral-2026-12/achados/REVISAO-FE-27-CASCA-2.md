# 3a · casca da criação (FE-27), reconferência em 08f915f: APROVADO

Os ajustes 1 a 5 estão resolvidos. Testado numa cópia minha, sem editar a worktree.

- Navegador a 390 px, API simulada: 401 com pontos por gravar = 1 PUT e /login; 401 ao criar = 1 POST e /login, sem diálogo; o destino guardado leva fichaId e passo; "Continuar aqui" + voltar pergunta de novo e "Sair sem salvar" cai em Minhas fichas (item 4, que só tinha SpyLocation). Voltar/avançar um passo e 1 só POST continuam certos.
- Sabotagens: 14 de 14 derrubam os testes (as 7 que antes passavam e as dos 5 ajustes).
- Specs: casca 55, passo 4 3, saída 7, interceptor 26, todos verdes.
- Não rodei lint, tsc nem build. Item 5 provado pelo teste com Router real, não no navegador.

## Sobra, não bloqueia (já era assim antes dos ajustes)
- Baixo: com o diálogo aberto, um SEGUNDO voltar passa da tela anterior. No meu roteiro, onde a anterior era a única do app, saiu para about:blank e perdeu o digitado. No Android, "voltar" é o gesto natural para fechar diálogo. `ficha-wizard.component.ts`, podeSair/devolverEndereco.
- Sugestão: com a sessão caída, os pontos do passo atual e a ficha ainda não criada se perdem no login. Guardar o rascunho no sessionStorage resolveria; é decisão do dono.
