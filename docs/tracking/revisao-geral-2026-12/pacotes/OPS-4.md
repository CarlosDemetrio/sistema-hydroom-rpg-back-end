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

## Resultado 1 do teste nativo (24/12, execução 51648078142, main 0f01c91)
| | JVM | Nativa |
|---|---|---|
| compilar na Actions | 59 s | 8 min 16 s (pico 8,6 GB) |
| imagem | 187 MB | 104 MB |
| ligar com banco pronto (mediana de 3) | 14,92 s | **1,43 s** |
| ligar com banco vazio | 15,95 s | 1,84 s |
| memória depois da fumaça | 373 MiB | 131 MiB |
| fumaça | 7 de 7 | 2 de 7 |

Falha única por trás das cinco: `ConversionFailedException` de Object para byte[] ao gravar o contexto de segurança na sessão do banco; a serialização Java dessas classes não está registrada na nativa. "Schema diferente" é falso: só espaço no fim da linha, no comparador.

## Resultado 2 do teste nativo (24/12, execução 51654905723, 0fe036b)
JVM 7 de 7, com 174 chamadas. Nativa: 1,49 s contra 14,66 s, 128 MiB contra 375 MiB, schema igual; fumaça 3 de 7. A API sem sessão passou; falta uma classe na gravação do login: `java.util.Collections$UnmodifiableRandomAccessList`. O teste de descoberta não a viu porque ela tem `writeReplace`: nos bytes aparece outra classe no lugar dela.

## Resultado 3 do teste nativo (24/12, execução 51658691957, d8571e7)
Ensaio curto (2min28s de compilação): 12 de 13 atributos da sessão gravados e lidos; `atributo-0.ser` falhou com ExceptionInInitializerError, sem a causa no log. A nativa do app não compilou, por regra do ensaio. JVM passou. Próxima rodada: imprimir a causa completa e compilar o app mesmo com o ensaio falhando, para saber se o defeito é do app ou só do ensaio.

## Resultado 4 do teste nativo (24/12, execução 51660844667, ac71f8a = 961c298 sem os documentos)
Ensaio da sessão 7 de 7. JVM 7 de 7. Nativa 3 de 7, mas adiante das anteriores: login completa e a sessão grava. Falham `/usuarios/me` (500), 31 blocos da fumaça e o login após reiniciar. Causas no log:
1. 26 vezes: "Generation of HibernateProxy instances at runtime is not allowed when the configured BytecodeProvider is 'none'". Falta o aprimoramento das entidades na compilação.
2. `JogoContextoResponse[]` sem registro (vetor de DTO); procurar os outros vetores de DTO.
3. `Jogo.participantes` sem sessão em `GET /jogos/1`: provável consequência da 1, conferir.
4. `/actuator/health` 503 na nativa, 200 na JVM: causa não vista.
