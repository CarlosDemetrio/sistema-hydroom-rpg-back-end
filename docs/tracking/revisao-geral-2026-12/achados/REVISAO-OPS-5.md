# 3a · OPS-5 · d129fa0

**AJUSTES pequenos no aceite do 401/403. Não impedem a primeira publicação:** o jogo fica protegido, e hoje não há conta pendente (Google em modo de teste). Corrigir antes de o BE-26 entrar; como são poucas linhas, melhor já.

## 1. Médio: 401/403 ainda estende o prazo
`infra/cloudflare/src/permanencia.ts:44`

A documentação define `setInactivityTimeout` como o tempo que o container dura **depois que o objeto fica inativo**. Então todo pedido, até um 403, recomeça a contagem com o último valor definido. No 401/403/5xx o código sai antes de redefinir, e o valor antigo (3 h) vale de novo inteiro.

Simulei o código do commit com essa regra:

| Situação | Deveria parar | Para |
|---|---|---|
| Jogo, depois 403 a cada 1 min por 170 min | +180 min | **+350 min** |
| Uso comum, depois 403 a cada 1 min por 14 min | cerca de +16 min | **+29 min** |

Um 403 isolado, depois de o objeto sair da memória, não causa isso: o construtor já redefine o valor certo.

**Pedido:** no 401/403/5xx não mexer em `ate`, mas **sempre** chamar `setInactivityTimeout(this.ms())`, que é o que falta, com mínimo de 2 min. O teste "não mexem no prazo" (`permanencia.test.ts:49`) hoje exige que nada seja chamado; tem de passar a exigir o tempo restante.

## 2. Médio: sem login também segura 15 min
`permanencia.ts:44-46`

`/api/public/health` (200) e o início ou a recusa do login (302) contam como uso comum. Uma chamada sem login a cada 10 min mantém o servidor ligado sem fim. Já era assim antes, mas contraria o acréscimo do dono. Com o BE-26, `/usuarios/me` de conta pendente também dará 200.

**Pedido:** só estender para caminho que comece com `/api/v1/` e não seja `/api/v1/usuarios/me`. O resto segue a regra do item 1.

**Efeito a aceitar:** quem ficar mais de 2 min na tela de login ou do Google pode esperar a partida de novo. O login não se perde, pois a sessão está no banco.

## Suas perguntas
| Pergunta | Resposta |
|---|---|
| Fica ligado para sempre? | Pelos itens 1 e 2, enquanto houver pedidos. Também com a tela da Sessão ou o painel do Mestre **visível e esquecido**: os dois releem a cada 30 s. Já acontecia com 15 min. Aba escondida não relê. Aceito. |
| Cai no meio do jogo? | Não encontrei caminho pelo prazo: `ate` só cresce, e pedido comum não encurta. Falha ou manutenção da Cloudflare continua possível. |
| 401/403 consegue 3 h? | Sozinho, não: fica em 2 min depois do último pedido. Logo após um jogo, sim (item 1). |
| Sobrevive ao despejo do objeto? | Sim. O prazo está no storage e o construtor o redefine, como a documentação manda. Ela diz que o container pode seguir ligado com o objeto dormindo. O limite é 6 h; usamos 3 h. |
| Dorme depois das 3 h? | Sim, pela documentação, se ninguém chamar. Falta ver no ar. |
| `/public/health` ao voltar à tela estende? | Sim, 15 min, nunca 3 h, e só ao abrir ou depois de 15 min fora. O item 2 resolve. |

Pedidos 403 a menos de 2 min um do outro ainda mantêm o servidor ligado **enquanto durarem**, mesmo corrigido. Desligar à força não adianta, porque o próximo o acordaria. A FE-50 já prevê que a tela de espera não consulta sozinha. Aceito.

## O que conferi e o que falta
- Os caminhos de jogo batem com as rotas atuais do back. `essencia` e `eventos` não apareceram na busca de rotas; ficam prontos para quando existirem.
- Rodei `permanencia`, `rotas` e `container`: 29 de 29. Tipos ok.
- **Não provado:** o prazo real na Cloudflare. A documentação não diz se uma segunda chamada substitui a primeira, e tudo depende disso. Os itens 4b e 6 do `PUBLICAR.md` cobrem; façam os dois.
- O pacote também pede prova no container de que o SIGTERM espera a gravação e de que o toque na fila chega uma vez só. Não há essa prova neste commit.

Revejo só a diferença quando sair. Volto ao BE-27.
