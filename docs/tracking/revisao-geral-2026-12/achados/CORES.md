# Cores e contraste (FE-51, parte 1)
Revisor - Aquarela, 24/12/2026. Medido em http://localhost:4211, ramo fix/revisao-geral (b20fa71), jogo 12, sem gravar nada. Linhas de código desse mesmo ramo; na wt-fe24 podem ter mudado de lugar.

Prints antes/depois: [claro](prints/cores/etiquetas-claro.png) · [escuro](prints/cores/etiquetas-escuro.png). O "depois" é a paleta aplicada só no navegador, sobre as telas reais.

## 1. Paleta das etiquetas (p-tag e p-badge)
Quatro cores, uma por sentido. Sem azul. O cobre fica só na ação.

| Sentido | Token | Claro: fundo / texto | Contraste | Escuro: fundo / texto | Contraste |
|---|---|---|---|---|---|
| Neutro | `secondary` e `info` | #CBD8D0 / #1D2D26 | 9,8 | #315043 / #F1F7F3 | 8,2 |
| Pendente | `warn` | #F7E0A8 / #5E3B00 | 7,7 | #4A370B / #F6D27A | 7,8 |
| Positivo | `success` | #BFE3CD / #0F4030 | 8,4 | #1B5A41 / #C4F0D8 | 6,5 |
| Negativo | `danger` | #F8D7DD / #8E1530 | 6,8 | #5A1B29 / #FFC2CB | 8,5 |

Conferido na tela em 8 telas, nos dois modos: 62 leituras, a menor 6,5:1. A Talha já pôs esses valores no preset da wt-fe24 (ainda sem commit).

| Significado | Cor | Observação |
|---|---|---|
| Papel (Mestre, Jogador, Administrador) | Neutro | papel não é aviso nem perigo |
| Nível, NPC, categoria e tipo de item, tipo de efeito e de requisito | Neutro | nível fica melhor como texto (PADROES 8) |
| Rascunho, pendente, aguardando, falta fórmula | Pendente | |
| Aprovado, jogando aqui, confirmado, aliado | Positivo | "Ativo" e "Ativa" são o normal: sem etiqueta |
| Morta, banido, recusado, perdido, quebrado, sem vida | Negativo | |
| Abandonada, inativo, revertido, "Não" | Neutro | |
| Raridade e categoria de vantagem | Quadrado de 12 px na cor do Mestre + nome em texto normal | nunca fundo nem texto na cor |

## 2. Correções por gravidade
"Tema" = resolve num lugar só.

### Alta: não dá para ler, ou contraria pedido do dono
| # | Onde | Hoje | Correção |
|---|---|---|---|
| A1 | Etiquetas "info" em todas as telas | azul | Tema: tabela 1. **Feito na wt-fe24** |
| A2 | Sessão da ficha, `ficha-sessao-tab.component.ts:429-430` | Vida verde, Essência **azul**; no painel do Mestre são vermelha e roxa | `var(--app-vida)` e `var(--app-essencia)` |
| A3 | Botão apertado na faixa verde, claro: Voltar, Mais, claro/escuro | texto #F1F7F3 sobre #E4ECE7 ou #FAE3D4: **1,1 a 1,2:1** (some) | `faixa.component.ts:47-50` e `header.component.ts:175` só trocam o `hover-background`: repetir para `active-background`, com `rgb(255 255 255 / .16)` |
| A4 | Foco de teclado sobre o verde, claro | marca e conta **1,07**; Mais e Voltar 1,27; Configurar, claro/escuro e escolha de jogo 2,16 | contorno `var(--app-traco)` (4,99) dentro da faixa e do cabeçalho |
| A5 | Ajuda (?) na faixa, claro: Jogos e Habilidades do jogador | **1,8:1** | a regra de `faixa.component.ts:55` não vence a do próprio `ajuda.component.ts:55`; passar a cor por variável |
| A6 | "Resetar Estado" `ficha-header.component.ts:101` e "Restaurar tudo" `ficha-sessao-tab.component.ts:164`, claro | 2,8 (2,5 apertado) | `severity="secondary"`: reversível, não é aviso |
| A7 | Botão de perigo só texto: "Deletar" `ficha-header.component.ts:113`, "Excluir" `npcs.component.ts:166` e as lixeiras das configurações, claro | 3,1 a 3,8 (3,2 apertado) | Tema: `button.text.danger.color` = #B01E3C no claro (5,6 a 6,8) e #FF9CAB no escuro (7,5 a 9,1) |
| A8 | Categoria de vantagem, `categorias-vantagem-config.component.ts:77` e `:117` | branco sobre a cor do Mestre: 2,9 "Reação", 3,8 "Treinamento Físico", 4,3 "Vantagem de Atributo" | quadrado de 12 px + texto normal; `getContrastColor` (`:239`) deixa de ser usado |
| A9 | Aviso "info" no escuro, em Pontos de vantagem (`p-message`, `pontos-vantagem-config.component.ts:71`) | azul sobre azul, **3,3:1** | Tema: `message.info` neutro. Claro #E4ECE7 / #1D2D26 (12,0); escuro #234035 / #F1F7F3 (10,4) |

