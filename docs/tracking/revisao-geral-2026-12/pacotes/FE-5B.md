# PACOTE FE-5B · Vantagens do wizard
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe5a (branch fix/fe-wizard, com node_modules; já tem FE-3, FE-5A e FE-9). Paralelo ao FE-5C.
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

## Ajustes da revisão 3a (Cerne), junto com os do FE-5A
Worktree wt-fe5a (branch fix/fe-wizard). Arquivos: WZ/steps/step-vantagens/* e shared/components/distribuidor-pontos/*.
A. Distribuidor: os itens 1, 2 e 3 da seção "Da revisão 3a do FE-5A" do FE-5D.md (o 1 é P1). No 3, só o "Desfazer"; a barra fica com o FE-5D.
B. step-vantagens:
1. P2 :450 semLimite deduzido da resposta engana: jogador com resumo lento lê "NPC não tem limite de pontos". Ler isNpc e o saldo na própria carga (getFicha + getFichaResumo no forkJoin); semLimite = isNpc; para NPC não mostrar "sugerido".
2. P2 :464 Insólitus concedido aparece em "Minhas", com "Dado pelo Mestre" e sem botão (TELAS-2 3.1). Fora de "Comprar" e "Ainda não".
3. P2 :713-718 busca ignora acento, como no distribuidor.
4. P2 :684-686 no erro ou recusa, usar também o resumo recarregado e emitir pontosAtualizados.
5. P3 :701 recarga que falha: aviso com "Tentar novamente", sem custo antigo clicável.
Teste primeiro em A1 e em B1 a B4.

## Roteiro do QA (390x844, 360x800, 1440; claro e escuro)
a. 65 vantagens: abas com contagem, buscar com e sem acento, categoria, Mostrar mais, saldo fixo. b. Exclusiva de raça, de classe e das duas, com ficha que atende e que não atende. c. Pré-definida e Insólitus concedido em Minhas. d. Comprar e subir com rede lenta, tocar duas vezes. e. Recusa: um aviso, o item fica, saldo certo. f. Derrubar a rede depois de confirmar: saldo e Minhas batem. g. NPC com 0 ponto, acima do saldo e sem vantagens; jogador com resumo falhando. h. Trocar de raça depois de comprar. i. Detalhes em tela cheia; botões a 360 sem cortar "Subir (12 pts)".
B6. (pedido do FE-5D) saída `comprando = output<boolean>()`: true ao enviar compra ou subida, false ao terminar, inclusive no erro. Teste.
