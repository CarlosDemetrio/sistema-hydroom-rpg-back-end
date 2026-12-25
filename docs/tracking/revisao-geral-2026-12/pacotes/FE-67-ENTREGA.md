# Ribalta · FE-67 (texto preservado e vida antiga avisada)

Branch fix/fe-texto-preservado, base d30a844, sem push.
- 2b5585c fix(acesso): quem perde o acesso não perde o texto digitado
- 0bb9dcd fix(sessao): marcar "Atualizando…" até o servidor confirmar vida e essência

**Ressalva antes de publicar:** o jev-gate deu PRONTO (revisão Sonnet, sem riscos), mas o jev-decide gate deu COMPLETE conf=0,80 (mínimo 0,90) com security=0,80. Pela regra, a revisão 3a deveria ser Opus. Não passou por revisor independente nem pelo QA.

## Causas provadas
- **A (banir/remover):** ao banir, o jogo do topo troca para o outro jogo do jogador; a ficha guarda o texto e fecha o editor; o voltar-fecha consome a entrada do histórico, o que gera um evento de navegação, e o main-layout recriava a ficha já sem o texto. Reproduzido com 2 jogos (com 1 só não acontece).
- **C' e sessão vencida:** a guarda de saída perguntava "Descartar anotação?" sem ninguém logado e segurava a ida ao login.
- **R1:** a aba desenhava o último estado guardado (lidoEm) como atual.

## Como ficou
- A: a tela que segura texto não salvo não é recriada.
- C' e 401: sai sem perguntar; a tela de entrada mostra o texto com Copiar (só na memória, some ao sair da tela).
- R1: "Atualizando…" sob Vida e Essência, fora do fluxo; some na resposta ou quando vale o aviso de sem conexão.
- Serviço do voltar e fila sem conexão: não tocados. Aba Sessão: só o sinal e a data de abertura.

## diff --stat (d30a844..HEAD)
 src/app/core/services/texto-preservado.service.ts  | 10 ++++++
 .../ficha-sessao-tab.component.spec.ts             | 28 ++++++++++++++++
 .../ficha-sessao-tab/ficha-sessao-tab.component.ts | 37 +++++++++++++++++++---
 .../ficha-detail/ficha-detail.component.spec.ts    | 21 ++++++++----
 .../pages/ficha-detail/ficha-detail.component.ts   | 31 ++++++++++--------
 src/app/pages/login/login.component.html           |  9 ++++++
 src/app/pages/login/login.component.spec.ts        | 11 +++++++
 src/app/pages/login/login.component.ts             | 15 +++++++--
 .../texto-nao-salvo.component.spec.ts              | 30 ++++++++++++++++++
 .../texto-nao-salvo/texto-nao-salvo.component.ts   | 33 +++++++++++++++++++
 .../shared/layout/main-layout.component.spec.ts    | 24 +++++++++++++-
 src/app/shared/layout/main-layout.component.ts     | 20 ++++++++++--
 12 files changed, 237 insertions(+), 32 deletions(-)

## Checks
- Specs tocados (e o ficha-detail.tempo-real): 6 arquivos, 100 testes, 0 falhas. Testes novos vistos vermelhos antes (os que importam arquivo novo, só por falta do arquivo).
- tsc -p tsconfig.app.json: 0. build: 0.
- tsc -p tsconfig.spec.json: erros em 15 specs que não toquei; nenhum nos meus.
- Navegador 390, claro e escuro: 24/24 (banir, remover, bloquear, vencer; com e sem texto). Saída em ribalta-0035-provas/provas.log.

## Limites e pontos para o dono ou o QA
- "Sessão vencida" = cookie de sessão apagado. O admin só atuou bloqueando; não testei o admin como quem perde o acesso.
- Sessão vencida sem nada digitado e sem pedido em voo: a tela fica como antes.
- Botão Copiar: provado em teste, não cliquei no navegador.
- Ao tocar em "Entrar"/"Tentar de novo" o texto se perde. O aviso "Copie antes" aparece na sessão vencida, não na conta bloqueada.
- F5 sem rede foi simulado (app carregado do servidor local, leitura do estado bloqueada e navigator.onLine falso). Sem service worker no dev server.
- Com o aparelho "conectado" e o servidor sem responder, o "Atualizando…" fica cerca de 20 s (retentativas do acordar.interceptor) até virar "Sem conexão".
- O sinal também aparece ao voltar para a aba Sessão vindo de outra aba da ficha.

## Processo
Jev classify: HIGH conf=0,24; fiz eu mesmo, sem subagente (só o Orquestrador cria agentes).
Meus processos (4311, 8291, 8299) e banco (ribalta-fe67-pg) derrubados.