### Média
| # | Onde | Hoje | Correção |
|---|---|---|---|
| M1 | Borda de campo, seleção e caixa de marcar | claro 1,7 a 2,0; escuro 1,7 a 2,8 | Tema: `formField.borderColor` #6B8277 no claro (3,4 a 4,1) e #7F988B no escuro (3,5 a 5,8) |
| M2 | Chave desligada (`p-toggleswitch`) | claro 1,7; escuro 1,3 | Tema: fundo da chave com as mesmas duas cores de M1 |
| M3 | Aviso "Atenção" no toast, claro | 2,65 | Tema: `toast.warn.color` #5E3B00 (9,0) |
| M4 | Toast "info" | fundo azul em `app.html:9` | usar `var(--app-apoio)` e texto normal |
| M5 | Lupa dos campos de busca, claro | 2,84 | Tema: `formField.iconColor` #52675D (5,0) |
| M6 | Entrada, escuro: ícones brancos sobre cobre, `login.component.html:7,44,56,68` | 2,18 | trocar `text-white` por `var(--p-primary-contrast-color)` (8,1) |
| M7 | Confirmações: Cancelar em cobre cheio ao lado do botão vermelho. Visto em Excluir atributo, Excluir NPC e Deletar ficha | dois botões cheios disputando | `rejectButtonProps: { severity: 'secondary', outlined: true }`. Só Usuários, Equipamentos, Galeria e Anotações já usam `rejectButtonProps`; conferir os outros `confirm({` |
| M8 | "38 atrib. + 58 apt. para distribuir", `ficha-header.component.ts:55` | laranja `warn`, quase igual ao cobre; foco 2,8 | botão principal padrão, sem `severity` |
| M9 | Ícone da tabela vazia, `base-config-table.component.ts:406` | claro 1,8; escuro 2,1 | sai com o `app-empty-state` (a Talha já mexeu nisso) |
| M10 | Botão secundário apertado, escuro (Ações, Atualizar, Cancelar, Zerar) | 3,7 a 3,8 | Tema: texto do botão secundário no escuro #C5D6CC |

### Baixa
| # | Onde | Hoje | Correção |
|---|---|---|---|
| B1 | Faixa vermelha da administração, `admin-layout.component.ts:26` | vermelho sem haver perigo; etiqueta ADMIN repetida logo acima | faixa verde normal, sem a segunda etiqueta |
| B2 | Ameaça em `danger`, `ficha-header.component.ts:72` | vermelho para um número comum, que o Resumo já mostra | texto |
| B3 | Selo ADM, `header.component.ts:146` | `bg-red-600`, 0,55 rem | neutro, 14 px |
| B4 | Botões desligados | 1,8 a 4,1. A norma dispensa, mas "Salvar" desligado fica ilegível no claro (1,8) | manter ligado e dizer o que falta, como em PADROES 6 |

