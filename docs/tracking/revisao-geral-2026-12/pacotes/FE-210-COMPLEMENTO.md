# FE-210 · Complemento (vale junto com o PACOTE FE-210 de UX-CLASSE-NPC.md)
Base: `fix/fe-juncao-13` com o servidor do BE-138 (três PUT de bônus já prontos em `feat/be-habilidades-em-lote`).
Entram os achados T1 e T4 e a parte de Classes e Raças de T3, C3 e C11 (só a ligação) em `achados/ONDE-EDITA.md`:
1. T1: na aba "Nome e descrição" da classe, "Só para as raças" (vazio: qualquer raça) e o interruptor "Insólita: só o Mestre concede". O servidor já aceita os dois. Em Raças, dizer quantas classes ela pode mesmo ter e quais, não "todas as classes".
2. T3/T4: fechar, Cancelar, Esc e voltar perguntam "Descartar as alterações?" quando nome, descrição ou qualquer campo da última aba mudou. Tirar bônus avisa "As fichas desta classe serão recalculadas".
3. C3: o nome da habilidade e da vantagem na aba abre o detalhe dela, com "Editar".
Arquivos a mais: `shared/components/detalhe/detalhe-classe.ts` e `detalhe-raca.ts`. O resto do escopo não muda. Não tocar em `ajuda.textos.ts`, `config-telas.ts` nem nos outros cadastros.
