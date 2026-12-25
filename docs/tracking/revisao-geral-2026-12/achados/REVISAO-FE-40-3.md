# 3a do dfd5fa0 (fix/fe-temas, três miúdos de cor)

**APROVADO.**

## Borda de erro (build do dfd5fa0, 390 px, 3 temas x claro/escuro)
- 11 telas de configuração (aptidões, atributos, bônus, classes, itens, membros do corpo, raças, raridades, tipos de aptidão, tipos de item, vantagens): **nenhum** campo marcado ao abrir; marcado depois de salvar vazio; limpo ao fechar e reabrir.
- Criação de personagem: nada ao abrir; nome, raça e classe marcados depois de "Próximo".
- Fórmula do efeito (12º arquivo): **não abri no navegador**. No código, só marca com `tentouSubmeter`, que nasce falso e zera ao trocar o tipo.

## Contraste
- Borda de erro sobre o fundo: mínimo 4,49:1 (select desabilitado "Classe" na criação, Escama escuro); o resto de 4,5 a 9,5:1. Bem acima de 3:1.
- Texto de erro, aviso "Atenção" e textos das telas medidas: nada abaixo do mínimo nos 6 casos.
- Aviso solto de atenção e informação sem caixa nas outras situações: coberto pelo `temas.spec`, não provoquei na tela.

## Checks
Build verde (inicial 1,39 MB / 274,4 kB). `theme`, configurações e identificação: 40 arquivos, 820/820. Suíte geral não rodada.

## Sugestão (não bloqueia, fora deste commit)
Os **selects** das telas de configuração continuam sem borda de erro (ex.: "Categoria" em Novo Tipo de Item mostra "Campo obrigatório" com a borda neutra). O commit trocou só os campos de texto.
