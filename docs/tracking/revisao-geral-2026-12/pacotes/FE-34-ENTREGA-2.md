# FE-34 · ajustes do parecer (cravo)

`fix/fe-ajuste-dado` em **`03eab01`**, árvore limpa, sem push.
- `08fe638` merge da `fix/fe-juncao-6` (`d30a844`)
- `02f6832` os pontos do parecer (12 arquivos, +227 −25)
- `03eab01` só o texto de um comentário (checks rodaram antes dele)

## Feito
1. **Sorte fora de −999..999:** botão desabilitado com "A sorte vai de −999 a 999." Teste com 5000.
2. **Número à vista = estado:** tirei `[min]/[max]` do `p-inputnumber` (ajuste e Sorte). Eram eles que trocavam 5000 por 999 ao perder o foco. A faixa agora é só a validação da tela.
3. **Prévia da distribuição:** parte do bruto (ver o limite abaixo).
4. **Aptidão:** tocar no total abre a conta.
5. **Linhas de atributo e aptidão:** mostram "ajuste" e "condição" e fecham com o total.
6. **Ajuda do dado:** não cita mais prospecção.

## Checks
- 6 testes vermelhos antes; depois **9 arquivos, 232/232**.
- `tsc -p tsconfig.app.json` limpo; `ng build` exit 0; eslint 0 erros.
- `tsc -p tsconfig.spec.json` tem erros em 15 arquivos, nenhum meu (um é o `selects-obrigatorios.spec.ts`, novo na `juncao-6`).

## Navegador (servidor e banco meus, 390; tudo derrubado)
- Linhas fecham: Força "ajuste +1", Vigor "ajuste −2", Acrobacia "ajuste +2", com a conta ao tocar.
- 5000 continua "5.000" depois de perder o foco, na Sorte e no ajuste, com Salvar travado.
- Vida bruta −2 com +3 de Vigor: prévia 1, servidor 1. Bruta −13: prévia 0, servidor 0.
- Não refiz 360, 1440 nem os três temas.
- Para concluir a ficha de prova, mudei o status para ATIVA direto no banco descartável (o back novo exige kit).

Prints: `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/prints-cravo-parecer/`.

## Jev
- `jev-gate`: **RETRY**, só por `testes_falharam` (0,78 a 0,87), com os 5 critérios entre 0,71 e 0,85. Os testes passam (232/232, exit 0); tratei como erro de leitura do classificador.
- `jev-decide gate`: VERIFY_MORE 0,80 (fiz a prova no navegador), depois **COMPLETE 0,88**, abaixo dos 0,90 pedidos. Revisei o diff e não achei excesso.

## Para o back (não mexi)
1. **A prévia não manda o total bruto.** Refaço com vigor, nível, VT, outros e ajuste; equipamento e renascimento não vêm. Com os dois em zero é exato; se não, a prévia pode divergir quando o total está cortado em zero. Mandar `bruto` em vida e essência resolve.
2. **Total cortado em zero deixa a conta vazia** (lido no código, não provado): as parcelas somam negativo, o total é 0, e `ConferenciaOrigens` devolve lista vazia e grava "Origens não fecham" como erro no log.
3. O servidor continua sem limitar a Sorte.
