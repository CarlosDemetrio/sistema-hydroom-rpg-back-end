# 3a · OPS-6 passe · fix/ops-passe (a0fc203) · para Ops - Muralha

## Veredito: NÃO INTEGRAR a0fc203
A worktree já tem testes não commitados para o item 1 (passe.test.ts, rotas.test.ts). Revisei só o commit; o próximo precisa de nova olhada.

## Bloqueia
1. Ninguém consegue entrar pela tela. `rotas.ts:8` responde 404 a `/api/public/health`, e o login só vai ao Google depois de ler essa rota (front, `servidor.service.ts:50`). Já está no FE-53, item 1.

## Para o commit novo
2. A saúde contando nas 20 do dia, com o front de hoje: `ServidorService.iniciar()` e a tela de login chamam `acordar()` só por abrir. Aparelhos sem passe gastam o limite sem ninguém tocar em entrar. Integrar junto com o item 2 do FE-53 (abrir a tela não liga).
3. `passe.ts`, `ehLogin`: conta e acorda em qualquer `/oauth2/authorization/*` ou `/login/oauth2/*`. Um robô com 20 GETs inventados, de um IP só, fecha a entrada de quem não tem passe pelo dia. Restringir a GET nos dois caminhos exatos do google e, se couber, um teto por IP dentro dos 20.

## Importante, decisão do dono
4. O limite é de vezes que acorda, não de tempo ligado. Com o servidor ligado, `SESSIONID=x` passa sem passe e cada pedido recomeça a contagem de inatividade (`permanencia.ts`, `setInactivityTimeout` sempre). Uma entrada contada mais um pedido a cada ~100 s mantém o servidor ligado sem fim. Teto: o mês ligado (cerca de US$ 13 pelo pacote). Lido no código, não reproduzido. Corrigir exige não repassar pedido sem passe quando não há uso aprovado recente, com uma janela para quem está entrando; ou aceitar e anotar.
5. Mesa de 10 no mesmo Wi-Fi é barrada pelo back (já estava assim; a Muralha apontou e confirmei): 10/min em login e oauth2 (5 entradas por minuto) e 100/min no resto, por IP. O teste "10 celulares" cobre só o Worker. Pacote de BE antes da primeira mesa.

## Ataques que não passaram
- Passe forjado, adulterado, vencido ou de outro segredo: HMAC conferido sobre versão e validade.
- Conta pendente ou banida não ganha passe: o filtro do back dá 403/401 em tudo fora das exceções, e compara o caminho cru, então `%6d`, `;x` ou barra final também não passam. OPTIONS não chega ao servidor.
- Cookie copiado entre contas: o passe não é ligado à conta, só permite acordar; não dá acesso. Aceitável.
- Sem o segredo: não barra nem carimba. O limite por IP e o 404 da rota pública valem assim mesmo (daí o item 1 valer mesmo sem segredo).
- Jogador legítimo sem passe com o servidor desligado cai na tela de entrada com a sessão válida: risco já documentado.

## Testes (cópia de a0fc203, um por vez)
passe 16/16, rotas 10/10, permanencia 11/11. Passam porque nenhum cobre a chamada do front à saúde. Não rodei o Worker de verdade, ensaio nem tipos.
