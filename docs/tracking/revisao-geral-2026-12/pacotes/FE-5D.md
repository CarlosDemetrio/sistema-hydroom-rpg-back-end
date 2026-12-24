# PACOTE FE-5D · Casca do wizard
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe5c (branch fix/fe-wizard-casca, com node_modules; já tem FE-3, FE-4B, FE-5A, FE-5B, FE-5C, FE-9 e o componente do FE-22). Último dos quatro.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada J em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md; de cada QA em achados/QA.md; de cada MB em achados/MOBILE.md ("Tradução de classes" e "Regras para todo pacote" valem).
**Desenho:** /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md, partes 1.2, 1.3 e 1.9. Onde ele divergir dos achados, vale o desenho.

## Arquivos (dono único: não toque em outros)
- `WZ/ficha-wizard.component.ts`, `WZ/ficha-wizard.component.spec.ts`, `WZ/ficha-wizard-passo4.component.spec.ts`.
- `shared/components/wizard-rodape/*`.
- Novo: `shared/components/resumo-ao-vivo/*`.
- `WZ/steps/step-descricao/*` (remover, com o spec).

## Itens
- J01 / QA-47 (P0): concluir abre `/jogador/fichas/{id}` ou `/mestre/fichas/{id}` (NPC e Mestre), com toast. Hoje `['/fichas', id]` cai em 404.
- QA-48 (casca): 5 passos clicáveis e marcados como feitos, saldo e rodapé sempre visíveis, resumo ao vivo, título "Editar" ou NPC.
- J10 / QA-49: total do passo = disponíveis do resumo + já gasto (atributos `base + nivel`; aptidões `base`), fixado no carregamento; a revisão recebe o que sobra de verdade.
- J11: sem atributos ou aptidões, carregar uma vez só (marcar carregado em sucesso e erro), com "Tentar novamente". Hoje dispara sem parar.
- J12 (front) e DP-3: a descrição (`formPasso1.descricao`) vai no PUT, inclusive `''`; em ficha nova, enviar logo depois de criar.
- J15: teto do nível da ficha (`resumo.nivel`), não fixo no 1. Sem níveis: `limitadorAtributo` nulo e `semNiveis`, sem travar o avanço.
- J16: salvar o passo 1 com raça ou classe diferente invalida atributos, aptidões e vantagens.
- J18: o voltar segue o papel ativo. J19: títulos por modo e `npcTravado` quando há `fichaId`.
- FX-14: "Sair e continuar depois", gravando o passo atual.
- MB-20 (P0, QA-93): `p-stepper`, nenhum passo fora de 360 px. MB-21 (P0): rodapé fixo com `env(safe-area-inset-bottom)` e aviso de salvamento em linha própria.
- FX-12 (parte): só impedir o avanço por configuração faltando, com o motivo em texto; campo faltando mostra erro ao tocar.
- Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Ligações
- Rascunho completo abre no passo 2. `irParaPasso` e `numeracao` com 5 passos.
- Guardar `id` e `nivel` nos itens dos passos; `previewFicha` com `debounceTime(400)` e `switchMap`, passando `vitais` aos passos e ao resumo. Falha no preview não trava nada.
- Passar aos passos as entradas novas: `aplicarPadroes`, `carregando`, `erroCarga`, `npcTravado`, `nivelFicha`, `semNiveis`, `semLimite`, `isMestre`, `vitais`.
- Gravar o passo atual também ao voltar, clicar em outro passo e sair.
- `step-atributos`, `step-aptidoes`, `step-vantagens`, `step-identificacao` e `step-revisao` não são deste pacote: se faltar algo neles, PARE.

## Specs a reescrever
`ficha-wizard` e `ficha-wizard-passo4` estão 100% comentados (74 de 75 falham ao reativar; o passo4 tem um `describe` ativo no fim). Reescrever cobrindo o fluxo novo, em vez de reativar.

## Teste primeiro
Os aceites 1 a 14 do TELAS 1.9 que forem do wizard; no mínimo: concluir navega para a rota certa; `listNiveis` vazia mantém o avanço; sem atributos faz uma chamada só; descrição apagada vai como `''`; "Sair" grava o passo.

