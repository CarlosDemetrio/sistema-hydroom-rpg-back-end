# Zênite · 3a de acesso (FE-57, FE-60, BE-35, BE-36)

**Servidor 0f5b492d: APROVADO.** **Tela e2cb9c4: AJUSTES** (1 bloqueio próprio + a junção).

## Bloqueia (tela)
1. **Texto digitado some sem aviso (item 6, lido no código).** `perderAcesso` chama `limpar()` (features/jogador/pages/ficha-detail/ficha-detail.component.ts, `perderAcesso`), que destrói o editor do diário com o que estava escrito. A tela só lista a fila da Sessão. Qualquer 403 dispara, inclusive o do próprio "Salvar". Ajuste mínimo: se havia editor com mudança, dizer que o texto não foi salvo (ou guardá-lo para copiar).

## Item 8: junção com fix/fe-tempo-real (2b0041c)
Três conflitos agora: ficha-detail, jogos-disponiveis e **error.interceptor**.
- ficha-detail e jogos-disponiveis: ficar com os dois lados (imports juntam sozinhos).
- **error.interceptor: o bloco do 403 do FE-57 tem de vir ANTES de `if (skip || calada)`**, avisando com `skip || calada ? () => {} : toast`. Se o retorno "calada" vier antes, a releitura do canal nunca chama `AcessoNegadoService` e a tela "você não participa" não aparece.
- `relerDeFora`: no 403 "não participa" não marcar `sem-acesso`; deixar `conferirAcesso` decidir. Sonda (keep-both com 09e87ce): pendente acaba em `saiu` com `aguardando=false`, lendo "não participa mais", porque a ficha é zerada antes de a sonda responder. 249 testes passam, só a sonda falha.
- `tempo-real.service.ts:215` e `regras-jogo.service.ts:169`: não chamar `expirarSessao`/navegar se `auth.bloqueada()`.
- **O canal consome o código do banido.** A reconexão de `/eventos` passa pelo filtro, que invalida a sessão e responde `CONTA_BANIDA`, mas o EventSource não lê corpo. O `/me` seguinte vem 401 comum: "sessão expirada" e a fila fica no aparelho. Ajuste no servidor: em `/api/v1/eventos` responder 401 sem invalidar.
- `setCurrentUser`: a ordem fica certa (`conferirDono` antes da gravação da chave); a gravação repetida pode sair.

## Itens
1. OK. Só ADMIN (classe), só PENDENTE→ATIVO, só MESTRE|JOGADOR (ADMIN = 400), `tipoUsuario` intocado.
2. OK. 401 com o formato já usado mais `codigo`; sessão invalidada; no endereço só `conta_banida` ou `true`; sem laço. Escopo do Google é profile,email, então o serviço que lança `user_banned` é o usado.
3. OK: sessão vencida comum segue igual.
4. Outra pessoa: OK (a fila é apagada por id; o id de reserva é o último que entrou). Banido que só descobre no login mantém a fila, e ela sai sozinha se for desbanido: limite declarado, **o dono decide**.
5. OK para banido (um aviso, na entrada) e para a ficha. Outras telas seguem como antes, um toast por 403.
6. Ver bloqueio 1.
7. Tela nova + servidor antigo: escolher Mestre aprova como **Jogador, calado**. Publicar o servidor primeiro. Banido no antigo se comporta como hoje. Servidor novo + tela antiga: sem quebra.

## Sugestões
- Pendente que abre a ficha do zero (sem estado da Sessão no aparelho) não tem `jogoId` e lê "não participa mais", não "aguardando o Mestre".
- `includes('não participa')` amarra a tela ao texto do servidor; um `codigo` seria mais firme.
- Conferir `role` na resposta da aprovação e avisar se não for o escolhido.

## Checks
Servidor: 4 classes, 37 testes, 0 falhas. Tela: uma execução na junção com 09e87ce, 10 arquivos, 249 ok e 1 falha (a minha sonda). Não rodei a junção com 2b0041c (só o merge, para ver os conflitos), tsc, lint, build nem a suíte. Worktrees intocadas.
