# PACOTE FE-6A · Modo sessão: salva sozinho e aguenta sem rede
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe6a (branch fix/fe-sessao-jogo, com node_modules; já tem FE-3, FE-4B, FE-21 e o componente do FE-22). BE-2 integrado no back (fix/revisao-geral).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-6](FE-6.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-6.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/ficha-sessao-tab/** (inclui o novo fila-sessao.service.ts e seu spec).
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-6.md e achados/.

## Desenho: TELAS-2 parte 2 (inteira)
Itens: J06 (membros vêm de `estado-combate`), J38, J39; MB-40 a MB-43; QA-63, QA-65, QA-98.
Sai o botão "Salvar estado" (pedido do dono: salvar sozinho). Saída `estadoAlterado`. Dano em membro sai também da vida total, numa ação só (D-N1).
Teste primeiro, na fila: (1) dez −1 geram um PUT; (2) servidor mudou de 18 para 12 com −5 pendente resulta 7; (3) resposta perdida não aplica duas vezes; (4) sem rede a fila persiste e sobrevive à recriação do serviço; (5) desfazer devolve a variação efetiva.
Pronto quando: aceites 2.5, specs verdes, build limpo, gate COMPLETE ≥ 0,90.

## Dano por membro (D-N1, dono, 24/12) · TELAS-2 2.2
- Dano no membro soma no membro e sai da vida total numa ação só; desfazer devolve os dois. Dano geral não toca em membro. Membro com dano >= vida: "Perdido" em destaque.
- Regras do jogo por `GET /api/v1/jogos/{id}/regras` (BE-6): `usaDanoPorMembro` e `danoMembroAfetaVidaTotal`; sem o endpoint ou com erro, as duas ligadas.
- `PUT /vida` leva o valor final de vida e essência (já descontado). O contrato depende do BE-2 (TELAS-2 2.2): confirme no código antes; se o back descontar por cima do `vidaAtual` enviado, PARE.
- Teste primeiro: (6) 5 no braço com vida 14 gera um PUT com braço 5 e vida 9, e o reenvio não muda; (7) desfazer volta braço 0 e vida 14; (8) dano igual à vida do membro mostra "Perdido"; (9) desconto desligado não muda a vida; (10) dano por membro desligado mostra só vida e essência, sem "Onde?", e o PUT não leva `membros`; desligar com a gaveta aberta a fecha na próxima leitura. Esboço em TELAS-2 2.2.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `sessao.vida`, `sessao.essencia`, `sessao.membros`, `sessao.combate`. Valor: `atributoVida`. Só nos títulos.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Fila em `sessao:<usuarioId>:<fichaId>` (a saída apaga). Totais por `core/calculo` (FE-21).
- Depois do FE-20: o sinal `ficha/estado` ou 'tudo' relê o estado; o polling de 30 s (MB-40 a 42) só roda com `conectado()` falso.

Ao usar core/calculo (FE-21): custoBase nulo até o BE-6; preencher snapshot.rascunho (o preview não traz); atributoVidaId e atributoEssenciaId são os ids de VIG e SAB até o BE-6.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
Barra: "Aplicar dano" e "Curar"; em "Mais" essência e, para o Mestre, "Restaurar tudo". A linha de salvamento de TELAS-2 2.2 vira o `[estado]` desta barra (com vida, essência e "Desfazer"), não uma segunda barra. Esboço em FE-22. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

Do QA (FE-18 e): a aba Sessão a 360 px rola de lado (653 px de largura). Aceite: sem rolagem lateral a 360, 390 e com a fonte do aparelho aumentada.

Do QA do BE-2 (R20): desfazer dano manda membros E vidaAtual de antes do dano; só com membros, vida 3 com dano 5 volta como 5. Teste: vida 3, dano 5, desfazer: 3.
