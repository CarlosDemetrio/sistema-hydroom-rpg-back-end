# Soleira · site instalável: ajustes do FE-48 + FE-52

Worktree wt-ops-fe, ramo fix/fe-instalar, sem push. Cabeça: 72fb26c4.

## Commits
- 357fba3 merge da fix/revisao-geral
- c401bf4 fix(app): parecer FE-48, ajustes 2, 3 e 4
- b9d4b8c feat(app): FE-52 (ajuste 1 do parecer)
- 72fb26c merge da fix/revisao-geral outra vez (entrou a casca nova da criação; conflito em ficha-wizard.component.ts)

## Feito
- Ajuste 2: ter instalado só esconde o convite; a seta "Voltar" é só de quem abriu como aplicativo.
- Ajustes 3 e 4: testes dos dois caminhos do voltar, do item do menu e da escuta na abertura.
- FE-52: pedaço que não vem numa troca de tela recarrega no destino uma vez (marca no sessionStorage). Segunda falha, ou gravação não confirmada: aviso com "Tentar novamente". Grava antes: fila da Sessão e criação (usa o salvarEntao da casca nova).
- Junto: tela com "Voltar" próprio não ganha o do cabeçalho (criação do passo 2 em diante, ficha, páginas com faixa, perfil, configurações, administração).
- M6 do CORES.md: já estava feito (e3cf1e4), nada mudado.

## Conferir na revisão
- Criação: quem escolheu "Sair sem salvar" recarrega sem gravar. Escolhas sem nome não recarregam: fica o aviso.
- Criação: com nome e passo 1 incompleto, a recarga cria o rascunho (regra da casca: basta o nome).
- O "Voltar" escondido na criação do passo 2 em diante não tem teste próprio; a diretiva tem.
- Fora do escopo, sugestão: outros formulários (jogo, anotações) não gravam antes de recarregar.

## Comandos
- vitest run (13 arquivos tocados, pela um-teste.sh): 13 passed, 221 tests passed. ficha-wizard.versao.spec rodado de novo após limpar imports: 4 passed.
- tsc -p tsconfig.app.json: ok. tsc -p tsconfig.spec.json: erros só em arquivos que não toquei (ficha-business, step-identificacao, habilidades-config).
- eslint: 0 erros (avisos de função vazia em specs).
- Suíte geral não rodada.
- Navegador a 390 px, claro e escuro, API simulada, porta 4247 (derrubada): pedaço barrado, uma recarga, aviso, botão de 44 px, sem rolagem lateral. Prints: soleira-fe52-claro.png e soleira-fe52-escuro.png. No navegador só a falha do pedaço; a gravação antes está coberta por teste.
- Aparelho de verdade: não testado.

## Vereditos
- jev-gate (base fix/revisao-geral): DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (escopo=0.42; critérios 0.62 a 0.82).
- jev-decide gate: VERIFY_MORE conf=0.29 scope_creep=0.34 security=0.1. Não chegou a COMPLETE 0,90; depois dele repeti só o navegador.

## diff --stat desde a fix/revisao-geral
```
 public/_headers                                    |   5 +
 public/icons/apple-touch-icon.png                  | Bin 0 -> 7999 bytes
 public/icons/icone-192.png                         | Bin 0 -> 8627 bytes
 public/icons/icone-512.png                         | Bin 0 -> 24346 bytes
 public/icons/icone-maskable-192.png                | Bin 0 -> 6746 bytes
 public/icons/icone-maskable-512.png                | Bin 0 -> 19251 bytes
 public/manifest.webmanifest                        |  17 +++
 src/app/app.config.spec.ts                         |  34 ++++-
 src/app/app.config.ts                              |  10 +-
 src/app/app.html                                   |   4 +
 src/app/app.ts                                     |   7 +-
 src/app/core/services/instalar.service.spec.ts     | 137 +++++++++++++++++
 src/app/core/services/instalar.service.ts          |  94 ++++++++++++
 src/app/core/services/versao-nova.service.spec.ts  | 143 ++++++++++++++++++
 src/app/core/services/versao-nova.service.ts       |  93 ++++++++++++
 .../ficha-header/ficha-header.component.ts         |   5 +-
 .../ficha-sessao-tab/fila-sessao.service.spec.ts   |  42 +++++-
 .../ficha-sessao-tab/fila-sessao.service.ts        |  26 ++++
 .../pages/ficha-form/ficha-wizard.component.ts     |  23 +++
 .../pages/ficha-form/ficha-wizard.versao.spec.ts   | 163 +++++++++++++++++++++
 .../mestre/pages/config/config-layout.component.ts |   4 +-
 src/app/pages/profile/profile.component.ts         |   5 +-
 .../instalar/convite-instalar.component.spec.ts    |  53 +++++++
 .../instalar/convite-instalar.component.ts         |  31 ++++
 .../instalar/passos-instalar.component.ts          |  34 +++++
 src/app/shared/components/instalar/url-atual.ts    |  13 ++
 .../shared/components/instalar/voltar-da-tela.ts   |  17 +++
 .../instalar/voltar-instalado.component.spec.ts    |  86 +++++++++++
 .../instalar/voltar-instalado.component.ts         |  46 ++++++
 .../page-header/page-header.component.ts           |   4 +-
 .../versao-nova/aviso-versao.component.spec.ts     |  33 +++++
 .../versao-nova/aviso-versao.component.ts          |  29 ++++
 src/app/shared/layout/admin-layout.component.ts    |   4 +-
 src/app/shared/layout/header.component.ts          |   6 +-
 src/app/shared/layout/main-layout.component.ts     |   4 +-
 src/app/shared/layout/sidebar.component.spec.ts    |  21 ++-
 src/app/shared/layout/sidebar.component.ts         |  14 ++
 src/index.html                                     |   7 +-
 38 files changed, 1196 insertions(+), 18 deletions(-)
```
