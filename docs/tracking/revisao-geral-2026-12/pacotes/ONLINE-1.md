# PACOTES ONLINE-1 · Mesa online, etapa 1

28/12/2026. Análise do Sapucaia. Nada foi executado: só leitura de `wt-be-juncao` (ce196577) e `wt-fe-juncao` (b88a2ddf).
Fonte das decisões: `planos/MODO-ONLINE.md` (o topo manda), `PADROES-UI.md` e a tarefa do Orquestrador.

## 0. Leia antes de qualquer pacote

> **Correção do Orquestrador (manda sobre o resto):** nunca rode a suíte inteira (`./mvnw test`, `npm test`) nem chame `./mvnw test`/`vitest` direto. Só as classes e os specs do que mexeu, pela fila `scripts/qa/testar.sh`. Nas telas não rode `npm run build` na máquina: basta `npm run -s tipos` e o eslint dos arquivos mexidos.

### Pacotes, ordem e paralelo
| Pacote | O que entrega | Depende de |
|---|---|---|
| **BE-141A** | Parte "Mesa online", abrir, encerrar, quem está, aviso | Nada |
| **BE-141B** | Jogadas, segredo, mostrar, anular, registro | BE-141A |
| **BE-141C** | Imagem do personagem dos colegas | BE-141A e **BE-150 integrado** (mesma função) |
| **BE-142A** | Chamar jogadores e "Quero rolar" | BE-141B |
| **BE-142B** | Dano com desfazer, ligado à jogada | BE-141B |
| **FE-217A** | Base das telas: parte, modelos, API, canal, lista de jogadas | Contratos deste arquivo |
| **FE-217B** | Janela de rolar, usada pelos dois papéis | FE-217A |
| **FE-217C** | Jogador: linha na ficha, tela da mesa, chamada | FE-217B |
| **FE-218A** | Mestre: abrir, coluna de jogadas, rolar, mostrar, anular | FE-217B |
| **FE-218B** | Mestre: chamar, quem quer rolar, dano | FE-218A |

```
Servidor: 141A → 141B → 142A → 142B      (141C depois do BE-150, a qualquer hora após 141A)
Telas:    217A → 217B → 217D → 217C
                             ↘ 218A → 218B
```
- Servidor e telas andam **em paralelo**: os contratos da parte 1 são fixos.
- **217C e 218A** podem ir juntos: um mexe na ficha, o outro no Painel.
- 142A e 142B mexem nos mesmos arquivos (`MesaLeitura`, `MesaOnlineController`): **um depois do outro**.
- O teste na tela precisa de BE-142B e FE-218B integrados.
- **Não publicar com só uma parte.** A parte nasce desligada, mas o interruptor aparece em Regras do jogo. Publique BE e FE juntos, no fim.

### Dono, 28/12: TODOS veem o dado cair (manda sobre o resto)
> "não, quero que TODOS vejam o dado cair"

Onde este arquivo disser que só quem rolou vê a animação, vale isto. Entra um pacote novo, **FE-217D**, depois do 217B e **antes** de 217C e 218A, que usam a peça dele.

**FE-218A, texto das opções do Mestre:** ao rolar por um NPC "à vista", os dados mostram também o bônus dele. Diga isso na opção: "À vista: todos veem os dados e o bônus". A de fábrica continua "Só eu". Ao reler mesa antiga, mande sempre `mesa=<codigo>`.

**FE-218B, danos sem jogada:** a leitura do Mestre traz `danosSemJogada` (até 10, mesmo formato de `danos`): mostre-os com "Desfazer", para valer também depois de recarregar.

**PACOTE FE-217D · O dado cai para todos.** Peça `shared/components/mesa/dado-da-mesa.component.ts`, sobre `app-mesa-de-dados`, e uma fila no `MesaStore`.
- Toda jogada **nova e à vista** anima no aparelho de cada pessoa que está na mesa, esteja ela na tela da mesa, na ficha ou no Painel. Aparece por cima, com quem rolou e o teste, sem impedir o toque no resto da tela. Tocar nela pula.
- Os dados param nas faces que o servidor mandou. **O total só aparece quando param**, na peça e na lista: até lá a linha diz "Bia está rolando…". Vale também para o leitor de tela.
- Cada `id` anima **uma vez** por aparelho, inclusive no de quem rolou (resposta do pedido e aviso trazem a mesma jogada).
- Várias juntas: uma de cada vez, na ordem de chegada. Com mais de 3 esperando, as mais antigas vão direto para a lista.
- **Não anima:** o que já existia ao entrar, voltar da queda ou voltar para a tela (a primeira leitura depois disso); dado físico; só o total (denunciaria os dados); anulada; tela escondida; `prefers-reduced-motion`; mais peças do que a mesa desenha. Nesses casos a linha sai pronta.
- "Mostrar a todos" anima nos aparelhos dos jogadores na hora em que é mostrada. Jogada escondida anima só no aparelho do Mestre.
- Prazo de 4 s: se o 3D não carregar, mostra o resultado. O 3D continua em `@defer` e só é baixado com a mesa aberta; ao entrar nela, já baixe, para a primeira jogada não atrasar.
- Testes primeiro: duas pessoas recebem a mesma jogada e as duas animam com as mesmas faces; o total não está na tela antes de parar; não repete; fila de 5; nenhuma animação ao entrar nem ao reconectar; só o total não anima.

### Vale para todos os pacotes
- **Nomes de rota, campo e texto são estes.** Se algo não bater com o código, PARE e relate.
- Presencial é o normal. Com a mesa desligada ou fechada, telas e pedidos ao servidor são os de hoje.
- Nada entra na ficha sem o toque do Mestre.
- Não use bonequinho, voz, mapa, pontuação nem cálculo de quem acertou.
- Não crie migração: `ddl-auto=update`. **Coluna nova em tabela que já existe é anulável.** Tabela nova pode ter coluna obrigatória.
- Commits em português, no formato do projeto, sem autoria de IA. Sem push.
- Base do servidor: branch de junção atual. Branch por pacote: `feat/be-141a-mesa`, `feat/be-141b-jogadas` e assim por diante. Telas: `feat/fe-217a-mesa` etc. A worktree é criada pelo Orquestrador.

**Conferir em todo pacote do servidor** (um arquivo de teste por comando):
```bash
./mvnw test -Dtest=<TesteDoPacote>
./mvnw test -Dtest=MestreForaDoJogoIntegrationTest
./mvnw test -Dtest=ForaDoJogoIntegrationTest
./mvnw test -Dtest=FichaDeJogoExcluidoIntegrationTest
./mvnw test -Dtest=ConfiguracaoSoDoJogoIntegrationTest
./mvnw test -Dtest=VersaoDasRegrasTest
./mvnw test -Dtest=AutorizacaoIaIntegrationTest
./mvnw test          # no fim, a suíte inteira
```
**Conferir em todo pacote das telas:**
```bash
npx vitest run <arquivo.spec.ts>    # um por vez
npm run tipos && npm run lint && npm run build
npm test                            # no fim
```
**Pronto quando:** testes verdes e `jev gate` COMPLETE ≥ 0,90.
**Entrega:** hash, `git diff --stat`, saída dos comandos e veredito do gate.

### Conferências gerais que toda rota nova encontra
| Teste | O que faz com a mesa | O que fazer |
|---|---|---|
| `MestreForaDoJogoIntegrationTest` | Percorre **toda** rota com `{jogoId}`. Mestre banido, pendente ou removido tem de levar 403 e nada pode ser gravado | Toda rota com corpo entra em `corpos(...)`, com um corpo **válido**: a validação roda antes da permissão, e corpo ruim dá 400. Use `{id}` como nome de toda variável do caminho, que o teste já troca |
| `ForaDoJogoIntegrationTest` | Só rotas com `/fichas/{` ou `{fichaId}` | Nada: a mesa manda `fichaId` no corpo. Quem saiu do jogo é coberto pelo teste das duas contas |
| `FichaDeJogoExcluidoIntegrationTest` | Só `/api/v1/fichas/{...` | Nada. Rode para conferir |
| `ConfiguracaoSoDoJogoIntegrationTest` | Só `controller.configuracao` | O controller da mesa fica em `controller/`, nunca em `controller/configuracao/` |
| `VersaoDasRegrasTest` | Serviço que grava **e** injeta repositório de configuração precisa ser classificado | Os serviços da mesa **não injetam** `RegrasJogoRepository`, `AptidaoConfig…`, `BonusConfig…` nem `DadoProspeccaoConfig…`. Use `PartesDoJogoService`, `FichaAptidaoRepository`, `FichaBonusRepository` e `RenascimentoRegra` |
| `AutorizacaoIaIntegrationTest` | Conexão de IA | Toda rota que grava chama `autorizacao.exigirPessoa()` na primeira linha do serviço |

---

## 1. Contratos

