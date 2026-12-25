# Trinco · criação de personagem respeita as partes desligadas · para o Orquestrador e Revisor - Bitola

**Hash:** `23269fd` (branch `fix/fe-partes-criacao`, sem push; parte de f336ba0).
Commits: `0c165bc` merge wizard-passos 797568a · `2f88cfb` partes na criação · `d27384b` merge e51be6b · `3f556e5` guardado na aba · `23269fd` aviso único.
Meus, para revisar: 2f88cfb, 3f556e5, 23269fd (6 arquivos em features/jogador/pages/ficha-form).

## O que faz
1. Relê as partes ao abrir e a cada troca de passo, sem esperar.
2. Aptidões desligadas: 4 passos (numeração, progresso, Próximo, Voltar, menu). O número no endereço não muda; `?passo=3` abre em Vantagens com aviso; o "voltar" do navegador atravessa o passo.
3. Revisão sem bloco, total ou sobra de aptidões; essência e ameaça fora da prévia; pré-requisito de aptidão some dos Detalhes da vantagem.
4. Concluir não pede nem grava aptidões.
5. Desligada no meio: vai para o passo seguinte com um aviso; o marcado fica na tela e na aba, e volta se religarem.
6. NPC igual.
Passo "Quem é" (FE-33): não toquei.

## Servidor (só leitura, back em 0fb83647)
Não exige nada de parte desligada. `completar` cobra raça, classe, gênero, índole, presença, vantagens do perfil e saldos; saldo de aptidão só com a parte ligada. Gravar aptidão desligada é recusado (422), e a tela não manda.

## Limites
- Concluir com aptidões desligadas descarta os pontos de aptidão marcados e ainda não gravados (o servidor recusa gravá-los; o guardado é apagado ao concluir, como sempre).
- Se a recusa vem do servidor no meio, o aviso é o do interceptor (título "Erro", vermelho).
- O Mestre desliga com a pessoa parada num passo: a tela só percebe na próxima troca de passo ou recusa.
- Descrições de efeito de vantagem podem citar aptidão ou essência: não mudei.
- No NPC a criação é por diálogo na lista; o assistente dele só aparece ao editar, e foi esse que provei.

## Checks
Testes antes, falhando; depois uma execução na fila: ficha-form + parte.guard = 12 arquivos, 232/232. tsc app = 0; eslint = 0.
`jev-decide gate` (meus 3 commits): COMPLETE conf=0.97, scope_creep=0.24, security=0.04.
Não rodei suíte geral, ng build nem jev-gate (sem arquivo de pacote).

## Prova a 390 px
Chrome headless, front deste branch na 4212 (já derrubado) sobre o back de QA da 8091 (não mexi nele). Sem rolagem lateral (largura 390).
Fotos em `entregas/trinco-provas-390/` (03 e 10 são de antes/depois do aviso: a 03 tinha o aviso duplicado, a 10 mostra um só).
Sobrou no banco de QA o jogo "Prova 390 Trinco" (id 18), com as fichas de prova e as três partes religadas; apague quando quiser.

## diff --stat (meus commits)
2f88cfb fix(criacao): passos e revisão respeitam as partes desligadas

 .../ficha-form/ficha-wizard.component.spec.ts      | 131 ++++++++++++++++++++-
 .../pages/ficha-form/ficha-wizard.component.ts     | 130 +++++++++++++++-----
 .../step-revisao/step-revisao.component.spec.ts    |   8 ++
 .../steps/step-revisao/step-revisao.component.ts   |   7 +-
 .../step-vantagens.component.spec.ts               |  15 +++
 .../step-vantagens/step-vantagens.component.ts     |   3 +
 6 files changed, 263 insertions(+), 31 deletions(-)
3f556e5 fix(criacao): passo de parte desligada não consome o que estava guardado na aba

 .../ficha-form/ficha-wizard.component.spec.ts      | 32 ++++++++++++++++++++++
 .../pages/ficha-form/ficha-wizard.component.ts     |  3 +-
 2 files changed, 34 insertions(+), 1 deletion(-)
23269fd fix(criacao): recusa de parte desligada avisa uma vez só

 .../jogador/pages/ficha-form/ficha-wizard.component.spec.ts        | 3 ++-
 .../features/jogador/pages/ficha-form/ficha-wizard.component.ts    | 7 ++-----
 2 files changed, 4 insertions(+), 6 deletions(-)
