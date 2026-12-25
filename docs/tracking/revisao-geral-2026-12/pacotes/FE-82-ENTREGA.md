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
# FE-82 acréscimo (itens 5 e 6) · Sopro

**Feito.** Commit `79db911` em fix/fe-numero, sem push. Itens 1–4 sem mudança.

## Item 5: `shared/sinal-de-menos.ts` (`soSinalDeMenos`)
Usada em 6 campos: os 5 do pacote e a **Sorte** (aptidões), que também aceita negativo (−999 a 999).
- A Sorte não tinha o defeito (teste já passava); entrou para ficar igual aos outros.
- ficha-ajustes e Sorte ganharam `(ngModelChange)`: sem ele, sair do campo só com "-" deixaria o número antigo valendo com o campo vazio.
- Defeito confirmado por teste vermelho em 4: histórico de XP, ajustes, efeito de item, faixas (queda).

## Item 6: só conferido, sem código. Os três gravam −3
## Checks
- um-teste.sh, execução final com voltar-fecha.cobertura: 12 arquivos, 275 testes verdes.
- tsc app ok; ng build ok; tsc dos specs sem erro nos arquivos tocados.
- diff: 14 arquivos, +172 −6. Relido após o gate.

## Prova (toque a 390, valor GRAVADO pela API)
- Corrigir XP: −50 (XP 100 → 50). Ajuste: −50. Efeito de item: −50. Condição: −50. Sorte: −50.
- Faixas (queda): o campo mostra "-50", mas o servidor exige mínimo 1 e a tela recusa ("de 1 a 999"). Nada muda.
- Raça, item do catálogo, efeito de vantagem: "-5" selecionado + "-3" → gravou −3.

## Atenção: sujei o ambiente de outro agente
A porta 4277, que eu usei na primeira rodada, passou a ser de um `ng serve` da worktree `wt-fe-form` (proxy para :8177). Meu front não subiu e o seed foi parar lá.
- Criado no banco dele: jogo "FE82" (id 2), ficha "Aria" (id 2) e as condições padrão desse jogo; login de admin@qa.local.test.
- Nada que já existia foi alterado. Não apaguei: quem for dono decide. Se ele contar jogos ou fichas, pode estranhar.
- Refiz tudo em 4279 com banco novo; o script agora aborta se a porta estiver ocupada. A prova dos itens 1–4 foi antes de o outro front subir.
- Meus processos e o banco fe82-pg foram derrubados.

## Sugestão (não fiz)
- Em faixas, "A partir de (%)" não usa a função; não está no pacote e negativo ali não é válido.

## Gate
- jev-gate: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`
- jev-decide gate: `COMPLETE conf=0.88 scope_creep=0.29` (abaixo de 0,90; diff revisado)
