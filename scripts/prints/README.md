# Refazer os prints da documentação

Um comando cria o jogo de exemplo e fotografa as telas de novo:

```bash
cd scripts/prints
npm install
npx playwright install chromium    # só na primeira vez
npm run prints
```

Antes, deixe o servidor, as telas e a entrada de teste no ar, como explica o [README](../../README.md). As imagens saem em `docs/wiki/imagens/`.

| Quero | Comando |
|---|---|
| Outro endereço das telas | `SITE=http://localhost:4391 npm run prints` |
| Outra pasta | `DESTINO=/caminho/da/pasta npm run prints` |
| Um print só | `npm run prints -- --so=temas-celular` |
| Também as telas que ainda vão mudar | `npm run prints -- --todos` |

## O que ele faz

1. Entra pela tela de login com as quatro contas de teste e aprova as que estão pendentes. Elas passam a se chamar Marina, Caio e Lívia.
2. Cria três jogos. O principal é "As Cinzas de Varnholt", com quatro personagens (Ilka, Sorel, Bram e Tavo) e dois NPCs. Caio também deixa uma ficha em rascunho (Nara) e um pedido sem resposta em "O Farol de Ambrel". Os dados estão em `exemplo.mjs`. Rodar de novo aproveita o que já existe.
3. Fotografa cada tela da lista `PRINTS`, em `tirar.mjs`, e grava em WebP.
4. Antes de cada foto, confere se a letra do tema carregou. Se não, para com erro e não grava aquele print: o navegador trocaria a letra sem avisar.

Ele cria contas e jogos de verdade no banco. Por isso só aceita `localhost`; use um banco que possa jogar fora.

## Acrescentar um print

Ponha uma linha em `PRINTS`: nome do arquivo, conta, tamanho da tela e endereço. Se um pacote aberto vai mudar a tela, diga qual em `quando`: o print fica de fora até alguém pedir `--todos`. Quando a mudança entrar, apague o `quando`.

Para tocar em algo antes da foto, use `antes`. Para mudar o jogo e devolver depois, use `prepara` e `desfaz`: o print do Bloqueio equipa o escudo de Bram e o guarda no fim. Prints que usam `prepara` mexem no mesmo Bram; tire um de cada vez. Dois prints são especiais: `dano-ao-vivo` abre duas telas ao mesmo tempo, tira 1 de vida de Bram e devolve no fim; `aguardando-celular` troca, só naquela foto, a situação da conta que a tela recebe, porque as contas do roteiro já estão aprovadas.
