# Marola · ajustes do mural (REVISAO-FE-44) · fix/fe-mural, sem push

Commits
- d56b7bf mural: itens 1 e 2
- 42a4f71 Diário: item 2 em podeSair
- 11cec88 MuralNovosService limpa o número ao sair da conta

diff --stat: 6 arquivos, +200 -16

Checks
- Vermelho antes: 6 testes novos falharam.
- um-teste.sh npx vitest run (mural, anotações, mural-novos, voltar-fecha.cobertura, ficha-detail.mural, fichas-list, sidebar): 7 arquivos, 95/95.
- tsc -p tsconfig.app.json --noEmit: exit 0.
- Gate: COMPLETE conf=0.99 scope_creep=0.5 security=0.06

Decisão minha, para conferir
- O envio (POST/PUT) não tem prazo e o interceptor não corta gravação. Só o `return false` prenderia a pessoa num envio travado.
- Até 20 s de envio: não sai, sem pergunta. Depois: "Envio demorando" (Sair / Esperar), avisando que ainda pode ser publicado/salvo e que, se sair e falhar, o texto se perde.
- Falha no envio: volta a pergunta normal, texto no editor.

Sugestões (não feitas)
- Diário: o X/Cancelar durante o envio ainda oferece "Descartar" (o mural já trava).
- Voltar durante os primeiros 20 s não dá retorno além do botão carregando.

Sem navegador.
