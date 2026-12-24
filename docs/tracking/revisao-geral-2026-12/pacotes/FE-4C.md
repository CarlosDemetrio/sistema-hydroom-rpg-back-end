# PACOTE FE-4C · Vantagens e subir de nível
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe4c (branch fix/fe-ficha-vantagens, sobre fix/fe-wizard, com node_modules; já tem FE-3, FE-4B, FE-5A, FE-5B, FE-9, FE-19 e FE-22). BE-2 integrado no back.
Regras comuns, verificação e entrega: as do cabeçalho de [FE-4](FE-4.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-4.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/{ficha-vantagens-tab,level-up-dialog}/**.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-4.md e achados/.

## Desenho: TELAS-2 parte 3.1 e TELAS parte 3
Itens: J33, J41, J42, J64, J71 (revogar), J77 (vantagens); CT-42; MB-37, MB-38; QA-86; FX-13 (comprar na aba, com `step-vantagens`).
Entradas novas da aba: `fichaId`, `jogoId`; saída `vantagensAlteradas` para o FE-4A reler o resumo. Usar `app-distribuidor-pontos`, `app-barra-saldo` e `step-vantagens` sem editá-los.
Teste primeiro: saldo 2 e próximo nível custando 2, então "Subir" fica habilitado mesmo com custo já pago 4; teto 10, base 6, nível 3, aceita 1 ponto.
Pronto quando: aceites de TELAS-2 3.1 e TELAS 3.3, specs verdes, gate COMPLETE ≥ 0,90.

Regra do dono (24/12): vantagem pode ser exclusiva de uma classe, de uma raça, ou de raça + classe. Já é representada por pré-requisitos RACA e CLASSE (OU dentro do tipo, E entre tipos: Elfo + Mago exige os dois).
Vantagem com `foraDoPerfil` não aparece em "Posso comprar" nem em "Ainda não"; fica atrás de "Ver as de outras raças e classes". As exclusivas do personagem vêm primeiro, com a etiqueta ("Exclusiva: Elfo + Mago"). `irregular` mostra aviso com o que fazer.

Contrato das vantagens: achados/CONTRATO-BE2.md.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `vantagens.saldo`, `vantagens.custo` (modo por nível: `vantagens.custoPorNivel`), `vantagens.origem`, `vantagens.insolitus`, `subirNivel.tela`.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Saldo e custo na hora por `core/calculo` (FE-21); "pode comprar" e motivos só do servidor. Botão travado por item; recusa volta o saldo. Level-up usa `aplicarDistribuicao`.
- Evento `ficha/vantagens` com diálogo aberto: recalcular saldo sem perder a escolha.

Saldo de pontos pode vir negativo (BE-3): mostrar "Você distribuiu 2 pontos a mais" e deixar só diminuir.

Ao usar core/calculo (FE-21): custoBase nulo até o BE-6; preencher snapshot.rascunho (o preview não traz); atributoVidaId e atributoEssenciaId são os ids de VIG e SAB até o BE-6.

## Ações fixas no celular (FE-22)
Barra: "Comprar vantagem" (sem saldo, desabilitada com o motivo); Mestre, secundária "Conceder Insólitus". Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

Do QA (R17, R19): nas gravações de atributos e aptidões mandar só o que a pessoa edita (id, base e nivel; id e base), nunca outros, sorte ou classe. Teste com raça que tira atributo.
