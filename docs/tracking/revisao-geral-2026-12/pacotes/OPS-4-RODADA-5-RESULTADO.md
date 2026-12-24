# Fagulha · rodada 5 (execução 51668422833, 8544c48)

**Nativa 7 de 7**, schema igual ao da JVM. A execução ficou vermelha só pelo comparador: `racas listar` diferia na ordem de duas raças empatadas e nos ids dos bônus (mesmos dados).

| (Actions, amd64) | JVM | nativa |
|---|---|---|
| partida até o health (mediana de 3) | 10,96 s | 1,13 s |
| primeira partida, banco vazio | 11,65 s | 1,45 s |
| memória depois da fumaça (limite 2 GiB) | 375 MiB | 133 MiB |
| imagem | 187 MB | 106 MB |

**Próximo passo:** comparador corrigido (conferido nas respostas gravadas: 0 diferentes); teste-nativo.yml agora só compila e guarda a imagem. Enviado a origin fix/ops-partida: 0400790 (avanço simples, hashes conferidos). Rodada 6 (51670220742) disparada; a fumaça roda aqui sobre a imagem baixada (amd64 emulada: partida não vale como medida).

**Fora desta fumaça:** saída com TLS na nativa (Neon verify-full, Google, Cloudinary) não é testada. O ensaio nativo da sessão saiu junto (exigiria compilar aqui); o login e a sessão continuam cobertos pela fumaça.
