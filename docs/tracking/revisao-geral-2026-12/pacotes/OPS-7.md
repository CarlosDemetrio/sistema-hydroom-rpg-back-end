# PACOTE OPS-7 · Trocar o container publicado para a imagem nativa
**Dono (24/12):** "então bota agente para terminar logo a merda do native". Motivo: custo e primeiro acesso rápido.
**Objetivo:** quando a nativa passar 7 de 7 na Actions, publicar com ela ser uma escolha na esteira, com volta fácil para a JVM.
1. `deploy-cloudflare.yml`: entrada `imagem` (jvm | nativa), padrão `jvm`. A nativa só é publicada se a fumaça do teste nativo passar na mesma execução, sobre a mesma imagem.
2. Tamanho do container por imagem: propor memória e CPU da nativa a partir de `memoria.txt` das rodadas, com folga para importação de configuração e cinco usuários. Mostrar a conta por mês nos dois casos.
3. Partida: conferir tempos de espera do Worker (prontidão, reentrega) para uma partida de 1 a 3 s.
4. Volta: passo a passo no PUBLICAR.md para retornar à JVM.
**Não fazer:** publicar, disparar esteira, compilar nativa na máquina do dono, publicar por push, mexer nas esteiras antigas.
**Testes:** os do Worker, tipos e dry-run.