Base: `/api/v1/jogos/{jogoId}/mesa`. **P** = participante aprovado (`@authz.isParticipanteNoJogo(#jogoId)`). **M** = Mestre (`@authz.isMestreNoJogo(#jogoId)`).

| Rota | Quem | Corpo | Resposta | Pacote |
|---|---|---|---|---|
| `GET /` | P | | `EstadoDaMesa` | 141A |
| `POST /abrir` | M | | `EstadoDaMesa` | 141A |
| `POST /encerrar` | M | | `EstadoDaMesa` | 141A |
| `PUT /rolagem-livre` | M | `{livre}` | `EstadoDaMesa` | 141A |
| `POST /entrar` | P | `{fichaId?}` | `EstadoDaMesa` | 141A |
| `POST /sair` | P | | 204 | 141A |
| `GET /anteriores` | P | | `[{codigo, abertaEm, encerradaEm}]`, até 20 | 141B |
| `GET /jogadas?antesDe=&mesa=` | P | | `{jogadas, temMais}` | 141B |
| `POST /jogadas` | P | `JogarRequest` | `Jogada` | 141B |
| `POST /jogadas/{id}/mostrar` | M | `{visibilidade}` | `Jogada` | 141B |
| `POST /jogadas/{id}/anular` | M | `{motivo}` | `Jogada` | 141B |
| `POST /pedidos` | M | `ChamarRequest` | `EstadoDaMesa` | 142A |
| `POST /pedidos/{id}/cancelar` | M | | `EstadoDaMesa` | 142A |
| `POST /pedidos/{id}/agora-nao` | P | `{fichaId}` | 204 | 142A |
| `PUT /quero-rolar` | P | `{quer}` | 204 | 142A |
| `POST /danos` | M | `DanoRequest` | `Dano` | 142B |
| `POST /danos/{id}/desfazer` | M | `{acaoId}` | `Dano` | 142B |

### Formatos
Campo nulo não vai no JSON (`@JsonInclude(NON_NULL)`). Datas são as do servidor, como no resto do sistema.

```jsonc
// EstadoDaMesa com a mesa fechada, para todos
{ "aberta": false }

// EstadoDaMesa do JOGADOR
{ "aberta": true, "codigo": "uuid", "rolagemLivre": false, "entrei": true, "queroRolar": false,
  "pessoas": [ { "nome": "Bia", "imagem": "/api/v1/fichas/…", "foto": "…", "mestre": false, "eu": true, "fora": false } ],
  "chamadas": [ { "id": "uuid", "fichaId": 7, "titulo": "Furtividade", "tipo": "APTIDAO", "configId": 3, "ajuste": -2, "livre": null } ],
  "jogadas": [ /* Jogada, até 30, mais nova primeiro */ ], "temMais": false }

// EstadoDaMesa do MESTRE: os mesmos campos, com estas diferenças
{ "pessoas": [ { "…": "…", "fichaId": 7, "conta": "nome da conta", "querRolar": true } ],
  "pedidos": [ { "id": "uuid", "titulo": "Furtividade", "ajuste": -2, "dificuldade": 15, "em": "…",
                 "respostas": [ { "fichaId": 7, "nome": "Bia", "situacao": "ESPERANDO|ROLOU|AGORA_NAO", "jogadaId": "uuid" } ] } ] }

// Jogada que o JOGADOR recebe, à vista
{ "id": "uuid", "quem": "Bia", "titulo": "Furtividade", "tipo": "APTIDAO",
  "dados": [ { "faces": 20, "valor": 17 }, { "faces": 6, "valor": 4, "nome": "Dado da ascensão" } ],
  "bonus": 6, "ajuste": -2, "total": 25, "em": "…", "fisico": false, "sorte": false, "minha": true,
  "anulada": false, "motivo": null }

// Jogada que o JOGADOR recebe, só o total. É OUTRO record, sem os campos secretos
{ "id": "uuid", "quem": "Mestre", "total": 27, "em": "…", "soTotal": true, "anulada": false }

// Jogada que o MESTRE recebe: a completa e mais
{ "visibilidade": "ESCONDIDA|SO_TOTAL|ABERTA", "fichaId": 7, "npc": true, "pedidoId": "uuid",
  "danos": [ /* Dano, 142B */ ] }

// JogarRequest
{ "chave": "8 a 40 letras, números ou hífen", "fichaId": 7, "tipo": "APTIDAO|BONUS|LIVRE", "configId": 3,
  "livre": { "grupos": [ { "faces": 6, "quantos": 2 } ], "soma": 3 }, "titulo": "até 40, só em LIVRE",
  "ajuste": -2, "fisicos": [ 17, 4 ], "visibilidade": "ESCONDIDA", "pedidoId": "uuid (142A)" }

// ChamarRequest
{ "chave": "…", "fichaIds": [7, 9], "tipo": "APTIDAO", "configId": 3, "livre": null, "titulo": null,
  "ajuste": 0, "dificuldade": 15 }

// DanoRequest e Dano
{ "acaoId": "8 a 40", "fichaId": 7, "valor": 12, "membroId": null, "jogadaId": "uuid ou nulo" }
{ "acaoId": "…", "fichaId": 7, "nome": "Bia", "valor": 12, "desfeito": false, "podeDesfazer": true, "motivo": null }
```

### Erros
Corpo de erro do projeto (`message`). `BusinessException` = 422, `ConflictException` = 409, `ResourceNotFoundException` = 404, validação = 400.

| Quando | Status | Texto |
|---|---|---|
| Parte desligada (menos em `GET /`, que devolve `aberta: false`) | 422 | A mesa online está desligada neste jogo. |
| Mesa fechada ou passada de 12 horas | 409 | A mesa online está encerrada. |
| Ficha de outra pessoa, de outro jogo, inexistente ou NPC, pedida por jogador | 404 | Personagem não encontrado. |
| Ficha que não está ativa | 422 | Este personagem não está em jogo. |
| Jogador rola sem chamada e a rolagem livre está desligada | 422 | Espere o Mestre chamar. |
| Jogador manda `visibilidade` diferente de `ABERTA` | 422 | Só o Mestre rola escondido. |
| Sorteio com `ROLAR_DADOS` desligado | 422 | Neste jogo, digite o número do dado físico. |
| `fisicos` com quantidade errada | 422 | Digite o número de cada dado. |
| `fisicos` fora das faces | 422 | O d20 vai de 1 a 20. (com as faces do dado) |
| Aptidão ou bônus que a ficha não tem | 422 | Este personagem não tem esse teste. |
| Dados livres vazios, mais de 30 dados, faces fora de 2 a 1000 ou soma fora de −999 a 999 | 422 | Escolha de 1 a 30 dados, de 2 a 1000 lados. |
| Jogada inexistente, de outro jogo **ou que o jogador não pode ver** | 404 | Jogada não encontrada. |
| Pedido cancelado | 409 | O Mestre cancelou este pedido. |
| Pedido já respondido | 409 | Esta chamada já foi respondida. |
| Pedido inexistente ou que não é para aquela ficha | 404 | Chamada não encontrada. |

### Avisos pelo canal
Tipo novo `mesa`, sem ficha, sem parte e sem frase. A tela relê `GET /`.

| Acontece | Quem recebe |
|---|---|
| Abrir, encerrar, entrar, sair, rolagem livre, jogada à vista ou só o total, mostrar, anular jogada visível | Todos os aprovados |
| **Jogada escondida, anular jogada escondida**, "Quero rolar", "Agora não", dano | **Só os Mestres** |
| Chamar e cancelar chamada | Mestres e donos das fichas chamadas |

### Segredo: as regras que o código tem de cumprir
1. A busca do jogador filtra **no banco**: `visivelEm IS NOT NULL`. Nunca carregue tudo para filtrar em memória.
2. Jogador e Mestre têm records separados. O do jogador não tem `visibilidade`, `npc`, `pedidoId`, `dificuldade` nem `danos`.
3. O id da jogada é um UUID feito no servidor. Nenhum número em sequência e nenhum total de jogadas sai para o jogador.
4. `temMais` conta só o que aquele leitor pode ver.
5. Jogada mostrada depois sai com a hora em que foi **mostrada**.
6. A chave é única por **autor**: a chave de outra pessoa não dá erro, então não denuncia nada.
7. O prazo de 12 horas conta da última jogada **visível** ou da abertura. Se contasse a escondida, a mesa ainda aberta denunciaria que ela existiu.
8. NPC só aparece com nome se **aquele leitor** pode vê-lo (`isVisivelGlobalmente` ou linha em `FichaVisibilidade`). Senão, "Mestre". A conta é feita na leitura, não gravada.

---

## 2. PACOTE BE-141A · Abrir, encerrar e quem está na mesa

**Objetivo:** com a parte ligada, o Mestre abre e encerra a mesa, as pessoas entram, e todos são avisados.

**Não mudar:** encerrar sessão das prospecções, os avisos que já existem, o conteúdo do pacote de regras, partes já ligadas ou desligadas.

