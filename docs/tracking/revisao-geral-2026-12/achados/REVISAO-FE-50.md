# 3a · FE-50 · 9dbb63f (fix/fe-aprovacao) · Revisor - Bitola

**AJUSTES: um (lista de usuários). O resto aprovado.**

## Ajustar
**1. A lista geral encolhe ou fica em branco quando há pendentes.** `admin-usuarios.component.ts:423-424` tira os PENDENTE da página depois de paginar, mas `totalRecords` continua contando com eles. O servidor ordena todos juntos por nome, 10 por página.
- Exemplo: 12 pendentes com nomes A-C e 3 ativos. Página 1 vem vazia, sem nem "Nenhum usuário encontrado" (há pendentes e o filtro é "Todos"); os ativos só aparecem na página 2, e o paginador diz 15.
- Com o Google aberto a qualquer conta, é o caso esperado.
- Saídas: (a) só no front, deixar os pendentes também na lista, com etiqueta "Aguardando" e sem Banir (hoje a etiqueta chamaria pendente de "Banido", por isso não basta tirar o filtro); ou (b) o servidor ter como listar sem pendentes (o `status` atual aceita um valor só). Teste que falte: página com pendentes e total coerente.

## Conferido
- **403 CONTA_PENDENTE:** vale para qualquer chamada, inclusive as que pulam o interceptor; sem aviso; guarda o destino; várias respostas seguidas não sobrescrevem o destino com /aguardando. Fila da Sessão fica guardada e não envia enquanto pendente.
- **Troca de estado sem recarregar:** "Verificar de novo" e a volta à tela (no máximo 1 a cada 5 min, sem relógio) leem /usuarios/me; liberada, vai ao destino original; o guard relê o usuário. Aprovar e recusar mandam ATIVO/BANIDO; ATIVO nunca volta a PENDENTE.
- **Contrato BE-26:** contagem `{total}`, `status=PENDENTE`, resposta mínima de /usuarios/me: batem.
- **Conflito com o tema:** nenhum. A junta 9dbb63f + 3dec33c e com a fix/revisao-geral atual é limpa; o 3dec33c só troca severidade de etiqueta nesse arquivo. A Verniz tem `admin-layout` sem commit na wt-tema, que a FE-50 não toca.
- **Testes,** um por vez, todos verdes: aguardando 8, interceptor 28, admin-usuarios 31, fila-sessao 64, sidebar 10, header 18, auth.guard 9, auth.service 15, oauth-callback 7.

## Não bloqueia
2. **Conta recusada ou banida:** o servidor responde **401** ao /usuarios/me de banido (`RefreshAuthoritiesFilter`), nunca 200 com BANIDO. Então `aguardando.component.ts:116` (ramo BANIDO) não acontece, e o teste "recusada vai para a tela de acesso negado" (spec :106) prova um cenário que não existe. Na prática, quem foi recusado toca em "Verificar de novo" e cai no /login sem explicação. É o comportamento de hoje para banido (o pacote pede para manter), mas convém tirar o ramo e o teste, ou trocar por um do 401.
3. Sem teste: `listarPendentes` (se o `status=PENDENTE` sumir, nada falha) e o rótulo "Painel Admin (N aguardando)" do cabeçalho.
4. Cada Aprovar recarrega a tela toda em esqueleto (`carregarUsuarios` liga `loading`): com vários pendentes, pisca a cada toque.
