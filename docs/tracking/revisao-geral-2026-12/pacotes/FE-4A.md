# PACOTE FE-4A · Casca da ficha e navegação
Worktree: a criar pelo Orquestrador (branch fix/fe-ficha-casca). Depende de: FE-3 e, para ligar as saídas, FE-4B, FE-4C, FE-6A, FE-6B, FE-7A e FE-7B (é o último).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-4](FE-4.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-4.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/ficha-detail.component.ts, JD/components/ficha-header/**.
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-4.md e achados/.

## Desenho: TELAS-2 parte 1
Cinco abas (Sessão, Ficha, Vantagens, Mochila, Diário), barra embaixo no celular, `?aba=`, cabeçalho compacto com `p-menu`.
- A aba Sessão monta `app-ficha-sessao-tab` e, abaixo, `app-prospeccao`; a Ficha monta resumo, atributos e aptidões em sequência; o Diário usa `p-selectbutton` entre anotações e galeria.
- Ligar `estadoAlterado` (FE-6A) e `inventarioAlterado` (FE-7A), relendo o resumo.
Itens: J04, J06 (carga ao abrir), J26, J28, J30, J32, J34 a J37, J72, J78; CT-46; MB-30 a MB-34; QA-45, QA-66, QA-55; FX-19, FX-20; faixa de rascunho (TELAS 4.2).
Teste primeiro: dada ficha Ativa, então abre em Sessão e não pede itens, anotações, imagens nem vantagens; dado `?aba=mochila`, abre a Mochila; dado NPC e jogador, só o resumo.
Pronto quando: aceites 1.6 de TELAS-2, specs tocados verdes, build limpo, gate COMPLETE ≥ 0,90.
- `usaDanoPorMembro` desligado: o cabeçalho não mostra "membro perdido".

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `ficha.pontos` (aviso de pontos a distribuir), `ficha.status` (só Rascunho). Nada na barra de abas nem no cabeçalho preso.

Do FE-1: trocar o isMestre() antigo por ContextService.ehMestreAtivo() em ficha-detail.component.ts.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20: assinar `ficha(id)` e reler só a aba aberta (cabeçalho: `ficha`, `estado`, 'tudo'), sem spinner; 403/404 volta à lista com aviso. Depende de FE-20.

Da revisão do FE-13: ficha de NPC em rascunho precisa da faixa "Continuar no assistente" (desenho 4.2), como a do jogador.

Do FE-3 (23efa91): o painel de visibilidade carrega a própria lista. Remover do ficha-detail a busca repetida da visibilidade e o input jogadoresComAcesso, que ficou sem uso. Chamar ConfigLoaderService.carregar(jogoId) ao abrir a ficha e recalcular quando a regra chegar. Trocar o isMestre antigo por ehMestreAtivo.

Da revisão do FE-3: isMestre do ficha-detail segue a regra de canEdit (papel no jogo DA FICHA, não no jogo atual).

## Ações fixas no celular (FE-22)
Sem ação própria, salvo "Continuar no assistente" no rascunho. Abas embaixo pelo sinal `TelaCelular`, definir `--barra-abas-altura`, passar `ativa` a cada aba, cabeçalho não preso no celular (FE-22, "A ficha em jogo"). "Visibilidade do NPC" abre em diálogo com "Salvar" no rodapé. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

Decisão do FE-22: com o celular deitado (TelaCelular.deitado), as abas ficam no topo e rolam com a página; embaixo só a barra de ações.

Do FE-4B: passar [ficha]=ficha() no app-ficha-resumo-tab (sem isso o J31 não se resolve) e tirar [atributos] do resumo.

Da revisão do FE-4B:
- ficha-detail.component.ts:692-699 só carrega atributos e aptidões se a lista está vazia: ficam velhos depois de XP ou de distribuir pontos. Reler quando a ficha muda.
- Os inputs de pontos da aba Atributos nunca são passados, e o convite para distribuir pontos não aparece: ligar.

Da conferência do FE-3: ler o ConfigStore por signal ou computed, nunca montar a tela no subscribe do carregar(): o aviso de fim também sai para carga superada.

Do QA do FE-13 (GRAVE, critério de aceite): diálogo Duplicar Ficha quebrado em 390 px (campo do nome com 78 px ao lado do texto, largura interna 786). Refazer no modelo de diálogo do app: rótulo em cima, campo na largura toda, tela cheia no celular, rodapé fixo. Vale para NPC e ficha de jogador.
É o R24 do QA-3B.md.

Da entrega do FE-6A:
- Ligar [ativa] e (estadoAlterado) em app-ficha-sessao-tab: sem isso o cabeçalho fica com o valor antigo e a aba lê o servidor a cada 30 s mesmo escondida.
- Na Sessão, o cabeçalho e as abas não podem empurrar os 8 botões para fora da primeira tela a 390x844 (aceite 1 da TELAS-2 2.5).

Do QA (R29, média): na página da ficha, os botões de Mestre (Deletar, Conceder XP e os demais) seguem o jogo ativo no topo, e não o jogo da ficha. Aparecem em ficha de um jogo onde a pessoa é só jogador. O papel vem do jogo da ficha (ficha.jogoId), nunca do contexto. Teste: Mestre no jogo 1, jogador no jogo 2, ficha do jogo 2 aberta com o jogo 1 ativo, e o inverso.

Das entregas do FE-4C e do FE-7A (casca da ficha):
- Botão de distribuir do cabeçalho só abre o diálogo depois de visitar a aba Atributos (J04).
- Passar [ativa] às abas Vantagens e Mochila; ligar (inventarioAlterado) à releitura do resumo.
- Tirar handlers e a carga antiga de vantagens e Insólitus, o resetarConcedendo vazio e os inputs antigos do level-up.
- Tirar o cartão branco em volta das abas; cabeçalho "Vida9/18" sem espaço.

Da revisão do FE-7A (arquivos da mochila liberados só para isto, commit próprio):
- ficha-equipamentos.store.ts, gravar(): no erro, reler também (item que o Mestre removeu continua na tela).
- Peso do item próprio com máximo 999,99 (a coluna é precision 5,2; acima dá 500).
- Detalhe do item: o valor de gastar durabilidade volta a 1 ao abrir outro item.
- Catálogo corta em 200 itens: avisar ou buscar no servidor.

## Desenho da ficha na Escama (24/12), vale sobre o TELAS-2 onde divergir
Notas: ../achados/temas/LEIA.md, seção "A ficha aberta". Imagens: /private/tmp/claude-501/s/713755736772/scratchpad/desenho-criacao/png/ficha-{1-sessao,2-resumo,3-vantagens,4-equipamentos,5-gavetas}-{claro,escuro}.png.
Confirmado pelo Orquestrador:
1. Sessão (FE-6A): bônus ("Para rolar") abertos, antes dos membros. Vida, essência, botões e dados cabem sem rolar a 390x844.
2. Aviso de pontos a distribuir só na aba Ficha; a aba Vantagens mostra o saldo dela.
3. Desvantagem sem etiqueta vermelha (FE-37): grupo próprio, efeito em vermelho com sinal.
4. Tocar num número abre a gaveta "De onde vem" e "Onde conta". Depende do BE-13; sem o dado, o número não é tocável.
5. O que depende de pacote futuro (títulos, desvantagens, ajustes, dados, histórico de XP) fica fora até ele chegar; nada de espaço vazio.
6. "Você tem 0" depois do requisito: só quando o servidor mandar o valor.

Do FE-6A: ligar estadoAlterado da aba Sessão ao cabeçalho da ficha (vida e essência do topo mudam na hora); a 360x640 a vida tem de aparecer sem rolar.

Do Quilate: passar [ativa] à aba Sessão; sem isso a leitura de 30 s roda em qualquer aba.

Do Diário (Lanterna): 1) voltar do celular ou sair da rota com o editor de anotação aberto perde o texto: perguntar antes (canDeactivate na ficha, consultando a aba). 2) ficha-detail.component.ts:532 usa o papel da conta, não o do jogo: conta Mestre que é jogadora naquele jogo vê "Tipo: Mestre" e o servidor recusa; usar o papel no jogo da ficha.

Do BE-13: origens vem null nas respostas de gravação; a tela não troca as origens já lidas por null.
Do BE-3 bloco 3: saldos podem vir negativos (mostrar "Retire N"); em rascunho a troca de raça ou classe é aceita e só Concluir fica bloqueado.

Do FE-6B (3a aprovada com condição): trazer fix/fe-prospeccao por merge e passar [isMestre] com o papel no jogo da ficha (ficha().jogoId); sem isso o Mestre perde Conceder, Confirmar e Reverter. "Cadastrar" deve levar à configuração do jogo da ficha, não do topo. Releitura que falha com saldo na tela: avisar discretamente.

Do QA da Sessão (achados/QA-3B.md), critério de aceite: R37, média, celular deitado (844x390) o cabeçalho fixo cobre quase toda a Sessão: deitado, nada do cabeçalho fica preso; R38, baixa, botão "Outro..." cortado a 360 (ficha-sessao-tab, liberado só para isto).

Do QA do FE-4C, critério de aceite: R39, ALTA, "N para distribuir" não faz nada na ficha recém-aberta (ficha-detail.component.ts:387 exige atributos carregados): abrir já no toque, buscando o que faltar; R40, média, cabeçalho do NPC não mostra pontos para distribuir; R41, baixa, "Comprar vantagem" quebra linha a 390 (ficha-vantagens-tab, liberado só para isto).

**Passagem (24/12):** a Cumeeira entrega a parte 1 (abas, cabeçalho, barra; R37, R38, R39) e encerra. A parte 2 (R40, R41 e o resto do pacote) vai para outro builder, na mesma worktree, a partir da nota que ela deixar aqui.

## Passagem para a parte 2 (Builder FE - Cumeeira, 24/12)

**Parte 1 entregue** em `fix/fe-ficha-casca` (wt-fe4a): 2dd8bf7 e ce05309, sobre os merges de fix/fe-fundo e fix/fe-prospeccao.

**Falta**
1. Duplicar ficha no modelo de diálogo do app (R24): tela cheia no celular, rótulo em cima, rodapé fixo. Hoje é `p-dialog` de 30rem.
2. "Visibilidade do NPC" em diálogo com "Salvar" no rodapé (FE-22). Hoje: painel lateral a partir de 992 px e, pelo menu, diálogo com o componente como está.
3. Rascunho do Diário: `canDeactivate` na rota `fichas/:id` (duas, em app.routes.ts) consultando a aba de anotações, que precisa expor um método público (`dialogVisivel` é protected).
4. Mochila, em commit próprio (nota "Da revisão do FE-7A"): os quatro itens, nenhum feito.
5. R40 (pontos do NPC): o aviso e a ação da aba Ficha valem também para NPC ativo; não conferi em tela com NPC com saldo. R41 ("Comprar vantagem" a 390): não mexi; no print com a ação sozinha ou com "Conceder Insólitus" coube em uma linha.
6. Estados comuns do Talha (`app-carregando forma='ficha'`, `app-estado-linha`, `app-aviso-conexao`) quando chegarem: hoje carregando é `p-skeleton`.
7. Prospecção (arquivo da Cadência, não toquei): "Cadastrar" aponta para /mestre/config/prospeccao do jogo do topo, e falta o aviso de releitura que falha.
8. Diário tem Anotações e Imagens; a terceira opção do desenho (Mural) não entrou.
9. Fora desta entrega: tempo real (FE-20); "membro perdido" no cabeçalho (o resumo não traz membros); ordem do desenho na aba Ficha (atributos primeiro) pede mexer no resumo; o medidor de escamas na Sessão.

**Decisões tomadas**
- Onde o desenho da Escama diverge do FE-22: "Distribuir pontos" é ação fixa da aba Ficha no celular e botão ao lado do aviso no computador. O cabeçalho não tem mais o botão.
- "Deletar" virou "Excluir ficha", só NPC. "Marcar como morto/abandonado" só em ficha ativa. "Conceder XP" está no menu e continua no resumo.
- Voltar: Mestre vai para /mestre/npcs (NPC) ou /mestre/dashboard; Jogador, /jogador/fichas. O prefixo segue o papel do jogo do topo (é o que as rotas liberam); as permissões seguem o jogo da ficha.
- "Outro" da essência saiu do cartão no celular (está em "Mais"), como o da vida.
- Saíram do cabeçalho: XP, ameaça e a etiqueta "Visível para todos/Acesso restrito".
- `FichaBusinessService.ehMestreNoJogo` passou a público.

**Armadilhas**
- `p-tabpanel` nasce `display: inline`: recuo só vale com o `display: block` que está no componente. Não use a classe `block` do PrimeFlex: ela anula o `hidden`.
- Conteúdo de aba só existe se estiver em `visitadas`; `geracao` recria Sessão, Vantagens e Mochila depois de XP, pontos, status ou restaurar. Ficha e Diário não usam `geracao`.
- O id vem de `paramMap` (duplicar troca de ficha sem recriar a tela); resposta de outro id é descartada.
- O spec troca o template por vazio; o que os filhos pedem se confere na tela.
- Tela: a instância do backend 8091 devolve o login para a 4211. Usei porta 4233 com proxy próprio mandando `Origin: http://localhost:4211`, e `localStorage.currentGameId` e `app-theme` para jogo e tema.
- "Entrar" na lista de jogos do jogador me levou a /404 uma vez no QA; não investiguei.

Da 3a da faixa verde (Peneira), média: no computador o topo fixo ocupava 350 px. Aceite: em 1440x900 e 1366x768, fixo na rolagem só o essencial em uma linha (nome, vida, essência), ou nada; celular segue estático.
