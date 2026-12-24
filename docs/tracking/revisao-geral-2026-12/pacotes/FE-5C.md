# PACOTE FE-5C · Quem é e revisão
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe5c (branch fix/fe-wizard-identificacao, com node_modules; já tem FE-3, FE-5A e FE-9). Paralelo ao FE-5B.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada J em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md; de cada QA em achados/QA.md; de cada MB em achados/MOBILE.md ("Tradução de classes" e "Regras para todo pacote" valem).
**Desenho:** /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md, partes 1.4 e 1.8. Onde ele divergir dos achados, vale o desenho.

## Arquivos (dono único: não toque em outros)
- `WZ/steps/step-identificacao/*` (criar o spec) e `WZ/steps/step-revisao/*` (com o spec).
- Novo: `WZ/steps/efeitos-escolha/*`.

## Itens
- QA-48 (parte): o que raça e classe dão, na hora; revisão compacta; textos acentuados.
- QA-75 (P0): raça, classe, gênero, índole ou presença excluída: dizer qual foi e deixar escolher outra.
- QA-77 (P0) e J62, FX-12: lista vazia: dizer qual falta; Mestre com link, jogador "Fale com o Mestre". QA-42: nunca "No results found".
- QA-49 (parte da tela): as sobras da revisão vêm do que foi distribuído.
- J17: trocar de raça não mantém classe proibida. J63: "Nenhuma classe permitida para esta raça".
- J19 (parte): controle de NPC travado quando a ficha já existe.
- DP-3: descrição apagada emite `''`, nunca `null` (a descrição vem para este passo).
- MB-25: `autocapitalize="words"` no nome.
- D-T2 (padrões): jogador recebe raça e classe só quando houver uma única opção; gênero, índole e presença vêm com o primeiro; NPC vem com os cinco preenchidos.
- Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Contrato (o wizard de hoje precisa continuar compilando e funcionando)
- Entradas e saídas atuais ficam (`jogoId`, listas, `isMestre`, `dadosIniciais`, `formChanged`, `racaSelecionada`; na revisão também `formPasso2`, `criando`, `confirmar`).
- Novas e opcionais na identificação: `aplicarPadroes` (padrão `false`; o 5D liga só em ficha nova), `carregando`, `erroCarga`, `npcTravado`, `nivelFicha` (padrão 1); saída `recarregar`.
- Novas e opcionais na revisão: `vitais` e `numeracao` (número de cada passo, para o "Editar"; padrão a numeração de hoje: 1, 2, 3, 4, 5. O 5D passa a nova).
- A descrição vai em `FormPasso1.descricao` (campo que já existe). Até o 5D, ela também aparece no passo 2 antigo: esperado.
- A revisão deixa de ter botão próprio de criar; o do rodapé já existe.

## Teste primeiro
- Jogador, 3 raças e 4 classes: raça e classe vazias, os outros três preenchidos. Uma raça só: vem escolhida. NPC: cinco preenchidos. `aplicarPadroes` falso: nada muda.
- Raça trocada com classe proibida: classe emitida nula (NPC: primeira permitida).
- `dadosIniciais` com id que não está na lista: aviso de excluído.
- Apagar a descrição emite `''`.
- Revisão: "Editar" dos atributos emite o número de `numeracao`.

## Celular
Aceite em 390x844, depois 360x800 e 1440, claro e escuro, sem rolagem horizontal; toque de 44 px; nenhum motivo escondido em tooltip.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `criacao.quemE`, `criacao.npc`, `criacao.revisao`.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
Nenhuma barra própria; "Editar" da revisão fica em cada bloco, com texto. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.
