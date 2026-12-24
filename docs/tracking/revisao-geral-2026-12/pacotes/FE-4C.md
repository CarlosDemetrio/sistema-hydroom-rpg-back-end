# PACOTE FE-4C · Vantagens e subir de nível
Worktree: a criar pelo Orquestrador (branch fix/fe-ficha-vantagens). Depende de: FE-3, FE-5A, FE-5B e BE-2.
Regras comuns, verificação e entrega: as do cabeçalho de [FE-4](FE-4.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-4.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/{ficha-vantagens-tab,level-up-dialog}/**.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-4.md e achados/.

## Desenho: TELAS-2 parte 3.1 e TELAS parte 3
Itens: J33, J41, J42, J64, J71 (revogar), J77 (vantagens); CT-42; MB-37, MB-38; QA-86; FX-13 (comprar na aba, com `step-vantagens`).
Entradas novas da aba: `fichaId`, `jogoId`; saída `vantagensAlteradas` para o FE-4A reler o resumo. Usar `app-distribuidor-pontos`, `app-barra-saldo` e `step-vantagens` sem editá-los.
Teste primeiro: saldo 2 e próximo nível custando 2, então "Subir" fica habilitado mesmo com custo já pago 4; teto 10, base 6, nível 3, aceita 1 ponto.
Pronto quando: aceites de TELAS-2 3.1 e TELAS 3.3, specs verdes, gate COMPLETE ≥ 0,90.
