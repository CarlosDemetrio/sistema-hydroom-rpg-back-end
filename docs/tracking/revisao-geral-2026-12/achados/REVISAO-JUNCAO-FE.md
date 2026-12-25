# Junção no navegador, wt-integ-fe ece2264: APROVADO

390 px, build da cópia (git archive), API simulada, Chrome; "instalado" emulado por navigator.standalone. Sem aparelho. Porta 4461 derrubada. Worktree não editada.

## Passou
1. Versão nova com 'computed': voltar um passo (tela e aparelho) certo; "Continuar aqui" fica no passo 3 com o histórico intacto; voltar com a pergunta aberta só a fecha; pedaço faltando recarrega uma vez no destino e o voltar anda 3, 2, 1, lista. F5 no passo volta ao mesmo passo.
2. Um só Voltar em cada passo (1 a 5): no cabeçalho no passo 1, na tela do 2 ao 5. (No 5 há também os "Voltar e usar pontos", que são conteúdo.)
3. Diário: voltar com anotação escrita pergunta "Descartar anotação?"; "Continuar escrevendo" mantém texto e endereço; "Descartar" sai; o histórico segue certo.

## Sugestões, não bloqueiam
- Voltar do aparelho para uma tela cujo pedaço falta: abre a tela certa, mas a recarga empilha entradas novas (history 6 para 9). Depois de 3, 2, 1, o voltar cai em "Jogos" (a tela de onde se veio) em vez da lista. Só ocorre com versão nova + voltar para tela ainda não carregada. Causa: `location.assign` após o roteador restaurar o histórico.
- "Continuar aqui" depois de sair pelo menu: o menu lateral continua aberto por cima da criação (print continuar-aqui.png). Ele só fecha em navegação concluída.
- Diário: um segundo voltar com a pergunta aberta recua mais uma entrada (a pergunta fica, e "Continuar escrevendo" devolve tudo). Se não houver tela do app antes, sai do app. A criação trata isso; o Diário não.

Não comparei as três com o build anterior à junção. Prints em /private/tmp/claude-501/s/496164036282/scratchpad/prints/.
