# Número no Safari · Cinamomo

**Feito.** Commit `80c7951` em fix/fe-numero-safari (sobre 980434a), sem push.
2 arquivos, +277 −129: `src/app/shared/selecionar-numero.ts` e o spec. Sem CSS nem mudança por tela.

## Causa (medida)
Com o campo já todo selecionado, o navegador só solta a seleção DEPOIS do `click`. O `select()` feito no clique era desfeito em seguida. O WebKit faz isso no toque e no mouse.

## Correção
- A seleção antiga é solta ao apertar e refeita no próprio clique. Digitar logo em seguida já substitui.
- No iPhone, tocar em cima dos algarismos selecionados não gera clique; o segundo toque também funciona ali.
- Arrastar já no primeiro toque escolhe só o trecho.
- Depois de mais ou menos, um campo que a tela foca volta a ser selecionado (antes não era).

## Prova: valor GRAVADO, lido pela API
Campos: Corrigir XP, Dar XP, dinheiro (carteira da ficha), ajuste, ajuste com mais e menos. Com e sem foco prévio, 10 vezes cada.

| Motor | Resultado |
| --- | --- |
| WebKit, iPhone 13 emulado (toque) | 100/100 |
| WebKit de mesa (clique) | 100/100 |
| Chromium com toque | 100/100 |
| Chromium de mesa | 100/100 |
| Safari do simulador, iPhone 16, iOS 18.3 (só ajuste) | 12/12 |

- Controle com o código antigo, campo focado: 0/6 em cada WebKit (dinheiro 1 virou 120; -100 virou -10010).
- Na versão final, a primeira passada teve falhas em 5 combinações: eu a rodei junto com testes e build (carga 23) e a página não abria a tempo; em mais/menos, o roteiro comparava com o valor da lista ainda não recarregada. Corrigi o roteiro e repeti essas 5 com a máquina livre: 10/10 em todas.
- Segundo toque no meio, Tab e colar: ok nos 4 motores. Arrastar: ok nos 2 de mesa. Toque longo: seleção nativa no Chromium com toque e no simulador.
- Teclado: o campo continua focado após o toque e ao usar mais e menos nele. O teclado na tela em si não apareceu no simulador, então não o vi abrir nem fechar.

## Não testado
- **iPhone físico.**
- **Firefox:** a cópia no cache do Playwright está incompleta (falta libmozglue). Não baixei outra, porque a autorização era só para o WebKit.
- "Dinheiro" do painel do Mestre: o provado foi o da carteira; é o mesmo tipo de campo.

## Checks
- Vermelho antes: 10 falhas pelo defeito, mais 3 nos dois ajustes seguintes. Spec final: 43 verdes.
- um-teste.sh, 16 arquivos de telas com número: 336 verdes. Não rodei a suíte inteira.
- tsc, eslint dos 2 arquivos e build de produção ok.
- O spec foi reescrito: os testes antigos simulavam o navegador soltando a seleção antes do clique, por isso passavam com o defeito.

## Gate
- jev-gate (com o pacote FE-82): `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`
- jev-decide gate: `COMPLETE conf=0.69 scope_creep=0.25`, abaixo de 0,90; reli o código, sem ajuste.

## Limpeza
Banco, portas, processos e simulador meus derrubados.
