# Vigília · FE-62 · a tela reage sozinha

Branch fix/fe-reage-sozinha (worktree wt-reage), base 163b577, sem push.
Cinco itens resolvidos no front (A, B, D, E, F). C precisa do servidor.

## Commits
- 1a50ccf  B  fix(sessao): relê o estado de combate quando a regra muda
- 6ad693c  D  fix(regras): relê as partes do jogo quando o Mestre muda as regras
- 7ed1c04  F  test(menu) — só teste: a correção é a do D
- dc9ce59  E  test(criacao) — só teste: a correção é a do D
- bc672cd  A  fix(ficha): quem perde o acesso com um diálogo aberto sai na hora

Produção: 3 arquivos, +24 -3. O resto do diff são testes.

## Causas
- B: confirmada. A Sessão só relia estado-combate em evento da ficha.
- D, E, F: uma só. PartesJogoService não ouvia o aviso de regras.
- A: a releitura de fora espera o diálogo fechar. Agora o aviso de participantes pergunta ao servidor sem esperar.

## C · o que falta no servidor (não mexi)
UsuarioAdminService, ao gravar BANIDO, não publica evento nem fecha o canal SSE daquele e-mail.
Sugestão: depois do commit, CanalEventos encerrar (complete) os canais do e-mail.
O front já está pronto: reabre em 2 s, /eventos responde 401 sem corpo, /usuarios/me devolve CONTA_BANIDA
e vai ao login com "Sua conta foi bloqueada".
Provado simulando a reabertura do canal (evento 'online'), não com o servidor corrigido.

## Checks
- 5 testes novos vermelhos antes das correções (158 antigos passando).
- um-teste.sh nas pastas ficha-detail, ficha-form, regras, layout, guards, interceptors, mestre/config:
  85 arquivos, 1566 testes, 0 falhas. Suíte geral NÃO rodada (é sua).
- eslint nos arquivos tocados: 0 erros, 11 avisos no-empty-function. tsc -p tsconfig.app.json: ok.

## Navegador a 390, Mestre e Jogador juntos (servidor, banco, login falso e front meus, derrubados)
Chromium headless por script; jar gerado do HEAD de fix/revisao-geral em pasta minha.
- A: banido e removido com "Nova anotação" aberta: aviso, nome da ficha some, nenhum diálogo/máscara, Copiar.
     Também com a confirmação "Descartar" aberta quando o banimento chega.
- B: Essência desligada e religada: some e volta nas duas telas.
- C: 40 s sem mudança (como o QA); reabrindo o canal vai ao login com o aviso.
- D: seção some e volta, sem o texto "ainda não tem aptidões".
- E: "Passo 3 de 5" -> "3 de 4" com aviso, sem "Erro"; religada, o passo volta com o ponto marcado.
- F: link Habilidades some e volta com a tela parada.
Prints: /private/tmp/claude-501/s/611734049918/scratchpad/shots/

## Portão
- jev-decide gate: COMPLETE conf=0,60 (abaixo dos 0,90), scope_creep 0,24, security 0,12.
- jev-gate: DECISAO=RETRY REVISAO=SONNET RISCOS=nenhum — único "sem prova": critério C, que não tem código.
Não considero o portão verde: pede sua revisão do diff.

## Para você saber
- Efeito de reler as partes ao vivo: a regra já existente de sair de tela de parte desligada (parte.guard,
  ex. Habilidades) agora vale na hora, com o aviso, sem a pessoa navegar.
- A: se a pessoa tocar em Descartar antes de a resposta da sonda chegar (menos de 1 s aqui), o texto se vai.
  Só a tela da ficha foi coberta; outras telas com diálogo não testei.
- Na primeira execução da prova um PUT /regras passou de 30 s (com pedidos de pacote-regras presos).
  Não repetiu: 40 trocas seguidas com as duas telas abertas, máximo 276 ms. Causa não apurada.
