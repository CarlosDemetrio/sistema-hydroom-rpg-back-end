QA - Vigia · reteste da ficha nova (front 48d5383, back novo) · PASSA. 390 claro e escuro, uma passada a 1440.

Alta 1, vazio na aba Ficha: CORRIGIDA (página 2122 px, texto até 1993; abrir e fechar as aptidões não deixa sobra).
Alta 2, Diário: CORRIGIDA (voltar e sair perguntam "Descartar anotação?"; "Continuar escrevendo" mantém o texto; recarregar avisa).
Médias: CORRIGIDAS ("Comprar vantagem" em uma linha; um aviso só de saldo negativo, agora com -2 real do servidor; título "Ajustar pontos de <nome>").
Baixas: CORRIGIDAS a visibilidade (um título, sem aro no "?", Salvar no rodapé, sem duplicar a 1440), o texto do Rascunho, "A mochila está vazia" e o título repetido do Diário.
SOBRA (baixa): deitado (844x390) o topo ainda ocupa a primeira tela inteira antes da vida.
XP: jogador não muda (API: PUT /xp e PUT ficha com xp dão 403; tela sem botão); Mestre muda (210310 para 210320 pela tela). PASSOU.

Não testado: gesto de voltar em celular de verdade. Depois de vários "voltar" seguidos com o editor aberto, o portal saiu do app sem o aviso nativo (o beforeunload está armado; o portal é que não mostra).
Prints: achados/prints/3b/fe1-r4a-*.png. Não criei nada; ficha 61 ganhou 10 XP; nível 1 do jogo 12 e ficha 62 mudados e devolvidos.

PASSAGEM para quem seguir
- Pendentes: reteste de banido/removido/pendente/desbanido (R36, o back novo trata "quem saiu"); aprovação de contas novas; partes do jogo; FE-27 menu de passos, rodapé e Vantagens quando chegarem; R34, R35, R48 (listas); R33 corrigido.
- Relatos: achados/QA-3B.md e entregas/vigia-*.md. Scripts: /private/tmp/claude-501/s/297596540677/scratchpad (api.sh entrar <conta>, w.sh, be.py para API).
- Jogo 12 "QA BE3": sobraram fichas QA3B 65-67 e QA4A 62-64. Mestre é jogador no jogo 9.
