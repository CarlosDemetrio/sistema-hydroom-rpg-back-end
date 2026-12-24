# 3a · FICHA nova, parte 1 (fix/fe-ficha-casca: 2dd8bf7, ce05309 + merge da prospecção)

**AJUSTES** (1 média que apaga dado, 1 média de tela, 3 baixas). Revisão por leitura do diff e dos componentes filhos; não rodei testes nem abri tela.

Caminhos relativos a `src/app/features/jogador/pages/ficha-detail/`. FD = `ficha-detail.component.ts`.

## Condição da prospecção: CUMPRIDA
FD:198-199 passa `[isMestre]="isMestre()"`, e FD:586-589 calcula pelo `ficha().jogoId` (`ehMestreNoJogo`), não pelo jogo do topo.

## Ajustes

### 1. MÉDIA · Visibilidade do NPC: o painel lateral fica velho e desfaz o que o diálogo salvou
FD:317-353 (e `components/ficha-header/ficha-header.component.ts`, item "Visibilidade do NPC").
A partir de 992 px há duas instâncias de `app-npc-visibilidade`: a lateral e a do diálogo, que agora abre pelo menu em qualquer largura (antes o botão era `lg:hidden`). A lateral só recarrega quando mudam `fichaId` ou `jogoId`.
Cenário: Mestre abre o menu, libera para o jogador A e salva. A lateral continua sem A. Nela, marca B e salva: vai `substituir: true` só com B, e A perde o acesso sem aviso. (Lido no código, não reproduzido.)
Correção, só no FD:
- sinal `protected versaoVisibilidade = signal(0);`
- em `onVisibilidadeAtualizada` (FD:804): `this.versaoVisibilidade.update((v) => v + 1);`
- no `<aside>`: envolver o `app-npc-visibilidade` em `@for (v of [versaoVisibilidade()]; track v) { ... }`.

### 2. MÉDIA · Falha ao ler atributos ou aptidões vira "o Mestre precisa configurar"
FD:777-795. No primeiro erro a lista fica `[]` e o filho mostra "Esta ficha ainda não tem atributos. O Mestre precisa configurar..." (idem aptidões), sem tentar de novo. O toast do interceptor some e a mensagem errada fica.
Os `error` também não conferem o id: erro atrasado da ficha anterior desliga o esqueleto da atual e mostra o mesmo vazio.
Correção:
- sinais `erroAtributos` e `erroAptidoes`; zerar no começo de `carregarListas`;
- `error: () => { if (id !== this.fichaId()) return; this.erroAtributos.set(true); this.loadingAtributos.set(false); }` (idem aptidões);
- no template (FD:226-240), antes do filho: `@else if (erroAtributos() && !atributos().length)` com `app-empty-state` "Não foi possível carregar os atributos", `actionLabel="Tentar novamente"`, `(action)="carregarListas(fichaId()!)"` (passar `carregarListas` a `protected`). Idem aptidões.

### 3. BAIXA · Resumo relido fora de ordem deixa vida velha no topo
FD:745-754. Cada mudança da Sessão dispara um GET; se o primeiro responde por último, sobrescreve o novo.
Correção: `private pedidoResumo = 0;` e em `relerResumo`: `const n = ++this.pedidoResumo;` ... `if (id === this.fichaId() && n === this.pedidoResumo)`. Fazer `this.pedidoResumo++` também onde `atualizarTudo` e o restaurar gravam o resumo.

### 4. BAIXA · Restaurar não confere de qual ficha é a resposta
FD:908-913 é o único `set(resumo)` sem `id === this.fichaId()`. Correção: `this.resetando.set(false); if (id !== this.fichaId()) return;` antes do resto.

### 5. BAIXA · Saldo negativo: o botão diz "Distribuir pontos (3)" quando é para retirar 3
FD:654-655 (e o botão de FD:216). O diálogo permite retirar, então não trava; só o rótulo contradiz o "Retire 3...". Sugestão: com algum saldo < 0, rótulo "Ajustar pontos". Se o dono preferir o texto atual, deixar.

## Conferido sem problema
- Papel: Mestre num jogo e jogador no outro, nos dois sentidos (FD:586-601; prospecção, Sessão, anotações e galeria recebem o mesmo).
- NPC visto por jogador: sem abas nem menu de Mestre. O cabeçalho mostra vida e essência, mas o servidor só entrega a ficha a quem o Mestre liberou (403 para os demais).
- Troca de ficha: `limpar()` zera dados, abas e diálogos.
- Digitação e fila: a fila da Sessão é serviço raiz e sobrevive à recriação; `p-tabpanel` lazy mantém o conteúdo já aberto (`hasBeenRendered`); quem recria são só ações feitas em diálogo.
- R39: o diálogo abre no primeiro toque (FD:389 só exige a ficha).
- Deitado: cabeçalho não fica preso, abas no topo. R38: "Outro" da essência segue em "Mais".

## Fora desta entrega (não pedir agora)
- Já na nota da parte 2: `canDeactivate` do Diário, "Cadastrar" da prospecção no jogo do topo, R40, R41, Duplicar.
- Já existia antes: "Restaurar" do menu vai direto ao servidor, fora da fila da Sessão; dano ainda na fila pode entrar depois da restauração.
- O spec troca o template por vazio: as ligações `[ativa]`, `[isMestre]` e saídas não têm teste; conferir na tela (3b).
