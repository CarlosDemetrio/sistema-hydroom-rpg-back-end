# FE-77 · tela do efeito por fórmula (Ampola)

Branch `fix/fe-efeito-formula` (wt-fe-form), sobre `0df42f9`. Sem push. Árvore limpa.
**Entregue em parte; o gate não deu COMPLETE.**

## Bloqueio: "sem alvo e sem fórmula" (item 2)
O BE-57 responde 400 `formula é obrigatória para FORMULA_CUSTOMIZADA` mesmo sem alvo
(`VantagemEfeitoService.validarCamposObrigatorios`; visto no navegador com o qa-57.jar).
Falta no back: aceitar fórmula vazia quando não há alvo. A tela para isso está pronta e
**fora da branch**: `entregas/ampola-so-descricao.patch` (aplica limpo, 66 testes do spec verdes;
botão salva só a descrição, que passa a ser obrigatória). Aplicar junto com o back.

## Na branch
- `a1b9984` `app-formula-editor` com `nivel_vantagem`, `nivel` e siglas, tabela por nível, sem `total`/`base`;
  diz se falta o alvo ou a fórmula. Alvo de bônus já ia em `bonusAlvoId` (teste existente).
  De passagem, no campo alvo: limpar, `appendTo="body"`, sem `text-xs`.
- `25b2f4a` selo "Só descrição, não altera a ficha" na lista (fórmula sem alvo, inclusive as já gravadas).
- Origem do número: sem mudança. Mostra "Vantagem: Braço de Ferro · nivel_vantagem * 2 · +6".

`diff --stat`: 4 arquivos, +108 / -91. Saíram 4 testes (`formulaInvalida`, `siglasDisponiveis`), de métodos removidos.

## Checks (estado commitado)
- vermelho antes: 5 falhas em 163
- vitest (2 specs + voltar-fecha.cobertura): 162/162 · tsc 0 · ng build 0
- navegador, 390 e 1440, claro e escuro: criar `nivel_vantagem * 2` em Força (POST 201 com `atributoAlvoId`),
  dar a vantagem no nível 3, Força 0 → 6, origem certa; a 390 sem rolagem lateral, toque >= 44, texto >= 14.
  Prints: `entregas/ampola-prints/` (01 a 04 são da primeira passada, só no escuro apesar do nome;
  05 antes, 06 ficha e origem, 07 formulário, 08 lista). Alvo de bônus não foi testado no navegador.
- Recusa do servidor: a tela barra a fórmula antes; um 400 sai no aviso de erro padrão com a mensagem do servidor
  (lido no código, sem print).

## Portões
- `jev-gate`: `DECISAO=RETRY REVISAO=SONNET RISCOS=nenhum` (sem prova: "alvo de bônus em bonusAlvoId";
  é o teste que já existia, `deve emitir DTO com bonusAlvoId`)
- `jev-decide gate`: `ESCALATE conf=0.29 scope_creep=0.44 security=0.07`. Passar pela revisão antes de integrar.

## Sugestão
O ng serve da prova caiu uma vez sozinho; subi de novo. Meus servidores e o Postgres `ampola-pg` foram derrubados.
