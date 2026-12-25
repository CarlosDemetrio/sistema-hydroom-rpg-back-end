# Azulejo: FE-61, três miúdos do celular

Ramo `fix/fe-miudos-celular`, worktree `/private/tmp/claude-501/s/713755736772/scratchpad/wt-miudos`. Sem push, sem coautoria, árvore limpa.

| Commit | Item | Correção |
|---|---|---|
| `2e38f31` | 1 rodapé da revisão | no celular o botão final mostra só o verbo ("Concluir", ou "Salvar" fora do rascunho); o nome inteiro vai no leitor de tela. No computador não muda |
| `bf4525d` | 2 foco no passo 3 | `scroll-padding-top: 108px` em `styles.css`, como o passo 4. A faixa mediu 107 px (não 105) |
| `208ce7e` | 3 galeria | a redução refaz com a última escolhida; se a última passa de 40 MB, nada sai e fica o aviso |

**Muda texto na tela (conferir):** item 1, "Concluir personagem" / "Concluir NPC" / "Salvar alterações" ficam curtos só no celular. Sem encurtar, os três botões não cabem em 360.

## Checks
- Antes do código, falharam os 4 testes novos. Depois: 15 arquivos (criação, galeria, barra de ações, rodapé), 283/283. Suíte geral não rodada.
- `tsc` do app 0; build verde.
- Jev: `COMPLETE conf=0.73 scope_creep=0.29 security=0.04`. Abaixo de 0,90; reli o diff do código. Pede a revisão.

## Navegador (rascunho 67 do QA; gravações respondidas pelo navegador, só o `preview` de cálculo passou)
- 390 e 360: Voltar, Concluir e Mais numa linha, 44 px de altura, nenhum texto cortado.
- 390, 360 e 1280: Shift+Tab de baixo para cima no passo 3, 30 focos, nenhum coberto.
- Galeria: não vi no navegador (é de tempo; coberta só por teste).
- Prints em `entregas/prints-azulejo-miudos/` (`revisao-*`, `passo3-teclado-*`); abri o `revisao-360`.

## Sobra (não mexi)
- Galeria: escolher outra foto depois que o envio já saiu ainda fecha o diálogo no sucesso e descarta a nova. Lido no código, não reproduzido.
