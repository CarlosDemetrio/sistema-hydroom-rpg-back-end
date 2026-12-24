# Tempo real e regras no aparelho (RG)

Base: leitura do código em `fix/revisao-geral` (24/12). Nada foi executado.

## a) Canal: **SSE** (recomendado)

Só o servidor precisa falar; o navegador já escreve pela API REST.

| Critério | SSE | WebSocket |
|---|---|---|
| Sessão por cookie | `EventSource(url, {withCredentials: true})`; o cookie `SESSIONID` (lax) vai, porque `dominio` e `api.dominio` são o mesmo site | também vai, mas o handshake pede conferência de origem própria |
| CORS | a configuração atual já serve (origem exata + credenciais) | `setAllowedOrigins` separado no handler |
| Reconexão | o navegador reconecta sozinho em queda de rede | tudo escrito à mão (retorno, ping, recuo) |
| Proxy | HTTP comum | exige upgrade (`ws: true` no proxy de dev) |
| Dependência nova | nenhuma (`SseEmitter` do Spring MVC) | `spring-boot-starter-websocket` |

**Um endereço só:** `GET /api/v1/eventos` (autenticado, sem parâmetro): um canal por aparelho, com os eventos de todos os jogos da pessoa. Quem recebe é decidido na hora do envio.

### O que quebra e a mudança necessária

| # | Situação | O que quebra | Mudança |
|---|---|---|---|
| 1 | `spring.jpa.open-in-view` está no padrão (ligado) e o pool de produção tem **3** conexões | um canal aberto que tenha feito consulta JPA na requisição segura a conexão até fechar; 3 aparelhos travam o sistema | o endpoint não toca em JPA: registra só o e-mail da sessão. Destinatários são resolvidos no envio. Sem `@PreAuthorize("@authz...")` nele |
| 2 | Spring Security no retorno assíncrono | ao fechar o canal, erro "response already committed" no log | `.dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()` no `SecurityConfig` |
| 3 | Cloud Run `--timeout 60` | o canal cai a cada 60 s | subir para `--timeout 3600`. O servidor também encerra o canal aos 55 min, e o navegador reabre |
| 4 | `--max-instances 2` | o canal fica numa instância e a gravação pode cair na outra: evento perdido. A sessão é em memória, então com 2 instâncias o login **já** falha hoje | `--max-instances 1` |
| 5 | `--min-instances 0` | sem ninguém conectado a instância desliga e as sessões somem (todos logam de novo). Com canal aberto ela fica ligada e conta como tempo cobrado | manter 0; o front fecha o canal com a tela oculta. 2 GiB dão cerca de 50 h/mês na faixa grátis (estimativa: conferir no painel) |
| 6 | Celular com a tela apagada | o sistema congela a aba; eventos se perdem e o canal pode ficar "aberto" sem estar | `visibilitychange`: oculto há mais de 30 s fecha; ao voltar, abre de novo e **recarrega o que está na tela**. Sem fila de reenvio e sem `id:` no SSE. O mesmo ao voltar a rede (`online`) |
| 7 | Conexão morta sem aviso | tela parada achando que está ligada | servidor manda comentário `: ok` a cada 25 s; o front reabre se ficar 60 s sem nada (evento `pulso` junto do comentário, porque comentário não chega ao JavaScript) |
| 8 | Resposta 401/429/503 na reconexão | `EventSource` **desiste** e não tenta mais | em `error` com `readyState === CLOSED`: conferir `/usuarios/me`; 401 vai para o login; o resto tenta de novo com 2, 5, 15, 30 s |
| 9 | Limite de 100 requisições/min **por IP** (`RateLimitFilter`) | 5 pessoas no mesmo Wi-Fi dividem o limite, e cada evento gera busca | subir `app.rate-limit.general.capacity` para 600 |
| 10 | Proxy | Cloud Run e Caddy repassam `text/event-stream` sem segurar; nginx seguraria | resposta com `X-Accel-Buffering: no` e `Cache-Control: no-cache`; não ligar `server.compression` para esse tipo |

Itens 3 e 4 são do `.github/workflows/deploy-gcp.yml`, que **não foi alterado**: precisam de autorização do dono.

### Achados de sessão que afetam isto (hoje, sem tempo real)

- **S-1:** `server.servlet.session.cookie.max-age=1800` (`application.properties`, herdado em prod): o cookie só é enviado ao criar a sessão, então o navegador o descarta **30 min depois do login**, mesmo em uso. Proposta: tirar o `max-age` e usar `server.servlet.session.timeout=12h` (uma sessão de jogo longa). Lido no código, a confirmar em tela.
- **S-2:** `SecurityConfig` tem `maximumSessions(1)`: entrar no computador derruba o celular. O pedido fala em dois aparelhos na mesma ficha. Proposta: remover o limite. **Decisão do dono.**

## b) Contrato dos eventos

SSE padrão (sem `event:`), um JSON por `data:`:

```json
{"tipo":"ficha","jogoId":1,"fichaId":7,"parte":"estado","v":1798070400123,"origem":"k3f9"}
```

