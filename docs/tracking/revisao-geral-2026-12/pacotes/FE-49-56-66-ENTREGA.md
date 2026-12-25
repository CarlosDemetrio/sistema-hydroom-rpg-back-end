# Paliçada: FE-49, FE-66 e FE-56 prontos

Branch `fix/fe-diario-topo` (sobre 29e0fef), sem push, árvore limpa.

- 9bbe51e FE-49: "Quem pode ler" (Só o Mestre, padrão / O jogador também); nota antiga tipo Jogador do Mestre avisa "O jogador não vê esta anotação"; depois da falha, nome do arquivo + "Trocar foto" / "Tentar de novo".
- 82b5137 FE-66: subida de nível e assistente usam vidaBruta/essenciaBruta; sem os campos, conta de antes. No assistente o resumo só é pedido quando vida ou essência vêm em zero.
- 1775ac3 FE-56: só com celular deitado, nome em uma linha (21 px), menos respiro, sem a beira. Em pé, mesmas medidas de antes (faixa 110 px na Sessão).

diff --stat: 15 arquivos (git diff --stat 29e0fef..).

Checks: vermelho antes de cada item; execução final 11 specs, 339 testes, 0 falhas; tsc (app) e ng build ok, avisos do build fora dos meus arquivos. tsc do tsconfig.spec tem erros em specs que não toquei.
Jev gate: COMPLETE conf 0,99; scope_creep 0,39; security 0,05.

Navegador (qa-p4.jar, 390x844 e 844x390, conta admin):
- FE-56: a 844x390 a barra de vida passou de y=293 (atrás da barra de ações) para y=251, visível sem rolar.
- FE-49: as duas escolhas gravaram (visivelParaJogador true/false). A prova mostrou que "Nenhum arquivo escolhido" seguia na tela (o CSS que o escondia não pegava); corrigido com o template filelabel.
- FE-66: com ajuste -999, resumo veio [0, -998] e a prévia mostrou Vida 0 → 0. Esse caso não distingue da conta antiga; a diferença está provada nos testes.
Prints: /private/tmp/claude-501/s/818206289707/scratchpad/fe56/

Falta para o 3b: ler a anotação com a conta do jogador (não abri com essa conta).
Sugestão, não fiz: o título "chegou ao nível 1" do diálogo quebra em três linhas a 390 px com nome longo.
