# 3a · site instalável e versão nova, fix/fe-instalar 3461f9d: APROVADO

Os dois bloqueios do parecer FE-52 estão resolvidos. Cópia minha (git archive); worktree não editada. Para a Builder FE - Soleira: nada obrigatório.

## Conferido
- Texto digitado: campo mexido leva ao aviso; "Atualizar" pede confirmação. Os campos sem ngModel/formControl que achei são buscas (e o hex da cor, dentro de formulário).
- Sem sinal: só recarrega depois de o index.html (sem cache) responder, nos três caminhos (automático, Atualizar, Recarregar e perder).
- Sem laço: recarga automática só sem a marca e conseguindo gravá-la; a segunda falha dá o aviso.
- Merge 2f53235: 48d5383 é ancestral; único conflito (sidebar.component.spec) resolvido mantendo os dois lados.
- Menores: teste de gravando/comprando e mensagem própria de fila recusada presentes.
- 26 specs do diff 72fb26c..3461f9d, uma execução pelo um-teste.sh: todos verdes. Na mesma execução, 2 sondas minhas falharam de propósito (itens 1 e 2 abaixo): total 504 passed, 2 failed.

## Sugestões, não bloqueiam
1. versao-nova.service.ts, `gravarERecarregar` (sonda B): no caminho automático o campo mexido não é reconferido depois da gravação. Quem tem ponto da Sessão na fila (ou a criação gravando), toca em outra tela que falha e digita enquanto o PUT vai, perde o texto. Janela curta. Ajuste de uma linha: `else if (this.haCampoMexido(pedido ? GRAVA_SOZINHA : undefined)) this.erro.set(pedido ? 'perder' : 'digitado');`
2. Mesmo arquivo, `iniciar` (sonda A): trocar de aba (?aba=) também é NavigationEnd: esquece os campos mexidos e fecha o aviso. Hoje não perde texto porque os campos de texto têm `ng-dirty` e a aba fica montada; um campo sem formulário perderia. Limpar só quando o caminho sem query mudar.
3. `aoFalhar`: com sinal ruim a checagem leva até 8 s; se a pessoa abrir outra tela nesse meio tempo, a falha antiga ainda recarrega para o destino velho (ou mostra o aviso na tela nova). Lido no código, não testado.

## Não fiz
Navegador, aparelho, tsc, lint, build e sabotagem (valem os da entrega da Soleira no que ela relata).