## Celular
Aceite em 390x844, depois 360x800 e 1440, claro e escuro, sem rolagem horizontal; toque de 44 px; nenhum motivo escondido em tooltip.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- A casca não tem "?" próprio: conferir que os passos 5A a 5C mostram os seus e que nada entra no stepper nem no rodapé.

Do FE-1: trocar o isMestre() antigo por ContextService.ehMestreAtivo() em ficha-wizard.component.ts.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- No lugar de `previewFicha` com debounce: um snapshot ao entrar no passo (e após salvar) e `aplicarDistribuicao` (FE-21) a cada toque, sem chamada. Depende de FE-21.
- Regras mudaram durante a criação (FE-20): recarregar listas e snapshot, mantendo o que foi distribuído.

Da revisão do FE-1: o wizard termina em /fichas/:id, rota que não existe (ficha-wizard.component.ts:638); usar a rota do jogador ou do Mestre conforme o papel no jogo.

Do FE-21: aplicarDistribuicao recebe {atributos: {fichaAtributoId: {base?, nivel?}}, aptidoes: {fichaAptidaoId: base}}; saldo e teto por saldoDePontos e cabeNoTeto.

Saldo de pontos pode vir negativo (BE-3): mostrar "Você distribuiu 2 pontos a mais" e deixar só diminuir.

Ao usar core/calculo (FE-21): custoBase nulo até o BE-6; preencher snapshot.rascunho (o preview não traz); atributoVidaId e atributoEssenciaId são os ids de VIG e SAB até o BE-6.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
O rodapé do assistente usa `app-barra-acoes`: principal "Próximo: …" ou "Criar personagem" (desabilitada com motivo), secundária "Voltar", em "Mais" "Sair e continuar depois", salvamento na linha `[estado]`. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

## Da entrega do FE-5A (obrigatório)
- Hoje o assistente passa em pontosDisponiveis o RESTANTE, não o total (J10): ao retomar um rascunho com pontos gastos, a barra diria "N pontos a mais", o que é falso. Passar disponíveis + já gasto (atributo: base + nível; aptidão: base), fixado no carregamento.
- Passar também nível e id, isMestre, semNiveis, semLimite (NPC trava por saldo e teto até lá), vitais; limitador null quando não há níveis.
- Dividir e Zerar entram na barra do FE-22.
- FE-5A, 5B, 5C e 5D vão juntos para a principal: a base sozinha mostra saldo errado.

Do QA (R17, R19): nas gravações de atributos e aptidões mandar só o que a pessoa edita (id, base e nivel; id e base), nunca outros, sorte ou classe. Teste com raça que tira atributo.

Da conferência do FE-3: ler o ConfigStore por signal ou computed, nunca montar a tela no subscribe do carregar(): o aviso de fim também sai para carga superada.

## Da revisão 3a do FE-5A (Cerne): PRIMEIRO commit deste pacote (arquivos liberados: shared/components/distribuidor-pontos/*)
1. P1 distribuidor-pontos.component.ts:205, [allowEmpty]=false: apagar o número e digitar outro multiplica por 10 (3, apaga, digita 5: vira 40, o máximo). Usar [allowEmpty]=true, manter o ignorar de null enquanto digita (linha 297) e tratar sair do campo vazio (devolver item.valor ao campo). O teste usa Backspace + tecla (keyDown/keyPress), não input.value.
2. distribuidor :149-152: aria-label em p-badge sem role é ignorado; usar texto sr-only.
3. Zerar apaga tudo num toque: oferecer "Desfazer". No celular, Dividir e Zerar ficam em "Mais" na barra do FE-22.
Casca: o assistente usa o limitador do nível 1 com `?? 20` (ficha-wizard.component.ts:723-724); usar o nível da ficha, e sem limitador não há teto. Saldo negativo chega depois do BE-3 (FichaResumoService corta em 0).

