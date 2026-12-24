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

**Só depois do commit:** o service chama `Eventos.xxx(...)`, que resolve os destinatários ainda dentro da transação (mesma conexão: o pool tem 3, abrir outra depois do commit pode travar) e registra o envio para depois do commit, em um fio separado. Transação desfeita não envia nada. Falha de envio nunca derruba a gravação.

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

## c) Regras do jogo guardadas no aparelho

**Endereço novo:** `GET /api/v1/jogos/{jogoId}/pacote-regras?conhecida={versao}` (participante aprovado). Responde `204` se a versão é a mesma; senão `200 {versao, ...}`. Uma chamada no lugar de uma por tela de configuração.

| Entra | Não entra |
|---|---|
| atributos, tipos de aptidão, aptidões, bônus, membros do corpo | catálogo de itens, raridades e tipos (grande; carrega ao abrir "Adicionar item") |
| classes (bônus, bônus de aptidão, pontos, vantagens predefinidas), raças (bônus de atributo, classes permitidas, pontos, predefinidas) | dificuldades de NPC (só Mestre, carrega na tela) |
| níveis, pontos de vantagem, categorias, vantagens (custo, nível máximo, custo base, efeitos, pré-requisitos) | fichas e qualquer dado de personagem |
| gêneros, índoles, presenças, dados de prospecção, habilidades, regras do jogo (BE-6) | vantagens Insólitus no pacote do jogador |

- **Versão:** coluna `versao_regras` em `jogos` (`bigint not null default 0`), somada na mesma transação de toda gravação de configuração. É o `v` do evento `regras`.
- **Onde:** `localStorage`, chave `regras:<usuarioId>:<jogoId>` = `{esquema, versao, papel, dados}`. São dezenas de KB (estimativa, medir), não pede IndexedDB. Gravação que estoure a cota só deixa as regras em memória.
- **Leitura:** a tela usa o guardado na hora e confere em segundo plano. Sem guardado, espera a primeira carga.
- **Invalidação:** (1) evento `regras` com `v` diferente; (2) abrir o jogo, reabrir o canal ou voltar à tela: chamada com `conhecida`; (3) `esquema` diferente (o front mudou o formato): descarta; (4) papel no jogo mudou: descarta; (5) 403/404 no jogo (saiu, banido, excluído): apaga.
- **Saída:** apaga `regras:*`, a fila da sessão (`sessao:*`) e o jogo atual, e fecha o canal. Havendo mudanças na fila, avisa antes: "3 mudanças ainda não foram enviadas".
- **Troca de usuário:** o `usuarioId` fica gravado; `/usuarios/me` com outro id apaga tudo antes de qualquer leitura. Sessão expirada (401) **não** apaga: é a mesma pessoa voltando.

## d) Cálculos da ficha

**Método: o servidor dá a base, o front aplica só a diferença.** O front não refaz efeitos de vantagem, item, raça ou classe: eles já vêm somados. `POST /fichas/{id}/preview` com `{}` (já existe e usa o mesmo `FichaCalculationService`) traz atributos, bônus, vida, membros e essência; aptidões vêm de `GET /fichas/{id}/aptidoes`.

| Cálculo | Front, na hora | Conta no front |
|---|---|---|
| Total do atributo | sim | total do servidor + variação de `base` e `nivel` |
| Ímpeto | sim | `formulaImpeto` com `total`, 2 casas |
| Bônus (BBA, BBM etc.) | sim | resto = total − arred(fórmula atual); novo = resto + arred(fórmula nova) |
| Total da aptidão | sim | total do servidor + variação de `base` |
| Vida total | sim | total + variação do atributo com papel de vida (VIG sem BE-6) |
| Vida do membro | sim | bônus = vida − piso(total × %); nova = bônus + piso(novoTotal × %). Conta com % inteiro: `Math.floor(total * Math.round(pct * 100) / 100)` (100 × 0,29 em ponto flutuante dá 28) |
| Essência total | sim | total + variação de piso((atributo de vida + atributo de essência) / 2) |
| Vida e essência atuais, membro perdido | sim | soma da variação, entre 0 e o total; `perdido` = vida > 0 e dano ≥ vida |
| Saldo de pontos e teto | sim | saldo do servidor − o que mudou; `base + nivel ≤ limitador` |
| Custo de vantagem (tabela e saldo) | sim | fórmula com `custo_base`, `nivel_vantagem`, `nivel`; 2 casas e para cima; modo TOTAL ou POR_NIVEL |
| Ameaça, XP que falta | exibe | ameaça só muda pelo servidor; faltam = XP do próximo nível − XP |
| Pode comprar e motivos (pré-requisito, raça, classe) | **só servidor** | `vantagens/disponiveis`; o front só cruza o custo com o saldo novo |
| Comprar, subir de nível por XP, auto-concessão, pontos concedidos | **só servidor** | |
| Efeitos de vantagem e item (inclusive fórmula customizada e dado), carga e peso, concluir ficha, permissão | **só servidor** | |

