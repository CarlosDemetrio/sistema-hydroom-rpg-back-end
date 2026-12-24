# PACOTE FE-6B · Dados de prospecção na sessão
Worktree: a criar pelo Orquestrador (branch fix/fe-prospeccao). Depende de: FE-3 e BE-1 (GET /fichas/{id}/prospeccao).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-6](FE-6.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-6.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/prospeccao/**, core/services/api/prospeccao.api.service.ts.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-6.md e achados/.

## Desenho: TELAS-2 parte 3.3
Itens: J45, J78 (ícone); MB-44, MB-45; QA-59. Entrada nova `recarregar` (número que o FE-4A ou a sessão incrementa); sem ela, o componente lê ao abrir e ao voltar ao app.
Teste primeiro: conceder 2 mostra "2 disponíveis" sem reabrir; usar pede confirmação e cai para 1; sem rede, "Usar" desabilitado.
Pronto quando: aceite de 3.3, specs verdes, gate COMPLETE ≥ 0,90.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `sessao.prospeccao` no título.

Do FE-1: trocar o isMestre() antigo por ContextService.ehMestreAtivo() em prospeccao.component.ts.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20: `recarregar` também no sinal `ficha/prospeccao` ou 'tudo'. Botão "Usar" travado durante a chamada.

## Ações fixas no celular (FE-22)
Nenhuma barra própria; os botões ficam na seção, dentro da Sessão. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.