## 3. Severidade usada pelo tom, não pelo sentido
| Arquivo:linha | Hoje | Certo |
|---|---|---|
| `tipo-item-config.model.ts:89-96` Arma, Acessório, Consumível, Ferramenta, Aventura | cinco cores | `secondary` em todas |
| `itens-config.component.ts:762` tipo de requisito | `warn` | `secondary` |
| `raridades-item-config.component.ts:105` "Não" | `danger` | `secondary` (feito na wt-fe24) |
| `admin-usuarios.component.ts:144` e `:148` papel | `danger`, `warn`, `info` | `secondary` (feito na wt-fe24) |
| `jogo-detail.component.ts:598` e `jogos-disponiveis.component.ts:185` Banido | `secondary` | `danger` (feito na wt-fe24) |
| `context.service.ts:72` e `:89` papel na escolha de jogo | `danger`, `warn` | `secondary` |
| `ficha-header.component.ts:67` NPC | `warn` | `secondary` |
| `profile.component.ts:215` papel | `success` | `secondary` |
| `pontos-vantagem-config.component.ts:93` pontos ganhos | `warn` | texto em negrito |
| `efeito-form.component.ts:359` e `:372` ATR, BÔN | `info`, `warn` | `secondary` nos dois |
| `dado-up-preview.component.ts:65` "máx" | `warn`, 0,65 rem | texto de 14 px |
| `base-config-table.component.ts:337` "Sim" | `warn` | conferir o sentido da coluna; se for só "sim", `secondary` |

## 4. Fora do tema
- As classes `text-red-*`, `text-orange-*` e `text-green-*` já caem nas cores da Escama pelos apelidos de `styles.css:78-105`. Não aparecem erradas; é limpeza.
- `--p-red-500`, `--p-green-500` e `--p-blue-400` **não** têm apelido e saem com o tom do Aura: `ficha-sessao-tab.component.ts:429,430,435,455`, `ficha-anotacoes-tab.component.ts:392`, `ficha-equipamentos-tab.component.ts:133` (`--p-red-600`). Usar `--app-vida`, `--app-essencia`, `--app-perda`.
- Raridade já segue a regra do quadrado nas listas; a prévia do formulário (`raridades-item-config.component.ts:185-189`) ainda escreve sobre a cor.

## 5. O conjunto
- Hierarquia: no topo da ficha, o botão laranja, quatro etiquetas e cinco botões disputam. Com nível, "Ativa" e Ameaça em texto, sobra a etiqueta que importa.
- Vermelho gasto à toa: lixeira em toda linha das configurações, tipo "Arma", "Não", Ameaça, Administrador e a faixa da administração. Vermelho fica para vida, perda e o botão que confirma.
- Verde sobre verde: a etiqueta neutra quase some direto sobre a faixa no escuro (fundo 1,2:1), embora o texto se leia. Não pôr etiqueta direto na faixa; hoje nenhuma está.

## 6. O que foi medido e o que falta
Medido em 390 e 1440, claro e escuro: telas de jogador, Mestre, configurações, administração, entrada e erro; as 9 abas da ficha; 6 formulários ou diálogos; 3 confirmações; 7 telas com falha de carregamento simulada. Toque e foco: por amostra de 7 e 4 telas, a 1440.

**Não medido:**
- Passos 4 a 6 da criação de personagem: avançar grava no servidor. Pelo código, usam as mesmas peças.
- Condições na ficha, imagem aberta, mural e subida de nível: não havia dado ou exigia gravar.
- As telas novas da wt-fe24. Refazer a medição quando a Talha integrar.
- Texto sobre as escamas e ícones em desenho (SVG): só no olho.

## Decisão do Orquestrador (24/12)
Tudo aprovado, das altas às baixas. Quem aplica: **Talha** o tema e tudo o que não está abaixo; **Arremate** A2, A6, M8 e B2 (arquivos da ficha); **Rastelo** M6 (entrada). Quem mexe em confirmação usa M7. Depois de integrar, a Aquarela mede de novo, incluindo o que ficou sem medir.

