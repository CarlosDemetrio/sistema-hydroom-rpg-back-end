# Análise de UX: parte do Mestre (2026-12-25)
Pedido do dono: "eu quero de novo uma analise de UX. principalmente na parte de mestre, acho que as configuracoes poderiam ser organizadas de um jeito melhor, e a transição de jogo para configuracoes está confusa para mim"

Contexto do dono: tudo é configurável; "a configuração pode ser meio complexa, quero vários pontos de ajuda"; jogo novo já vem com muita coisa padrão; configura uma vez e mexe esporadicamente para equilibrar; detesta falta de hierarquia, excesso de cartões e azul; "não precisa disso tudo. precisa de regras claras e padrões definidos"; quer PrimeNG no padrão. O Mestre usa computador e celular; os jogadores, celular.

## Perguntas a responder
1. **Transição jogo <-> configurações.** Hoje: seletor de jogo no topo, /mestre/jogos, /mestre/jogos/:id, dashboard e /mestre/config (sem o id do jogo no endereço). Em qual jogo estou configurando? Como volto? O que muda na tela, no menu e no endereço? O que acontece ao trocar de jogo no meio, recarregar, usar voltar do navegador ou abrir link salvo?
2. **Organização das configurações.** São mais de 20 telas num menu lateral. O agrupamento e a ordem seguem como o Mestre pensa (montar personagem, equilibrar combate, itens e dinheiro, NPCs) ou como o banco foi feito? O que é de primeira vez e o que é de ajuste? Onde ficam as partes desligadas? Faz falta uma página inicial das configurações com busca, o que está pronto e o que falta?
3. **Tarefas reais**, contando toques e pontos de dúvida, em 1280 px e 390 px: (a) criar jogo e deixar pronto para os jogadores; (b) no meio da sessão, achar uma vantagem e mudar o custo, voltar à mesa; (c) criar raça com bônus, vantagem e item inicial; (d) desligar o peso; (e) entender por que um número da ficha está daquele jeito e chegar à configuração dele; (f) trocar de jogo e conferir em qual está; (g) criar NPC e achá-lo depois.
4. O resto da parte do Mestre: painel, NPCs, participantes, mural.

## Regras da proposta
- Primeiro o problema com prova (print, tela, toques), depois a mudança. Ordenar por quanto atrapalha.
- Menor mudança que resolve; não redesenhar o que funciona. Um caminho recomendado, não três opções. Sem tela nova se uma existente resolver.
- Endereços antigos continuam abrindo. Nada configurado se perde.
- Contar com o que já vem: detalhe ao tocar no nome (FE-90/91), tags (FE-88), imagens (FE-87), requisitos de aptidão (FE-92), cache (FE-89). Dizer se a ordem de construção deve mudar por causa disto.
- Esboços em texto, 1280 e 390 px, antes e depois.
