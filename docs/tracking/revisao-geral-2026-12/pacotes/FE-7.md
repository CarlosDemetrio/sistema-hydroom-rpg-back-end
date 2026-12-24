# PACOTE FE-7 · Equipamentos, anotações e galeria
Worktree: a criar pelo Orquestrador (branch fix/fe-itens-notas). Depende de: FE-3.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): stores/ficha-equipamentos.store.ts, JD/components/{ficha-equipamentos-tab,ficha-anotacoes-tab,anotacao-card,ficha-galeria-tab,imagem-card}/**, shared/pipes/markdown.pipe.ts.

Itens: J43, J44 (front), J46, J47, J48 (output inventarioAlterado) a J51, J71, J79, J82.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
core/services/api/ficha-item.service.ts entra no pacote: CT-08 (URL que falha publicada).

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-50 (P0): ao escolher um item, mostrar só o painel de confirmação, com o botão no `#footer`.
  Teste primeiro: dado item escolhido, então a lista não aparece e "Confirmar Adição" está no rodapé.
- MB-53 (P0): anotações em coluna; pastas em `p-select` no celular.
- MB-55: imagem pela transformação da URL do Cloudinary (miniatura `f_auto,q_auto,c_fill,w_400,h_400`; ampliada `f_auto,q_auto,w_1200`), `loading="lazy"`, `width` e `height`. URL que não é do Cloudinary fica como está. Sem dependência.
  Teste primeiro: a miniatura usa a URL transformada; URL de outro host não muda.
- MB-51, 52, 54 e 56: catálogo em lista, motivos em texto, editor com `40dvh`, imagem ampliada em `80dvh`.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-60 (P0, pedido do dono: redesenhar):** vale ../achados/TELAS.md, se houver. Aceite em 1440 e 390: título em largura total e legível; editor largo, barra em uma linha no desktop; tipo e compartilhamento abaixo, sem corte; rodapé sempre visível; textos acentuados.
- **QA-64 (P2):** cada item mostra uma etiqueta só ("Do catálogo" ou "Customizado"), a quantidade e o nome de quem adicionou (vem do BE-2); capacidade reflete o FOR da ficha e atualiza sem reabrir.

## Desenho (Analista - Croqui)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md. Onde ele divergir das seções acima, vale o desenho.
- Parte 2 (anotação) inteira, com os aceites de 2.4; diálogo pelo modelo da parte 5.
- Criar passa a enviar `visivelParaTodos` e `pastaPaiId`; os campos no DTO são do FE-3 (6.3).
- O diálogo de adicionar item segue a parte 5 junto com MB-50 e MB-51.

## Desenho (Analista - Nanquim)
Dividido em FE-7A (mochila) e FE-7B (anotações e galeria). Este arquivo não se constrói direto.
Tela: [achados/TELAS-2.md](../achados/TELAS-2.md), partes 1 a 3.