| Campo | Regra |
|---|---|
| `tipo` | `ficha`, `fichas`, `participantes`, `regras`, `jogo`, `pulso` |
| `jogoId` | sempre (menos `pulso`) |
| `fichaId`, `parte` | só em `ficha`. `parte`: `ficha`, `estado`, `vantagens`, `itens`, `prospeccao`, `anotacoes`, `imagens` |
| `v` | em `regras`, a versão gravada no jogo (`versaoRegras`); nos demais, o relógio do servidor em ms, só para descartar repetido |
| `origem` | o `X-Cliente-Id` da requisição que causou a mudança (aleatório por aba), ou ausente. Serve para a própria aba não buscar o que já recebeu na resposta |

Nenhum nome, valor ou texto vai no evento. A tela busca pela API, que já aplica as permissões.

**Só depois do commit:** o service chama `Eventos.xxx(...)`, que publica um evento interno; `@TransactionalEventListener(phase = AFTER_COMMIT)` resolve os destinatários e envia. Transação desfeita não envia nada. Falha de envio nunca derruba a gravação.

**Quem recebe** (só participação `APROVADO`, salvo indicação):

- `Mestres`: Mestres do jogo.
- `Dono`: `ficha.jogadorId`.
- `NPC`: Mestres; jogadores com visibilidade concedida ou `visivelGlobalmente` só recebem `parte` `ficha` e `estado` (hoje veem o Resumo, DP-2).

| Evento | Quem dispara (service → método) | Quem recebe | O que a tela atualiza |
|---|---|---|---|
| `ficha/ficha` | `FichaService`: atualizar, atualizarDescricao, atualizarAtributos, atualizarAptidoes, completar, concederXp | Mestres + Dono (NPC: regra acima) | cabeçalho, Resumo, atributos, aptidões; cartão da ficha na lista |
| `ficha/estado` | `FichaVidaService`: atualizarVida, resetarEstado | idem | barras de vida e essência, membros; painel de sessão |
| `ficha/vantagens` | `FichaVantagemService`: comprar, subir de nível, concederInsolitus, revogar | Mestres + Dono | aba de vantagens, disponíveis, saldo, Resumo |
| `ficha/itens` | `FichaItemService`: adicionar, adicionarCustomizado, equipar, desequipar, durabilidade, remover | Mestres + Dono | equipamentos, carga, Resumo |
| `ficha/prospeccao` | `ProspeccaoService`: usar, reverter, conceder; `FichaVidaService.atualizarProspeccao` | Mestres + Dono | dados de prospecção, pendências do Mestre |
| `ficha/anotacoes` | `FichaAnotacaoService` e `AnotacaoPastaService`: criar, atualizar, deletar | Mestres; Dono só se a anotação é (ou era) visível a ele | aba de anotações |
| `ficha/imagens` | `FichaImagemService`: adicionar, atualizar, deletar | Mestres + Dono | galeria, avatar |
| `fichas` | `FichaService`: criar, duplicar, excluirNpc, atualizarStatus, atualizarVisivelGlobalmente; `FichaVisibilidadeService`: atualizar, revogar | ficha de jogador: Mestres + Dono. NPC oculto: Mestres. Mudança de visibilidade ou NPC visível: todos os aprovados | recarrega a lista do jogo; ficha aberta que passou a responder 403/404 volta para a lista com aviso |
| `participantes` | `JogoParticipanteService`: solicitar, aprovar, rejeitar, banir, desbanir, remover | Mestres + a pessoa afetada (qualquer status) | lista de participantes, pendências, "meus jogos"; banido sai do jogo |
| `regras` | todo método que grava configuração (`service/configuracao/*`, `ReordenacaoService`, `ConfigExportImportService.importar`, regras do BE-6 e BE-8) | todos os aprovados | baixa o pacote de regras, recalcula a tela; depois recarrega a ficha aberta |
| `jogo` | `JogoService`: atualizar, deletar, ativar | todos os aprovados | nome e estado do jogo; excluído volta para "meus jogos" |

Ação em lote (XP para vários, recálculo geral): um evento por ficha; o front junta os de 300 ms antes de buscar. Recálculo causado por configuração manda só `regras`.

### Quem está editando na hora

| Tela | Ao chegar evento |
|---|---|
| Só leitura | atualiza direto, sem spinner nem rolar |
| Controle de toque (vida, essência, dado) | atualiza, exceto o campo com gravação em andamento (vale a resposta dela) |
| Formulário aberto ou alterado | **não sobrescreve**. Faixa no topo: "Isto mudou em outro lugar" com o botão "Atualizar". Salvar mesmo assim vale a última gravação |
| Diálogo de compra ou distribuição | recalcula saldo e disponibilidade, mantém o que foi escolhido; o que deixou de valer fica marcado |
| Registro excluído | fecha o diálogo com aviso |

---

As partes c (regras no aparelho), d (cálculos) e os pacotes vêm na próxima entrega.

## Decisões do Orquestrador (24/12)
1. SSE e contrato dos eventos: aprovados como propostos.
2. deploy-gcp.yml (--timeout 3600, --max-instances 1): **aguarda autorização do dono**. Não editar. O front precisa funcionar mesmo com o canal caindo a cada 60 s (reabre e recarrega sem piscar a tela).
3. S-2: tirar o maximumSessions(1). Celular e computador ao mesmo tempo.
4. S-1: tirar o max-age do cookie e usar sessão de 12 h.
5. Limite geral de 600 requisições por minuto; o de login fica como está.
