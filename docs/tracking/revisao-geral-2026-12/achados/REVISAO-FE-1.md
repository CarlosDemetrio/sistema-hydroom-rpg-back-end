REVISÃO 3a · FE-1 · HEAD 10e966d · AJUSTES (não integrar ainda)

Reproduzi 1 a 5 e o 6 com as rotas e os guards reais (telas trocadas por vazias), numa cópia fora da worktree: /private/tmp/claude-501/s/492765800430/scratchpad/fe1/src/app/repro.spec.ts. Os 7 casos falham hoje e servem de teste para o builder.

IMPEDEM INTEGRAR
1. ALTA · guards/role.guard.ts:39 + app.routes.ts:151-173 · Mestre no jogo 1 e jogador no 2 (atual): em /jogador/jogos, "Gerenciar" o jogo 1 dá 403. O guard usa o papel do jogo atual e ignora o :id. Em mestre/jogos/:id e :id/edit, valer o papel naquele jogo (e, sugiro, torná-lo o atual).
2. ALTA · guards/role.guard.ts:39 · Quem é Mestre no cadastro e acabou de ser aprovado como jogador em outro jogo clica "Entrar" e recebe 403. A recarga do usuário está no currentGameGuard, que é filho e nem chega a rodar. Resolver o jogo e o usuário antes de checar o papel.
3. ALTA · core/services/context.service.ts:204 + shared/layout/main-layout.component.ts:44 · No Painel do jogo 1, trocar para o 3 (Mestre nos dois): a URL é a mesma, a navegação é ignorada e o painel mostra os números do 1 com o nome do 3. dashboard-mestre só carrega no ngOnInit. Sugestão: recriar o outlet por jogo, como já faz config-layout.component.ts:91.
4. ALTA · shared/layout/sidebar.component.ts:95 · Vendo o jogo 1 com o 3 como atual, "Jogo e participantes" muda a URL para /mestre/jogos/3, mas a tela continua no 1 (jogo-detail lê o id uma vez só, no ngOnInit). Dá para aprovar gente ou excluir o jogo errado. Recriar a tela quando o :id mudar; se for mexer em jogo-detail, que está fora do pacote, precisa do seu aval.
5. MÉDIA · guards/auth.guard.ts:43 e interceptors/error.interceptor.ts:28 · Sessão expira e a pessoa abre /mestre/config/classes: o destino salvo vira /dashboard, porque currentUser continua preenchido e o LoginComponent manda para /dashboard, que regrava REDIRECT_URL. Não há ciclo (termina em /login), mas o destino se perde. Pelo interceptor, o destino nem é salvo (só leitura). Cuidado: zerar currentUser hoje também apaga o jogo atual (current-game.service.ts, effect do construtor); sessão expirada não deveria apagar.
6. MÉDIA · guards/current-game.guard.ts:33-37 · Jogo guardado que não existe mais, sobrando um em que a pessoa (Mestre no cadastro) é jogadora: /jogador/fichas dá 403, e /mestre/dashboard abre como Mestre com papel JOGADOR. O papel é checado antes de o jogo ser corrigido. Mesma correção do 2.
7. MÉDIA · shared/layout/header.component.ts:52 e 211 · ADMIN no celular: "Painel Admin" não entra no modo admin, o seletor segue no jogo X, e escolher X de novo não faz nada (o p-select não emite para a opção já escolhida). Sem botão de início (hidden md:flex) nem menu nessa tela, só sai por atalhos como "Encontrar jogo" ou Perfil. "Painel Admin" e o item "Administração" do menu devem entrar no modo admin. (Só leitura.)

PODE FICAR PARA DEPOIS
8. MÉDIA · config-sidebar.component.ts:174 · São 19 chamadas a cada entrada ou troca de jogo no computador. O back limita 100 por minuto por IP, dividido por quem está na mesma rede: umas 4 entradas num minuto já podem dar 429, com avisos de erro. Contagem deveria sair do toast global; o ideal é um endpoint único de contagens.
9. BAIXA · participante-business.service.ts:44 · Trocando rápido de jogo, a resposta atrasada do anterior apaga a contagem de pendentes do atual. E remover um participante pendente não baixa o número (linha 101).
10. BAIXA · unauthorized.component.html · Banido lê "neste jogo", e "Ir para Home" volta ao 403, sem opção de sair. Botões do 403 e 404 sem os 44 px garantidos.
11. BAIXA · shared/components/header/header.component.ts não é usado por ninguém: candidato a remoção.

TESTES
app.routes.spec só cobre abrir direto, com um jogo por pessoa. Faltam navegação dentro do app, dois jogos com papéis diferentes, troca de jogo na mesma tela e jogo guardado inexistente: por isso 1 a 6 passaram. Rodei 7 specs pela fila (rotas, contexto, jogo atual, cabeçalho, menu, config-layout, currentGameGuard): todos verdes. Não rodei build, lint nem os demais specs.

REMOÇÕES: nada em uso sumiu. Os dois dashboards antigos, criar-npc e o menu do Mestre têm substituto, e não achei link para as rotas removidas. Já era assim antes: nenhum botão chama "entrar como jogador".
ESCOPO: nada a reverter. A tela /indisponivel não está no pacote, mas é o que evita mandar ao login em erro 500. Tema aceito.
401 e 500 em /usuarios/me: sem ciclo.

FORA DO PACOTE, ainda com o papel do cadastro (AuthService.isMestre): ficha-detail, ficha-wizard, prospeccao, ficha-business e ficha-management-facade. Mestre que joga em outro jogo vê botões de Mestre na própria ficha, e "Editar" o leva a /mestre/..., que dá 403. Entra em FE-4/FE-5. O wizard também termina em /fichas/:id, rota que não existe (ficha-wizard.component.ts:638).

QA VER NA TELA, depois dos ajustes (390, 360 e 1440, claro e escuro)
a. Pessoa Mestre no jogo A e jogadora no B: trocar pelos dois lados, "Gerenciar" e "Entrar"; menu e papel certos.
b. Painel, NPCs, Prospecções, Fichas e Habilidades: trocar de jogo em cada tela, inclusive com rede lenta; nada do jogo anterior.
c. Ver o jogo A com B atual e tocar em "Jogo e participantes".
d. F5 e link direto em todas as rotas, com e sem jogo atual, e com o jogo atual excluído.
e. Sessão expirada: volta à tela onde estava depois do login. Back fora do ar: "Tentar de novo" retorna à tela pedida.
f. ADMIN no celular: ir à administração e voltar ao jogo. Banido: o que vê e como sai.
g. Primeiro acesso: Mestre sem jogo, jogador sem jogo, pedido pendente, recém-aprovado.
h. Menu: abre, fecha ao navegar e no Esc, foco volta ao botão; girar o tablet com a gaveta aberta (a camada escura pode ficar presa).
i. Seletor só com teclado e com leitor de tela: "Encontrar jogo" e "Criar jogo" no rodapé alcançáveis; nome de jogo longo em 360 px.
j. Configurações: contagem, "Falta para criar fichas", troca de jogo, "Voltar ao jogo". Entrar e sair 5 vezes num minuto.
k. Avisos no topo direito, opacos, sem cobrir o que se usa em 360 px.
