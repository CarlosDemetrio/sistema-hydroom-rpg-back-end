# PACOTE FE-7B · Diário: anotações e imagens
Worktree: a criar pelo Orquestrador (branch fix/fe-diario). Depende de: FE-3.
Regras comuns, verificação e entrega: as do cabeçalho de [FE-7](FE-7.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-7.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/{ficha-anotacoes-tab,anotacao-card,ficha-galeria-tab,imagem-card}/**, shared/pipes/markdown.pipe.ts.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-7.md e achados/.

## Desenho: TELAS parte 2 (anotação) e TELAS-2 parte 3.4 (imagens)
Itens: J43, J46, J47, J71 (anotação e imagem), J79, J82; MB-53 a MB-56; QA-60, QA-100, QA-105.
Teste primeiro: os aceites 2.4 da TELAS; na galeria, excluir pede confirmação e arquivo acima de 10 MB mostra o aviso.
Pronto quando: aceites 2.4 (TELAS) e 3.4 (TELAS-2), specs verdes, gate COMPLETE ≥ 0,90.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `diario.visibilidade`: marcado ⚠; não colocar até conferir as opções da tela.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20: reler em `ficha/anotacoes` e `ficha/imagens`; editor aberto não é sobrescrito (`app-aviso-mudou-fora`).

## Ações fixas no celular (FE-22)
Barra: "Nova anotação" nas anotações, "Adicionar imagem" nas imagens (no limite, desabilitada com o motivo). Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

Worktree pronta: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe7b (branch fix/fe-diario, com node_modules). Aparência: ../PADROES-UI.md vale sobre o desenho antigo.

Decisão (24/12): o interruptor "Todos os participantes podem ler" e a etiqueta "Compartilhada" SAEM da tela. O back grava visivelParaTodos, mas nunca lê, e jogador só abre a própria ficha. Volta quando houver compartilhamento de verdade (item para a análise do que falta).

Desenho pronto (24/12), em ../achados/temas/LEIA.md: Diário (anotações e imagens). A etiqueta Todos leem não entra: hoje a marca não tem efeito, e para o grupo existe o mural. Aplicar com o FE-28 integrado.
