# Amuleto · FE-37, desvantagens e penalidades na tela

Worktree `wt-desv`, branch `fix/fe-desvantagens`, sobre 454134c. Sem push. Hash: **ad61d78**.

## Commits
```
ad61d78 test(desvantagem): parcela e total negativos com sinal
d23dbab fix(desvantagem): o assistente só assume e retira a desvantagem
ab410ff fix(desvantagem): seletor de tipo sem corte a 360 px e sem aviso repetido na desvantagem assumida
09871f8 feat(desvantagem): desvantagens na criação, na ficha e no cadastro, com penalidades em vermelho
```

## diff --stat (454134c..HEAD)
```
 src/app/core/models/ficha.model.ts                 |   8 +-
 src/app/core/models/vantagem-config.model.ts       |  22 ++-
 .../ficha-atributos-tab.component.spec.ts          |  12 ++
 .../ficha-atributos-tab.component.ts               |   4 +-
 .../ficha-resumo-tab/ficha-resumo-tab.component.ts |   2 +-
 .../ficha-vantagens-tab.component.spec.ts          | 102 ++++++++++-
 .../ficha-vantagens-tab.component.ts               | 180 ++++++++++++++++++--
 .../efeitos-escolha.component.spec.ts              |   2 +-
 .../efeitos-escolha/efeitos-escolha.component.ts   |   2 +-
 .../steps/step-revisao/step-revisao.component.ts   |   5 +-
 .../step-vantagens.component.spec.ts               | 149 +++++++++++++++-
 .../step-vantagens/step-vantagens.component.ts     | 189 ++++++++++++++++++++-
 .../classes-config.component.spec.ts               |  36 +++-
 .../classes-config/classes-config.component.ts     |  40 +++--
 .../efeito-form/efeito-form.component.ts           |   2 +-
 .../vantagens-config.component.spec.ts             |  92 ++++++++--
 .../vantagens-config/vantagens-config.component.ts | 137 +++++++++++----
 src/app/shared/ajuda/ajuda.textos.spec.ts          |   2 +
 src/app/shared/ajuda/ajuda.textos.ts               |  10 ++
 .../shared/components/desvantagem/desvantagem.ts   |  27 +++
 .../shared/components/parcelas/parcelas.spec.ts    |   8 +
 21 files changed, 931 insertions(+), 100 deletions(-)
```

## Verificação
- Vermelho antes: 18 falhas nos testes novos de assistente, ficha, cadastro e classe; depois mais 1 (assistente sem "Subir"). Os dois testes de parcela e total negativos (último commit) entraram depois do código: não os vi vermelhos.
- Depois: 15 alvos por um-teste.sh, uma execução, 423 testes, 0 falhas. Suíte geral não rodada (é sua).
- ng build ok (sozinho); eslint nos alterados sem erro.
- Telas no qa-r4.jar (cópia minha, portas 8123/8129/4231/5471, contêiner removido): 360, 390 e 1440, claro e escuro; 360 também nos três temas. Sem rolagem lateral, alvos de 44 px; o voltar do celular fecha "Dar desvantagem" sem sair da ficha.
- jev-gate: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao (antes dois RETRY: escopo e falta de prova). Probabilidade por critério: 0,71 a 0,76.

## Como ficou
- Cadastro: seletor Vantagem / Insólitus / Desvantagem; na desvantagem, "jogador pode escolher" e pontos devolvidos; custo enviado "0".
- Classe: bônus por nível aceita negativo e recusa zero; bônus de aptidão aceita negativo (o zero continua aceito, como antes).
- Assistente: grupo "Desvantagens" no fim, só Assumir e Retirar. O jogador vê as permitidas e as que tem; motivos vêm do servidor.
- Ficha: grupo próprio, etiqueta, efeito em vermelho, "Devolveu N"; Mestre dá, sobe e retira; o jogador retira no rascunho a que escolheu.
- Penalidade em vermelho com sinal também em Efeitos da escolha, revisão, total de atributo e prévia do efeito.

## Para a revisão olhar
- Permissão: `podeRetirar` (ficha e assistente) e o filtro por permiteEscolhaJogador.
- Testes antigos que exigiam recusar bônus negativo e usavam a caixa "É Insólitus" foram ajustados ao pacote (a caixa virou o seletor).
- Toquei em ajuda.textos.ts e na lista de chaves do spec. Falta no AJUDA.md (repositório do back, não mexi):
  - `config.vantagem.desvantagem` — **Desvantagem.** É uma fraqueza: não custa pontos, pode devolver alguns e os efeitos costumam ser negativos. *Ex.:* "Manco", -1 em Agilidade, devolve 2 pontos.
  - `criacao.desvantagens` — **Desvantagens.** São fraquezas do personagem. Assumir uma devolve pontos de vantagem; enquanto a ficha é rascunho, dá para retirar. *Ex.:* com "Manco" você perde 1 em Agilidade e ganha 2 pontos.

## Visto e não feito (sugestões)
- No assistente não dá para subir de nível uma desvantagem (o pacote lista só Assumir e Retirar); na ficha dá.
- As cinco desvantagens padrão do jar testado devolvem 0 ponto: o jogador não ganha nada ao assumir. Confirmar se é o desejado.
- O efeito aparece duas vezes quando a vantagem tem descrição do efeito ("−2 Vigor por nível" e "-2 de Vigor").
- Publicar junto com o BE-20C.

## Prints
`entregas/amuleto-prints/` (criação, ficha do jogador e do Mestre, dar desvantagem, lista, cadastro, classe; 390 e 1440 nos nomes, mais 360).

## Decisões do Orquestrador (25/12, 00:00)
- Subir de nível só na ficha, não no assistente: aceito.
- Pontos devolvidos pelas cinco desvantagens padrão (hoje 0): pergunta ao dono.
- Efeito repetido com a descrição: entra no FE-68, pequeno.
