# Dobradiça · junção fix/fe-juncao-4 → fix/fe-voltar-dialogo

Hash: `2d5e4e2` (pais 1edba2d e 163b577), sem push. Árvore limpa.

- 7 conflitos, todos com os dois lados. Exceção: na galeria, o import de `urlAmpliada` saiu; a junção-4 removeu o
  arquivo `imagem-card/imagem-url` e o build quebrava.
- `VOLTAR_FECHA` posto em profile, header, aparencia e regras-config (ficha-detail ficou coberta pelo conflito).
- Fila, execução única: 23 arquivos (voltar-fecha, conflitos e as telas novas), 471 testes verdes. A primeira
  passada foi antes de tirar o import; a de depois também deu 471.
- `tsc -p tsconfig.app.json` e `ng build` limpos. `tsconfig.spec.json` acusa erros de tipo em specs, inclusive
  3 no meu de cobertura (`node:fs` sem os tipos do Node, como outros specs de theme). Vitest passa.
- Navegador a 390 px (API qa-r4.jar): Aparência fecha pelo voltar, também depois de trocar o tema, sem máscara presa;
  pelo X não sobra voltar vazio. Regras do jogo, "Desligar Ameaça?": voltar fecha, a chave volta a ligada e fica na
  tela, como "Manter ligada" (vale mesmo com a pergunta sem X e sem Esc).
- Suíte geral não rodei. Portas 4397, 8197, 8198 e 5479 derrubadas.
