# 3a da ficha, ajustes · fix/fe-ficha-casca, ponta 7d1b507

**APROVADO.** Os 5 ajustes estão feitos; cores (90183b9, 567aff7) e topo sem sticky (1356eed) sem ressalva. Merges bed266e e 7d1b507 sem conflito resolvido à mão.

- 1 (8a66a02): certo. Refazer o painel só quando o diálogo salva é melhor que o que pedi.
- 2 a 5 (d2de04c, 62f4dc3, fc70ae4, 620b323): certos; erro atrasado confere o id.
- --app-vida e --app-essencia existem nos dois temas (theme/temas/escama.ts).

Sobras pequenas, não bloqueiam:
- Fechar o diálogo antes da resposta do salvar ainda deixa o painel lateral velho (o Arremate já avisou). Se quiser fechar de vez: em `drawerVisibilidadeAberto` passar de true para false, incrementar `versaoVisibilidade` não basta (pode ler antes de gravar); o certo seria o filho avisar sem depender de estar montado. Deixaria como está.
- "Restaurar vida e essência": o commit chama de reversível, mas a confirmação diz "Não dá para desfazer". Só a cor mudou; o texto continua correto quanto à ação.

Não rodei testes nem abri a tela: li os commits; o Arremate relata ficha-detail 31/31, sessão 25/25 e build. Sem conferência no tema claro (nem dele nem minha): vale para o 3b.