### Mudanças
**1. A parte nova, igual a BADALARES (nasce desligada, coluna própria).**
- `model/enums/ParteDoJogo.java`: no fim da lista, `MESA_ONLINE("A mesa online está desligada neste jogo.")`.
- `model/RegrasJogo.java`: `@Column(name = "mesa_online_ligada") private Boolean mesaOnlineLigada;` (anulável).
- `service/PartesDoJogoService.retrato`: mais um caso no filtro, antes do `getPartesDesligadas()`:
  ```java
  : parte == ParteDoJogo.MESA_ONLINE
  ? !Boolean.TRUE.equals(regras.getMesaOnlineLigada())
  ```
- `service/PartesDoJogo.TUDO`: some `ParteDoJogo.MESA_ONLINE` ao `Set.of(...)`.
- `service/RegrasJogoService`: `SO_DE_TELA` (linha 59) ganha `MESA_ONLINE`. Em `atualizar`, repita o bloco dos Badalares:
  ```java
  desligadas.remove(ParteDoJogo.MESA_ONLINE.name());
  if (ligar.contains(ParteDoJogo.MESA_ONLINE) || desligar.contains(ParteDoJogo.MESA_ONLINE)) {
      regras.setMesaOnlineLigada(ligar.contains(ParteDoJogo.MESA_ONLINE));
  }
  ```
  Nos `switch` de `condicaoDeUso` e `consequencia`, some `MESA_ONLINE` à linha que lança "A parte não conta fichas".
- `service/ConfigExportImportService`: a escolha **não viaja no arquivo**. Na exportação (linha 470) tire `MESA_ONLINE` da lista de desligadas. Na importação (linha 989), `partes.remove(ParteDoJogo.MESA_ONLINE)`. Não crie campo no arquivo.
- `service/JogoDuplicacaoService.copiarRegras`: `.mesaOnlineLigada(origem.getMesaOnlineLigada())`. Mesa aberta e jogadas não são copiadas.

**2. Dica de mesa aberta, para a tela não fazer pedido a mais.** A ficha e o Painel já leem `GET /jogos/{id}/regras` ao abrir.
- `dto/response/RegrasJogoResponse.java`: último campo, `@JsonInclude(NON_NULL) Boolean mesaAberta`, e o método `comMesa(Boolean aberta)`, que devolve a cópia.
- `service/RegrasJogoService` (linha 100, único lugar que constrói): passe `null`. **O pacote de regras é guardado em memória e não pode levar a dica.**
- `controller/RegrasJogoController.buscar`: `.comMesa(mesaOnlineService.dicaDeAberta(id))`. Ela devolve nulo com a parte desligada; ligada, `true` ou `false`.

**3. Entidades novas** (`model/`), com `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor`, sem `BaseEntity`, porque nada se apaga. Modelo: `FichaAcaoSessao`.
| Classe e tabela | Campos |
|---|---|
| `MesaOnline` · `mesas_online`, índice em `jogo_id` | `id` (IDENTITY, **nunca sai na resposta**), `codigo` (36, único), `jogoId`, `abertaEm`, `ultimaVisivelEm`, `encerradaEm` (anulável), `rolagemLivre` |
| `MesaPresenca` · `mesa_presencas`, única em (`mesa_id`, `usuario_id`) | `id`, `mesaId`, `usuarioId`, `fichaId` (anulável), `entrouEm`, `saiuEm` (anulável), `querRolarEm` (anulável) |

Repositórios: `MesaOnlineRepository` com `findFirstByJogoIdAndEncerradaEmIsNullOrderByIdDesc(Long)`, `findFirstByJogoIdOrderByIdDesc(Long)` e `findByIdParaAlterar(Long)` com `@Lock(PESSIMISTIC_WRITE)`, copiado de `FichaRepository.findByIdParaAlterar`. `MesaPresencaRepository` com `findByMesaIdAndUsuarioId` e `findByMesaIdAndSaiuEmIsNull`.

**4. `service/mesa/MesaOnlineService`** (`@Transactional(readOnly = true)` na classe):
- `Optional<MesaOnline> aberta(jogoId)`: parte ligada, `encerradaEm` nulo e `ultimaVisivelEm` há menos de 12 horas. Não grava nada.
- `MesaOnline exigirAberta(jogoId)`: `partes.exigir(jogoId, MESA_ONLINE)`; sem mesa, `ConflictException`. Quem vai gravar jogada usa `exigirAbertaComTrava`, que relê com `findByIdParaAlterar` e **confere de novo** se está aberta.
- `abrir`: `exigirPessoa`, exige a parte, trava o jogo (`jogoRepository.findByIdParaAlterar`, como em `SessaoDoJogoService.travar`). Já aberta: devolve a mesma, sem aviso. Vencida: grava `encerradaEm = agora` nela e abre outra. `rolagemLivre` repete a da última mesa; na primeira, `false`. O Mestre entra sozinho.
- `encerrar`: trava, grava `encerradaEm`, avisa. Já encerrada: devolve `{aberta:false}`, sem erro.
- `rolagemLivre(jogoId, livre)`: só avisa se mudou.
- `entrar(jogoId, fichaId)`: jogador sem `fichaId` recebe 422 "Este personagem não está em jogo.". Ficha pelas regras da tabela de erros; é da pessoa quando `!isNpc() && usuarioId.equals(jogadorId)`. Já presente: troca a ficha. Só avisa se algo mudou.
- `sair`: grava `saiuEm`. Quem não entrou recebe 204 do mesmo jeito.

**5. `service/mesa/MesaLeitura`** (`@Service`, só leitura): monta `EstadoDaMesa`. Dois records em `dto/response/mesa/`, `MesaDoJogadorResponse` e `MesaDoMestreResponse`, que implementam `sealed interface EstadoDaMesaResponse`. Papel: `autorizacao.isMestreNoJogo(jogoId)`.
- `pessoas`: presenças sem `saiuEm`, só de quem **continua aprovado** no jogo. Mestre primeiro, depois ordem de entrada.
- `nome`: nome do personagem; Mestre sai como "Mestre". `foto`: `usuario.urlDaFotoPequena()`. `imagem`: fica nulo até o BE-141C.
- `fora`: `canal.foraHa(email, Duration.ofMinutes(2))`.
- `jogadas` vazia e `temMais` falso até o BE-141B. `chamadas` e `pedidos` vazios até o BE-142A.

**6. `service/eventos/CanalEventos`**: guarde quando o último canal da pessoa caiu.
```java
private final Map<String, Instant> caiuEm = new ConcurrentHashMap<>();

/** Sem canal há pelo menos {@code tempo}. A tela escondida fecha o canal em 30 s: por isso há folga. */
public boolean foraHa(String email, Duration tempo) {
    if (abertos.containsKey(email)) return false;
    Instant caiu = caiuEm.get(email);
    return caiu == null || caiu.isBefore(Instant.now().minus(tempo));
}
```
`abrir` faz `caiuEm.remove(email)`. `remover` faz `caiuEm.put(email, Instant.now())` quando a lista fica vazia.

**7. `service/eventos/Eventos`**, no modelo de `mural`:
```java
/** Algo que todos da mesa online podem ver. Sem frase: a tela relê pela API. */
public void mesa(Long jogoId) {
    List<Pessoa> aprovados = aprovados(jogoId);
    publicar(todos(aprovados), evento("mesa", jogoId, null, null, agora(), aprovados, null));
}

/** Jogada escondida e o que só o Mestre sabe. Nunca troque por {@link #mesa}: denunciaria a jogada. */
public void mesaSoDoMestre(Long jogoId) {
    List<Pessoa> aprovados = aprovados(jogoId);
    publicar(mestres(aprovados), evento("mesa", jogoId, null, null, agora(), aprovados, null));
}
```

**8. `controller/MesaOnlineController`**: rotas "141A", finas, `@SecurityRequirement(name = "bearer-jwt")`. Por causa da versão nativa, os records por trás da interface não são descobertos sozinhos. Ponha na classe `@RegisterReflectionForBinding({MesaDoJogadorResponse.class, MesaDoMestreResponse.class, …})`, com os records de dentro também. O modelo é o `CanalEventos`.

### Teste a escrever primeiro
`service/eventos/MesaOnlineTest extends LigacaoTestBase` (três contas, com gravação de verdade):
1. Jogo novo: `GET /regras` traz `partes.MESA_ONLINE = false` e **não traz** `mesaAberta`. `POST /abrir` dá 422.
2. Ligada: `abrir` avisa `mesa [dono, mestre, outro]`; abrir de novo não avisa e devolve o mesmo `codigo`.
3. `dono` entra com a ficha dele; com a ficha do `outro`, 404. `outro` vê só nome e foto do `dono`: o corpo não tem `fichaId`, `conta` nem e-mail.
4. Encerrar: `GET /` de todos volta `{"aberta":false}`; entrar dá 409.
5. Mesa com `ultimaVisivelEm` de 13 horas atrás (mude por `jdbc`): conta como fechada e `abrir` cria outra.
6. Encerrar a mesa não cria linha em `SessaoEncerrada`.

