# Revisão 3a da publicação na Cloudflare (723f8df..f5a9380): AJUSTES. Revisor - Aldrava, 24/12
1. **Grave.** Sessão que não desserializa trava a pessoa fora do sistema, até no login e no sair (500 em tudo, cookie de 30 dias). Virar sessão sem login: springSessionConversionService cujo desserializador devolve null e registra aviso. Teste em SessaoJdbcIntegrationTest: bytes estragados, /usuarios/me 401, /oauth2/authorization/google 302, login completo funciona.
2. **Médio.** container.ts:21-28: segredo ou endereço trocado não chega ao container ligado (depois de restaurar uma cópia, grava no banco antigo). Label com o hash das variáveis no start(); reiniciar quando diferir. Teste em container.test.ts. README: o administrador só vale na partida seguinte ao primeiro login; como reiniciar.
3. **Médio.** worker.ts:33-36: 503 com Retry-After só quando a falha é na partida; pedido já entregue dá 502 sem Retry-After, para ninguém repetir gravação. container.ts:24: signal(15), esperar poucos segundos, depois destroy().
4. Menor. scripts/backup/copiar.sh:15: "|| true" dentro do $( ) do grep -c, para a mensagem de cópia sem tabelas aparecer.
5. Antes da primeira publicação: medir memória com carga (criar jogo e fichas, recalcular, pedidos em paralelo); manter 2 GiB. Repetir a restauração com um jogo e fichas de verdade.
6. A esteira roda a suíte inteira do front: enquanto houver falha antiga, ela não publica. A suíte geral é do Orquestrador, no fim.
A tela (FE-6A, OPS-E) só repete sozinha: leitura, 503 de partida, ou ação da Sessão, que tem id e vale uma vez.
