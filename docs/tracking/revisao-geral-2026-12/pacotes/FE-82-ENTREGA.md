# FE-82 · Sopro

**Feito, com um achado que precisa de decisão antes de publicar.**

## Achado (não corrigi: fora do pacote)
Em "Corrigir XP", digitar `-50` por cima do `-100` selecionado deixa **`50`**: o sinal some, e a correção passaria a SOMAR XP. A prévia "Ver o que muda" mostra antes de gravar.
- Visto no navegador tocando e também sem tocar (caminho que este pacote não mudou).
- Antes, quem tocava via o número juntar; agora vê o número sem o sinal.
- Causa provável (li o código, não testei a correção): só "-" vira `null` em `aoDigitarValor` (ficha-historico-xp), e a escrita de volta limpa o campo.
- Sugestão: pacote curto para não devolver `null` ao campo enquanto se digita o sinal.

## Commits (fix/fe-numero, sem push)
- 2050a74 item 1: primeiro toque em campo focado pela tela mantém a seleção
- caaa974 item 2: Dar XP abre vazio; botão "Repetir 3.000"
- ecb285e item 4: deitado (paisagem, até 480 px), Vida antes das Condições
- Item 3: sem código.

diff --stat: 5 arquivos, +122 -5

## Checks
- Vermelho antes: 4 falhas (itens 1 e 2). Item 4 não tem teste automático (só navegador).
- Final (um-teste.sh, com voltar-fecha.cobertura): 7 arquivos, 230 testes verdes.
- tsc app ok; ng build ok. tsc dos specs tem erros em arquivos que não toquei, nenhum nos meus.
- Ajustei 2 testes antigos de selecionar-numero: chamavam de "segundo toque" o primeiro num campo focado por código.
- Desvio: para juntar a saída detalhada ao gate, rodei uma vez `rtk proxy npx vitest` nos 2 specs FORA do um-teste.sh.

## Prova (jar qa-p6, toque por CDP, banco e portas próprios, tudo derrubado)
- Dar XP 390: abre vazio; Repetir preenche 3000; toque seleciona tudo; digitei 100; gravou 3100.
- Corrigir XP 390: toque mantém -100 selecionado; digitei 70; gravou 3170.
- 844x390, Caído e Sangrando: − e + em y 233-279, clicáveis. Em 390x844 e 1440 a ordem segue igual.
- Se a vida máxima zera (aviso extra no cartão), a barra de baixo cobre metade dos botões deitado.
- Preparação: ficha passada a ATIVA por SQL no meu banco; login de admin.

## Observação
No item 4 a mudança é só visual (CSS order): a ordem de teclado e leitor de tela continua com Condições antes.

## Gate
- jev-gate: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum` (1ª rodada, sem arquivo de critérios: RETRY)
- jev-decide gate: `VERIFY_MORE conf=0.17 scope_creep=0.56` — não deu COMPLETE.
