# Guarida · ajustes da revisão de acesso (Zênite)

## Commits (sem push)
Servidor, fix/be-aprovar-papel (wt-be35)
- b6f951fb  1) canal de eventos não consome o código do banido
Tela, fix/fe-sem-acesso (wt-fe57)
- 82b2551   2) texto do Diário não some quando o acesso cai
- 59eb48a   3) merge da fix/fe-tempo-real (2b0041c)
- f0dedfc   4) aviso quando o papel aprovado não é o escolhido

## Junção, como o item 8 diz
- ficha-detail e jogos-disponiveis: os dois lados.
- error.interceptor: 403 antes do retorno silencioso; silenciosa conta para o acesso e não avisa.
- relerDeFora: "não participa" deixa a sonda decidir (sonda da revisora virou teste).
- tempo-real e regras-jogo: banido não passa por expirarSessao.
- auth.service: saiu a gravação repetida da chave; uso a `usuarioId` de lá.
- Envio silencioso de foto (fe-imagens-r2): teste no interceptor com POST calado, 403 e 500 sem
  toast. A galeria de lá não está nesta branch, então o componente dela não foi exercitado.

## Checks
- Servidor: o teste novo falhou sem a correção; depois SessaoJdbc 10, ContaPendente 10,
  UsuarioAdmin 8, CustomOAuth2 10, 0 falhas. (Foram duas chamadas do mvnw numa só vez de fila.)
- Tela: uma execução, specs mexidos + os que a junção trouxe mudados: 20 arquivos, 252 ok.
  Os testes novos da tela não foram rodados em vermelho. Suíte geral e build não rodados.
- tsc do app sem erro; eslint 0 erros, 46 avisos.
- jev-gate (base e2cb9c4): DECISAO=ESCOPO REVISAO=OPUS RISCOS=permissao (escopo 0.73). O diff
  medido inclui a junção inteira (2209 linhas), pedida no item 3; não rodei de novo para
  trocar o veredito. Vale revisão Opus da junção.
- Tela 390 px, claro e escuro (guarida-prints/12-*): texto digitado, gravação recusada (403
  SIMULADO no navegador), bloco "Este texto não foi salvo" e Copiar colando título e texto.
  Aviso de papel só em teste. Servidor da 4217 encerrado.

## Limite
- O texto fica só na tela: recarregar ou sair dela descarta.
