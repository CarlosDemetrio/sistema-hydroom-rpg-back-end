# Verniz: cores do tema, o que faltava (24/12)

Ramo `fix/fe-tema-cores`, worktree `/private/tmp/claude-501/s/914620465503/scratchpad/wt-tema`. Sem push, sem coautoria.
- merge da `fix/revisao-geral` (ficha nova), sem conflito
- `b2d0dcc` fix(tema): 27 arquivos, +146 / -95

## Resolvido
| Item | O que foi feito | Prova |
|---|---|---|
| M1 borda de campo | #6B8277 claro, #7F988B escuro | teste do tema; sumiu da medição |
| M2 chave desligada | mesmas cores; no escuro a bolinha ficou escura para aparecer | só teste do tema |
| M3 toast "Atenção" | texto #5E3B00 | só teste do tema |
| M4 toast "info" | fundo `--app-apoio`, texto normal, sem azul | só teste do tema |
| M5 lupa | #52675D | sumiu da medição (ver abaixo) |
| M7 Cancelar neutro | 25 confirmações; toda confirmação fora da ficha tem | contagem por arquivo |
| M10 secundário no escuro | texto e contorno em surface.200 (#C5D6CC) | teste do tema; sumiu da medição |
| B1 faixa da administração | verde, sem a etiqueta ADMIN | teste do layout; medição |
| B3 selo ADM | p-badge neutro, 14 px | testes do topo |
| B4 Salvar desligado | fica ligado e diz o que falta: diálogos de configuração, vantagem, efeito e nome no perfil | testes de atributos, bônus, aptidões e efeito |
| Seção 3 | pontos ganhos em negrito; "máx" em texto de 14 px; "Sim" da tabela já não era etiqueta | testes dos arquivos |
| Seção 4 | prévia da raridade: quadrado de 12 px + texto | testes de raridade |

## Resta
| Item | Onde | De quem |
|---|---|---|
| NPC em `warn` | `ficha-header.component.ts` | Arremate |
| `--p-red-*` | ficha-sessao, ficha-anotacoes, ficha-equipamentos, ficha-header | Arremate |
| Cancelar em cobre | conferir as confirmações de ficha-detail e ficha-form (não mexi) | Arremate |
| M8 | botão "para distribuir" (ficha); não conferi se já mudou | Arremate |
| M9 | ícone da tabela vazia: está no rascunho da etapa b (`2215539`) | etapa b |
| M6 | ícones da entrada; a medição não acusou | Rastelo (conferir integração) |
| B4, fora do "Salvar" | "Adicionar", "Próximo", "Salvar visibilidade", "Alterar tipo", "Banir" seguem desligados (a norma dispensa); "Próximo" e "Salvar visibilidade" são 1,9 no claro | decidir |

## Checks
- `tsc -p tsconfig.app.json`: 0 erros. `tsconfig.spec.json` tem erros antigos de tipo em specs.
- vitest dos arquivos tocados e vizinhos, um por vez pela fila: a única falha foi no teste novo do tema, corrigido (7/7).
- Contraste (script a440b2d, instância própria na 4218, já derrubada): 268 leituras, **1 reprovado**, a lupa de Meus jogos contra a faixa. É falso positivo: no print ela está sobre o campo branco.
- Saída 2 da medição: o script ainda pede 9 abas na ficha (tab:5 a tab:8 falham); a ficha nova tem 5. **Precisa ajustar `GRUPOS`** antes da próxima rodada.
- Não vistos na tela: toasts, chave desligada e confirmações novas.

## Jev
1ª: RETRY conf=0.32 (resumo curto). 2ª: `COMPLETE conf=0.79 scope_creep=0.23 security=0.07`.
Abaixo de 0,90: revisei o diff e não achei nada fora do pedido. Sugiro revisão de código, com atenção ao B4 (muda comportamento dos botões).

A instância antiga da Talha (4217) já não está no ar.
