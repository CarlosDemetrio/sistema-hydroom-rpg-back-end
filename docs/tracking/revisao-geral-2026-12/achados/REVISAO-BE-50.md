# Baluarte · BE-50 (erros, registro e penalidade) · 3fab5094..8f65f2ea

**APROVADO. Nada no código impede publicar.**

## O que impede publicar se não for conferido
1. **`FRONTEND_URL` no servidor.** Sem ela, ou em branco, o servidor não sobe (provado). Não olhei o Coolify.
2. **Dois testes caem na junção.** Não são do BE-50, mas a sua suíte geral vai acusar. Ver "Junção".

## Itens principais

| Item | Resultado |
|---|---|
| 8 · penalidade | **Certo.** 500 passos sorteados de vida e essência no PostgreSQL 16 (144 sob penalidade): gravar, curar, ferir e pôr ou tirar penalidade deram o valor esperado; 121 "desfazer" devolveram o número exato. Nunca passou do teto |
| 8 · dois pedidos juntos | 20 curas ao mesmo tempo sob penalidade: contaram as 20. Seis curas junto com a retirada da penalidade, 8 vezes: nenhuma perdida |
| 8 · tela antiga com número absoluto | Mandar o número mostrado não perde o excedente. Junto com um dano, 40 vezes: o dano ficou em todas. Mandar menos que o mostrado vale como valor final, e o excedente se perde, como no dano |
| 10 · duas instâncias | 3 listas velhas e uma tabela presa: as duas subiram em 28 s, uma alargou as 3, a outra achou tudo pronto. 0 falhas |
| 10 · tabela presa o tempo todo | Subiu em 43 s, alargou as outras 2 e registrou "2 alterada(s), 1 com falha". Quem lia a tabela esperou no máximo 5,1 s |
| 7 · conta sem nome | Certo: começo do e-mail, ou "Jogador" se for curto. Conta existente não muda de nome |

## Demais pontos

| Ponto | Resultado |
|---|---|
| Canal do aparelho certo | Certo no PostgreSQL: fecham as duas abas do aparelho que saiu; o outro aparelho e outra pessoa seguem. Reabrir com a sessão velha dá 401 |
| 400 e 404 | Certos. Falha de transação que não seja de validação continua 500. Duas ressalvas abaixo (3 e 4) |
| E-mail no log | Nenhum nos níveis de produção, com entrada, canal e saída. Sobra uma mensagem no código (2, abaixo) |
| "nivel +" já gravada | Não quebra: recalcular a ficha e duplicar o jogo funcionam. Comprar vantagem com ela dá 400 em português; o cálculo do custo já falhava antes |
| Fórmulas padrão | As 172 conferidas passam no validador novo |
| `FRONTEND_URL` ausente | Recusa só em produção; sem o perfil prod, sobe |
| Actuator | `health` e `health/liveness` 200. Os outros dão 401 sem login; não testei com conta logada |

## Junção
- **`fix/revisao-geral` e `fix/be-juncao-4`** (já tem os títulos): sem conflito.
- **`fix/be-titulos` sozinha:** conflito em `FichaController` e `FichaResponse`, já resolvido na `be-juncao-4`. Junte por ela, não pela `be-titulos`.
- **`fix/be-dinheiro`, por cima da `be-juncao-4` com o BE-50:** três arquivos.
  - `ConfigImportRequest`: ficar com as linhas do BE-50 e acrescentar `List<ConfigExportResponse.@NotNull @Valid MoedaExport> moedas` depois de `regras`.
  - `ConfigExportResponse` (classe e raça): ficar com as linhas do BE-50 e acrescentar `List<@NotNull @Valid DinheiroExport> dinheiroInicial` no fim. Sem as anotações, item nulo nessas listas deixa de ser barrado na entrada.
  - `FichaService.duplicar`: manter as duas linhas, `fichaTituloService.copiar(...)` e `carteiraLancamentos.copiar(...)`. Este conflito é entre títulos e dinheiro.

Fiz essa junção numa cópia: compila; 160 testes, 6 falhas, com duas causas:
- **`ForaDoJogoIntegrationTest` (5):** falta criar o registro de `titulos` para a rota nova `DELETE /fichas/{id}/titulos/{id}`. Já falta na `be-juncao-4`.
- **`DinheiroContratoIntegrationTest.acessoEFichaEncerrada` (1):** espera 403 para NPC escondido, que agora dá 404 (`NpcEscondido`). Ajustar o teste.

## Pode vir depois
1. **Cura que não aparece não se desfaz.** No teste, com o total reduzido já cheio na tela, o guardado foi de 8 a 10 e a resposta disse `vida: 0`. O site trata como "sem efeito" e tira do desfazer (`fila-sessao.service.ts:491`). Um toque errado em curar fica guardado.
2. **`FichaAparenciaService:223`** ainda põe o e-mail na mensagem de erro. Não consegui provocar: a conta apagada já recebe 403 antes. O `LogSemEmailTest` não pega, porque ali é `getName()`.
3. **Upload que falha por culpa nossa**, como disco temporário cheio, também vira 400 (`MultipartException`), só com aviso no log. Só li.
4. **Dado inválido gerado por erro nosso** sai como 400. O log diz a classe e o campo, sem a pilha.
5. **Arquivo antigo com "nivel +" em efeito de item sem alvo:** a importação inteira é recusada com 400. A mensagem mostra a fórmula, não o item.
6. **`PUT /vida` não usa a trava da ficha.** Já era assim, e o site atual não chama essa rota.

## Como provei
- **Ramo do autor:** 231 testes numa execução, 0 falhas e 0 pulados: os do autor e os meus. Vida, concorrência, canal e listas rodaram no PostgreSQL 16; o resto, em H2. Nas duas rodadas anteriores houve falhas (2 e 1), todas de erro nas minhas sondas.
- **Partida:** jar do ramo em perfil prod, PostgreSQL 16.
- **Não provei:** importação com fórmula quebrada em atributo, bônus ou vantagem (a sonda parou antes, em sigla repetida; pelo código, não há validação ali), imagem nativa e login real do Google.
- Suíte geral não rodada (é sua). Código do autor intocado; banco, servidores e portas derrubados.
- Sondas em `/private/tmp/claude-501/s/954117130938/scratchpad/`: `partida.py` e `copia/src/test/**/Baluarte*Test.java`. A junção está em `junta/`, no mesmo lugar.

## Decisões do Orquestrador (25/12, 01:48)
FRONTEND_URL confirmada em produção por fora: login recusado volta para o site certo, não para o de exemplo. Itens 1 a 5 de "Pode vir depois": BE-53.
