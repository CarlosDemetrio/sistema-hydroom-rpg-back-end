# Guarida · FE-57 e FE-60 (com BE-35)

## Onde está
- Tela: fix/fe-sem-acesso (wt-fe57), HEAD 5db358c, sem push
  - ce7cf54 item 6 · 3046803 itens 3, 7 e 8 · 4bd60ca item 9 · 5e668c3 item 2
  - 699a3e8 item 4 · c3cedd6 item 5 · 85f2ce9 merge de 0453a4e (sem conflito) · 5db358c FE-60
  - diff 0453a4e..HEAD: 22 arquivos, +400 −29
- Servidor: fix/be-aprovar-papel (wt-be35), 73ebeb4c, 3 arquivos, +72 −1, sem push

## Item 1: NÃO construído, falta resposta do servidor
- No login, qualquer falha redireciona para /login?error=true (SecurityConfig, failureHandler).
  Falta o motivo, ex.: /login?error=user_banned (CustomOAuth2UserService já lança "user_banned").
- No meio do uso, RefreshAuthoritiesFilter responde 401 sem corpo, igual a sessão vencida.
  Falta, ex.: {"codigo":"CONTA_BANIDA"} nesse 401. Só a primeira chamada leva o código,
  porque a sessão é invalidada nela; a tela precisa guardar o que veio.
- Enquanto isso: banido que tenta entrar lê "Não foi possível entrar."; no meio do uso segue
  "Sua sessão expirou", e a ação em fila no aparelho é reenviada ao voltar a entrar.

## Checks
- Specs mexidos (+ app.spec e cálculo), numa execução: 14 arquivos, 367 testes ok.
  calculo-ficha.casos precisa de CASOS_CALCULO nesta worktree (caminho do back).
- Servidor: ContaPendente 10 + UsuarioAdminController 8, 0 falhas.
- tsc do app sem erro; eslint 0 erros, 26 avisos. tsc dos specs acusa erros em arquivos
  que não toquei (ficha-business, step-identificacao, habilidades-config).
- Suíte geral não rodada (é sua). app.navegacao.spec usa guard e interceptor e ficou de fora.
- jev-gate: a 1ª passada (sem critérios, só o pacote FE-57) deu RETRY "SEM PROVA", escopo 0.62.
  Com os dois pacotes, critérios e log completo: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum

## Tela (390 px, claro e escuro; prints em guarida-prints/)
Front meu na 4217 contra a 8091, login 8099, jogo 17 "GUARIDA FE57".
- Banido com a ficha aberta: mensagem única; reaberta: faixa "Não foi salvo", vida inalterada.
- Aba Mochila banido, recarregar (aviso em Jogos), pendente: ok. Sem erro de página nem rolagem lateral.
- Login com erro: ok. Selo, Desbanir e diálogo de aprovar: com a lista de contas SIMULADA no
  navegador (não há conta pendente nas 4 do login falso, e o jar da 8091 não tem o BE-35).
- A 8091 só aceita Origin da 4211: meu proxy reescrevia o Origin. Sem isso o POST da Sessão
  volta "Invalid CORS request".
- Limpo: jogo 17 apagado (204), servidor da 4217 encerrado.

## Para revisar
- Publicar o servidor antes (ou junto) da tela do FE-60: um back antigo deve ignorar novaRole
  e aprovar como Jogador mesmo tendo escolhido Mestre (não testei).
- Textos novos, confirmar: "Na hora do envio: <motivo>" (faixa reaberta); "Não foi salvo: …" na
  tela de quem saiu (mantém o aviso que o QA já tinha aprovado); "Quando o Mestre aprovar sua
  entrada, a ficha volta a abrir."; aviso em Jogos.
- Os dois specs antigos "aprovar sem confirmar" foram atualizados: o FE-60 muda isso.

## Sugestão (não feita)
- Com vários jogos, reabrir o endereço da ficha sem jogo escolhido cai em Jogos (já era assim).
