# Vigília · merge da fe-juncao-5 + FE-63 · miúdos da aparência

Branch fix/fe-aparencia-miudos (worktree wt-reage), sem push. fix/fe-reage-sozinha intacta em bc672cd.

## Merge
- a70d086 merge: fix/fe-juncao-5. Um conflito (ficha-sessao-tab.component.spec.ts): ficaram os dois lados,
  o meu teste da essência e os dois de carga. 29 testes do arquivo verdes; tsc do app ok.

## Commits
- 6975ab8 1  revisão separa "Falta em Quem é" de "Fora do que a raça permite"
- 7dabb9b 2  valor liberado: recusa no campo com "Voltar para 30"; o resto do passo grava
- 1ebf23c 3  "O mínimo não pode passar do máximo" some ao corrigir
- 4: sem commit (causa não provada)

## Item 2 · como ficou
Vale só em ficha já concluída e para quem não é Mestre, como a recusa do servidor. O front não envia o
valor que seria recusado: grava o resto com o valor liberado no lugar e marca o campo. Regras do servidor
e exceção não mudaram.
Atenção (regra que já existia): se junto o jogador mudar outro campo limitado pela raça (ex.: peso dentro
da faixa), o servidor derruba a exceção ao gravá-lo.

## Item 4 · Raças em branco
- Primeira abertura com cache novo do servidor de desenvolvimento e rede lenta (800 ms, 400 KB/s): abriu normal.
- Pedaço da tela falhando 1 vez: o app recarrega sozinho e abre.
- Falhando 2 vezes: só o aviso "Não foi possível abrir a tela" com "Tentar novamente" e "Agora não",
  e o resto em branco. São os botões que o QA viu; recarregar resolve.
- Não provei por que o pedaço não veio na vez do QA (suspeita, sem prova: servidor de desenvolvimento).
  É o tratamento previsto para pedaço que não vem; não mexi.

## Checks
- Testes vermelhos antes em cada item (1, 2 e 3).
- um-teste.sh em ficha-form, racas-config e ficha-sessao-tab: 17 arquivos, 438 testes, 0 falhas.
  Suíte geral é sua.
- ng build sozinho na fila: ok. eslint: 0 erros, 29 avisos em 2 arquivos.

## Navegador a 390 (ambiente meu, derrubado)
1 "Falta em Quem é: olhos. Fora do que a raça permite: idade."
2 idade 30->31 + origem: recusa no campo, origem gravada, idade 30 e exceção mantidas, sem toast "Erro";
  "Voltar para 30" e Próximo seguem ao passo 2.
3 recusado aparece; corrigido some.
Prints: /private/tmp/claude-501/s/611734049918/scratchpad/shots/

## Portão
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum.
- jev-decide gate: COMPLETE conf=0,60 (abaixo de 0,90), scope_creep 0,26, security 0,10.

## Obs.
Para o teste de primeira abertura movi o .angular/cache da wt-reage para meu scratchpad; um novo foi gerado.
