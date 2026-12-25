# Clepsidra · revisão 3a de fix/fe-juncao-4..fdd6fd8 (menos idas ao servidor)

**APROVADO.** Não achei dado velho visível nem dado de outra conta. Três ajustes pequenos abaixo, nenhum segura a entrega.

## Prova (minha cópia de fdd6fd8, qa-r4.jar, Postgres próprio, 390 px)
- Specs mexidos: 9 arquivos, 151 testes, verdes. Suíte geral não rodei.
- Removido do jogo com a ficha aberta: a tela troca para o outro jogo; link direto depois mostra "Você não participa mais deste jogo"; `regras:*` do jogo removido não volta.
- Sair e entrar com outra conta no mesmo aparelho: `GET /jogos` novo; a conta 2 não vê ficha nem regras da conta 1.
- Pedir para entrar e ser aprovado com a tela aberta: lista relê e mostra "Entrar".
- NPC só resumo (link direto, pela lista, e com anotação velha plantada): nenhum pacote guardado; a anotação velha é apagada.
- Pacote adiantado com 500: pede de novo e a tela abre. Sem rede: ficha abre sem travar.
- Duas mudanças de regra seguidas, 1ª resposta atrasada 3,5 s: fica a última (`Força BBB` no aparelho e na tela).
- F5 e link direto do Jogador e do Mestre (jogos, detalhe, config, dashboard): abrem, um `GET /jogos` por carga.

## Ajustes sugeridos (não bloqueiam)
1. `src/app/services/auth.service.ts` (`apagarDoAparelho`): `ficha-completa:<usuario>:<ficha>` sobrevive ao Sair e à troca de conta (reproduzido). Só tem ids e a chave leva o usuário, então não vaza para outra conta, mas "Sair apaga o que ficou no aparelho" deixa de ser verdade. Incluir o prefixo `ficha-completa:` no filtro.
2. `src/app/features/jogador/pages/ficha-detail/ficha-detail.component.ts` (`carregarFicha`, `if (esperado) this.configLoader.adiantar(esperado)`): trocando da ficha A para a B com A ainda no ar e B sem jogo esperado, o adiantado de A fica guardado (o retorno de A sai em `id !== this.fichaId()` sem descartar). Um `conferir` posterior do mesmo jogo pode usar essa resposta antiga. Chamar `descartarAdiantado()` sempre, antes do `if`. Lido no código, não reproduzido; janela muito estreita.
3. `src/app/core/services/regras/regras-jogo.service.ts` (`aposMudanca`): se o pedido disparado pelo aviso já falhou (rede/500 com guardado), a tela não tenta mais uma segunda vez como antes; fica a regra antiga até o próximo aviso ou navegação. Lido no código, não reproduzido.

## Observação
- NPC com visibilidade global mas sem estatísticas liberadas dá "Ficha indisponível" no link direto (403 em `/resumo`). Não é desta branch (o carregamento não mudou); não comparei com a base.

Worktree do autor intocada. Meus processos (8131, 8132, 4231) e o container `clepsidra-pg` encerrados.
