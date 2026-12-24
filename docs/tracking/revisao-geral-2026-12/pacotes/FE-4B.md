# PACOTE FE-4B · Aba Ficha: resumo, atributos e aptidões
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe4b (branch fix/fe-ficha-aba, com node_modules, já com FE-9 e FE-3; o FE-3 está em revisão). Depende de: FE-3.
Regras comuns, verificação e entrega: as do cabeçalho de [FE-4](FE-4.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-4.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/{ficha-resumo-tab,ficha-atributos-tab,ficha-aptidoes-tab}/**.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-4.md e achados/.

## Desenho: TELAS-2 parte 1.4 (Aba Ficha)
Resumo mostra identificação, XP, ameaça e bônus (atributos não se repetem); atributos e aptidões em linhas; aptidões em `p-accordion` recolhido com busca.
Novas entradas que o FE-4A passa: a ficha (identificação) no resumo. Combinar o nome `ficha`.
Itens: J31, J77 (aptidões), J05 se aberto; CT-45; MB-35, MB-36.
Teste primeiro: nível 1 e 0 XP na tabela padrão mostra "Faltam 3.000 XP para o nível 2"; sem níveis, o texto de jogo sem níveis.
Pronto quando: sem tabela nem rolagem lateral em 390, specs verdes, gate COMPLETE ≥ 0,90.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- Um "?" por título: `ficha.nivel`, `ficha.atributos`, `ficha.impeto`, `ficha.bonus`, `ficha.aptidoes`, `ficha.sorte` (⚠: não colocar até conferir), `ficha.gloria` (idem), `ficha.vida`, `ficha.essencia`, `ficha.ameaca`. Valores: `atributoVida`, `atributoEssencia`, `xp`, `xpProximo`.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Totais pelo snapshot; reler no sinal que o FE-4A repassa. Ímpeto e bônus nunca calculados à mão: `core/calculo` (FE-21).

Do FE-21: aplicarDistribuicao recebe {atributos: {fichaAtributoId: {base?, nivel?}}, aptidoes: {fichaAptidaoId: base}}; saldo e teto por saldoDePontos e cabeNoTeto.

Saldo de pontos pode vir negativo (BE-3): mostrar "Você distribuiu 2 pontos a mais" e deixar só diminuir.

Ao usar core/calculo (FE-21): custoBase nulo até o BE-6; preencher snapshot.rascunho (o preview não traz); atributoVidaId e atributoEssenciaId são os ids de VIG e SAB até o BE-6.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
Barra: jogador com pontos, "Distribuir pontos (N)" (o botão do aviso some no celular); Mestre, "Dar XP"; sem isso, nenhuma barra. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

## Roteiro do QA (revisão 3a do Cerne; 390 e 360, claro e escuro; XP, índole e NPC só depois do FE-4A)
1. Jogo padrão, nível 1 e 0 XP: faltam 3.000, barra em 0; dar 1.500: 50%.
2. Jogo sem níveis: texto próprio, Mestre com atalho; jogador sem.
3. Último nível: "Nível máximo".
4. Ficha sem raça e sem classe; jogo sem bônus, sem atributos, sem aptidões: textos, sem linha vazia.
5. Bônus com nome longo e vida de 4 dígitos a 360: sem rolagem lateral nem palavra cortada.
6. Aptidões: recolhidas, abrir, buscar sem acento, grupos com nomes do Mestre, teclado não cobre a busca, total igual à soma.
7. Atributos: nome e sigla renomeados; atributo excluído some; total = base + nível + outros.
8. Cada "?" abre a um toque, 44 px, fecha e devolve a tela; nomes de vida e essência do jogo.
9. Conceder XP só Mestre; toque duplo em rede lenta dá XP uma vez.
10. NPC liberado visto pelo jogador e pelo Mestre.
11. Derrubar a rede ao abrir: aviso de níveis e retomada.
