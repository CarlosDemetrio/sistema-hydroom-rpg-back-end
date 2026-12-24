# Rastelo: FE-48 (instalar no celular) pronto, fafcf0f na fix/fe-instalar (sem push)
A branch já traz a fix/ops-cloudflare até ff56170. Não traz o ca84c36 (fix/fe-teste-lista); sem ele o listas-no-body falha aqui também.

diff: 22 arquivos, +498 -5 (manifesto, 5 ícones, _headers, InstalarService, convite, passos do iPhone, voltar quando instalado, item no menu, index.html).
Specs um a um: instalar.service 10, convite 10, voltar 5, header 18, sidebar 9, main-layout 4, app 8, app.config 6. eslint sem erros. Build de desenvolvimento ok; o Chrome leu o manifesto sem erros e ofereceu a instalação em localhost.
jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum
Service worker: web.dev/articles/install-criteria (atualizada em 19/09/2024) não exige. Fiz sem.

Prints (API falsa, Chrome sem janela), claro e escuro: convite, menu e passos do iPhone
- /private/tmp/claude-501/s/713755736772/scratchpad/rastelo-fe48-390.png
- /private/tmp/claude-501/s/713755736772/scratchpad/rastelo-fe48-360.png
- /private/tmp/claude-501/s/713755736772/scratchpad/rastelo-fe48-instalado.png

Escolhas minhas, para revisar:
- Convite só em /dashboard, /jogador/fichas, /jogador/jogos, /mestre/jogos e /mestre/dashboard; nunca em ficha nem criação (provado por spec, sem print).
- theme-color único #114534 (cor do cabeçalho nos dois temas). Vale também no navegador do computador.
- Item do menu só no menu principal, não no das configurações.
- Instalado, telas que já têm "Voltar" (ex.: Perfil) ficam com dois.
- short_name igual ao nome, como o pacote pede; o celular vai cortar embaixo do ícone.
- Não consultei a Talha. Specs escritos junto com o código, não os vi falhar antes.

Pendente, só no endereço publicado e em aparelho real: instalar no Android e no iPhone, login do Google dentro do app instalado, fechar e abrir ainda logado.
