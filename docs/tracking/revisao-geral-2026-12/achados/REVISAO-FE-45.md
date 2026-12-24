# Bitola · 3a FE-45 (a2d4d5d, fix/fe-partes): AJUSTES

## Ajustar (Alavanca)
1. Troca de jogo com partes diferentes. header.component.ts:301 `selecionar` só troca o jogo, não navega, e o parteGuard não roda de novo. Quem está em /jogador/habilidades, /mestre/prospeccao-pendentes ou /mestre/config/{aptidoes,tipos-aptidao,membros-corpo,prospeccao,habilidades} e troca para um jogo com a parte desligada continua na tela (a de habilidades passa a listar as do jogo novo). Deve sair da tela como no link direto; teste para isso.
2. regras-config.component.ts:126-160. Só a chave tocada fica desabilitada enquanto o `efeito` carrega. Um segundo "desligar" nesse intervalo abre outro confirm no mesmo p-confirmdialog e substitui o primeiro: sem accept nem reject, a primeira chave fica desabilitada e mostrando "desligada", com o servidor ligado. Travar as demais enquanto há pergunta em curso (ou desfazer a anterior); teste com duas respostas de `efeito` pendentes.
3. a2d4d5d não tem teste. ficha-wizard.component.ts:807-812: prévia com essencia/ameaca null não gera linha.

## Pendência do pacote (já declarada; é do outro builder)
Seção C e teste 4: com APTIDOES desligada o passo continua na criação, e a criação não relê as partes. Não publicar o FE-45 com a chave de aptidões sem isso. A criação com partes desligadas não foi vista por ninguém.

## Conferido sem defeito (lido no código, não vi na tela)
- Tudo ligado: textos de restaurar/duplicar/subir nível iguais; grade do resumo continua em 3 colunas; rotas e menus só ganham "Regras do jogo".
- Religar: nada é apagado no front; peso e durabilidade escondidos seguem no formulário (peso 0 e pontos de aptidão 3 continuam sendo o padrão de cadastro novo, como antes).
- Número x servidor: contrato BE-24A diz que só a durabilidade muda conta; o front não recalcula por parte e trata essencia/ameaça null.
- Link direto: guard nas rotas listadas.
- Merges af157f2 (interceptor e diálogo de item) mantêm os dois lados.
- Textos de ajuda e aviso dos efeitos: não avaliados (commit próprio).

## Testes (cópia limpa do a2d4d5d)
Execução única, 29 specs: 719 verdes, 1 falha de ambiente (calculo-ficha.casos não achou o arquivo pela posição da cópia). tsc app = 0.
Com CASOS_CALCULO no arquivo do repo do back que está em disco: 42 verdes, 10 falhas, **iguais no 48d5383** (antes do FE-45). Não é deste pacote; vale conferir qual branch do back a Alavanca usa para esses casos.

## Sugestões (não bloqueiam)
- parte.guard.ts: espera até 3 s o GET mesmo quando o guardado diz ligada; no celular a tela demora a abrir.
- ParteDirective (`appParte`) não é usada em nenhuma tela.
