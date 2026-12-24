# PACOTE FE-5A · Distribuidor de pontos, atributos e aptidões
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe5a (branch fix/fe-wizard, com node_modules, já com FE-9 e FE-3; o FE-3 está em revisão). Depende de: FE-3 e FE-9. Primeiro dos quatro.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada J em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md; de cada QA em achados/QA.md; de cada MB em achados/MOBILE.md ("Tradução de classes" e "Regras para todo pacote" valem).
**Desenho:** /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md, partes 0, 1.3 (barra de saldo), 1.5 e 1.6. Onde ele divergir dos achados, vale o desenho.

## Arquivos (dono único: não toque em outros)
- Novos: `shared/components/distribuidor-pontos/*`, `shared/components/barra-saldo/*`.
- `WZ/steps/step-atributos/*` e `WZ/steps/step-aptidoes/*` (com os specs).
- `WZ/ficha-wizard.types.ts`.

## Itens
- QA-48 (parte): grade compacta no desktop (nome junto do +/-), entrada numérica direta, "Dividir o que sobra por igual" e "Zerar", busca e grupos.
- QA-54 (P1): "Outros bônus", não "Bonus de raca" (`outros` soma vantagens também).
- QA-97 (P2): sem a classe `border` sem cor; borda do tema nos dois temas.
- MB-22 (atributos e aptidões): saldo fixo no topo. MB-23: nome, sorte e classe sem se espremer a 360 px.
- J10 (parte da tela): o saldo nunca mostra "4 / 0".
- Jogo sem níveis (CONTRATO), parte da tela: aviso "Este jogo ainda não tem níveis configurados, por isso não há pontos de nível para distribuir.", Mestre com link "Configurar níveis" (`/mestre/config/niveis`), jogador "Fale com o Mestre"; sem teto e sem "/ 20".
- Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Contrato (o wizard de hoje precisa continuar compilando e funcionando)
- Entradas e saídas atuais não mudam de nome: `atributos`, `pontosDisponiveis` (total do passo, como hoje), `limitadorAtributo`, `atributosChanged`; `aptidoesAgrupadas`, `pontosDisponiveis`, `aptidoesChanged`.
- Entradas novas, todas opcionais: `vitais` (`{ nome, antes, depois }[]`), `isMestre`, `semNiveis`, `semLimite` (NPC: saldo e teto só informam). `limitadorAtributo` passa a aceitar `null`.
- Em `ficha-wizard.types.ts`, campos novos opcionais: `id` (FichaAtributo / FichaAptidao) e `nivel` no atributo. O FE-5D preenche.
- Restantes = `pontosDisponiveis` − soma de `base + (nivel ?? 0)` (aptidão: `base`). Máximo da linha = `min(base + restantes, teto − nivel)`.

```ts
// app-distribuidor-pontos (sem serviço)
itens = input.required<{ id: number; nome: string; sigla?: string; grupo?: string;
                         valor: number; minimo: number; fixo: number; detalhe?: string }[]>();
restantes = input.required<number>();
teto = input<number | null>(null);      // vale para fixo + valor
semLimite = input(false);
mudou = output<{ id: number; valor: number }[]>();
// app-barra-saldo: restantes, total, rotulo, vitais? (todos input())
```
O FE-4 usa estes dois componentes no subir de nível sem editá-los.

## Teste primeiro
- Digitar 25 com 40 livres e teto 50 grava 25; digitar 90 vira 40 e mostra o máximo.
- 10 pontos e 7 itens zerados, "Dividir": 2, 2, 2, 1, 1, 1, 1.
- `nivel` 3, teto 10: a base para em 7.
- `semNiveis`: aviso presente, sem "/ 20". `semLimite`: passa do saldo sem travar.
- Lista vazia: mensagem do TELAS 1.5 / 1.6.

## Celular
Aceite em 390x844, depois 360x800 e 1440, claro e escuro, sem rolagem horizontal; toque de 44 px; nenhum motivo escondido em tooltip.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `criacao.atributos`, `criacao.aptidoes` (título do passo), `criacao.saldo` (barra-saldo). Valor: `teto`. Nenhum "?" por linha do distribuidor.

Da revisão do FE-13: aberto para um NPC, o assistente mostra "Criar Personagem" e volta para /jogador/fichas. Para NPC: título "Concluir NPC" e voltar para a lista de NPCs do Mestre.

## Ações fixas no celular (FE-22)
Nenhuma barra própria: a do assistente é da casca (FE-5D). Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.
