# Cadarço · criação, parte 3 (QA-FE-27, chave de NPC, Vantagens no celular, merge) · wt-fe27, fix/fe-wizard-passos, HEAD 797568a, sem push

## Commits
ea75022 chave NPC · cd9e813 rascunho na aba · aa847a1 voltar após concluir · e87828f e 797568a Vantagens · ad1c64f merge da fix/revisao-geral 0453a4e (1 conflito no construtor do wizard: ficaram os dois trechos).

## Feito
- O não gravado volta após sessão caída ou recarga, com aviso, inclusive o passo 1 antes de criar. Apaga ao gravar, concluir, sair sem salvar, logout ou outra conta. Coberto por teste; não derrubei sessão na tela.
- Voltar depois de concluir não reabre o assistente (teste com Router real).
- Chave de NPC: 40x24 a 390.
- Vantagens a 390: primeira categoria em 449 px (antes ~600); faixa presa ao rolar; sem seletor; aba "Disponíveis"; 1 ou 2 categorias abertas. Prints em entregas/prints-cadarco-vantagens/.
- A faixa nova substitui a barra de saldo neste passo: a barrinha de progresso e o "?" de saldo saíram (fica o "?" do passo). O NPC mantém a frase de gastos.

## Checks
Depois do merge: 35 arquivos, 632/632; depois do último ajuste, step-vantagens 39/39. ng build e tsc do app sem erros; tsc dos specs tem 1 erro anterior (step-identificacao.component.spec.ts:313). eslint dos arquivos da casca sem erros antes do merge. Suíte geral não rodada.

## Jev
gate: COMPLETE conf=0.37 scope_creep=0.40 security=0.78 (parte 2 tinha dado RETRY 0.55). ABAIXO de 0,90: não considero pronto sem a 3a. O ponto sensível é o sessionStorage (nome e pontos do personagem na aba).

## Falta
- Diário: a guarda entrou pelo merge e os testes da ficha passam; na tela, com a opção do roteador, não conferi (a Bainha tinha testado no ramo dela).
- Partes desligadas (FE-45): aguarda seu aviso.