## Roteiro do QA da base (390x844, 360x800, 1440; claro e escuro)
a. Atributo com 3: tocar, apagar, digitar 5: fica 5. b. Digitar acima do limite: ajusta e diz "Máximo aqui". c. Colar 90 e -5. d. Zerar o saldo: + desabilitado e o motivo na barra. e. Rolar até o fim: saldo no topo sem cobrir o cabeçalho. f. Dividir com teto baixo, depois Zerar e Desfazer. g. 65 aptidões: buscar sem acento, abrir e fechar grupos, "Só com pontos". h. Jogo sem níveis, sem atributos, sem aptidões, como Mestre e como jogador. i. NPC: título e voltar para NPCs. j. Leitor de tela no - e no +. k. Nome longo sem rolagem lateral.

Os itens 1 a 3 "Da revisão 3a do FE-5A" são feitos antes, pelo Corrimão, no ramo fix/fe-wizard: conferir que estão lá e não refazer. Aqui fica só pôr Dividir e Zerar em "Mais" na barra.
Do FE-5B: "Próximo" espera a compra em andamento terminar; sair do passo não perde a atualização do saldo.

Do QA do FE-13 (GRAVE, critério de aceite): Editar de um NPC mostra "Pontos 273/0, limite por atributo 10" e o Mestre só consegue baixar atributo. Com NPC não há saldo nem teto: o Mestre sobe e desce qualquer valor, salva e reabre igual. Teste com NPC de dificuldade alta (atributos em 40), em 390 px.
É o R23 do QA-3B.md; vale também para "Continuar" de um NPC em rascunho.

## Da entrega do FE-5C (obrigatório)
1. A descrição do passo 1 ainda não é gravada: mandar no criar e no atualizar, e remover o passo 2.
2. A revisão mostra as sobras como recebe: passar a sobra real.
3. Ligar aplicarPadroes, carregando, erroCarga com recarregar, npcTravado, nivelFicha, vitais e numeracao. ConfigStore por computed; carregando só com as listas vazias, senão a recarga ao vivo pisca o esqueleto.
4. Erro embaixo do campo ao avançar, e lista de erros do 400 ao concluir.
O componente do FE-22 está em ajuste (não edite): a API principal, secundaria, mais e estado não muda. Os ajustes do FE-5A e FE-5B chegam pelo ramo fix/fe-wizard: trazer por merge antes da entrega.

Divisão (24/12): `comprando` em step-vantagens e os ajustes do distribuidor vêm do Corrimão, em fix/fe-wizard. `mostrarErros = input(false)` em step-identificacao é da Semente, em commit próprio.

## Da revisão 3a do FE-5C (Cerne): em commits próprios, arquivos liberados: WZ/steps/step-identificacao/*, WZ/steps/efeitos-escolha/* e, só para o A2, os 4 list* de config-api.service.ts
- A1 MÉDIO limparExcluidos: classe que só deixou de ser permitida pela raça aparece como "excluída pelo Mestre". Se a raça restringe e o id não está em classesPermitidas: "A classe anterior não é permitida para <raça>. Escolha outra."; "excluída" só no resto. Cobrir a lista filtrada vazia, que hoje esconde o id antigo e o manda ao servidor. Teste.
- A2 MÉDIO efeitos-escolha, forkJoin: falha dispara até 4 avisos além do "Não deu para ver tudo". Context opcional com SKIP_ERROR_INTERCEPTOR nos 4 list*. Teste.
- B1 raça que só restringe classes lê "Anão dá: Classes: X": pôr "Classes permitidas" em linha própria. B2 decimal em pt-BR (0,5). B3 mesma vantagem inicial em dois níveis não repete. B4 penalidade com severity warn, para se distinguir do bônus.
- Sem passar carregando e erroCarga, uma lista que falhou vira "Este jogo ainda não tem raças", o que é falso: critério de aceite do FE-5D.
- Fica de fora: o nome do que foi excluído e "(da classe)" na revisão.

