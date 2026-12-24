# Fagulha · OPS-4, rodada 5 pronta

**Hash: 8544c48** em fix/ops-partida-4 (worktree wt-n4), sobre ac71f8a. Não disparei nada.

## As quatro causas
1. Proxy do Hibernate: hibernate-maven-plugin (org.hibernate.orm, 7.2; é o sucessor do enhance-maven-plugin) SÓ no perfil native. Lazy ligado, rastreio de mudança desligado. Nenhuma entidade mudou.
2. Vetores de DTO: todos os DTOs e os vetores deles registrados por varredura do pacote dto.
3. participantes sem sessão: o AOT do perfil native passava spring.jpa.open-in-view=false e congelava isso; a JVM publicada usa o padrão (ligado). Tirei o argumento. (Causa lida no pom; não era o proxy.)
4. Health 503: na simulação é a prontidão ainda não declarada logo após a partida (readinessState OUT_OF_SERVICE, 200 em 0,6 s). A fumaça agora espera até 30 s e mostra o corpo. Na nativa de verdade ainda falta confirmar.

## Defeito novo, achado antes da Actions
ClasseConfiguracaoService e RacaConfiguracaoService repetiam campos injetados da classe mãe; a injeção do AOT só preenche o da filha. Alterar uma classe daria 500 na nativa. Removi as repetições (2 campos da mãe viraram protected) e há teste que impede a volta.
Isso toca código que a JVM também roda, sem mudar comportamento.

## Verificado
- Suíte inteira com entidades aprimoradas e sem gerador de proxy: 1219 testes, 0 falhas, 2 pulados. Controle: sem aprimorar, os testes de ficha dão o erro de proxy.
- Ensaio na JVM, jar normal x "nativa simulada" (perfil native, AOT ligado, sem proxy): 7/7 nas duas, 174 chamadas, schema igual.
- Única diferença era a numeração dos bônus de raça padrão (Map sem ordem); o comparador passou a ignorar isso (conferido sobre as respostas gravadas: 0 diferentes).
- Novo: ./mvnw clean test -Pnative -Dsimular.nativa=true roda a suíte nessas condições.

## Não verificado
- Compilação e execução nativas (só na Actions): a simulação não cobre reflexão nem serialização faltando.
- Documentação: o site do Hibernate respondeu 526; usei o guia no repositório oficial (branch 7.2) e o descritor do plugin. A doc do Spring Boot 4 que li não fala de aprimoramento.
- Porteiro também edita o teste-nativo.yml; conferir no merge (não mexi nele nesta rodada).
