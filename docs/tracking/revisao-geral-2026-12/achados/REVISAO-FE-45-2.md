# Bitola · 3a FE-45, reconferência (f512b46, fix/fe-partes): AJUSTES

## Ajustar (Alavanca)
1. **Troca de jogo na configuração continua sem sair da tela.** `vigiarParteDaRota()` só é chamado em shared/layout/main-layout.component.ts:71, e /mestre/config é rota raiz separada (app.routes.ts ~278-291, ConfigLayoutComponent), fora do MainLayout. É justamente onde o cabeçalho mantém a pessoa na tela (header.component.ts trocarContexto → selecionar). Em /mestre/config/{aptidoes,tipos-aptidao,membros-corpo,prospeccao,habilidades}, trocar para um jogo sem a parte deixa a tela aberta. O teste passa porque chama a função direto. Ligar também no ConfigLayout, com teste no spec do layout.
2. **O vigia sequestra a troca de papel.** Caso: em /jogador/habilidades, escolher no cabeçalho Mestre de um jogo sem Habilidades. ContextService.ativar (context.service.ts:218-219) troca o jogo e navega para /mestre/dashboard; o efeito roda com a URL ainda antiga e navega para /jogador/fichas, que vence. Comprovei com um teste temporário na minha cópia: esperado '/mestre/dashboard', recebido '/jogador/fichas'. Não agir com navegação em curso (router.currentNavigation()) e decidir pela rota que ficar; levar esse teste.

## O vigia expulsa alguém com as partes carregando?
Não quando não há nada guardado: desconhecido conta como ligada. Com o guardado do jogo novo dizendo desligada, tira antes de a releitura responder, mesmo que o Mestre já tenha religado (declarado pela Alavanca; aceito).

## Conferido
- Regras: uma pergunta por vez, outras chaves travadas, método recusa; teste prova.
- Prévia com essência/ameaça null: teste novo prova.
- Guard: guardado ligada abre na hora e relê; sem guardado, espera como antes.
- ParteDirective removida.
- e6428d2: com tudo ligado os textos ficam iguais; efeitos gravados ganham "sem efeito: …".
- Merge 0875cbb: os conflitos mantêm os dois lados.
- Testes, execução única (cópia limpa do f512b46): 13 specs, 423 verdes; o 14º é a minha sonda do item 2, que falhou. tsc app = 0. Não abri na tela.

## Sugestão
- ajuda 'painel.dano' ainda diz "vida ou a essência" com a essência desligada.

## Segue pendente (declarado)
Criação: passo de aptidões some e relê as partes. Não publicar a chave de aptidões sem isso.
