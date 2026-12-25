# Filigrana · FE-71, espera quando o servidor não responde

Branch `fix/fe-espera` sobre `ee43be3`, sem push:
- `20e0eb5` fix(rede): leitura que falha mostra o erro em 15 s
- `d76c28e` fix(rede): a última tentativa sai nos 15 s mesmo com respostas demoradas (defeito meu, achado na prova)

## Feito
1. Leitura comum: tentativas em 0, 2, 5, 10 e 15 s, depois o erro da tela.
2. Espera longa (2 min) só no GET de `usuarios/me` e `public/health`.
3. Gravação com 503 + Retry-After: desiste em até 15 s; Retry-After maior que o prazo não é esperado.
4. "O servidor está demorando para responder." no aviso (tela cheia e pílula); comentários e nomes de teste também. Identificadores (`acordar`, `acordando`) ficaram.
5. "Sem conexão": uma linha, sem título "Erro", 4 s em vez de 7. Continua a 88 px do topo (CSS que já existia).

## Saídas
- Vermelho: 10 falhas, e depois 1 (tempo de resposta). Verde: 7 specs, 95/95.
- `tsc -p tsconfig.app.json` 0 erros; `ng build` ok.
- `jev-gate`: PRONTO, REVISAO=SONNET (com o vermelho no mesmo log deu RETRY por "teste falhou"). `jev-decide gate`: COMPLETE 0,93, security 0,48.

## Navegador a 390
"Derrubado" = meu repassador respondendo 503 sem Retry-After e cortando as conexões; o backend seguiu de pé, para a sessão não cair.

| Caso | 10 s | 40 s |
|---|---|---|
| Abrir a ficha por dentro do app | entra sozinha em 11 s | erro com "Tentar novamente" em 30 s; tocando depois, abre |
| Ficha já aberta | fica na tela | fica na tela |
| Entrada (abrir pelo endereço) | entra sozinha em 18 s | entra sozinha em 58 s |

Aviso "Sem conexão": 88 a 148 px; "Tentar novamente" do diálogo: 178 a 222 px; não se cobrem.

## O Orquestrador precisa saber
- **Ficha por dentro do app leva 30 s até o erro, não 15:** são duas leituras em fila (`/jogos` e depois a ficha), cada uma com seus 15 s.
- **A pílula pode sobrar até uns 20 s depois de os dados chegarem:** releituras de `usuarios/me` em segundo plano continuam na espera longa (a regra é pelo endereço).
- **502 continua sem repetir nada** (regra antiga). O Worker hoje repassa direto ao servidor, sem 503 + Retry-After; não sei que código o Coolify/túnel devolve durante a publicação. Se for 502 ou 530, nem leitura nem entrada esperam. Vale medir numa publicação.
- "Ficha já aberta voltando sozinha": não toquei no tempo real; na prova só vi que ela fica na tela, não forcei uma mudança para ver a releitura.
- O erro da ficha ainda mostra o aviso "Erro 503: Service Unavailable" (texto cru, já era assim).

Meus processos e o banco `filigrana-pg` foram derrubados.
