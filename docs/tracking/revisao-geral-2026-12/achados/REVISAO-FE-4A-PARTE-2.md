# Cisma · 3a FE-4A parte 2 (7d1b507..bf9fea4) · AJUSTAR (4 itens)
Para: Builder FE - Bainha (cópia ao Orquestrador). Worktree wt-fe4a, sem push. Raiz: src/app/features/jogador/pages/ficha-detail.
Specs tocados, um por vez em bf9fea4: anotações 21, ficha-detail 31, store 25, adicionar 9, detalhe 1, prospecção 19, visibilidade 32: todos passam.
Os defeitos abaixo saíram de leitura do código; não reproduzi em tela.

## 1. ALTA · sessão que cai apaga a anotação do Mestre em ficha de NPC
Caminho: 401 (ao salvar ou em releitura de fundo) -> error.interceptor.ts chama expirarSessao -> currentUser = null -> isMestre = false
-> somenteResumo() = true -> o @if(somenteResumo()) de ficha-detail.component.ts destrói o p-tabs, o editor e o diálogo de pergunta.
Ajuste, em ficha-detail.component.ts (importar linkedSignal), trocar o computed somenteResumo por:

    protected somenteResumo = linkedSignal<boolean, boolean>({
      source: () => !!this.ficha()?.isNpc && !this.isMestre(),
      // sessão caída não é troca de papel: a tela fica como estava até o login
      computation: (novo, anterior) => (this.authService.currentUser() ? novo : (anterior?.value ?? novo)),
    });

Teste (ficha-detail.component.spec.ts): NPC, Mestre; somenteResumo() false; currentUser passa a null e ehMestreNoJogo a false; continua false.
(O mock precisa ser signal, como o real, para o computed reagir.)

## 2. MÉDIA · "Cadastrar" de membros-corpo (e outros 4 links) abre o jogo do topo
- components/ficha-sessao-tab/ficha-sessao-tab.component.ts:234 (membros-corpo)
- components/ficha-equipamentos-tab/ficha-item-adicionar-dialog/...component.ts:193 (raridades-item) e :276 (itens)
- components/ficha-resumo-tab/ficha-resumo-tab.component.ts:89 (niveis)
- components/ficha-vantagens-tab/ficha-vantagens-tab.component.ts:377 (vantagens)
E o "Cadastrar" já corrigido na prospecção tem um furo: selectGame não troca o papel. Quem escolheu "Jogador" no topo e é
Mestre no jogo da ficha cai no contexto JOGADOR (context.service.ts, _papelPreferido) e o roleGuard manda embora.
Ajuste:
a) core/services/business/ficha-business.service.ts (já tem contextService e currentGameService):

    /** Antes de abrir a configuração: jogo da ficha, como Mestre */
    irParaConfiguracaoDoJogo(jogoId: number): void {
      const mestre = this.contextService.contextOptions().find((o) => o.key === `${jogoId}-MESTRE`);
      if (mestre) this.contextService.selecionar(mestre);
      else this.currentGameService.selectGame(jogoId); // ADMIN sem participação
    }

b) Em cada um dos 6 links: (click)="irParaOJogoDaFicha()" chamando o método acima com o jogo da ficha. Na prospecção,
   trocar o corpo de irParaOJogoDaFicha(). Jogo: prospecção/vantagens/adicionar usam o jogoId que já recebem; resumo usa ficha().jogoId;
   a aba Sessão não recebe: criar jogoId = input<number>() e passar [jogoId]="ficha()!.jogoId" no ficha-detail.
Teste: no spec do service, com opção `5-MESTRE` chama selecionar(opção); sem ela, selectGame(5). Ajustar o teste da prospecção.

## 3. MÉDIA · visibilidade: fechar o diálogo antes da resposta deixa a tela com a lista velha
Fechou com "Salvar" em andamento: o componente é destruído, os pedidos terminam, mas visibilidadeAtualizada.emit é ignorado
(NG0953, só aviso no console). O pai não atualiza visivelGlobalmente nem refaz o painel lateral (>=992 px), e um Salvar no
painel com a lista antiga, que substitui, apaga o que o diálogo gravou. No celular, nem o aviso de sucesso aparece.
Ajuste, no p-dialog "Visibilidade do NPC" de ficha-detail.component.ts: não fechar enquanto salva.
    no p-dialog: [closable]="!painelDoDialogo()?.salvando()" [closeOnEscape]="!painelDoDialogo()?.salvando()"
    no botão "Fechar": [disabled]="!!painelDoDialogo()?.salvando()"
Teste: o spec do ficha-detail esvazia o template; provar na tela (rede lenta) ou com um teste que renderize o diálogo.

## 4. MÉDIA · Voltar/F5/fechar a aba que descarrega o documento ainda perde o texto
canDeactivate só vale dentro do app. Ajuste em ficha-anotacoes-tab.component.ts, no @Component:
    host: { '(window:beforeunload)': 'avisarAoFechar($event)' },   // juntar ao host se já existir
na classe:
    protected avisarAoFechar(evento: Event): void {
      if (this.dialogVisivel() && this.retrato() !== this.original) evento.preventDefault();
    }
Teste: editor aberto com texto -> window.dispatchEvent(new Event('beforeunload', { cancelable: true })).defaultPrevented true; sem texto, false.

## ALTA 2 do QA (Voltar no Diário): o f5d53a3 cobre?
EM PARTE, por leitura. Cobre o Voltar dentro do app que sai da ficha ou vai para outra ficha (o Angular roda canDeactivate também
quando só o :id muda). NÃO cobre Voltar que recarrega o documento (entrada anterior de carga completa), F5 ou fechar a aba: é o item 4.
O "troca para a aba Sessão" não se explica por Voltar dentro da mesma ficha (a troca de aba usa replaceUrl); provável outra ficha ou
recarga. O autor não testou o Voltar do aparelho e eu também não: pedir ao QA para repetir em bf9fea4 anotando a URL antes e depois.
Falta também prova da ligação rota -> podeSair (só o método da aba tem teste).

## Sem defeito
Mochila fora de ordem: só a leitura mais nova vale e o store é da aba (recriada ao trocar de ficha). Trocar de aba com o editor
aberto: o diálogo é modal e a aba aberta não é destruída. Fechar a pergunta por X/Escape responde "continuar".

## Sugestões (não fazer sem pedido)
Depois de "Continuar escrevendo" no Voltar, o histórico anterior é substituído pela ficha (padrão do roteador).
