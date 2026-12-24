# PACOTE FE-5B · Vantagens do wizard
Worktree: a criar pelo Orquestrador (branch fix/fe-wizard-vantagens). Depende de: FE-3, FE-5A, FE-9 e BE-2 (`GET /fichas/{id}/vantagens/disponiveis`). Paralelo ao FE-5C.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada J em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md; de cada QA em achados/QA.md; de cada MB em achados/MOBILE.md ("Tradução de classes" e "Regras para todo pacote" valem).
**Desenho:** /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md, partes 1.7 e 5. Onde ele divergir dos achados, vale o desenho.

## Arquivos (dono único: não toque em outros)
- `WZ/steps/step-vantagens/*` (com o spec).

## Itens
- QA-48 (parte): separar o que dá e o que não dá para comprar, com o motivo escrito.
- QA-50 (P1) e J21: custo calculado (`custoProximoNivel`), nunca a fórmula crua nem `Number(formula) || 1`.
- QA-55 (P1): um só toast por erro de compra, em português.
- J20: pré-requisitos com nome (hoje etiquetas vazias). J22 (front): Insólitus não aparece.
- FX-15: confirmar a compra com custo e saldo ("Só o Mestre pode desfazer").
- MB-22 (saldo fixo) e MB-24 ("Detalhes" com descrição inteira, custo e pré-requisitos).
- Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Contrato
- Mantém `fichaId`, `jogoId`, `pontosDisponiveis` e `pontosAtualizados`. Usa `app-barra-saldo` sem editar.
- Usado também fora do wizard, em diálogo na ficha (FX-13, FE-4): não depender de estado do wizard e funcionar em 360 px nos dois lugares.
- Dados: `listarVantagensDisponiveis(fichaId)` (FE-3) junto com a configuração (`listVantagens` do jogo) e as já compradas. A tela não calcula custo nem pré-requisito: mostra o que o back devolver. Depois de comprar ou subir, recarrega a lista.
- Se o endpoint do BE-2 não existir na branch, PARE.

## Teste primeiro
- `podeComprar: false` aparece só em "Ainda não", com os motivos.
- Comprar pede confirmação; recusar não chama a API.
- Erro na compra: um toast, item continua na lista.
- Sem saldo, lista vazia e erro de carga: textos do TELAS 1.7.

## Celular
Aceite em 390x844, depois 360x800 e 1440, claro e escuro, sem rolagem horizontal; toque de 44 px; nenhum motivo escondido em tooltip.

Regra do dono (24/12): vantagem pode ser exclusiva de uma classe, de uma raça, ou de raça + classe. Já é representada por pré-requisitos RACA e CLASSE (OU dentro do tipo, E entre tipos: Elfo + Mago exige os dois).
Vantagem com `foraDoPerfil` não aparece em "Posso comprar" nem em "Ainda não"; fica atrás de "Ver as de outras raças e classes". As exclusivas do personagem vêm primeiro, com a etiqueta ("Exclusiva: Elfo + Mago"). `irregular` mostra aviso com o que fazer.

Contrato das vantagens: achados/CONTRATO-BE2.md.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `criacao.vantagens`, `vantagens.saldo`, `vantagens.custo` (no detalhe).

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Comprar: botão travado por item, saldo descontado no toque, volta na recusa. Custo: o do servidor.

Do FE-9: step-vantagens lê preRequisitoNome, que o back nunca envia; usar requisitoNome e motivos de vantagens/disponiveis, e então apagar os 2 campos deprecated de vantagem-config.model.ts.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
Nenhuma barra própria; "Comprar" fica em cada cartão, visível, com texto. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.
