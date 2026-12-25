# 3a · FE-61 entrega 2 (borda de erro em escolha e número) · 208ce7e..93a8098 · APROVADO

Só liga `[invalid]`; regras de validação intactas, coerentes com `podeSubmeter()` no formulário de efeito.

## Provado no navegador (cópia própria, 390, claro e escuro)
- Tipos de item, itens, aptidões, níveis, membros do corpo, pontos de vantagem, prospecção, vantagens:
  ao abrir novo, nada marcado; ao salvar vazio, os obrigatórios vermelhos; ao reabrir, limpo.
- Editar registro existente: nada marcado (6 telas; tipos de item e itens não abri em edição).
- Efeito: abrir limpo; salvar vazio marca o tipo; cada tipo escolhido abre limpo e marca alvo/valor ao salvar;
  cancelar e reabrir limpa. "Avanço de Dado" salva direto, porque não tem campo obrigatório.
- `features/mestre/pages/config`: 37 arquivos, 768 verdes.

## Não provado
Valor negativo ou fora da faixa, build, lint. Os formulários de "Adicionar" que o autor deixou de fora não mudaram.