**Rodinha de carregamento (24/12):** o p-progressSpinner alterna vermelho e azul por padrão (visto na tarja "Acordando"). Trocar pelas cores do tema, no preset, para valer em todas.

## Como reconferir com o script (Aquarela, 24/12)
Script `scripts/qa/contraste.mjs` do front, commit a440b2d, branch `chore/qa-contraste` (sem push). Worktree: `/private/tmp/claude-501/s/958542846748/scratchpad/wt-contraste`. App, API (8091) e Google falso (8099) no ar.

```bash
export CHROME=$(ls ~/Library/Caches/ms-playwright/chromium_headless_shell-1243/*/chrome-headless-shell)
node scripts/qa/contraste.mjs --base http://localhost:4211 --saida /tmp/contraste --prints
```
Leva cerca de 40 s sem `--prints`. Só lê. Uma parte: `--grupo ficha` (ou jogador, mestre, config, dialogos, admin, falha, foco). Uma tela: `--login mestre --rota "/mestre/fichas/55>>tab:8"`.

**O que esperar**
- Antes do tema novo (cfab317): 56 reprovados, 0 problemas de medição, saída 1.
- Só com o tema e as peças comuns: somem A3, A4, A5, A7, A9, M1, M2, M3, M5 e M10. Continuam, até a Arremate e o Rastelo entregarem, A6, M8 (foco) e M6; A8 some quando a categoria virar quadrado de 12 px.
- Com tudo integrado: 0 reprovados, saída 0. No bloco ETIQUETAS, só os pares da tabela 1 e nenhum azul.
- Saída 2: a medição não vale. Ver "PROBLEMAS DA MEDIÇÃO"; se um botão ou tela mudou de nome, ajustar `GRUPOS` no script.
- "DESLIGADOS" é só informação.

**O script não vê, conferir no olho ou no código:** A2 (cor das barras de Vida e Essência), M4 (toast "info"), M7 (Cancelar em cobre), B1 a B3 e a seção 3.

**Ficou sem medir:** passos 4 a 6 da criação (precisa de rascunho salvo neles, ou de licença para gravar), condições, mural, imagem aberta, subida de nível, foco e toque a 390, ícones em SVG. A reconferência do tema da Talha (`wt-tema`) **não foi feita**: ela ainda não tinha entregado.

## Passagem da Talha (24/12)

**Commits (sem push, nada integrado)**
- Tema: `3dec33c`, ramo `fix/fe-tema-cores` (worktree `/private/tmp/claude-501/s/914620465503/scratchpad/wt-tema`), sobre `b20fa71`. Pode ser integrado sozinho. `tsc` limpo (rodado antes de incluir a cor da roda), vitest dos arquivos tocados verde.
- Rascunho da etapa b: `2215539`, ramo `fix/fe-fundo` (worktree `/private/tmp/claude-501/s/713755736772/scratchpad/wt-fe24`). `tsc` limpo, testes NÃO todos conferidos.

**Aplicado em `3dec33c`**
- A1: etiquetas e selos com quatro cores por sentido; `info` = neutro (inclui "Jogador" no topo).
- A3: fundo do botão apertado na faixa e no cabeçalho. A4: foco em `--app-traco`. A5: "?" por `--ajuda-cor`.
- A7: `button.text.danger` #B01E3C / #FF9CAB. A8: categoria de vantagem em quadrado de 12 px (`getContrastColor` removido). A9: `message.info` neutro.
- `p-progressSpinner` com uma cor só (pedido do Orquestrador).
- Seção 3 (severidade): tipos de item, requisito, raridade "Não", usuários, Banido (2 telas), escolha de jogo, perfil, ATR/BÔN.
- Medição da Aquarela na porta 4217: nenhuma etiqueta reprovada e nada de A3, A4, A5, A7, A9. A contagem de reprovados antes do commit era 25 (desligados, bordas, toast "Atenção", arquivos da ficha e do login).

