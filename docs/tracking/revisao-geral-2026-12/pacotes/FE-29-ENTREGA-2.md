# Fivela · FE-29 · segunda rodada

Branch `fix/fe-kit-inicial` (wt-fekit), sem push; `.claude/` e `.mcp.json` intocados.

| Commit | O que traz |
|---|---|
| `04b3ff9` | merge da `fix/fe-juncao-5` (sem conflito) |
| `7adc4c9` | painel "Seus bônus" compartilhado; bônus mudam ao equipar; `VOLTAR_FECHA` |
| `b65917a` | respiro lateral no topo preso, no celular |

`git diff --stat 04b3ff9..7adc4c9`: 7 arquivos, +488 −226.

## Os três pedidos
1. **Painel extraído:** `steps/painel-bonus/` (estado `bonusDoPasso` e componente `app-painel-bonus`). Computador: tabela ao lado; celular: faixa presa no topo ("Defesa 1 → 3") e lista na gaveta; tocar no número mostra a conta.
   - Atributos: spec **sem edição** e passando; comparei faixa, lista e conta em modo celular antes e depois (texto idêntico) e vi a tela a 1440.
   - O painel usa `@Input` clássico, não `input()`: o spec de Atributos roda em JIT e não registra o filho; com sinal, ele teria de ser editado.
   - Em Equipamentos, o resumo lateral agora só aparece se o jogo não tiver bônus (o lado é do painel).
2. **Junção:** `ficha-wizard` entrou limpo (só ganhou `VOLTAR_FECHA`). Confirmação "Pular equipamentos" com `VOLTAR_FECHA`: na tela, o voltar fecha a pergunta e fica no passo 5.
3. **Na tela** (servidor na ponta `b258460c` da `fix/be-kit-inicial`):
   - NPC pula: mensagem, itens não entregues no servidor, revisão sem o bloco e Concluir ligado (não cliquei em Concluir).
   - Chave desabilitada: "Precisa de Força 5".
   - "Ler tudo": item de texto longo cadastrado; **com teste**.

## Checks
- Fila, `vitest run` (ficha-form, fichas-api.service, ajuda, voltar-fecha): 20 arquivos, **364 testes, 0 falhas**. Os novos de bônus foram vistos em vermelho antes.
- `tsc -p tsconfig.app.json`, eslint e `ng build` sozinho: ok.
- `tsc -p tsconfig.spec.json` tem 29 erros em outros arquivos; nenhum nos que toquei (não conferi se são anteriores).

## Gates
- `jev-gate` (base `04b3ff9`): `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum`.
- `jev-decide gate`: **`COMPLETE conf=0.87 scope_creep=0.57 security=0.06`**, ainda abaixo de 0,90. Revi o diff: tudo é dos três pedidos, mais o respiro do topo. Fica para a sua revisão.

Prints em `entregas/fivela-prints2/`. Servidor, banco e portas derrubados.

Continua pendente: chave `criacao.equipamentos` no `achados/AJUDA.md` (texto na entrega anterior) e publicar junto com o BE-14A.
