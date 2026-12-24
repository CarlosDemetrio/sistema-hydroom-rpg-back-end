QA - Periscópio · FE-50 aprovação de contas · PASSA, com 1 decisão pendente do dono. 390 px, claro e escuro.

AMBIENTE (diferente do pedido): a 8099, mesmo reiniciada, só tem 4 contas fixas. Para criar qa-periscopio-N subi uma cópia só minha (front 4212, back 8092 com o MESMO qa-be28.jar, login falso 8098, Postgres próprio). 4211/8091/8099 não foram usados para os testes. Cópia derrubada no fim.

1 conta nova cai em "aguardando": PASSOU. Menu: não há. Endereço digitado (16 rotas protegidas e /login, /aguardando) volta para /aguardando; /unauthorized, /indisponivel e /404 abrem sem menu nem dado. API: 251 rotas (todas do v3/api-docs menos logout) = 403 CONTA_PENDENTE, fora /usuarios/me (só nome, e-mail, status) e /api/public/health; eventos também 403. Nenhum jogo, participante ou ficha gravado. "Verificar de novo" pendente: "Ainda não liberada.".
2 admin: PASSOU. "Painel Admin (22 aguardando)" no menu da foto; bloco "Aguardando liberação (22)"; lista com etiqueta "Aguardando"; total acompanha aprovar/recusar.
3 aprovar libera sem novo login e leva ao destino: PASSOU (/jogador/jogos por botão; F5 também libera). Destino de Mestre (/mestre/jogos/novo) dá "403 Acesso Negado": ver decisão.
4 recusar: PASSOU. Cancelar mantém; confirmar tira da fila e fica "Banido" com Desbanir; a pessoa vai ao /login e não entra.
5 banir quem usava: PASSOU. Salvar após o banimento = 401, vai ao /login, API 401, não entra de novo. Desbanir devolve o acesso.
6 mais de 10: PASSOU. 23 contas, 20 + 3 em duas páginas, fila e total corretos. Não testei o seletor 10/50.
7 admin não se rebaixa: PASSOU. Botões desabilitados na própria linha; API 409 sozinho e com dois admins (rebaixar, banir, pendente). Ativo não volta a pendente (409).

DECISÃO PENDENTE (dono)
Conta nova aprovada nasce Jogador e NÃO cria jogo (POST /jogos 403). O pacote diz "conta nova cria jogo". Só cria depois que o admin usa "Alterar tipo > Mestre" (testado: 201, sem novo login). O papel JOGADOR na criação é anterior a esta entrega. Todo aprovado deve poder ser Mestre, ou é o admin que escolhe?

SUGESTÕES (nada muda sem pedido)
- Recusado/banido que tenta entrar cai em /login?error=true sem nenhuma mensagem.
- Banido durante o uso lê "Sua sessão expirou. Faça login novamente."
- O aviso de pendentes só aparece depois de abrir o menu da foto; um selo na foto avisaria antes.
- Filtro "Admin" continua mostrando o bloco de pendentes.
- "Desbanir" fica apagado no claro (visual, não medi contraste).

Prints: achados/prints/3b/peri-fe50-*.png
