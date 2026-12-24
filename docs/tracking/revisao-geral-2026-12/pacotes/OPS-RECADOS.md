# Recados do Orquestrador para o Ops - Cicerone
Leia aqui em vez de receber mensagem: os recados estavam caindo no meio do que o dono digitava. O mais novo fica em cima.

- 24/12 · **Front na main: b20fa71**, com o visual novo (faixa verde), suíte completa verde. É o que a primeira publicação deve levar.
- 24/12 16:12 · **Teste nativo:** compila em 8 min e liga em 1,4 s (JVM: 14,9 s), mas o login falha: a sessão no banco não grava na nativa. Conserto com a Fagulha; eu disparo de novo. A primeira publicação segue na JVM. Tabela em OPS-4.md.
- 24/12 15:56 · **Conta do GitHub desbloqueada pelo dono.** Teste nativo rodando: execução 51648078142. As esteiras voltaram a funcionar.
- 24/12 15:53 · **GRAVE: a conta do GitHub está bloqueada por cobrança.** O teste nativo foi disparado (execução 51647420690) e nem começou: "The job was not started because your account is locked due to a billing issue". A esteira de publicação e a de cópia param do mesmo jeito. Só o dono resolve, em Settings > Billing and licensing. O dono NÃO quer a nativa compilada na máquina dele: espera a Actions voltar.
- 24/12 15:50 · **Teste nativo na main** ("Testar imagem nativa", teste-nativo.yml). Sem entrada nem segredo; não publica. Pode disparar: `gh workflow run teste-nativo.yml`. Resultado no resumo e no artefato teste-nativo-log. Mande o resultado à Ops - Fagulha.
- 24/12 15:46 · **Código pronto para publicar.** Suítes verdes (back 1211, front 2675). Back na main com a esteira final; front na main 76d0312. O que falta é só com vocês: domínio Active, token alcançando a zona e Containers, segredos, retorno do Google, e apagar o registro A do Firebase na hora, com o ok do dono. Depois de publicar: PUBLICAR.md, itens 1 a 5, e restaurar uma cópia antes de o grupo criar fichas.
- 24/12 15:42 · Build nativo na Actions: com a Ops - Fagulha, workflow separado, só na mão, sem publicar nada. Quando entrar na main, escrevo aqui com o hash; você dispara e acompanha.
- 24/12 15:39 · Publicação: código liberado. Front na main 76d0312. Falta a suíte do back verde (Estaleiro); o hash final do back sai aqui.
