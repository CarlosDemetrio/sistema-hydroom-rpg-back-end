# FE-33 · aparência e origem (Camafeu, 24/12 21:25)

Branch `fix/fe-aparencia`, HEAD `04b509d`, árvore limpa, sem push. Traz a `fix/fe-wizard-passos` (e51be6b) por merge.

**Estado: código pronto e verde; falta parte da conferência na tela. O gate NÃO deu COMPLETE: `VERIFY_MORE conf=0.89 scope_creep=0.59 security=0.28`.**

## Commits
- b8a43f2 regras da raça, modelos e chamadas
- aff0837 faixas e cores na raça (Mestre)
- 58ff0ea criação: campos, revisão, pendências
- f588a98 ficha: bloco "Quem é" e "Editar aparência"
- 22fb03a merge de e51be6b, com o rascunho da aparência campo a campo
- 04b509d correção: duas mudanças seguidas não apagam a primeira

`git diff --stat 797568a..HEAD`: 31 arquivos, +1982 −49 (inclui o que veio da e51be6b: `rascunho-criacao.ts`, `auth.service.ts`, `styles.css`).

## Checks
- 404 testes em 22 arquivos de spec, 0 falhas (só o que foi mexido; a suíte geral é sua).
- `ng build` ok. eslint nos arquivos alterados: 0 erros, avisos apenas.

## Visto na tela (390x844, só tema escuro)
Prints em `entregas/prints-camafeu/`. Servidor: `fix/be-aparencia` com b21ba006.
- Jogador: criou Ikarúz, altura 1,90 com aviso da faixa, idade 25, peso 30,5, cor só da lista, origem.
- Revisão cobra o que falta; "Concluir" volta a "Quem é" com foco no primeiro campo pendente.
- Corrigido, concluiu, e a ficha mostra "Quem é".
- Ficha concluída, apagar a idade: 422 e o motivo aparece no próprio campo.
- Sem rolagem horizontal; campos com fonte de 16 px; idade abre teclado numérico.

## Falta (não comecei nada disto)
1. **Tema claro**: nenhum print.
2. **360x800 e 1440**: não conferidos.
3. **Tela do Mestre no navegador**: nada visto. Seção "Aparência" da raça (`racas-config.component.ts:384`, salvar em `:541`), inclusive adicionar cor no `p-autocomplete` pelo teclado do celular; chave "Aceitar mesmo assim" (`aparencia-campos.component.ts:230-238`). Só há teste.
4. **NPC** e **troca de raça** no navegador: só há teste.
5. **Toque de 44 px nos `p-select`**: medi 42 px no rótulo interno (com a borda deve dar 44); não medi a caixa de fora (`aparencia-campos.component.ts:70`).

## Decisões minhas, para conferir
- "Falta em Quem é" e o bloqueio do Concluir valem **só em RASCUNHO** e nunca em NPC: o servidor não cobra ficha já concluída, e travar "Salvar alterações" prenderia ficha antiga.
- "Aparência e origem" fica depois de Presença e antes da Descrição (depois de raça e classe, sem intercalar com os três selects).
- Acréscimo 4 aplicado: "Concluir" segue ligado.
- Falha ao ler a aparência: na criação/edição cai em "Não foi possível abrir" (o pacote pede `forkJoin`); na ficha, o bloco só não aparece.
- No merge, a partida do rascunho fica vazia enquanto `passo1Salvo` está vazio (entre criar a ficha e a resposta). Na e51be6b, `JSON.parse('')` estoura aí quando há descrição e a rede demora: **vale conferir na fix/fe-wizard-passos**.

## Armadilhas
- Componente filho que monta o valor novo a partir do `input()` perde mudanças seguidas; `aparencia-campos` usa `linkedSignal`. Os testes com mock síncrono não pegavam, só o navegador.
- `p-inputnumber` não aceita `inputmode`; a idade usa `[pt]`.
- Com um campo em foco no celular, a barra com "Próximo" some: em roteiro de navegador, tirar o foco antes de clicar.
- O dev server demora na primeira abertura de `/fichas/{id}/edit` (mais de 3 s em "Carregando as opções").
- Publicar **junto** com o BE-20A.

## Sugestões (não feitas)
- `docs/tracking/revisao-geral-2026-12/achados/AJUDA.md`: incluir `criacao.aparencia` e `config.raca.aparencia` (já estão no código e no spec).

## Ambiente
Derrubei o que subi (8490, 4490, 8499) e apaguei o banco `fe33_qa`. Não toquei em 4211, 8080, 8081, 8091, 8099, nem em `.claude/` ou `.mcp.json`. Roteiros de navegador em `/private/tmp/claude-501/s/882338077072/scratchpad/pw/` (lá ficou também a cópia do servidor em `../be`).
