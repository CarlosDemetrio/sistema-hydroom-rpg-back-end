# PACOTE OPS-4 · Primeiro acesso quase instantâneo (dono, 24/12)
**Objetivo:** o container continua dormindo sem uso, e quem abre o app quase não espera. Não trava a primeira publicação.
**Não mudar:** container dorme após 15 min, uma instância, 2 GiB, regras do sistema, esteira só manual.

A. **Front (Rastelo, com a OPS-E).** Ao abrir qualquer tela, inclusive a de entrar, uma leitura leve ao servidor, sem esperar resposta nem mostrar erro. A tela já vem do Worker na hora: o servidor acorda enquanto a pessoa toca em "Entrar". Só ao abrir o app ou voltar a ele depois de 15 min; nunca em intervalo, para não manter o servidor nem o banco acordados.
B. **Medir (Fagulha).** Partida em etapas: container, JVM, Spring, banco acordando (Neon também dorme), primeira resposta. Os 23 s medidos são amd64 emulado no Mac: não servem de referência. Medir aqui sem emulação para comparar opções; o número de verdade sai da primeira publicação.
C. **Cache AOT do Java 25 (Fagulha).** Cache de classes gerado numa rodada de treino na construção da imagem, mais o AOT do Spring se compensar. Treino com banco descartável, nunca o de produção. Conferir se vale com a CPU de destino (amd64). Ver também o que atrasa a partida: validação do schema pelo Hibernate, varreduras, inicializações que podem ser tardias.
D. **Imagem nativa GraalVM (Fagulha), experimento separado.** Dockerfile.native, profile native e NativeHintsRegistrar já existem, e a esteira antiga publicou nativa em abril; o estado atual nunca foi validado (sessão no banco, fórmulas exp4j, tempo real, ddl-auto). Só depois de C medido e com a máquina livre: a construção usa muita memória. Aprova só com o roteiro de fumaça inteiro verde e a imagem JVM mantida como volta.
   **Dono, 24/12:** testar já na GitHub Actions, workflow só manual (teste-nativo.yml), sem publicar.
**Pronto quando:** tabela com tempo por opção (3 partidas cada), recomendação e o que muda no Dockerfile. A troca da imagem publicada passa por revisão e pelo ok do dono.

**Regra do dono (24/12):** nada de compilar a imagem nativa na máquina dele. Só na GitHub Actions, que está parada por cobrança na conta.
