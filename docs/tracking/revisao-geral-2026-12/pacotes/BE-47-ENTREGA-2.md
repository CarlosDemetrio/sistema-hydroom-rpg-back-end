# Soldador · BE-47 · ENTREGA FINAL

Branch `fix/be-listas-banco`, sobre d6742333, sem push. A parcial (soldador-0045.md) continua valendo para as listas.

| Commit | O que muda |
|---|---|
| `13ca1ed0` | Listas do banco acompanham os enums: conta nova volta a entrar |
| `56b954e1` | `/error` nosso: sem Whitelabel e sem detalhe interno |
| `688ba658` | Três pontos da revisão: banco parado, e-mail fora do log, conta incompleta do Google |

Publique os três, ou só o primeiro. O segundo sozinho não foi testado.

```
 .../config/ListasDoBancoMigration.java             | 165 ++++++++++++++++++
 .../controller/ErroController.java                 |  87 ++++++++++
 .../service/CustomOAuth2UserService.java           |  18 +-
 src/main/resources/application-prod.properties     |   9 +
 src/main/resources/application.properties          |  11 ++
 .../ErroForaDosControllersIntegrationTest.java     | 189 +++++++++++++++++++++
 .../config/ListasDoBancoIntegrationTest.java       |  42 +++++
 .../config/ListasDoBancoMigrationTest.java         | 135 +++++++++++++++
 .../service/CustomOAuth2UserServiceTest.java       |  64 +++++++
 .../br/com/hydroom/rpg/listasdeteste/Exemplo.java  |  64 +++++++
 10 files changed, 782 insertions(+), 2 deletions(-)
```

## Provas no PostgreSQL 16, perfil prod, Google falso
| Caso | Resultado |
|---|---|
| Banco recusa a gravação no login, navegador | volta para `/login?error=true&codigo=0CA61796` |
| O mesmo pedindo JSON | 500 no formato de sempre: "Erro interno do servidor (código 1D9578C4)" |
| Linha recusada (e-mail, nome) no log | 0 vezes; no controle, com o detalhe ligado, 3. O motivo da recusa continua no log |
| Conta sem nome; conta com nome de 1 letra e foto de 600 letras | entram, PENDENTE, com o e-mail no lugar do nome e sem foto |
| Banco parado e cookie de sessão válido | o erro nosso aparece, em JSON e no navegador, em 15 s (espera por conexão) |
| Código mostrado | acha o erro completo no log |

## Testes
65 verdes numa execução, nenhum pulado; os novos falharam antes. Suíte geral não rodada.
Jev: COMPLETE 0,89 nos dois commits de erro (corte 0,90; scope_creep 0,42; security 0,90). Reli o diff e não achei o que mudar, mas vale a revisão de código. Listas: COMPLETE 0,97.

## Diferenças em relação ao pacote
- `server.error.*` não tem mais efeito no Spring Boot 4. Usei `spring.web.error.*`, em prod também.
- `include-exception` só aceita sim ou não: ficou `false`.
- Nome do Google acima de 100 letras é cortado: impedia a entrada do mesmo jeito.
- O JSON mantém o campo `path` (endereço pedido), como o GlobalExceptionHandler.

## Para decidir ou fazer depois
- **Site:** a tela de login lê só `error`; para mostrar o código à pessoa, precisa ler também `codigo`.
- **Privacidade:** quem entra sem nome fica com o e-mail como nome, e ele aparece onde o nome aparece.
- **fix/be-desvantagens:** a linha que apaga a restrição de `tipo_vantagem` ficou desnecessária.
- **Log:** o próprio login ainda grava o e-mail em outras linhas; está na tabela da revisão, fora deste pacote.

Banco, portas e processos meus derrubados. Nenhum servidor fora desta máquina foi tocado.