Também: `CanalEventosTest` (ou o teste atual do canal) para `foraHa`. Corpos novos no `MestreForaDoJogoIntegrationTest`:
```java
corpos.put("PUT /api/v1/jogos/{jogoId}/mesa/rolagem-livre", "{\"livre\":true}");
corpos.put("POST /api/v1/jogos/{jogoId}/mesa/entrar", "{}");
```
**Testes que já existem e mudam só por causa da parte nova:** `PartesDoJogoIntegrationTest` linha 112 (vira `parte != BADALARES && parte != MESA_ONLINE`), `JogoDuplicacaoServiceIntegrationTest` linha 150 e `ConfigExportImportServiceIntegrationTest` linhas 223 e 248 (some `MESA_ONLINE` à lista esperada). Nenhuma outra expectativa muda; se outra quebrar, PARE.

---

## 3. PACOTE BE-141B · Jogadas

**Objetivo:** quem pode rola, o servidor sorteia e grava, e cada pessoa recebe só o que pode ver.

**Não mudar:** a aba Dados e o "Rolar" da gaveta do bônus (continuam no aparelho), a ficha, a luta entre NPCs.

### Mudanças
**1. `model/MesaJogada`** · `mesa_jogadas`. Única em (`jogo_id`, `autor_id`, `chave`). Índice em (`mesa_id`, `visivel_em`).
| Campo | Regra |
|---|---|
| `id` String 36 | `UUID.randomUUID()` no servidor |
| `mesaId`, `jogoId`, `autorId`, `chave` (40) | obrigatórios |
| `fichaId`, `configId`, `pedidoId` (36) | anuláveis |
| `tipo` | `TipoJogada`: `APTIDAO`, `BONUS`, `LIVRE` |
| `titulo` (100), `nomeDaFicha` (anulável) | copiados na hora: mudar a ficha não muda a jogada |
| `npc`, `fisico`, `sorte` | verdadeiro ou falso |
| `dados` TEXT | `List<DadoDaJogada>` por conversor |
| `bonus`, `ajuste`, `total` | inteiros |
| `visibilidade` | `VisibilidadeJogada`: `ESCONDIDA`, `SO_TOTAL`, `ABERTA` |
| `criadaEm`, `visivelEm` | `visivelEm` **nulo enquanto escondida** |
| `anuladaEm`, `motivo` (200) | anuláveis |

- `model/DadoDaJogada`: `record DadoDaJogada(int faces, int valor, @JsonInclude(NON_NULL) String nome)`.
- `model/DadosDaJogadaConverter`: copie `ParticipantesConflitoConverter`, trocando o tipo.
- `model/DadosLivres`: `record DadosLivres(List<Grupo> grupos, int soma)`, com `record Grupo(int faces, int quantos)` dentro. É o campo `livre` do pedido; quem confere os limites é o serviço, para o erro ser 422 com o texto da tabela.
- Horas: `LocalDateTime.now().truncatedTo(ChronoUnit.MICROS)`. Sem isso, a hora da resposta difere da relida do banco.
- `config/NativeHintsRegistrar`: some `DadoDaJogada.class` à lista `new Class<?>[] {`. O Jackson lê esse tipo fora de um controller.

**2. `repository/MesaJogadaRepository`.** Duas buscas separadas, de propósito:
```java
/** Só o que o jogador pode saber que existe. */
@Query("""
    SELECT j FROM MesaJogada j WHERE j.mesaId = :mesaId AND j.visivelEm IS NOT NULL
    AND (:em IS NULL OR j.visivelEm < :em OR (j.visivelEm = :em AND j.id < :id))
    ORDER BY j.visivelEm DESC, j.id DESC""")
List<MesaJogada> visiveis(Long mesaId, LocalDateTime em, String id, Limit limite);
```
`todas(...)` é igual, sem o filtro, e ordena por `COALESCE(j.visivelEm, j.criadaEm)`. Peça 31 e devolva 30: a 31ª diz `temMais`. Se o PostgreSQL recusar o parâmetro nulo, faça dois métodos (com e sem cursor). Mais: `findByJogoIdAndAutorIdAndChave`, `findByIdAndJogoId` e `findByIdAndJogoIdAndVisivelEmIsNotNull`, esta a **única** que o jogador usa.

**3. `service/mesa/JogadaDaMesaService.jogar`**, nesta ordem:
1. `exigirPessoa`.
2. Procure por (jogo, autor, chave). Achou: devolva a gravada, mesmo com a mesa encerrada.
3. `exigirAbertaComTrava`: a trava dá a ordem de chegada e segura o toque repetido. **Procure a chave outra vez** depois dela.
4. Papel. Jogador: `visibilidade` nula ou `ABERTA`; `fichaId` obrigatório e dele; mesa com `rolagemLivre`. Mestre: `visibilidade` nula vira **`ESCONDIDA`**; `fichaId` pode faltar em `LIVRE` ou ser qualquer ficha **deste jogo**.
5. Ficha com status `ATIVA`.
6. Monte a lista de dados:
   - Teste: `partes.exigir(DADO_TESTE)` e, em aptidão, `partes.exigir(APTIDOES)`. Primeiro dado: `partes.doJogo(jogoId).dadoTeste()`. Se `RENASCIMENTO` está ligada e a ficha tem ascensões, some o da etapa, com o nome dele:
     ```java
     var escada = renascimentoRegra.doJogo(jogoId);
     var etapa = RenascimentoRegra.etapa(escada.ascensao(), Objects.requireNonNullElse(ficha.getAscensoes(), 0));
     // etapa nula ou etapa.dado() nulo: sem segundo dado
     ```
   - Livre: um dado por unidade, na ordem dos grupos. `titulo` vazio vira "Livre".
7. Bônus: `FichaAptidao.total` ou `FichaBonus.total`, que já trazem vantagens, itens e condições. `total` nulo vale 0. Linha ausente: 422. Título: nome da aptidão ou do bônus, lido de `getAptidaoConfig()` ou `getBonusConfig()`. Livre: `bonus` = `soma`.
8. Valores. Com `fisicos`: um por dado, na mesma ordem, de 1 até as faces; `fisico = true`. Sem: exija `ROLAR_DADOS` e sorteie com `DadoDoConflito`. Para d100 e d1000, um número só, de 1 a 100 ou a 1000; a tela separa as casas.
9. `total` = dados + bônus + ajuste. `ajuste` de −99 a 99, padrão 0.
10. `sorte`: só em teste, quando o **primeiro** dado é igual a `ficha.getNumeroSorte()`.
11. Visível: `visivelEm = agora`, `mesa.ultimaVisivelEm = agora` e `eventos.mesa`. Escondida: **só** `eventos.mesaSoDoMestre`, sem tocar em `ultimaVisivelEm`.
12. Quem rolou sem ter entrado entra na mesa com essa ficha, a não ser que a jogada seja escondida.

O bônus é sempre o do servidor. **O corpo não tem campo de bônus nem de total.**

**4. Mostrar e anular.**
- `mostrar(id, visibilidade)`: aceita `SO_TOTAL` ou `ABERTA`. Escondida ganha `visivelEm = agora`. De só o total para à vista, a hora fica. Nunca volta para trás: pedir algo igual ou mais fechado devolve a jogada como está. Avisa todos. Vale também com a mesa encerrada.
- `anular(id, motivo)`: motivo de 1 a 200 letras. Já anulada: devolve igual. Visível avisa todos; escondida, só o Mestre.

**5. `MesaLeitura`**: `paraJogador(jogada, leitor)` e `paraMestre(jogada)`. `SO_TOTAL` vira `JogadaSoTotalResponse`. `quem` segue a regra 8 do segredo. `minha` é verdadeira para o autor ou o dono da ficha. Preencha `jogadas` e `temMais` do estado.

**6. Registro.** `GET /jogadas`: sem `mesa`, a mais recente; com `mesa`, a de mesmo `codigo` neste jogo. `antesDe` é o id de uma jogada; se o jogador não a pode ver, 404. `GET /anteriores`: só as encerradas ou vencidas; na vencida, `encerradaEm` é `ultimaVisivelEm` + 12 h.

