# 3a · BE-26 · 5fd731e (fix/be-aprovacao; 657a4b2 + d0d7ad6 + merge da fix/revisao-geral)

**APROVADO.** No que depende do código do back, pode integrar. Dois ajustes foram pedidos na revisão e estão corrigidos.

## Corrigido
| Achado no 657a4b2 | Agora |
|---|---|
| **Grave:** quem entrasse com o e-mail do administrador sem confirmação do Google ficava pendente, mas a mesma sessão virava ADMIN quando o dono verdadeiro entrasse. Provado: a lista de usuários abriu com 200. | O login é recusado antes de buscar ou criar conta (`CustomOAuth2UserService.java:61`). |
| **Médio:** com dois administradores, um conseguia se rebaixar. | 409 (`UsuarioAdminService.java:58`), com teste usando dois ativos. |

## Conferido
- **Barreira:** nega por padrão. O teste do pacote percorre todas as rotas mapeadas. Tentei mais 14 endereços com conta pendente (truques de caminho, métricas, documentação da API, rotas antigas de usuário): todos 403 ou 400. Alterar o próprio perfil e sessão sem conta no banco: 403.
- **Lista liberada:** só `/usuarios/me` (nome, e-mail, status), sair, saúde, login e erro.
- **Administrador da configuração:** já nasce ATIVO e ADMIN no primeiro login, com e-mail confirmado.
- **Aprovar e recusar:** valem no pedido seguinte. Pendente promovido a ADMIN continua barrado até ser aprovado.
- **Último administrador ativo:** protegido. Administrador banido não conta.
- **Merge:** limpo. O que o BE-27 fez no `SecurityConfig` continua lá.

**Rodei no 5fd731e:** minha sonda, `ContaPendenteIntegrationTest` e `SessaoJdbcIntegrationTest`, todos verdes. **Não rodei** a suíte completa, Postgres nem a imagem nativa.

## Não bloqueia
1. **`email_verified` ausente ainda entra** (`CustomOAuth2UserService.java:61`). Fica pendente, mas pode assumir uma conta existente pelo e-mail, e o `AdminSeedRunner` promoveria essa conta se o e-mail estiver na lista. O Google costuma enviar o campo, então o risco é baixo. Sugiro trocar por `!Boolean.TRUE.equals(emailVerificado)`: uma linha, mais o ajuste dos testes que não mandam o campo.
2. **Documentação desatualizada:** `infra/cloudflare/PUBLICAR.md:36` e `README.md:25` dizem que o administrador só vale na partida seguinte. Agora vale no primeiro login.
3. **A saber:** banir quem está em `app.admin.seed-emails` só dura até o servidor reiniciar. Para tirar de vez, tirar o e-mail da configuração. Segue o pacote.

## Antes de publicar
- **FE-50 junto:** o back sozinho já devolve 403 `CONTA_PENDENTE`, e o front precisa da tela de espera e do botão de aprovar. Não revisei a FE-50.
- **Segredo `APP_ADMIN_SEEDEMAILS`** com o e-mail do dono: sem ele, ninguém consegue aprovar ninguém.
- **Banco vazio:** banco criado antes deste commit recusa conta PENDENTE.