- **Fórmulas:** `shared/components/formula-editor/formula-parser.ts` (`compilarFormula`/`executar`), sem `eval` nem `Function`. Erro de fórmula vale 0, como no back; custo com erro aparece como "indisponível".
- **Limite conhecido:** efeito customizado que depende de atributo só se atualiza depois de salvar.
- **Sai** `core/services/business/ficha-calculation.service.ts`: fórmulas fixas no código, contrárias ao "tudo configurável".

### Back e front sem divergir

**Um arquivo:** `src/test/resources/calculos/casos-calculo.json` (back), lido por `CasosCalculoTest` (JUnit, chama `FichaCalculationService` e `FormulaEvaluatorService` reais) e por `calculo-ficha.casos.spec.ts` (Vitest, por caminho relativo ou `CASOS_CALCULO`). Sem cópia no front.
Ressalva: o CI do front não baixa o back; lá o spec é pulado quando o arquivo falta **e** `CI=true`, com aviso. Localmente a falta é erro. Fazer o workflow do front baixar o back depende do dono.

```json
{"casos":[
 {"nome":"membro 29% de 100","tipo":"membro","entrada":{"vidaTotal":100,"porcentagem":0.29,"bonus":0},"esperado":29},
 {"nome":"essencia impar","tipo":"essencia","entrada":{"vig":5,"sab":4,"nivel":3,"renascimentos":0,"vantagens":0,"itens":0,"outros":0},"esperado":7},
 {"nome":"bonus meio para cima","tipo":"bonus","entrada":{"formula":"(FOR+AGI)/2","valores":{"FOR":5,"AGI":4}},"esperado":5},
 {"nome":"divisao por zero vale zero","tipo":"bonus","entrada":{"formula":"FOR/(AGI-AGI)","valores":{"FOR":5,"AGI":4}},"esperado":0},
 {"nome":"custo para cima","tipo":"custo","entrada":{"formula":"nivel_vantagem*1.5","custoBase":0,"nivel":3},"esperado":5}
]}
```

### Na hora, recusa, toque repetido e dois aparelhos

| Situação | Regra |
|---|---|
| Vida e essência | na tela na hora, fila do FE-6A (variações, lê antes de gravar) |
| Distribuir pontos | recalcula na hora; grava como hoje |
| Comprar, subir, usar dado, dar XP | resposta visual no toque (botão carregando, saldo já descontado); o registro só muda com a resposta |
| Recusa (4xx) | volta ao valor do servidor, relê a ficha e mostra a mensagem do back, uma vez |
| Sem rede | só vida e essência entram em fila; o resto fica desabilitado com o motivo |
| Toque repetido | botão travado enquanto a chamada está no ar (por item). Vida soma na fila |
| Dois aparelhos | vida e essência: cada um soma sua variação sobre o valor lido (sobra uma janela curta entre ler e gravar, aceita nesta escala). Pontos e texto: vale a última gravação; o outro recebe o evento e a faixa "Isto mudou em outro lugar". XP somado dos dois lados soma duas vezes: o histórico não existe (fora do escopo) |

## Pacotes

[BE-9](../pacotes/BE-9.md) (canal, sessão, pacote de regras, casos de cálculo), [FE-20](../pacotes/FE-20.md) (canal e regras guardadas), [FE-21](../pacotes/FE-21.md) (cálculos). Ordem: BE-9 parte A → FE-21; BE-9 parte B (depois de BE-3) → FE-20 (depois de FE-1 e FE-3); BE-9 parte C (depois de BE-8) liga os eventos.

## Decisões do Orquestrador (24/12)
1. SSE e contrato dos eventos: aprovados como propostos.
2. deploy-gcp.yml (--timeout 3600, --max-instances 1): **aguarda autorização do dono**. Não editar. O front precisa funcionar mesmo com o canal caindo a cada 60 s (reabre e recarrega sem piscar a tela).
3. S-2: tirar o maximumSessions(1). Celular e computador ao mesmo tempo.
4. S-1: tirar o max-age do cookie e usar sessão de 12 h.
5. Limite geral de 600 requisições por minuto; o de login fica como está.

6. Vida e essência atuais ao distribuir pontos (corrige a tabela da parte d): em RASCUNHO acompanham a variação do total; nas demais, ficam como estão, limitadas ao novo total. Subir o máximo não cura.