### Teste a escrever primeiro: o segredo, com duas contas
`service/eventos/MesaSegredoTest extends LigacaoTestBase`, com `@MockitoBean DadoDoConflito`.
```java
// O que chega ao jogador antes e depois da jogada escondida tem de ser IGUAL, letra por letra
Map<String, String> antes = tudoQueLe(dono);           // GET /, /jogadas, /anteriores e /jogos/{j}/regras
String corpo = pedir(mestre, post(MESA + "/jogadas", jogo.getId()).content(ESCONDIDA));
assertThat(enviados()).containsExactly("mesa [mestre]");
assertThat(tudoQueLe(dono)).isEqualTo(antes);
```
1. O trecho acima, com 1 jogada e com 35 escondidas seguidas (`temMais` não muda).
2. **Sem escolher** a visibilidade, a do Mestre é escondida.
3. O jogador pede `?antesDe=<id da escondida>`: a resposta tem status e mensagem **iguais** às de um UUID que não existe. Compare os dois corpos sem a hora.
4. Anular a escondida: só o Mestre é avisado e o jogador não vê diferença.
5. Só o total: o corpo do jogador tem `total` e `soTotal` e **não contém** `dados`, `bonus`, `ajuste`, `titulo`, `tipo`, `fichaId` nem o nome do NPC.
6. Mostrar a todos: entra no topo, com a hora de agora, depois de uma jogada feita no meio.
7. NPC escondido à vista sai como "Mestre". Com `visivelGlobalmente`, sai o nome.
8. `outro` é banido: 403 em todas as rotas e nenhum aviso.
9. Mesa com 13 horas sem jogada visível e uma escondida de agora: fechada para as duas contas.

`controller/MesaJogadaIntegrationTest extends ContratoMvcTestBase`: mesma chave = mesmo resultado, com **um** sorteio; bônus mandado no corpo é ignorado; ajuste separado; dado físico válido, a mais e fora das faces; `ROLAR_DADOS` desligado aceita só físico; ascensão com dois dados e nome; número da sorte só no primeiro dado; d100 = 100; 31 dados recusados; ficha de outro jogo dá 404; jogador sem rolagem livre, 422; mesma chave depois de encerrada devolve o resultado, chave nova dá 409; mudar o bônus depois não muda a jogada; vida e essência iguais antes e depois.

Corpos no `MestreForaDoJogoIntegrationTest`:
```java
corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas",
        "{\"chave\":\"do-banido-1\",\"tipo\":\"LIVRE\",\"livre\":{\"grupos\":[{\"faces\":20,\"quantos\":1}],\"soma\":0}}");
corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas/{id}/mostrar", "{\"visibilidade\":\"ABERTA\"}");
corpos.put("POST /api/v1/jogos/{jogoId}/mesa/jogadas/{id}/anular", "{\"motivo\":\"x\"}");
```
**Revisão deste pacote:** Opus.

---

## 4. PACOTE BE-141C · Imagem dos colegas

**Objetivo:** quem está na mesa vê a imagem do personagem de quem também está.

**Só começa com o BE-150 integrado**, porque os dois mexem em `FichaImagemService.localizarArquivo`.

**Não mudar:** galeria, NPC, e o acesso fora da mesa aberta.

### Mudanças
- `service/FichaImagemService.localizarArquivo`: hoje a condição é `if (!avatarDeNpcVisivel(imagem, usuarioAtualId))`. Some `&& !avatarNaMesa(imagem, usuarioAtualId)`.
- `avatarNaMesa`: tipo `AVATAR`, ficha que não é NPC, quem pede participa do jogo (`authorizationService.participaDoJogo`) e `mesaPresencaRepository.fichaNaMesaAberta(jogoId, fichaId, limite)`: presença sem `saiuEm`, em mesa sem `encerradaEm` e com `ultimaVisivelEm` depois do limite de 12 horas. Confira também a parte ligada.
- `service/mesa/MesaLeitura`: `imagem` = `/api/v1/fichas/{ficha}/imagens/{imagem}/arquivo?tamanho=miniatura`, com `fichaImagemService.avatares(ids)`, **uma** busca para todos. Sem avatar, nulo.
- Não crie rota: a atual já está fora do open-in-view.

### Teste a escrever primeiro
`controller/MesaImagemIntegrationTest`: `outro` recebe 403 no avatar do `dono` antes de a mesa abrir; 200 com o `dono` na mesa; 403 depois de ele sair, de encerrar e de desligar a parte. Imagem de **galeria** do colega: 403 sempre.

**Limite a saber:** o arquivo tem validade de um ano no aparelho. Quem já viu a imagem pode continuar com ela guardada.

---

## 5. PACOTE BE-142A · O Mestre chama

**Objetivo:** o Mestre chama um ou vários, só eles podem responder, e o jogador pode dizer que quer rolar.

**Não mudar:** as regras do BE-141B para quem rola sem chamada.

### Mudanças
**1. Entidades.**
- `MesaPedido` · `mesa_pedidos`: `id` UUID, `mesaId`, `jogoId`, `autorId`, `chave`, `tipo`, `configId`, `livre` TEXT, `titulo`, `ajuste`, `dificuldade` (anulável), `criadoEm`, `canceladoEm` (anulável). Única em (`jogo_id`, `autor_id`, `chave`).
- `MesaPedidoResposta` · `mesa_pedido_respostas`: `id`, `pedidoId`, `fichaId`, `situacao` (`ESPERANDO`, `ROLOU`, `AGORA_NAO`), `jogadaId` (anulável). Única em (`pedido_id`, `ficha_id`).
- `livre` usa o `DadosLivres` do BE-141B, com um conversor próprio que aceita coluna nula. `NativeHintsRegistrar` ganha `DadosLivres.class` e `DadosLivres.Grupo.class`.

**2. `service/mesa/PedidoDaMesaService`.**
- `chamar`: `exigirPessoa`; mesma chave devolve sem repetir; mesa aberta com trava; 1 a 30 fichas, sem repetir, deste jogo, ativas, que não são NPC e têm jogador. Uma ficha ruim recusa o pedido inteiro. Teste: **todas** precisam ter a aptidão ou o bônus. Título: nome lido da primeira ficha. `dificuldade` de 1 a 9999 ou nula. Limpa `querRolarEm` dos chamados. `eventos.mesaPara(jogoId, donos)`.
- `cancelar`: grava `canceladoEm`; repetido não dá erro. Jogada já feita fica.
- `agoraNao(id, fichaId)`: só o dono da ficha, e só de `ESPERANDO`. Avisa só o Mestre.
- `queroRolar(quer)`: grava ou limpa `querRolarEm`. A pessoa precisa ter entrado: senão, 409 "Entre na mesa primeiro." Só avisa o Mestre, e só se mudou.

**3. `Eventos.mesaPara(Long jogoId, Collection<Long> usuarioIds)`**: `mestres(aprovados)` mais `emails(aprovados, id)` de cada um.

**4. `JogadaDaMesaService.jogar` com `pedidoId`.**
- Depois da trava, ache o pedido **desta mesa** e a resposta **desta ficha**: senão, 404. Cancelado ou já `ROLOU`: 409. `AGORA_NAO` ainda pode rolar.
- **Tipo, teste, dados livres, título e ajuste vêm do pedido.** Ignore os do corpo.
- Dispensa a rolagem livre. Vale para o dono da ficha e para o Mestre, que pode digitar o dado físico por ele. Com `pedidoId`, a jogada é sempre `ABERTA`.
- Grava `ROLOU` e `jogadaId`, e limpa `querRolarEm`.

**5. `MesaOnlineService.encerrar`** cancela os pedidos com alguém em `ESPERANDO`. `abrir` faz o mesmo com a mesa vencida que ele fecha.

**6. `MesaLeitura`.** Jogador: `chamadas` só das fichas dele, em `ESPERANDO` ou `AGORA_NAO`, não canceladas, **sem `dificuldade` e sem os outros chamados**. Mestre: `pedidos` com algum `ESPERANDO` e mais os 5 últimos completos.

### Teste a escrever primeiro
`service/eventos/MesaPedidoTest extends LigacaoTestBase`:
1. Chamar só o `dono`: aviso `mesa [dono, mestre]`. O estado do `outro` fica igual ao de antes. O corpo do `dono` não contém "dificuldade".
2. O `dono` rola pela chamada com a rolagem livre desligada; corpo com outro teste e ajuste +50 é ignorado.
3. Segunda resposta com chave nova: 409. Com a **mesma** chave: a mesma jogada.
4. `outro` tenta responder: 404. Cancelada: 409.
5. "Quero rolar" avisa só o Mestre e some ao ser chamado.
6. Encerrar cancela o que estava esperando.
7. O Mestre digita o dado físico pelo jogador.

Corpos no `MestreForaDoJogoIntegrationTest`: `POST …/pedidos` com `{"chave":"do-banido-2","fichaIds":[<ficha>],"tipo":"LIVRE","livre":{"grupos":[{"faces":20,"quantos":1}],"soma":0}}`; `…/pedidos/{id}/agora-nao` com `{"fichaId":<ficha>}`; `PUT …/quero-rolar` com `{"quer":true}`.

---

## 6. PACOTE BE-142B · Dano pela mesa

**Objetivo:** o Mestre aplica dano a uma ficha a partir de uma jogada e desfaz, mesmo depois de recarregar a tela.

