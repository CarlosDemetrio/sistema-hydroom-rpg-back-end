# 3a · OPS-3 A · imagens no R2 pela API S3 (Alicate)

`fix/be-imagens-r2` 95241a83 contra `fix/revisao-geral`. Provado em cópia minha; a worktree do autor não foi tocada.

## AJUSTES (3 bloqueiam)

### Bloqueia

**1. Apagar tira o arquivo do balde antes de o banco confirmar.** `service/FichaImagemService.java:180-181`
O `apagarArquivo` roda dentro da transação, antes do `save` e do commit. Se a transação volta atrás, o registro continua ativo e o arquivo já sumiu: imagem quebrada para sempre.
Prova: `deletar` numa transação desfeita → registro ativo = 1, pedidos de apagar ao balde = 1.
Ajuste: apagar só depois do commit (mesmo mecanismo do `Eventos.publicar`, `afterCommit`), com teste de transação desfeita.

**2. Cada imagem aberta prende uma conexão do banco até o aparelho terminar de baixar.** `service/FichaImagemService.java:192-207`, `config/OpenInViewConfig.java` (exclusão só de `/api/v1/eventos`)
O pool de produção tem 3 conexões (`application-prod.properties:19`), com espera de 15 s. A entrega fala só da "transação durante a rede", mas é pior: o open-in-view segura a conexão também durante o envio ao celular.
Prova (conexões ativas, um pedido só): abrindo no R2 = 1; em cada pedaço mandado ao aparelho = 1; depois de terminar = 0.
Não está bom nem com poucos jogadores: a galeria tem até 20 imagens e o navegador pede várias ao mesmo tempo. Três downloads lentos, de um único celular em rede ruim, bastam para vida, login e o resto esperarem e falharem. É o mesmo problema já resolvido no canal de eventos.
Ajuste: tirar `/api/v1/fichas/*/imagens/*/arquivo` do open-in-view **e** abrir o R2 fora da transação (conferir acesso e pegar a chave numa transação curta; depois abrir). Só um dos dois não resolve. Teste: nenhuma conexão ativa ao abrir o arquivo e ao mandar os bytes.
Envio e exclusão também seguram uma conexão durante a rede (medido: 1 em cada). São raros; aceito como estão, ver sugestão a.

**3. Endereço do R2 mal digitado derruba o sistema inteiro.** `service/imagens/ImagensNoR2.java:56-66`
Só o começo `http(s)://` é conferido; `URI.create` lança no construtor e o Spring não sobe. O dono vai digitar isso à mão.
Prova em perfil `prod`: `https://`, `https://conta errada.r2...` e `https://<conta>.r2...` → não sobe (`URISyntaxException`).
Ajuste: endereço inválido cai no mesmo caminho do "sem configuração" (log sem o valor, envio 503), com esses casos no `semConfiguracao`.

### Não bloqueia, mas vale entrar no mesmo ajuste

**4. Erro interno do SDK pode ir para a tela.** `ImagensNoR2.java:94, 110, 124` pegam só `SdkException`.
Com quebra de linha no meio da chave, sai `IllegalArgumentException` com `Credential=<id da chave>... Signature=...`. O `GlobalExceptionHandler:316` devolve a mensagem de `IllegalArgumentException` ao cliente como 400 e a escreve no log. O **segredo não aparece** (conferido), mas o id da chave e a assinatura sim. Pegar também `RuntimeException`, sem repetir a mensagem.

**5. Imagem de ficha excluída dá 500; a lista dá 404.** `FichaImagemService.java:192-195`
Não vaza nada, só difere da lista. Buscar a ficha por `buscarFichaOuLancar(fichaId)` antes, como a lista faz.

### Sugestões
a. Envio que falha depois de guardar deixa arquivo órfão. Provado: título de 300 letras → 409, com o arquivo já no balde e sem pedido de apagar. Vale também para falha na miniatura (`:112-115`). Não gera registro sem arquivo. Dá para apagar no `afterCompletion` quando a transação volta atrás e validar o título (200) antes.
b. `FichaImagemService.java:210`: só `IOException` fecha o fluxo. Uma `RuntimeException` ao espiar o começo deixa aberto (provado com falha forçada: 0 de 1 fechado). Trocar por `IOException | RuntimeException`.
c. O envio carrega a imagem inteira na memória (`ArquivoDeImagem.de`, `getBytes`; até 12 MB por pedido). Já era assim com o Cloudinary e o pacote só pede fluxo na leitura.

## Os 8 pontos
| # | Resultado |
|---|---|
| 1 Acesso | **Passa.** Lista, arquivo e miniatura iguais para Mestre e dono (200); outro jogador, Mestre de fora, dono no NPC, banido, pendente, rejeitado, removido e jogo excluído (403). Imagem de outra ficha no mesmo endereço: 403, até para o Mestre. Sem login: 401. Diferença só no item 5 |
| 2 Tipo | **Passa.** Tipo pelos bytes no envio e de novo na saída; HTML, SVG ou vazio no balde saem como `application/octet-stream` com `nosniff` |
| 3 Segredo | **Passa** para o segredo: ausente do log e do erro com R2 respondendo 403 e com chave malformada. Ver item 4 para o id da chave |
| 4 Fluxo | **Passa.** Cliente que desiste: fluxo fechado em 23 ms e ligação com o R2 cortada, sem ler os 200 MB. HEAD, Range e Accept diferente: 3 de 3 fechados. Leitura sem imagem inteira na memória. Ver b |
| 5 Banco e balde | **Não passa** na exclusão (item 1). No envio não há registro sem arquivo (ver a) |
| 6 Conexão | **Precisa sair** na leitura (item 2) |
| 7 Sem variáveis | **Passa:** em `prod` só existe `ImagensNoR2`, nunca a pasta; sobe e o envio dá 503. Falha com endereço malformado (item 3) |
| 8 SDK | **Passa.** 2.61.7 é a última no Maven Central; sem Apache nem Netty baixados. Não procurei avisos de vulnerabilidade |

## Antes de publicar
- **O banco do servidor próprio provavelmente já tem a tabela antiga.** A virada foi feita com o código que ainda tinha `url_cloudinary` e `public_id` NOT NULL, e o `ddl-auto=update` não tira coluna. Nesse caso todo envio falha. Isso vem da leitura do código; não olhei o banco. Conferir as colunas e, com o ok do dono, aplicar o `DROP COLUMN` da entrega.
- Confirmar `SPRING_PROFILES_ACTIVE=prod` e as quatro `R2_*` chegando ao container no Coolify. O `docker-compose.prod.yml` não repassa as `R2_*`.
- Nada foi testado contra o R2 de verdade, nem pelo autor nem por mim.

## Testes
Uma execução pela fila: `ArquivoDeImagemMvcTest`, `ImagensNoR2Test`, `FichaImagemServiceIntegrationTest` (34) mais 8 sondas minhas. 42 executados, 0 falhas; as sondas só medem e imprimem, então verde nelas não quer dizer aprovado. Não rodei `MultipartLimiteTest`, `ForaDoJogoIntegrationTest`, `LigacaoEventosTest` nem a suíte geral. Log: `/private/tmp/claude-501/s/097339375182/scratchpad/ops3.log`; sondas em `/private/tmp/claude-501/s/097339375182/scratchpad/copia/src/test/java/br/com/hydroom/rpg/fichacontrolador/` (`controller/SondaImagensMvcTest.java`, `service/SondaR2Test.java`).
