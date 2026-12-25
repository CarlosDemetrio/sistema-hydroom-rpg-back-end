# Balança · junção da fix/fe-juncao-5 na fix/fe-peso

**Hash: `38469c0`** (merge de `51b28a9` com `2d5e4e2`). Worktree `wt-peso`, sem push.

- Conflito só em `regras-config.component.ts`: ficaram os dois lados (VOLTAR_FECHA e FaixasCargaComponent).
- VOLTAR_FECHA em `faixas-carga` (diálogo e confirmação) e em `ficha-atributos-tab` (gaveta).

## Checks
- `um-teste.sh npx vitest run`: 12 arquivos, 133/133 (voltar-fecha e cobertura, regras-config, meus specs, ficha-detail).
- `tsc --noEmit -p tsconfig.app.json`: limpo. No `tsconfig.spec.json` há erros de tipo em specs; nos arquivos que olhei da minha área, só `voltar-fecha.cobertura.spec.ts` (tipos de node), que veio da junção.
- `um-teste.sh npx ng build`: exit 0, sozinho.
- `npm run lint`: 0 erros, 74 avisos.
- Suíte geral não rodada.

## Voltar a 390 (navegador, back de prova, tudo derrubado)
- Regras, diálogo de faixa: fecha, fica na tela.
- Regras, confirmação de tirar: cancela, fica na tela, faixas intactas, a pergunta reabre.
- Ficha, gaveta do atributo: fecha, fica na ficha, reabre.
- Sem erro de página. Print: `prints-balanca/voltar-gaveta-390.png`.

## Textos para o achados/AJUDA.md

`carga.penalidade`
**Excesso de peso.** Passar do limite de carga pode baixar números da ficha, conforme o Mestre definiu. Eles voltam sozinhos quando o peso diminui. *Ex.:* com limite de 32 kg, 42 kg passam 10 do limite.

`config.regras.carga.penalidade`
**Excesso de peso.** Quem passa do limite de carga perde os números da faixa mais alta que alcançou; as faixas não somam. Carregar exatamente o limite não tira nada. *Ex.:* com limite de 32 kg, a faixa de 150% vale acima de 48 kg.