**Não mudar:** `FichaVidaService`, a aba Sessão, "Dano ou cura" do Painel e as regras de membro, essência ou queda. A mesa **chama** o caminho que já existe:
```java
AcoesSessaoResponse resposta = fichaVidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest(
        acaoId, membroId == null ? TipoAcaoSessao.VIDA : TipoAcaoSessao.MEMBRO, -valor, membroId, null)));
```

### Mudanças
- `model/MesaDano` · `mesa_danos`: `acaoId` (40, chave), `mesaId`, `jogoId`, `jogadaId` (anulável), `fichaId`, `nomeDaFicha`, `valor`, `criadoEm`.
- `service/mesa/DanoDaMesaService.aplicar`: `exigirPessoa`; mesa aberta; ficha **deste jogo**, senão 404; jogada, se vier, deste jogo. `valor` de 1 a 100000. Chama `aplicarAcoes`. Grava `MesaDano` só se a ação ficou gravada (`fichaAcaoSessaoRepository.existsById(acaoId)`). O `motivo` da resposta vai para a tela. Tudo na mesma transação.
- Repetir o mesmo `acaoId` devolve o mesmo dano e não tira de novo: `aplicarAcoes` já garante isso.
- `desfazer(id, acaoId)`: acha o `MesaDano` deste jogo e chama `aplicarAcoes` com `new AcaoSessaoRequest(acaoId, TipoAcaoSessao.DESFAZER, null, null, id)`. O motivo de recusa que já existe volta em `motivo`. Funciona com a mesa encerrada.
- `desfeito` e `podeDesfazer` são **lidos** de `FichaAcaoSessao` (`isDesfeita()`, `getRestaurada()`). Assim, desfazer pelo Painel também aparece na mesa. Ação já apagada (30 dias): `podeDesfazer = false`. Não guarde cópia desse estado.
- `MesaLeitura.paraMestre`: `danos` da jogada, com uma busca para as 30. O jogador não recebe nada disso; a vida dele muda como hoje, pelo aviso `ficha/estado`.
- Depois de gravar: `eventos.mesaSoDoMestre`.

### Teste a escrever primeiro
`service/eventos/MesaDanoTest extends LigacaoTestBase`: 12 de dano tira 12; repetir o `acaoId` não tira de novo; desfazer devolve e marca `desfeito`; desfazer duas vezes traz "Essa mudança já foi desfeita."; desfeito pela rota antiga aparece desfeito na mesa; NPC funciona; ficha de outro jogo do mesmo Mestre dá 404 e **não muda a vida**; `dono` tenta aplicar e recebe 403; o corpo do `dono` não contém `danos`; os avisos são `ficha/estado` como hoje e `mesa [mestre]`.

Corpos: `POST …/danos` com `{"acaoId":"do-banido-3","fichaId":<ficha>,"valor":1}` e `POST …/danos/{id}/desfazer` com `{"acaoId":"do-banido-4"}`.

---

## 7. PACOTE FE-217A · Base das telas

**Objetivo:** as telas sabem se a mesa está aberta sem pedido a mais, e há uma lista de jogadas pronta.

**Não mudar:** nenhuma tela visível, a não ser o interruptor novo em Regras do jogo.

### Mudanças
**1. A parte.**
- `core/services/regras/partes.catalogo.ts`: tipo `Parte` ganha `'MESA_ONLINE'`. Em `PARTES`, depois de `INFLUENCIA`:
  ```ts
  { chave: 'MESA_ONLINE', grupo: 'Na mesa', nome: 'Mesa online', frase: 'Para jogar à distância: as jogadas aparecem para todos. Você abre e encerra pelo Painel.', recusa: 'A mesa online está desligada neste jogo.', opcional: true },
  ```
- `regras-config.component.ts`, `DESLIGADA`: `MESA_ONLINE: 'desligada'`.
- `core/services/regras/partes-jogo.service.ts`: `Guardado.mesaOnline?: boolean`; `ligada()` com `if (parte === 'MESA_ONLINE') return this.doJogo(jogoId).mesaOnline === true;`; `gravar()` como `badalares`. `RegrasDoJogo` ganha `mesaAberta?: boolean`.
- No mesmo serviço, a dica fica **fora** do `Guardado`, para não ir ao `localStorage`:
  ```ts
  private readonly abertas = signal<Record<number, boolean>>({});
  /** Dica das regras e do canal. Quem confirma é a leitura da mesa. */
  mesaAberta(jogoId: number): boolean {
    return this.ligada('MESA_ONLINE', jogoId) && this.abertas()[jogoId] === true;
  }
  mesaMudou(jogoId: number, aberta: boolean): void { … }
  ```
  `gravar()` só mexe na dica quando `typeof r.mesaAberta === 'boolean'`: o pacote de regras não a traz, e a ausência não pode fechar a mesa. No construtor, `TempoRealService.mesas()` com a parte ligada faz `mesaMudou(jogoId, true)`. Sair da conta limpa.

**2. O canal.** `tempo-real.service.ts`: `TipoDoJogo` ganha `'mesa'`. Métodos novos: `mesa(jogoId): Observable<void>`, com `avisos(...)`, e `mesas(): Observable<number>`, com o `jogoId` de cada aviso `mesa`. Este não reage a `'tudo'`: na volta do canal, as regras já são relidas.

**3. Arquivos novos.**
- `core/models/mesa.model.ts`: os tipos da parte 1.
- `core/services/api/mesa-api.service.ts`: um método por rota, com `SKIP_ERROR_INTERCEPTOR`, no modelo de `sessao-api.service.ts`.
- `shared/components/mesa/mesa.store.ts`: `@Injectable()` **sem** `providedIn`, fornecido por quem mostra a mesa, para ficar no pedaço baixado só com ela aberta.
  - Sinais: `estado`, `jogadas`, `temMais`, `lendo`, `erro`, `encerrou`.
  - `ligar(jogoId)`: lê já, relê a cada `tempo.mesa(jogoId)` e, **só com `!tempo.conectado()` e a tela à vista**, a cada 30 s.
  - Junta por `id` sem repetir; a leitura nova vale sobre a antiga. "Ver mais antigas" continua na tela depois de uma releitura.
  - Resposta atrasada de outro jogo é descartada, como a `epoca` do Painel.
  - `aberta: false`: chama `partes.mesaMudou(jogoId, false)` e marca `encerrou`.
- `shared/components/mesa/linha-da-jogada.component.ts` (`app-linha-da-jogada`, entradas `jogada` e `mestre`):
  ```
  Bia · Furtividade           23
  d20 17 + 6 − 2 · dado físico
  ```
  Título em `text-base font-semibold`, conta em `text-sm text-color-secondary`, total em `text-2xl font-semibold` à direita. Linha de 64 px no mínimo, `border-bottom-1 surface-border`.
  - Segundo dado com nome: `d20 17 + d6 4 (Dado da ascensão) + 6`.
  - d100 e d1000 em livre: só o valor, como `d100 47`.
  - Extras, em texto: "20 natural" (teste, primeiro dado d20 com 20), "1 natural", "Número da sorte!", "Dado físico".
  - Só o total: "Mestre" e o total, sem segunda linha.
  - Anulada: título, conta e total riscados, mais "Anulada: {motivo}". O leitor de tela ouve "Anulada" antes do total.
  - Para o Mestre: "Só você vê" ou "Os jogadores veem só o total".
- `shared/components/mesa/pessoas-da-mesa.component.ts`: fila que rola para o lado, com `app-foto-usuario` (`foto` = `imagem ?? foto`) e o nome embaixo. `fora` fica apagada, com "fora agora" escrito.
- `shared/ajuda/ajuda.textos.ts`, chave `mesa.online`, e a mesma chave na lista de `ajuda.textos.spec.ts`:
  - título "Mesa online"; texto "Para jogar à distância. O Mestre chama quem rola, e o resultado aparece para todos. Nada muda na ficha sozinho. Voz e vídeo ficam no aplicativo que o grupo já usa."; exemplo "Cuidado: se o Mestre compartilhar a tela, os segredos do Painel aparecem."
  - A cópia dessa lista vive em `AJUDA.md`, no repositório do servidor: relate na entrega para o Orquestrador somar.

### Teste a escrever primeiro
`partes-jogo.service.spec.ts`: sem resposta, `ligada('MESA_ONLINE')` é falso; regras sem `mesaAberta` não apagam a dica; a dica não vai ao `localStorage`; aviso `mesa` com a parte desligada não abre nada.
`mesa.store.spec.ts`: junta sem repetir; com canal, nenhum pedido em 60 s; sem canal, um a cada 30 s; resposta de outro jogo é descartada.
`linha-da-jogada.component.spec.ts`: cada formato acima.

---

## 8. PACOTE FE-217B · Janela de rolar

**Objetivo:** uma janela só, para jogador e Mestre, que escolhe o teste, rola no servidor ou aceita o dado físico.

**Não mudar:** `app-gaveta-de-testes`, `app-conta-com-dado`, `app-mesa-de-dados` e a aba Dados. Só reaproveite.