## Roteiro do QA do primeiro passo e da revisão (390x844, 360x800, 1440; claro e escuro)
1. Ficha nova com várias raças e classes: gênero, índole e presença preenchidos; raça e classe vazias.
2. Raça com penalidade, restrição de classes, pontos e vantagem inicial: comparar o que a tela diz com os valores depois de salvar.
3. Trocar raça A > B > A rápido com rede lenta: sempre a escolhida.
4. Classe escolhida e raça que a proíbe: aviso, campo vazio (NPC: muda sozinho).
5. Rascunho; o Mestre tira a classe da raça; reabrir. Excluir gênero em uso; reabrir.
6. Jogo sem raças e sem índoles: Mestre abre os links; jogador vê "Fale com o Mestre".
7. Sem rede ao trocar de raça: um aviso só.
8. NPC novo com cinco campos; NPC existente com o interruptor travado.
9. Revisão: nome longo, 30 atributos e aptidões, "Ver todos", cada "Editar" leva ao passo certo; um só botão de criar.
10. Descrição: digitar, apagar, contador, salvar e reabrir.

Da conferência do FE-5B (OBRIGATÓRIO): destruir o passo de vantagens com compra em andamento deixa `comprando` em true e perde o saldo, mas o servidor pode já ter gravado. Enquanto comprar, travar Próximo, Voltar e os passos do topo, com o motivo; se o passo for destruído mesmo assim, zerar a trava e reler o resumo. Teste dos dois.

## Ajustes liberados depois da entrega 0aa89fe
1. No celular, Dividir, Zerar e Desfazer ficam só no "Mais" da barra; na tela, só no computador (distribuidor-pontos liberado para isso).
2. Revisão: "Voltar e usar" sem severity warn (PADROES 7).
3. Trazer a fix/revisao-geral (identidade nova, ad351bc) por merge e refazer os prints; tirar cor ou tamanho fixo que brigue com o tema.
4. Botões do computador com 33 px: ok, é o padrão com mouse.
5. Toast junto com a mensagem na tela: fica por ora; o FE-17 cria um jeito de calar o toast sem perder o tratamento do 401.

## Bônus evidente no passo de Atributos (dono, 24/12, com print da tela antiga)
Palavras dele: "bônus de raça poderia ficar mais evidente. os que ele tem também. parece que ele fica com zero naquele atributo. na linha deveria ser de uma cor o valor preenchido sozinho. para deixar mais fácil ele decidir onde irá colocar os pontos".
Hoje, na tela nova: "Outros bônus -2 · total -2" miúdo e cinza, e o único número grande é o que a pessoa digitou (0).
Arquivos: shared/components/distribuidor-pontos/**, o passo de atributos do ficha-wizard e os specs.
1. O número que manda na linha é o TOTAL (o que já ganhou + pontos postos). O campo com - e + continua sendo só os pontos da pessoa, com rótulo que não deixe confundir os dois.
2. Barra em cada atributo com dois trechos de cores diferentes: primeiro o que veio sozinho (raça, classe, vantagens), depois os pontos da pessoa. Legenda uma vez só, no alto da lista. A cor nunca é o único sinal: o valor vai escrito.
3. De onde veio, por extenso e legível: "Raça +5", "Raça -9". Classe e vantagens separadas só se o dado já chega na tela; senão, "Outros +N". Não inventar a origem nem mudar o back.
4. Bônus negativo: não some nem vira barra vazia. Trecho próprio, na cor de perda do tema, e total negativo escrito.
5. O limite por atributo continua valendo como hoje, pela regra do servidor; o bônus não gasta pontos nem limite. A escala da barra é a mesma em todas as linhas e cabe limite + maior bônus, para comparar atributos de relance.
6. Mudou ponto, a barra e o total mudam na hora. Atributo sem bônus não mostra texto vazio.
7. Aptidões usam o mesmo componente: a barra só aparece onde o passo informar os valores; sem isso, a linha fica como está. Conferir aptidões e NPC.
Cores: só tokens do tema, claro e escuro, escolhidas com a Pigmento (contraste 3:1 entre trechos e com o fundo).
Teste primeiro: raça +5 com 0 pontos mostra total 5; com 2 pontos, total 7 e dois trechos; raça -9 mostra total -9; limite não muda com o bônus.
Prints: 360, 390 e 1440, claro e escuro, com raça que dá e que tira.
