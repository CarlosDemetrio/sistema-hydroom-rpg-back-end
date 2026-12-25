# Filigrana · ajustes dos títulos na tela

Branch `fix/fe-titulos-ajustes`, sem push:
- `3da8f0c` fix(titulos): cinco ajustes da revisão
- `04f1500` fix(titulos): nome longo quebra linha na confirmação de retirada

`git diff --stat HEAD~2`: 10 arquivos (os dois commits); `vantagens-config` não tocado.

## Feito
1. "Dar título" desabilitado sem título para dar e enquanto carrega, com o motivo escrito.
2. Falha ao ler os títulos do jogo: mensagem e "Tentar novamente".
3. Escolha e releitura falham: volta o que estava salvo (lista, rádio e topo).
4. `jogo-detail` ouve `fichasDoJogo`.
5. "começa com o título <nome>" e etiqueta "Título" nos seletores de classe e raça. A lista inicial do servidor não traz o tipo, então o passo de criação também lê as vantagens do jogo.
- Achado da prova: a confirmação com 100 letras sem espaço vazava para o lado (texto até 907 px em tela de 360). Corrigido.

## Saídas
- Vermelho: 7 falhas (um teste por item, dois no 2/3 e um por seletor) e depois 1 (confirmação).
- Verde: 8 specs, 231/231, com `voltar-fecha.cobertura`; depois da confirmação, `ficha-titulos` + cobertura, 17/17.
- `tsc -p tsconfig.app.json`: 0 erros. `ng build`: ok. O `tsconfig.spec.json` tem erros em specs que já existiam (um deles em `jogo-detail.component.spec.ts`, num trecho que não escrevi).
- `jev-decide gate`: COMPLETE 0,92, scope_creep 0,39 (o primeiro resumo, mais curto, deu 0,69).
- `jev-gate` no primeiro commit: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`.

## Navegador (jar da fix/be-juncao-4, 360 e 390)
Passou nas duas larguras: erro ao ler sem rede; dar do jogo; criar na hora com 100 letras; escolher (servidor gravou); sem rede (rádio e topo continuam no salvo); confirmação sem sobra lateral; retirar os dois. Sem rolagem lateral.
Conta usada: a de administrador, como Mestre, num NPC.
Não provei no navegador: a lista do jogo ao vivo (4), o texto do passo de criação e as etiquetas nos seletores (5); esses só por teste.

Prints: `/private/tmp/claude-501/s/361368161294/scratchpad/pw/`
Meus processos e o banco `filigrana-pg` foram derrubados.

## Sugestões (não fiz)
- O aviso flutuante "Sem conexão" cobre o "Tentar novamente" e o primeiro título por alguns segundos no celular.
- Com sinal fraco (aparelho "online" sem resposta), o diálogo fica em "Carregando os títulos do jogo" por até 2 min antes do erro, por causa das repetições do `acordar.interceptor`.
