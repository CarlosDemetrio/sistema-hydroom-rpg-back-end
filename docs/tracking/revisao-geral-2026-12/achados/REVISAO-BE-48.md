# Sentinela · tratamento de erro do servidor · d6742333

**Nenhuma brecha grave. Nada de segurança impede publicar hoje.** Não achei entrada sem permissão, dado de outra pessoa nem segredo saindo em resposta.
O que não deve ficar de fora da publicação é o conserto da lista do banco (BE-47, itens 1 a 4): sem ele, conta nova não entra.

**O BE-47, itens 5 a 8, não basta como está escrito.** Faltam os três pontos abaixo.

## O que falta no BE-47

**1. Com o banco fora, o `/error` novo não aparece para quem está logado.**
A página de erro também passa pelo filtro de sessão, que consulta o banco e cai de novo. Sai a página do Tomcat ("HTTP Status 500", em inglês), até para quem pediu JSON, depois de 45 s. Ela não mostra texto interno.
- Correção provada: `spring.session.servlet.filter-dispatcher-types=request,async`. O mesmo pedido passou a chegar ao `/error`, em 15 s.
- O teste do item 8 precisa ter **cookie de sessão válido e banco parado**. Exceção lançada num filtro qualquer não pega este caso.

**2. O "erro completo no log, sem e-mail" se contradiz.**
Quando o banco recusa uma gravação, a mensagem do PostgreSQL traz a linha inteira: e-mail, nome e id do Google. No login recusado, isso apareceu 5 vezes no log. Numa importação recusada, saiu também o texto escrito pelo Mestre.
- Correção provada: `?logServerErrorDetail=false` no endereço do banco (com `&` se já houver `?`). De 5 foi para 0, e o motivo da recusa continua no log.
- O PostgreSQL grava o mesmo no log dele: `log_error_verbosity=terse` (não testei).

**3. O item 5 fala só em "erro do banco", e há outros.**
Conta do Google sem nome dá Whitelabel no login, e a falha é de validação, não do banco. Pelo código, o mesmo vale para nome com menos de 2 letras e foto com endereço acima de 500 letras. A pessoa nunca consegue entrar.
- Correção: tratar qualquer exceção do login. Melhor ainda, usar o e-mail quando faltar nome e ignorar a foto longa.

## Outros achados, por gravidade

| Gravidade | Achado | Correção |
|---|---|---|
| Baixa | Sem `FRONTEND_URL`, o servidor sobe normalmente, o login manda a pessoa para `https://seu-dominio.com`, e esse site ganha permissão para chamar a API com a sessão dela. Provado | Em `application-prod.properties`, tirar o endereço de exemplo de `app.frontend.url` e `app.cors.allowed-origins`, e recusar a partida se faltar |
| Baixa | Todo login grava o e-mail no log, em três linhas ou mais (`CustomOAuth2UserService`: 58, 71, 77, 88, 102, 112). Há outros em `AuthController` 101 e 150, `UsuarioAdminController`, `UsuarioAdminService`, `FichaService` 483 e `FichaAnotacaoService` | Trocar por id da conta |
| Baixa | Qualquer conta liberada, mesmo Jogador, lê `/actuator/prometheus` no servidor. O Worker não repassa esse caminho; falta saber se `api.hydroon.com.br` repassa | Em prod, expor só `health` (provado: vira 404 e a checagem de saúde continua) |
| Baixa | O limite de pedidos acredita em `X-Forwarded-For` e `X-Real-IP`: trocando o valor, o limite recomeça | O porteiro tem de sobrescrever os dois com o IP real. Não vi a configuração dele. Depois, tirar a leitura manual em `RateLimitFilter.getClientIP` |
| Baixa | Depois de sair, um canal ao vivo que continue aberto ainda recebe avisos (jogo, ficha, frase curta), até 55 min. O navegador costuma fechar ao trocar de página | Fechar o canal da sessão no logout, sem derrubar os outros aparelhos |
| Mínima | `IllegalArgumentException` devolve `getMessage()`: `page=-1` responde "Page index must not be less than zero" (só administrador). Fórmula inválida mostra a frase em inglês da biblioteca. Upload repete o tipo de arquivo enviado, dentro de JSON | Mensagem fixa para esse tipo; exceção própria para as mensagens nossas |
| Mínima | `app.jwt.secret` tem valor padrão público, mas **nenhum código usa** | Apagar as duas linhas `app.jwt.*` |

**Não é segurança, mas confunde:** respondem 500, e deviam ser 400, a importação com nome vazio, texto longo demais ou item nulo e o upload com corpo cortado. "Jogo não encontrado" ao editar sai como 400, não 404.

## O que está certo

| Ponto | Prova |
|---|---|
| Texto interno na resposta | JSON quebrado, tipo errado, integridade, corpo cortado, importação e envio sem R2: sem SQL, tabela, classe ou pilha. A falha do R2 li no código: mensagem fixa |
| Transação pela metade | Importação que falha depois de criar um gênero: nada ficou. Envio de imagem recusado: nenhum registro |
| Login que falha | Sessão não fica logada (401 em todos os casos). O segredo e o token do Google não estão na sessão gravada |
| Conta criada e sessão que falha | A conta fica PENDENTE e o login seguinte funciona. Não libera ninguém |
| Aprovação de conta | Pendente só vê o próprio status; 9 caminhos alterados foram recusados |
| Falha do banco | Fecha: ninguém passa. Pelo código, `@authz` e limite de pedidos também não têm caminho que libere em erro |
| Conta bloqueada | Canal fecha na hora (novo nesta versão) e o login é recusado |
| Cookie | `Secure; HttpOnly; SameSite=Lax`, e muda ao entrar |
| Log | Zero segredo, token, cookie, `code` ou `state` |
| Redirecionamento | O destino vem só de `FRONTEND_URL`; `REDIRECT_URL` é lido, mas ninguém grava. Host falso muda o endereço de volta enviado ao Google, que só aceita os cadastrados |
| Site de fora | CORS recusa (403) |
| Senha padrão do banco | Não vale em prod: usa `DB_USERNAME` e `DB_PASSWORD`, sem valor padrão |

## O que está no ar (033ab2f2)
Comparei só o código: login, configuração de segurança, filtros e propriedades são iguais aos de d6742333. Os achados valem para lá também. O fechamento do canal de conta bloqueada ainda não está no ar.

## Ordem sugerida
1. **Hoje:** BE-47, itens 1 a 4.
2. **Se der, no mesmo pacote:** os três pontos do começo; os dois primeiros são uma linha de configuração cada.
3. **Depois:** a tabela.

Conferir no painel: `FRONTEND_URL` preenchida e perfil `prod` ativo. Sem o perfil, o cookie perde o `Secure` e o log passa a DEBUG.

## Como testei
Jar montado de d6742333, perfil prod, PostgreSQL 16 e Google falso, tudo meu e já derrubado. Nenhuma requisição ao site no ar. Não rodei a suíte nem testei R2 de verdade, imagem nativa, porteiro ou túnel. Quando olhei, o BE-47 só tinha a parte do banco, sem commit: não revisei o código dos itens 5 a 8.
Sondas: `/private/tmp/claude-501/s/169191033108/scratchpad/` (`p1.py`, `p2.py`, `p3.py`, `p5.py`, `p6.py`, `subir.sh`, `subir2.sh`, `google.mjs`).
