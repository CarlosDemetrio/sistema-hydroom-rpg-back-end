# Ágata · revisão do FE-38 (títulos na tela), 201dffd..ffad860

**APROVADO no código commitado.** Antes de integrar faltam os dois pontos abaixo.
Revisão por leitura (diff, árvore juntada em memória, fontes do PrimeNG). **Não rodei spec, build, lint nem navegador**: largura e tema não foram vistos na tela.

## Impede integrar
1. **Ajuste de `vantagens-config` sem commit** (às 01:46, `git log` ainda em `ffad860`). É o que troca os quatro botões por `p-select` no celular,
   exigido pelo item 2 do pacote. Li o diff da árvore: está certo (`SelectModule` e `VOLTAR_FECHA` já no componente). Se o commit sair diferente, reler.
   Não vi spec cobrindo o ramo celular entre os casos novos.
2. **Conflito com `cbb8f55`** em `ficha-resumo-tab.component.ts`: um único trecho, nos imports. Ficam as duas linhas:
   ```ts
   import { AlvosAjuste, FichaAjustesComponent, alvosDoResumo } from '../ficha-ajustes/ficha-ajustes.component';
   import { FichaTitulosComponent } from '../ficha-titulos/ficha-titulos.component';
   ```
   O resto junta sozinho (`alvos` passa a usar `alvosDoResumo`; `OrigensDeUmNumero` sai do import e o FE-38 não o usa).
   `ficha-detail`, `ficha-header`, `fichas-list` e `ficha.model` juntam sem conflito. Depois, rodar o spec do resumo e o `voltar-fecha.cobertura`.

## Corrigir (não impede)
1. `ficha-titulos.component.ts`, `falta()`: no modo "Do jogo" sem título para dar (ou ainda carregando), o botão "Dar título" fica **habilitado e não faz nada**.
2. Mesmo arquivo, `abrir()`: falha ao ler as vantagens vira lista vazia e a tela diz "Nenhum título do jogo para dar". É erro escondido como vazio; falta o "Tentar novamente".
3. Mesmo arquivo, `escolher()`: se o PUT falha **e** a releitura também (celular sem rede), o rádio e o topo ficam com o título que não foi salvo.
   Guardar a lista anterior e voltar para ela no erro. O spec só cobre a recusa com releitura boa.
4. `jogo-detail.component.ts` (~linha 367): ouve `doJogo('fichas')`, mas o servidor avisa título com evento `ficha`. A lista do Mestre nessa tela
   só mostra o título novo ao reabrir. O autor já trocou por `fichasDoJogo` em `fichas-list`; é a mesma troca. (`npcs` não tem ao vivo, já era assim.)
5. Criação: se o Mestre puser um título em classe ou raça, o passo de escolha mostra "começa com <título>" (`efeitos-escolha.component.ts:108`),
   como se fosse vantagem, e os seletores de `classes-config`/`racas-config` não marcam que é título. Vale dizer "título <nome>"; decisão do Orquestrador.

## O que você pediu para procurar
- **Título como vantagem comum:** fora da aba Vantagens, da compra (`/disponiveis` não traz), das listas do passo de vantagens e da revisão. Só o item 5 acima.
  O editor não troca mais o tipo sozinho (há spec novo para isso), que era a armadilha apontada no BE-20B.
- **Jogador vendo botão do Mestre:** não. "Dar título", "Retirar", diálogo e confirmação dependem de `isMestre`, que é o papel no jogo da ficha.
  Na visão de NPC liberado, o jogador só lê.
- **NPC travado:** emblema com foto, nome, título e a etiqueta NPC. O bloco de títulos (e as descrições) não é montado.
- **Nome e título:** lista do jogador, topo, tela travada, painel do Mestre, jogo e NPCs (cartão e tabela) mostram. Ao vivo: topo e bloco releem com a ficha
  (espera a pessoa terminar de digitar); exceção no item 4. Aviso do título cadastrado em NPC continua no BE-51.
- **VOLTAR_FECHA:** **nenhum componente novo falta.** `ficha-titulos` já importa, com a diretiva em primeiro (passa no spec de cobertura).
  `ficha-header` e `fichas-list` têm `p-menu` sem ela na branch, mas o `3bd99cf` a traz na junção; conferi a árvore juntada: só `example.component` fica sem, fora deste pacote.
  Voltar do celular com texto no diálogo: pergunta e mantém aberto.
- **360 px:** o `h1` já quebra em qualquer ponto (`faixa.component.ts`), o título entra nele; cartões e bloco novo têm `overflow-wrap`.
  Diálogo em tela cheia vem do `styles.css`. A conferir na tela: a confirmação "Retirar "<nome>"" com 100 letras sem espaço, que não tem quebra própria.

Do pacote, não recebi: prints a 390 e 1440, saídas de teste, build e veredito do gate.

## Decisões do Orquestrador (25/12, 01:49)
Entram já: 1 a 5 de "Corrigir". No 5: "começa com o título <nome>" e etiqueta "Título" nos seletores de classe e raça.