### Mudanças
`shared/components/mesa/rolar-na-mesa.component.ts` (`app-rolar-na-mesa`), dentro de `app-janela-da-carteira` (embaixo no celular, diálogo no computador).

**Entradas:** `jogoId`, `resumo` (nulo quando o Mestre rola sem ficha), `fichaId`, `chamada` (nula se não há), `mestre`. **Saídas:** `rolou(jogada)` e `fechar`.

**Passo 1, escolher.** Com `chamada`, pula direto para o passo 2.
- `p-selectbutton` "O que rolar": **Aptidão** · **Bônus** · **Dados**. Some o que não existir: aptidões desligadas, dado de teste desligado ou sem ficha.
- Aptidão e bônus: lista com busca ("Buscar aptidão"). Os números e o `configId` vêm de `resumo.origens.aptidoes` e `resumo.origens.bonus`.
- Dados: botões d4, d6, d8, d10, d12, d20, d100 e d1000, "Somar ao total" e o campo "Para quê?" (até 40, com o exemplo "dano"). Até 30 dados.

**Passo 2, rolar.** Título: nome do teste e o bônus.
- "Ajuste" com −1 e +1, de −99 a 99. Com `chamada`, só leitura: "Ajuste do Mestre: −2".
- Mestre: `p-selectbutton` "Quem vê": **Só eu** (já marcado) · **Só o total** · **Todos**. Apoio: "Você pode mostrar depois."
- Principal: **"Rolar"**. Ao lado: "Digitar dado físico". Com `ROLAR_DADOS` desligado, só existe o físico, e a principal vira "Enviar resultado".
- Dado físico: um campo numérico por dado, com o nome ("d20", "Dado da ascensão"). Os dados vêm de `partes.dadoDosTestes(jogoId)` e `dadoDaFicha(resumo, …)`.

**Passo 3, resultado.**
- Uma `chave` por toque, com `novoId()`. Prazo de 15 s.
- A animação só começa com a resposta: `mesa.rolar(jogada.dados.map((d) => ({ faces: d.faces, valor: d.valor, fora: false })))`, em `@defer`, com o prazo de 4 s e o respeito a `prefers-reduced-motion` que o `conta-com-dado` já tem. Tocar pula. Dado físico não anima.
- Total em `text-3xl`, com `role="status"`, só depois de o dado parar. Botão "Fechar".
- **Não some no aparelho.** O total mostrado é o da resposta.

| Situação | Na tela |
|---|---|
| Sem resposta | "Sem resposta do servidor. Tentar de novo não rola outra vez." e "Tentar de novo", com a **mesma chave** |
| 409 encerrada | "O Mestre encerrou a mesa." e "Fechar" |
| Outras recusas | O texto do servidor, com `role="alert"` |

Enquanto há envio sem resposta, o resto fica travado: mudar a escolha com a mesma chave enganaria a pessoa.

### Teste a escrever primeiro
`rolar-na-mesa.component.spec.ts`: o pedido não leva bônus nem total; "Tentar de novo" manda a mesma chave e nova rolagem, outra; o total não aparece antes de o dado parar; o Mestre sem tocar em nada manda `ESCONDIDA`; o jogador não vê "Quem vê"; `ROLAR_DADOS` desligado esconde "Rolar"; com chamada, o ajuste não muda e vai o `pedidoId`; ascensão pede dois números no dado físico.

---

## 9. PACOTE FE-217C · Jogador

**Objetivo:** com a mesa aberta, a ficha ganha uma linha no topo; ela abre a mesa e acende quando o Mestre chama.

**Não mudar:** abas, cabeçalho, barra de baixo e a aba Sessão. Com a mesa fechada, o HTML da ficha é o de hoje.

### Mudanças
**1. `ficha-detail.component.ts`**: entre `app-aviso-mudou-fora` e `app-ficha-header`:
```html
@if (comMesa()) {
  @defer (on immediate) {
    <app-mesa-na-ficha [jogoId]="ficha()!.jogoId" [fichaId]="ficha()!.id" [resumo]="resumo()!" />
  }
}
```
```ts
/** Do jogador, com a própria ficha em jogo: o Mestre usa o Painel */
protected readonly comMesa = computed(() => {
  const f = this.ficha();
  return !!f && !this.isMestre() && !this.somenteResumo() && f.status === 'ATIVA'
    && f.jogadorId === this.userIdNumber() && this.partes.mesaAberta(f.jogoId);
});
```
O `MesaNaFichaComponent` só é citado dentro do `@defer`, para sair em pedaço separado. Confira no `npm run build`.

**2. `components/mesa-na-ficha/mesa-na-ficha.component.ts`**, com `providers: [MesaStore]`. Uma linha só, 44 px no mínimo. Vale o primeiro caso que servir:

| Situação | Linha | Ação |
|---|---|---|
| O Mestre chamou esta ficha | **O Mestre chamou: Furtividade** | "Rolar" (principal) e "Agora não" |
| Ainda não entrou | O Mestre abriu a mesa online | "Entrar" |
| Há jogada | Bia tirou 23 em Furtividade › | Abre a mesa |
| Só o total | Mestre tirou 27 › | Abre a mesa |
| Nenhuma jogada | Mesa online aberta › | Abre a mesa |
| Não deu para ler | Não foi possível ler a mesa | "Tentar de novo" |

- A linha muda sem roubar o foco. A chamada usa `role="status"`. Texto longo corta em uma linha.
- Mais de uma chamada: a mais antiga, com "mais 1" ao lado.
- "Agora não" some com a chamada da linha; ela continua dentro da mesa.
- "Rolar" abre `app-rolar-na-mesa` com a chamada. Rolar sem ter entrado funciona: o servidor põe a pessoa na mesa.

**3. `components/mesa-na-ficha/tela-da-mesa.component.ts`**: `p-drawer` com `GAVETA` e `VOLTAR_FECHA`; embaixo com `height: 100dvh` no celular e à direita com 448 px no computador. Não crie rota: a ficha continua montada atrás.
- Título "Mesa", ajuda `mesa.online` e, em "Mais", "Sair da mesa".
- `app-pessoas-da-mesa`, depois as chamadas abertas, depois as jogadas (mais nova em cima) e "Ver mais antigas".
- Rodapé: com chamada, "Rolar Furtividade". Sem chamada e com rolagem livre, "Rolar". Sem rolagem livre, **"Quero rolar"**; tocado, vira "Você pediu para rolar" com "Cancelar", e nada mais acontece.
- Vazio: `app-empty-state` "Nenhuma jogada ainda", com "O Mestre chama quem rola." Carregando: `p-skeleton`.
- Encerrou com a tela aberta: "O Mestre encerrou a mesa." no topo, sem rodapé, jogadas para ler até fechar.
- Fechar a tela não é sair da mesa.

### Teste a escrever primeiro
`ficha-detail.mesa.spec.ts`: **com a parte desligada e com a mesa fechada, a lista de pedidos HTTP e o HTML são iguais aos de hoje**; o aviso `mesa` faz a linha aparecer sem recarregar a ficha.
`mesa-na-ficha.component.spec.ts`: cada linha da tabela; duas chamadas; encerrar some com a linha.
`tela-da-mesa.component.spec.ts`: "Quero rolar" não rola; sem rolagem livre não há "Rolar"; voltar do celular fecha só a tela.

Na tela, com servidor próprio: 390 e 1440, claro e escuro; teclado aberto no dado físico; nome comprido; a barra de baixo da ficha não cobre a tela.

---

## 10. PACOTE FE-218A · Mestre: abrir e acompanhar

**Objetivo:** o Mestre abre a mesa no Painel, vê as jogadas ao lado dos personagens, rola escondido e decide o que mostrar.

**Não mudar:** personagens, cenas, NPCs, XP, dinheiro, condições, "Encerrar sessão" e "Esperando você". Com a parte desligada, o Painel é o de hoje.

### Mudanças
**1. `dashboard-mestre.component.ts`**
- Ação nova, só com a parte ligada:
  ```ts
  protected readonly acaoMesa = computed<AcaoBarra | null>(() => {
    const jogoId = this.jogoId();
    if (!jogoId || !this.partes.ligada('MESA_ONLINE', jogoId) || this.partes.mesaAberta(jogoId)) return null;
    return { id: 'mesa', rotulo: 'Abrir mesa online', icone: 'pi pi-comments', executar: () => this.abrirMesa() };
  });
  ```
  No computador, antes de `acaoSessao()`, no mesmo estilo de texto. No celular, em `maisAcoes`, antes de `acaoSessao()`.
