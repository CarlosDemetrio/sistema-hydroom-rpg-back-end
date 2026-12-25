# Zênite · 3a do FE-20 (09e87ce contra 0453a4e)

## AJUSTES

Caminhos a partir de src/app. Worktree do autor intocada; provas em cópia minha.

## Bloqueia

**1. Rajada vira várias releituras (item 4; "10 eventos viram 1").** Cada fluxo agrupa sozinho e o `merge` junta depois.
- Sonda: uma reconexão na ficha = **4 `loadFichaCompleta` + 1 `recarregar`** (esperado 1 e 0). XP do Mestre (`ficha` + `fichas`) = **2**.
- Cada releitura puxa também listas, vantagens (5 chamadas), mochila, galeria e diário. Com a queda de 60 s, isso se repete a cada reconexão.
- Onde: features/jogador/pages/ficha-detail/ficha-detail.component.ts:733-747; core/services/tempo-real/quando-livre.ts:42-49.
- Mesmo padrão, lido e não sondado: features/mestre/pages/jogo-detail/jogo-detail.component.ts:360 (3 `carregar` no 'tudo'), features/mestre/pages/dashboard/dashboard-mestre.component.ts:608 (2 leituras seguidas), jogos-disponiveis.component.ts (merge no construtor), ficha-sessao-tab.component.ts:715-727.
- Ajuste: juntar DEPOIS do merge (janela curta no `aoMudarFora` e `debounceTime` nos merges). E o 'tudo' não deve chamar `recarregar` por si: na ficha ele chega como `'regras'` (linha 741); `versoesDasRegras` já confere o pacote.

**2. Mudança de regra se perde com busca no ar.** `recarregar()` agora é `conferir()`, que entrega o pedido em andamento. Antes buscava de novo (regressão).
- Sonda: `regras v2` durante a busca, chega v1, **nenhum pedido novo**; a tela fica na regra velha até outro evento ou reconexão. `conferir` duas vezes = 1 pedido.
- Onde: core/services/regras/regras-jogo.service.ts:66-67 e 44-49; core/services/business/config-loader.service.ts:19-21 (usado em ficha-detail:852 e ficha-wizard.component.ts:1101).
- Ajuste: pedido em andamento + novo `recarregar`/versão nova = buscar mais uma vez ao terminar. Chave do `pedidos` deve ser a de usuário+jogo (hoje só jogo: conta B recebe o pedido da conta A, que é descartado em :84).

**3. Regras de uma conta servem para outra (item 5).** O `ConfigStore` não é limpo na saída nem na troca. `carregar` só entrega o guardado se `store.jogoId() !== jogoId` (:57).
- Sonda: conta A (Mestre) carrega o jogo 7, entra a conta B com guardado próprio: o store continua com as listas da **A** até o servidor responder; sem rede, fica para sempre.
- Ajuste: `descartarRegras()` na saída e na troca de usuário, ou o serviço lembrar a chave do que entregou.

**4. Releitura "calada" que falha apaga a lista de vantagens (lido no código).** ficha-vantagens-tab.component.ts:584-593: `reler()` era só para depois de gravar; agora roda em todo evento, e um erro de rede põe `falhou=true` e fecha o que estava aberto. As outras abas preservam o que há na tela.
- Ajuste: na releitura vinda de fora, manter a lista (método ou parâmetro silencioso). Mesmo cuidado em `carregarListas` (ficha-detail:863, :910-938), que acende `erroAtributos`/`erroAptidoes`.

## Itens pedidos
1. Digitado não se perde: OK. Diálogos e editor adiam; abas não são recriadas; o painel de visibilidade de NPC não se refaz (o effect não depende do objeto `ficha`).
2. Próprio toque: OK pela origem (lido; o teste do autor cobre o canal).
3. Fechar/reabrir: OK por leitura. Sair, sessão vencida e pendente zeram `quem`; escondido 30 s fecha; espera crescente; sem timer vivo no `desligar`.
4. Rajada: ver bloqueio 1. Sem laço.
5. Ver bloqueios 2 e 3. O guardado em disco é separado por usuário e jogo: OK.
6. Ficha: OK (403/404 vira "sem acesso", adiado se houver campo aberto). Ver sugestão a.
7. OK: os `switchMap` novos só cancelam escuta de eventos e leituras; nenhuma gravação.
8. Telas fora da lista: **necessárias, não é excesso** (sem elas não há tempo real; aviso na saída e `apagar:false` vêm do FE-6A).

## Sugestões (não bloqueiam)
a. Listas de fichas, habilidades, detalhe do jogo e painel ignoram o 403 da releitura silenciosa e seguem mostrando o antigo. fichas-list também não escuta `participantes`.
b. Releituras silenciosas passam pelo interceptor de erro: 500 ou 429 pode gerar toast sem a pessoa ter feito nada.
c. quando-livre.ts:14-17: `p-select` ou menu aberto não conta como ocupado.
d. jogo-detail: releitura que dá certo depois de `erroCarga` não limpa o erro.
e. jev gate do autor ficou em 0,47, abaixo dos 0,90.

## Checks
Rodei só 5 sondas (fila um-teste.sh): 5 falham, como descrito. Não rodei specs do autor, tsc, lint, build nem suíte. Sondas em entregas/sondas-zenite-fe20/.
