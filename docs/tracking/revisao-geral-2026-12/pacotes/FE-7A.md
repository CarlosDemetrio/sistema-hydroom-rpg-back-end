# PACOTE FE-7A · Mochila
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe7a (branch fix/fe-mochila, com node_modules; já tem FE-3, FE-4B, FE-19 e FE-22).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-7](FE-7.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-7.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): stores/ficha-equipamentos.store.ts, core/services/api/ficha-item.service.ts, JD/components/ficha-equipamentos-tab/**.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-7.md e achados/.

## Desenho: TELAS-2 parte 3.2
Itens: J44 (front), J48 a J51; CT-08 (ficha-item.service); MB-50 a MB-52; QA-61, QA-64, QA-99. Saída `inventarioAlterado`.
Teste primeiro: item escolhido mostra só a confirmação, com o botão no rodapé; equipar relê peso e capacidade; limite 0 não mostra barra.
Pronto quando: aceite de 3.2, specs verdes, gate COMPLETE ≥ 0,90.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `mochila.carga`, `mochila.equipado`, `mochila.durabilidade` (detalhe do item), `mochila.raridade` (adicionar). Valores: `atributoCarga`, `multiplicador` (3 até o BE-6).

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20: reler no sinal `ficha/itens` ou 'tudo', sem fechar diálogo aberto.

## Ações fixas no celular (FE-22)
Barra: "Adicionar item". Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

## Roteiro do QA (revisão 3a)
390 primeiro, depois 360 e 1440; claro e escuro.
a) Jogador, mochila vazia: sem erro no console, um só "Adicionar item". b) Do catálogo com quantidade 3 e nota; raridade restrita mostra "Só o Mestre"; toque duplo cria um só; peso muda na hora. c) Equipar e tirar, toque duplo; peso e limite (o cabeçalho da ficha só atualiza ao recarregar até o FE-4A). d) Remover: cancelar mantém, confirmar remove, um aviso só. e) Mestre: gastar durabilidade até 0 em item equipado (desequipa, "Quebrado", não equipa), restaurar; item próprio; jogo sem raridade e sem item. f) Erro no meio de adicionar: diálogo fica com o digitado. g) Nas outras abas a barra "Adicionar item" não aparece. h) 20 ou mais itens: última linha não coberta; busca e tipo com mais de 8 no catálogo.
