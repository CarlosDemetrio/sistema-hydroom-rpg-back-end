# BE-50 · entrega do Soldador

Pronto para revisão: os 10 itens resolvidos em nove commits na `fix/be-miudos-erro`, sem push.
Base real: `3fab5094` (o merge que trouxe o BE-47). 52 arquivos, +734 −210.

**Antes de publicar:** `FRONTEND_URL` passa a ser obrigatória em produção. Sem ela o servidor não sobe.
Não olhei o servidor de fora; confira se a variável está lá.

| Item | Commit | O que muda |
|---|---|---|
| 8 | `0e321345` | Gravar ou curar durante a penalidade não perde o que está acima do total reduzido |
| 2 | `97212e15` | Id da conta no log, no lugar do e-mail |
| 7 | `60df212e` | Conta sem nome usa o que vem antes do @ |
| 4 | `2d908713` | Sair da conta fecha o canal daquele aparelho |
| 5 | `d9856fa3` | 400 e 404 certos, mensagens nossas em português, "nivel +" recusada |
| 10 | `96ce6d1d` | Trava antes da leitura, 5 s com 5 tentativas, falhas na linha final |
| 1 | `3b0c6385` | Sem endereço de exemplo; recusa partir sem `FRONTEND_URL` |
| 3 | `8447043f` | Actuator expõe só `health` |
| 6 | `8f65f2ea` | `app.jwt.*` apagado, e `JWT_SECRET` do `.env.example` |
| 9 | nenhum | Já estava corrigido em `d4926071` |

## Provas

- **Vermelho antes:** 4 quebras nos itens 8 e 2; 18 nos demais. A do item 10 era fraca (faltava o campo novo);
  a prova dele é a do PostgreSQL, abaixo.
- **Verde:** 654 testes, 57 classes, 0 falhas e 0 pulados, numa execução única sobre o último commit.
  Os commits intermediários não foram compilados um a um. A suíte geral não foi rodada.
- **Jar em perfil prod, PostgreSQL 16:**
  - sem `FRONTEND_URL`: não sobe e diz qual variável falta;
  - actuator com conta liberada: `health` 200; `info`, `metrics` e `prometheus` 404;
  - saída num aparelho: o canal dele fechou na hora, o do outro seguiu aberto;
  - e-mail no log dessa sessão: 0 ocorrências;
  - lista velha com a tabela presa: uma tentativa falhou, a seguinte alargou; "1 alterada(s), 0 com falha";
  - importação com nome vazio, longo, item nulo e descrição longa: 400; importação certa: 204;
    editar jogo inexistente: 404; `page=-1`: 400 com texto nosso; upload cortado: 400.
  - O jar é anterior a um ajuste pequeno no log de `UsuarioAdminService`, coberto pelos testes.
- **jev-gate:** `DECISAO=PRONTO REVISAO=OPUS RISCOS=area_sensivel,migracao`.
  A primeira passada deu RETRY, porque o log trazia uma rodada com 2 falhas; refiz a rodada inteira.
  Critérios com nota mais baixa: item 10 (0,61), item 8 (0,68) e item 7 (0,76). Vale olhar esses primeiro.

## Para o revisor conferir

1. **Dano na penalidade continua saindo do número mostrado**, como hoje, e aí o excedente se perde.
   Se saísse do guardado, a pessoa levaria dano e a tela não mudaria.
2. **"nivel +" é recusada em todas as telas de fórmula.** Fórmula assim já gravada não é alterada,
   mas será recusada quando alguém editar e salvar.
3. **Além da lista do pacote, pelo mesmo defeito:** a mensagem "Usuário não encontrado" levava o e-mail ao log
   em 18 arquivos, e havia endereço de exemplo também em `BACKEND_URL`. O gate marcou escopo 0,59.
4. **Conta com uma letra só antes do @** vira "Jogador". Nomes já gravados não mudam.
5. **Sem `CORS_ALLOWED_ORIGINS` ou `BACKEND_URL`** vale o endereço do site.
6. **Tabela presa o tempo todo** atrasa a partida em cerca de 25 s por lista; depois o servidor sobe e a falha
   aparece na linha final.
7. **Testes existentes alterados:** `CasosCalculoTest` (só a chamada, casos iguais) e `CustomOAuth2UserServiceTest`
   (esperava o e-mail inteiro).

## Sugestão, não feita

- O `/logout` padrão do Spring não fecha o canal. O site usa `/api/v1/auth/logout`, que fecha.
  Desligar o padrão resolveria.

## Limpeza

PostgreSQL, servidores de prova e portas derrubados. Worktree limpa. `fix/be-listas-banco` intocada.
