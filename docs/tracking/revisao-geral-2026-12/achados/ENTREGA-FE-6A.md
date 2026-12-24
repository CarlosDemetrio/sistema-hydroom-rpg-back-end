# Entrega do ajuste do FE-6A (Alvorada, 24/12): 57ec449 em fix/fe-sessao-jogo
Fila de ações com id, POST /sessao/acoes, repetição do mesmo lote em 2, 5, 15 e 30 s, recusa com motivo, desfazer pelo efeito real, Restaurar no mesmo POST. "Para rolar" aberto antes dos membros. Fila 40/40, tela 21/21.
1. Não testado contra o servidor real: QA roda o roteiro do FE-6A quando BE-10 e isto estiverem integrados. Publicar juntos.
2. O servidor não avisa que outro aparelho restaurou: a tela limpa o desfazer quando a leitura volta toda cheia (cura total à mão também limpa). O servidor recusa o desfazer errado de qualquer jeito.
3. Ímpetos recolhidos dentro de "Para rolar".
4. Faltam "Meus dados" (FE-34) e o visual Escama (depois do FE-28).
5. FE-4A: o cabeçalho antigo empurra a vida para baixo a 360x640 e não atualiza a vida, porque estadoAlterado não está ligado.