- `abrirMesa()`: `p-confirmDialog` que já existe. "Abrir a mesa online?" / "Os jogadores recebem o convite na ficha. Nada muda na ficha deles." / "Abrir mesa". Deu certo: `partes.mesaMudou(jogoId, true)`. Erro: toast com o texto do servidor. `MesaApiService` entra por `import()` dentro da função.
- Coluna: hoje `.pedidos` é irmã de "Personagens". Ponha as duas coisas num mesmo lado:
  ```html
  <div [class]="mesaAberta() ? 'lado flex flex-column gap-3 lg:flex-order-2' : 'lado-solto'">
    <!-- a section .pedidos de hoje, sem mudar nada -->
    @if (mesaAberta()) {
      @defer (on immediate) { <app-mesa-no-painel [jogoId]="jogoId()!" [fichas]="todas()" (danoGravado)="lerLinha($event)" /> }
    }
  </div>
  ```
  `.lado-solto { display: contents; }` mantém a posição atual com a mesa fechada. `.lado { flex: none; width: 22rem; }` só a partir de 992 px.

**2. `dashboard/mesa-no-painel.component.ts`** (`providers: [MesaStore]`)
- **Computador:** título "Mesa online", ajuda, `app-pessoas-da-mesa`, "Rolar" e a lista em área própria que rola, até `calc(100dvh - 12rem)`.
- **Celular:** linha "Mesa online · Bia tirou 23 ›", que abre a mesma lista em gaveta. O Painel não fica mais comprido.
- "Mais" da mesa: `p-toggleswitch` **"Jogadores rolam quando quiserem"** (apoio: "Desligado, rola só quem você chamar."), "Jogadas de mesas anteriores" e "Encerrar mesa".
- "Encerrar mesa": "Encerrar a mesa online?" / "As chamadas sem resposta são canceladas. As jogadas ficam guardadas. As prospecções não mudam." / "Encerrar mesa". Sem vermelho: nada se perde.
- "Rolar" abre `app-rolar-na-mesa` com `mestre`. Antes, "Quem rola": "Mestre" (padrão), ou NPC e personagem de `fichas`, com busca. Escolhida uma ficha, leia o resumo dela por `PainelLeituraService`, uma vez.
- Tocar na jogada abre o menu: **"Mostrar a todos"** (escondida ou só o total), "Mostrar só o total" (escondida) e "Anular".
- "Mostrar a todos" de NPC escondido confirma antes: "Os jogadores vão ver os dados e o bônus. O nome aparece como Mestre."
- "Anular": motivo obrigatório ("Por quê?"), apoio "Os jogadores leem o motivo." quando a jogada é visível. Principal "Anular jogada".
- "Jogadas de mesas anteriores": lista de datas; tocar mostra as jogadas, só para ler.

### Teste a escrever primeiro
`dashboard-mestre.mesa.spec.ts`: **parte desligada: pedidos HTTP, ações e HTML iguais aos de hoje**; ligada e fechada: só a ação nova, sem pedido a `/mesa`; aberta: a coluna aparece e "Abrir" some; no celular, "Dar XP" e o resto da barra ficam no mesmo lugar.
`mesa-no-painel.component.spec.ts`: escondida mostra "Só você vê" e o menu certo; à vista não oferece mostrar; anular exige motivo; encerrar chama a mesa e **não** a sessão.

Na tela: 390 e 1440, claro e escuro, com e sem "Esperando você", 6 personagens e 20 NPCs. Se a lista de personagens ficar apertada a 1440, PARE e mande o print.

---

## 11. PACOTE FE-218B · Mestre: chamar e aplicar dano

**Objetivo:** o Mestre chama um ou vários para um teste e, de uma jogada, aplica dano com um toque e desfaz.

**Não mudar:** `painel-vida.component.ts`, `painel-vida-grupo.component.ts` e a seleção de personagens.

### Mudanças
**1. Chamar** (`dashboard/chamar-na-mesa.component.ts`, em `app-janela-da-carteira`)
- Entrada: botão principal da mesa, **"Chamar"**. "Rolar" passa a secundário.
- "Quem": personagens de jogador em jogo, com caixas de 44 px. Já vêm marcados os selecionados no Painel. "Todos" marca todos. Quem pediu vem primeiro, com "quer rolar".
- "O quê": a mesma escolha do FE-217B (Aptidão · Bônus · Dados). Extraia o passo 1 para `escolher-teste.component.ts` e use nos dois. A lista vem do resumo do **primeiro** marcado.
- "Ajuste" e "Dificuldade" (opcional, apoio "Só você vê.").
- Principal: "Chamar Bia e Duda"; com mais de dois, "Chamar 4". Uma chave por toque, e tentar de novo usa a mesma.

**2. Chamadas na coluna**, acima das jogadas:
```
Furtividade · Dificuldade 15              ⋮
Bia 23 · Duda esperando · Lia agora não
```
- Menu: "Digitar por Duda" (abre a janela de rolar já no dado físico, com a chamada) e "Cancelar chamada".
- O sistema **não diz** quem passou.
- Quem quer rolar aparece com "quer rolar" embaixo da foto e, no alto, "Bia quer rolar" com "Chamar", já com Bia marcada.

**3. Dano** (`dashboard/dano-da-mesa.component.ts`)
- Menu da jogada: "Aplicar dano". Também em "Mais" da mesa, sem jogada.
- "Em quem": personagens e NPCs em jogo, com busca. **Ninguém vem marcado.**
- "Quanto": em jogada de **Dados**, vem o total; em teste, vem vazio, porque o total do ataque não é dano. Dá para mudar sempre.
- Com `DANO_MEMBRO` ligado, leia o estado da ficha e use `app-corpo`, `previaDoGolpe` e `bloqueioDoGolpe`, como o `painel-vida` faz.
- Principal, em `severity="danger"`: **"Aplicar 12 em Bram"**. Um toque aplica, sem outra confirmação, porque há desfazer.
- Um `acaoId` por toque, com `novoId()`. Sem resposta: "Sem resposta do servidor. Tentar de novo não conta duas vezes."
- Depois: `danoGravado.emit(fichaId)`, para o Painel reler a linha. Embaixo da jogada fica "12 de dano em Bram · Desfazer"; desfeito, riscado, com "Desfeito". Com `podeDesfazer` falso, sem o botão.
- `motivo` na resposta aparece com `role="alert"` e a janela continua aberta.

### Teste a escrever primeiro
`dano-da-mesa.component.spec.ts`: ninguém marcado; teste não preenche a quantia e Dados preenche; tentar de novo manda o mesmo `acaoId`; desfazer manda outro; recusa mostra o motivo; o dano não chama `/sessao/acoes` direto.
`chamar-na-mesa.component.spec.ts`: marca quem estava selecionado; NPC não aparece; dificuldade vazia não vai no pedido; o rótulo com 1, 2 e 4.

---

## 12. Roteiro do QA (3b), depois de tudo integrado
Duas contas ao mesmo tempo: Mestre em 1440 e jogador em 390. Banco próprio de QA.
1. Parte desligada: ficha e Painel iguais. Na aba Rede, nenhum pedido com `/mesa`.
2. Ligar e abrir no meio de uma edição na ficha: o jogador vê o convite e não perde o que escrevia.
3. **Segredo:** com as ferramentas do navegador do jogador abertas, o Mestre rola escondido 3 vezes. Nenhum pedido novo e nenhum aviso `mesa` no canal. Depois, "Mostrar a todos" e a jogada aparece com a hora de agora.
4. Chamar Bia e Duda: só elas acendem. Ascensão com dois dados. Dado físico. "Agora não".
5. Desligar a internet do jogador no toque em "Rolar", ligar e tentar de novo: uma jogada só.
6. Aplicar 12 de dano, recarregar o Painel e desfazer.
7. Encerrar: a linha some e as prospecções continuam.

## 13. Achados e sugestões (nada disso está nos pacotes)
- **Versão nativa:** `ParticipanteConflito` e as etapas de renascimento também são lidos do banco por conversor e não estão na lista do `NativeHintsRegistrar`. Podem estar cobertos por outro caminho. Não testei. A nativa está parada; conferir se um dia voltar.
- **"Fora agora"** só se atualiza na próxima leitura da mesa. Um relógio para isso criaria pedidos sem ninguém rolar.
- **A dica da mesa aberta** pode ficar até 12 horas a mais quando o Mestre esquece de encerrar. Custa um pedido por abertura de ficha, e a tela percebe que fechou.
- **Memória do servidor e canal no site de verdade** (etapa 0 do plano) ainda não foram medidos. Fazer antes de publicar.

## 14. Perguntas ao dono (os pacotes já seguem a recomendação)
1. **O dano aplicado aparece para os outros jogadores na mesa?**
   a) Não. Só quem levou vê a vida mudar, como hoje. **(recomendada: não entrega a vida de NPC nem de colega)**
   b) Sim, "Bram levou 12".
2. **Com a mesa encerrada, o jogador pode reler as jogadas antigas?**
   a) Por enquanto só o Mestre tem o botão. **(recomendada: mesa fechada não muda nada na ficha)**
   b) O jogador também, com um botão no Diário. O servidor já fica pronto para isso.
