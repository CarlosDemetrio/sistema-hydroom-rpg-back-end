# Guarida · item 1 do FE-57 (conta bloqueada)

## Commits (sem push)
- Servidor, fix/be-aprovar-papel (wt-be35): 0f5b492d
- Tela, fix/fe-sem-acesso (wt-fe57): e2cb9c4

## O que faz
- Login de banido: /login?error=conta_banida. Outras falhas: error=true, sem texto da exceção.
- Sessão aberta: 401 com o formato atual + "codigo":"CONTA_BANIDA", sessão invalidada.
  A chamada seguinte é um 401 sem corpo, como o de sessão vencida (sem mudança).
- Tela: encerra a sessão local, apaga `sessao:<usuario>:*`, abre a entrada com "Sua conta foi
  bloqueada pelo administrador.", sem toast. Se um 401 comum chegar antes, o toast é retirado.

## Checks
- Servidor, uma execução: SessaoJdbc 9, ContaPendente 10, UsuarioAdmin 8, CustomOAuth2 10, 0 falhas.
- Tela, uma execução: 7 arquivos, 224 testes ok; tsc do app sem erro. Suíte geral não rodada.
- Escrevi os testes antes do código, mas não os rodei falhando (uma execução só de cada lado).
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum
- Tela a 390 px, claro e escuro (guarida-prints/11-*): o 401 foi SIMULADO no navegador (o jar da
  8091 não tem o código novo); entrar de novo abriu Jogos. Servidor da 4217 encerrado.

## Tempo real (só relato; li o código, não exercitei)
- Banir NÃO fecha o canal SSE já aberto. CanalEventos não tem como fechar por conta.
- O banido deixa de receber eventos de jogo (findAprovadosParaEventos o exclui), mas o pulso
  continua, e um evento "participantes" sobre ele ainda é enviado ao e-mail dele.
- O canal dura até 55 min; ao reabrir, leva o 401. O pulso não passa pelo filtro.

## Junção com fix/fe-tempo-real
- git merge-tree acusa conflito em ficha-detail.component.ts e jogos-disponiveis.component.ts
  (vêm dos commits do FE-57, não deste). auth.service e interceptor juntam sozinhos.
- Lá já existe a chave `usuarioId`; usei a mesma. Depois da junção, a minha gravação dela em
  setCurrentUser fica repetida (mesmo valor) e pode sair.

## Fica descoberto
- Banido que só descobre pelo LOGIN (a sessão já tinha vencido): o redirecionamento não diz quem
  é, então a fila no aparelho não é apagada e seria enviada se for desbanido e entrar. Apagar
  "a de quem usou por último" poderia destruir a fila de outra pessoa; não fiz.
