# 3a · FE-62 (a tela reage sozinha) · 163b577..bc672cd · APROVADO

3 arquivos de produção, no escopo. Specs de ficha-detail, ficha-wizard, partes-jogo e sidebar: 29 arquivos, 529 verdes.

## Junção com fix/fe-juncao-5 (38469c0)
Um conflito, só em ficha-sessao-tab.component.spec.ts: imports (linha 24) e um bloco de testes (linha 201).
Resolver ficando com os dois lados (fechar o `});` de cada teste). Código de produção junta sozinho;
na árvore juntada `tsc -p tsconfig.app.json` passa e 12 arquivos (regras, ficha-detail, wizard, sidebar, voltar) deram 216 verdes.

## Provado no navegador a 390, Mestre e Jogador juntos, comparando com 163b577
- Uma mudança de regra: só um pedido novo além da base em todas as abas, GET /regras 2× (antes 1×).
  Na Sessão há ainda o estado-combate e, quando o valor muda, +1 resumo e prospecção.
- 6 mudanças seguidas: cresce em linha (12 /regras, 6 dos demais), sem cascata, e a tela termina certa.
  Na base a Sessão seguia mostrando Essência desligada.
- Foco e texto mantidos: título do Diário com o editor aberto (regra e participante novo) e nome na criação
  (aptidões desligada e religada: 1 de 4 e volta a 1 de 5).
- Outro jogador pede para entrar: quem está na ficha com diálogo fica.
- Banido com a conferência atrasada 7 s: continua na tela e sai quando a resposta chega, com o texto guardado.
- Banido com a conferência falhando: não é tirado; o que foi digitado e o foco ficam.

## Sugestões, não bloqueiam
1. core/services/regras/partes-jogo.service.ts:57-60: o GET /regras repete o da releitura da ficha, e não há
   ordem entre respostas (sem switchMap): em duas mudanças rápidas com rede ruim, a antiga pode chegar por último.
   Não reproduzi.

## Fica aberto
C (conta banida) depende do servidor publicar ou fechar o canal; não mexido, como diz a entrega.

## Não provado
Rede toda caída (só a conferência), conta banida, telas do Mestre com texto digitado, expulsão pela parte
desligada no navegador, "Aplicar dano" aberto na hora da mudança.