**Falta**
- Médias: M1, M2 (borda de campo, chave), M3 (toast warn #5E3B00), M4 (toast info em `app.html:9`), M5 (`formField.iconColor` #52675D), M7 (Cancelar das confirmações), M9 (sai com o rascunho da etapa b), M10 (texto do botão secundário no escuro #C5D6CC; a medição acusa 3,62 em "Atualizar", "Ações", "Cancelar").
- Baixas: B1, B3, B4.
- Seção 3 restante: `ficha-header.component.ts:67` NPC (arquivo da ficha, combinar com o Arremate), `pontos-vantagem-config.component.ts:93`, `dado-up-preview.component.ts:65`, `base-config-table.component.ts:337`.
- Seção 4: `--p-red-500`/`--p-blue-400` em anotações e equipamentos da ficha; prévia da raridade.
- Do Arremate: A2, A6, M8, B2. Do Rastelo: M6.
- `scripts/qa/contraste.mjs` ainda não está no repositório (está na wt-contraste da Aquarela).

**Etapa b (rascunho `2215539`)**
- Feito: faixa em Minhas fichas; `app-carregando`, `app-estado-linha`, `app-aviso-conexao` em `shared/components/estados/`; `app-empty-state` com escudo (ganhou `actionIcon`, `discreto`, conteúdo extra); interceptor sem SyntaxError nem texto técnico; traço de título; `object-fit` no avatar; `level-up-toast` e `rpg-table` apagadas; `.rpg-empty-state` removida.
- Falta: conferir os testes (na última rodada falhavam 1 em `npcs` e 1 em `prospeccao-pendentes`; `fichas-list` foi corrigido e não tenho rodada confirmada); ver na tela os traços de título, usuários, formulário do jogo e tabelas de configuração; "erro ao salvar" não virou peça (NPCs já usa `p-message`); roda de carregando ainda em `pages/dashboard`, ficha e criação.
- Emblema e medidor existem em `shared/components/tema/`; levá-los às telas é dos pacotes das telas.

**Decisões**
- Nenhuma cor de etiqueta minha: tudo da tabela 1.
- Peças novas usam `input()`/`output()`. Em teste (JIT) eles não ligam: chamar `prepararEstados()` de `shared/components/estados/estados.testing.ts` no spec da tela.

**Armadilhas**
- Ao juntar `2215539` com `3dec33c`: `escama.ts` e o spec são idênticos; as trocas de severidade aparecem nos dois com a mesma linha. Havendo conflito, vale o `3dec33c`.
- `2215539` fecha a junção com a `fix/revisao-geral` antiga (76d0312); ela já andou, juntar de novo antes de integrar.
- `definePreset` junta com o Aura: etiqueta e selo têm `primary`/`contrast` diferentes; comparar só as cinco severidades.
- Testes um por vez por `scripts/qa/um-teste.sh`; a fila é dividida entre agentes e pode demorar muito.
- Instância minha no ar para a Aquarela: porta 4217 (`ng serve` da wt-tema, pid 41772), com a API da 8091. Derrubar depois da reconferência.

## Reconferência do tema 3dec33c (Aquarela, 24/12): APROVADO
Medido na porta 4217, script a440b2d, 48 s, 268 leituras.
- Resolvidos na tela: A1, A3, A4, A5, A7, A8 e A9. As cinco severidades batem com a tabela 1 nos dois modos, a menor 6,49:1. Nenhuma etiqueta azul.
- 25 reprovados, todos já listados e fora deste commit: M1 (borda de campo), M3, M5, M9, M10 (tema, Talha); A6 e M8 (Arremate); M6 (Rastelo). M7 continua, visto na confirmação de Excluir atributo.
- Etiquetas com sentido errado que sobraram: NPC em `warn` no topo da ficha e "ADMIN" em `danger` na faixa da administração (B1).
- A rodada deu saída 2 só porque a wt-tema é anterior ao menu "Ações" de Atributos; o diálogo foi medido à parte, pelo botão Excluir, e passou, fora a borda de campo (M1).
- Não medido: M2 (nenhuma tela medida tinha chave desligada) e o tema junto com a fix/revisao-geral atual. Medir de novo no 4211 depois de integrar.
