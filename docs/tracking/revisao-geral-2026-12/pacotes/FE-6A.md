# PACOTE FE-6A · Modo sessão: salva sozinho e aguenta sem rede
Worktree: a criar pelo Orquestrador (branch fix/fe-sessao-jogo). Depende de: FE-3 e BE-2 (BE-32: 0 de vida não pode voltar ao máximo).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-6](FE-6.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-6.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/ficha-sessao-tab/** (inclui o novo fila-sessao.service.ts e seu spec).
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-6.md e achados/.

## Desenho: TELAS-2 parte 2 (inteira)
Itens: J06 (membros vêm de `estado-combate`), J38, J39; MB-40 a MB-43; QA-63, QA-65, QA-98.
Sai o botão "Salvar estado" (pedido do dono: salvar sozinho). Saída `estadoAlterado`. Dano em membro não altera a vida total (D-N1).
Teste primeiro, na fila: (1) dez −1 geram um PUT; (2) servidor mudou de 18 para 12 com −5 pendente resulta 7; (3) resposta perdida não aplica duas vezes; (4) sem rede a fila persiste e sobrevive à recriação do serviço; (5) desfazer devolve a variação efetiva.
Pronto quando: aceites 2.5, specs verdes, build limpo, gate COMPLETE ≥ 0,90.
