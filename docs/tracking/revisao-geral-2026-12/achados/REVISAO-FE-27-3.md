# Bisel · 3a · FE-27 parte 3 (797568a contra 0453a4e) · AJUSTES

Arquivos relativos a `src/app/`. `wizard` = features/jogador/pages/ficha-form/ficha-wizard.component.ts.
Provas em cópia minha; a worktree do autor não foi tocada.

## Ajustar

### 1. O rascunho atropela o que o servidor tem de mais novo (perde dado) · wizard:1223-1226, 1143-1157, 1161-1171
O rascunho guarda o formulário INTEIRO e TODOS os pontos, sem guardar de que valor a pessoa partiu. Na volta, ele sobrepõe o que veio do servidor, e o próximo avanço grava tudo por cima.
- Passo 1: digitei só o nome; no servidor mudaram presença (2) e descrição (outro aparelho/Mestre). Depois de recarregar, o PUT saiu com `presencaId: 1, descricao: ""`.
- Atributos: mexi só no atributo 5; o servidor passou o 6 de 0 para 4. Depois de recarregar a tela mostra 6 = 0, e grava assim.

Pedido: guardar também o valor de partida e repor só o que a pessoa mudou (campo a campo, ponto a ponto); onde o servidor mudou desde a partida, vale o servidor. Testes: os dois casos acima.

### 2. Abrir outra ficha apaga o rascunho desta · wizard:1157-1160 (e core/services/rascunho-criacao.ts, vaga única)
`guardarNaAba` sem pendência chama `apagarRascunho()` sem olhar de quem é o guardado. Provado: rascunho de personagem novo ("Nova", sem ficha) some ao abrir a ficha 7. Não houve gravar, concluir, sair nem logout.
Pedido: só apagar se jogo/npc/fichaId (e usuário) forem os desta tela, ou uma chave por jogo+npc+ficha. Atenção ao caso criar → ganha fichaId: a entrada "sem ficha" precisa sair.

### 3. Guardado estragado derruba a tela · core/services/rascunho-criacao.ts (lerRascunho)
`{"usuario":1,"jogo":10,"npc":false,"fichaId":null,"passo1":{}}` e `passo1:{"nome":null}` → `TypeError ... reading 'trim'` no ngOnInit, e continua a cada recarga (o item não é apagado). JSON inválido, `null`, `5` e `[]` passam. Não há formato antigo publicado, então é só robustez: em lerRascunho, descartar `passo1` sem `nome` string (e apagar).

### 4. Faixa presa esconde o foco do teclado · features/jogador/pages/ficha-form/steps/step-vantagens/step-vantagens.component.ts (.faixa, ~linha 124)
Só há `scroll-padding-bottom` no app (styles.css:511); nada no topo. Medido em Chromium, numa réplica da regra CSS (não no app rodando): voltando com Shift+Tab, 4 de 19 botões ficaram inteiros atrás da faixa. Com `scroll-margin-top: 52px` nos focáveis do passo (ou `scroll-padding-top`), 0 de 19.

## Conferido, sem ajuste
- Outra conta: não recebe e apaga. Outro jogo, ficha ou NPC: não aparece (guarda wizard:~1125-1138).
- Gravar, concluir, sair sem salvar: apaga. Sair da conta com o assistente aberto e pontos pendentes: /login passa sem gravar e o item não é reescrito.
- Sessão caída antes de criar (401 no POST): o rascunho fica.
- Raça apagada no meio: não quebra; o id antigo (99) é enviado no POST e, com o servidor recusando, a pessoa vê a falha (a recusa em si não testei). Sugestão: ao recuperar, zerar raça/classe/etc. que não existem mais nas regras, para o campo ser cobrado na tela. Ponto de atributo apagado é ignorado. Vantagens não entram no rascunho.
- Voltar um passo e voltar depois de concluir (Router real nos testes): ok. Celular usa o mesmo popstate; não testei em aparelho.
- Vantagens 390, claro e escuro (pelos prints): pontos no título, faixa opaca; testes do saldo passam.
- Merge ad1c64f: o único conflito ficou com os dois trechos (effect e antesDeSair).

## Sugestão (não bloqueia)
- Depois de concluir, o "avançar" do navegador provavelmente ainda reabre o assistente: `replaceUrl` não limpa as entradas à frente. Não testei.

## Checks
Fila, uma execução: ficha-form + auth.service + shared/layout = 16 arquivos, 268 testes verdes (já com minhas sondas dos itens 1, 2, 3; elas imprimem o resultado, não afirmam). Não rodei a suíte toda, build nem lint.
