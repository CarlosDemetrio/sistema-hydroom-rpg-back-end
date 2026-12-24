# FICHA RG · Revisão geral do ficha-controlador

Pedido do dono: "várias telas estão usando de forma incorreta as coisas do primeng e não funcionando, várias funcionalidades erradas, vamos fazer um bom code review no front e no back desse projeto e corrigir as coisas e deixar ele funcional [...] manteremos [a versão do primeng] nessa aí mesmo [...] carta branca para fazer o que for necessário para arrumar".

- Back: /Users/carlosdemetrio/IdeaProjects/ficha-controlador
- Front (raiz Angular): /Users/carlosdemetrio/IdeaProjects/ficha-controlador-front-end/ficha-controlador-front-end
- Branch nos dois: fix/revisao-geral. Sem push, sem PR.

## Regras
- PrimeNG fica em 21.1.1 (última com licença livre). Não atualizar nem trocar de biblioteca.
- A verdade da API do PrimeNG é o código instalado: node_modules/primeng/types/*.d.ts e node_modules/primeng/fesm2022/*.mjs. Não confie na memória.
- Regras de negócio: docs/GLOSSARIO.md, docs/glossario/, docs/specs/. "RESOLVIDO" em docs/tracking/BUGS.md é alegação: confira no código.
- Banco de produção é PostgreSQL, testes usam H2: H2 mascara erro. Schema por ddl-auto, SEM Flyway.
- Bug é para corrigir. Regra de negócio nova ou ambígua vira "decisão pendente", nunca invenção.
- Commits em português, semânticos, autoria só do dono (sem Co-Authored-By nem nome de modelo).
- Nunca ler ou imprimir .env.
- Não rodar a suíte inteira: rode só os arquivos do seu escopo.

## Linha de base (2026-12-24)
- Front: `ng build` QUEBRADO (mestre-layout.component.ts:46, severity="warning"); vitest 26 falhas (18 current-game.service por localStorage indefinido no Node 26, 8 header.component); lint 25 erros.
- Back: 923 testes verdes, só em H2.

## Formato do achado
`ID | severidade | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por`
P0 = tela ou fluxo não funciona; P1 = funciona errado; P2 = cosmético ou dívida.
Só entra o que foi confirmado lendo o código (ou o fonte do PrimeNG). Dúvida vai para a seção "A confirmar em tela". Agrupe causas repetidas num achado só, com a lista de arquivos. No fim, proponha pacotes (seção 6 do MAESTRI.md) sem dois pacotes tocando o mesmo arquivo.

## Prioridade definida pelo dono (24/12)
"a grande questão desse sistema é que tudo é configurável, o que faz ele poder ter vários problemas, mas o principal é realmente de fluxo, UI/UX e funcionalidade do front"

1. Ordem de ataque: fluxo quebrado ou confuso > funcionalidade do front > UI/UX > back (só o que quebra tela, corrompe dado ou abre acesso indevido).
2. Nada pode supor configuração existente ou com nome fixo. Testar cada tela e fluxo em quatro estados:
   a. jogo com a configuração padrão;
   b. jogo sem nenhum item daquela configuração (lista vazia, select vazio): a tela explica o que falta e leva até lá;
   c. configuração parcial (raça sem classe permitida, classe sem bônus, vantagem sem efeito, nível sem pontos, fórmula com sigla que não existe mais);
   d. configuração renomeada, alterada ou excluída depois que já existem fichas usando.
3. Para cada fluxo, registrar: de onde o usuário vem, quantos passos, onde trava, como sabe que deu certo e para onde vai depois.

## Segurança (decisão do dono, 24/12)
"segurança nem é problema, isso vai ser usado por umas 5 pessoas e casualmente, apenas atualizando e arrumando as CVEs acho que tá ok já"
- Fora do escopo: endurecimento, IDOR, rate limit, auditoria de autorização. Não gera pacote.
- Dentro: atualizar dependências com CVE (PrimeNG continua em 21.1.1) e permissão que atrapalhe o uso (tela que oferece ação e a API nega).

## Testes: um por vez (pedido do dono, 24/12). Vale sobre qualquer pacote
- Um único processo de teste ou build por vez na máquina. Sempre pela fila: `/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh <comando>`.
- Um arquivo ou classe por comando, só do que você alterou. Não divida em processos simultâneos, não rode a suíte inteira.
- A suíte inteira é só do Orquestrador, uma vez, no fim de tudo. Nas integrações roda apenas o que foi tocado.
- Testes só em H2 ou no Postgres descartável `rpg-qa-postgres`. Nunca em outro banco da máquina.
- Lint entra na mesma fila, só nos arquivos alterados, com cache: `/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh node node_modules/eslint/bin/eslint.js --cache <arquivos>`. Nunca `ng lint` no projeto todo.

## Celular primeiro (pedido do dono, 24/12). Vale sobre qualquer pacote de front
Dono: "o site precisa ser SUPER otimizado para mobile, porque vai ser o que os jogadores irão usar principalmente".
- Toda tela do jogador é desenhada primeiro em 360 a 390 px e só depois ampliada. As do Mestre também precisam funcionar no celular.
- Sem rolagem horizontal da página; tabela vira lista ou cartões; diálogo ocupa a tela toda no celular, com o botão principal sempre alcançável.
- Alvo de toque de no mínimo 44 px. Campo com fonte de 16 px ou mais (evita zoom no iOS) e teclado certo (inputmode). Nada que dependa de passar o mouse.
- O que se usa durante a sessão (vida, essência, dados, vantagens) fica a no máximo um toque da ficha aberta.
- Leve em rede móvel: rota sob demanda, imagem no tamanho certo, sem carregar aba que não foi aberta.
- Aceite do QA: 390x844 primeiro, depois 360x800 e 1440. Tela do jogador reprovada no celular está reprovada.

## Pedidos do dono feitos direto ao QA (24/12)
- "olha principalmente as modais, porque várias estão cagadas, vários forms bem ruins, configuracao também tá meio ruim"
- "o maior erro era na criação de npc que tava uma porcaria"
- "testa principalmente usar essas regras novas e criar fichas (...) principalmente a parte de fórmulas e usar pra criar ficha de npc"
- Criação de personagem: "ta HORRIVEL". Refazer a tela, não só corrigir (QA-48).
- Anotação: "ridicula de ruim". Refazer (QA-60).
- "e lembra do light mode": toda tela é conferida nos dois temas; sem cor fixa que só funcione em um.

## Qualidade de UI/UX é critério de aceite (dono, 24/12)
"precisa de bom trabalho de UI/UX tanto pro mestre quanto pros jogadores. principalmente com foco no mobile pros jogadores, eles usarão 99.9% das vezes por celular"
- Jogador: o celular é o produto; o desktop é a adaptação. Uso com uma mão, no meio da sessão, com sinal ruim.
- Mestre: conduzir a sessão e configurar com poucos passos, no computador e no celular.
- Tela que funciona mas é confusa, feia ou cansativa não passa. O QA avalia também clareza, número de toques, hierarquia visual, retorno de cada ação e textos, com print em 390 px e 1440 px, claro e escuro.
- Nenhuma tela é construída sem desenho em achados/TELAS.md ou TELAS-2.md.

## Ajuda em vários pontos (dono, 24/12)
"como a configuração pode ser meio complexa, quero varios pontos de ajuda em vários pontos, pros players também"
- Um componente só (FE-19), aberto por TOQUE num botão "?" de 44 px, nunca só ao passar o mouse; no celular abre de baixo para cima.
- Texto curto: o que é, para que serve na mesa, exemplo com número. Sem termo técnico. Textos num arquivo central, por chave.
- Onde: todo campo de configuração que não seja óbvio, toda regra do jogo, cada passo da criação de personagem, cada número da ficha (de onde ele vem), sessão, vantagens, dados e XP.
- A ajuda respeita o que o Mestre configurou: usa os nomes e valores do jogo, não os do padrão.
- Ajuda complementa, não conserta tela confusa.

## Resposta na hora e tempo real (dono, 24/12)
"essas regras bobas podem ficar no frontend também para ser mais rápido (...) ao comecar um jogo todas regras estão definidas, daria para salvar elas e ficar mais rápido e instantaneo para o player. e lembre-se do webhook para atualizar todos os estados para o mestre e todos jogadores em tempo real"
- As regras do jogo ficam guardadas no aparelho, com versão; a tela calcula e responde na hora. O servidor confere e tem a palavra final; se discordar, a tela volta ao valor certo e diz por quê.
- Mudança feita por qualquer um (ficha, vida, XP, vantagem, regra do jogo, entrada de participante) aparece para o Mestre e para os jogadores que podem vê-la, sem recarregar. "Webhook" aqui = canal do servidor para o navegador.
- Regra mudada pelo Mestre no meio do jogo atualiza as regras guardadas de todos.
- Evento nunca revela o que a pessoa não pode ver (NPC oculto, ficha alheia).
- Queda de sinal no celular: reconecta sozinho e busca o que perdeu.

## Formulário com seções e "Salvar e criar outro" (da revisão do FE-19C)
- Algo escolhido ou digitado numa seção e não adicionado: avisar ao salvar e ao fechar, sem perder o valor. Nunca dizer "atualizado com sucesso" escondendo o que ficou de fora.
- Se as seções gravam na hora, o botão é "Fechar", não "Cancelar".
- Resposta de "Salvar e criar outro" só prepara o próximo se o diálogo ainda está aberto e o jogo é o mesmo do envio.
- Resposta de gravação sempre amarrada à abertura do diálogo e ao jogo do envio (número que muda ao abrir e fechar): resposta atrasada nunca mexe no registro aberto depois. Vale para salvar, seções, listas de apoio e erros.
- A fonte raiz é 14 px: 2.75rem dá 38,5 px. Alvo de toque se escreve em px (44px), não em rem.

## Ações fixas no celular (pedido do dono em 24/12)
"acho que as ações poderiam ser fixas no mobile, para as pessoas entenderem"
- Abaixo de 768 px, a ação principal da tela fica numa barra fixa embaixo, sempre visível, com ícone E texto que diz o que acontece ("Criar personagem", "Salvar", "Aplicar dano"). Nada de só ícone.
- No máximo 2 ações na barra: a principal em destaque e uma secundária. O resto vai em "Mais", com texto.
- Ação desabilitada continua visível e diz o motivo ao lado.
- Ações de um item da lista ficam visíveis no cartão ou num botão "Ações" com texto; nunca só ao passar o mouse, deslizar ou segurar.
- A barra não cobre a última linha do conteúdo, nem o aviso (toast), respeita a área segura do iPhone, tem 44 px de toque e some atrás de diálogo e gaveta. Com o teclado aberto, não cobre o campo que está sendo digitado.
- A mesma barra em todas as telas: um componente só em shared/. Diálogos já têm o rodapé fixo e seguem assim.
- No computador, as ações continuam onde estão.

## Número que aceita negativo no celular (24/12)
O teclado numérico do iPhone não tem sinal de menos. Campo de número com mínimo abaixo de zero usa p-inputnumber com showButtons, buttonLayout="horizontal" e ícones pi-plus e pi-minus, com 44 px. Campo com mínimo zero ou maior fica sem as setas.

## Identidade visual e hierarquia (pedido do dono em 24/12)
Palavras dele: "esse azul tá pavoroso, ainda mais que existe zero hierarquia visual, tudo bagunçado, cores que não fazem sentido". Pacote FE-23.
Até o FE-23 fechar, em tela nova: nenhuma cor fixa, só tokens; cor só quando significa algo; uma ação principal por tela; um só elemento dominante por bloco; etiqueta colorida só para estado que muda a decisão.

## Padrões de tela (pedido do dono, 24/12)
Palavras dele: "deveria ser mais criterioso no quesito ui/ux. tá muito feio, não tem hierarquia visual, mal uso dos cards e dos componentes do PrimeNG".
Depois: "não precisa disso tudo. precisa de regras claras e padrões definidos".
O detalhe de cada padrão fica em [PADROES-UI.md](PADROES-UI.md). Quem constrói segue; a revisão 3a e o QA conferem no mesmo passo de sempre, sem etapa extra. Toda tela, a 390 e a 1440, no claro e no escuro:
1. Em 3 segundos dá para dizer o que é mais importante e qual é a ação principal. Uma só de cada.
2. Tamanho, peso e espaço seguem a importância: título maior que o conteúdo, nome maior que a descrição, dado maior que o rótulo. Exceção: o dado que domina a tela. Tamanhos exatos: PADROES-UI.md.
3. Cartão só agrupa coisas que andam juntas. Nunca cartão dentro de cartão, um cartão por campo, nem cartão em volta da tela inteira.
4. O componente PrimeNG é o certo para o caso e está completo (estado vazio, carregando, erro, foco, desabilitado), sem imitação feita à mão do que ele já faz.
5. A largura é usada: no computador sem faixa vazia com texto miúdo num canto; no celular sem linha gasta só com botões secundários.
6. Cor só com significado; ação destrutiva nunca compete com a principal.
7. Alinhamentos e espaços repetem os mesmos valores.

## Partes que o Mestre liga e desliga (dono, 24/12)
Antes de construir função nova, leia a linha do seu pacote na tabela do fim de pacotes/BE-24A.md. No back só PartesDoJogoService decide se algo está ligado; na tela, só o PartesJogoService. Se eles ainda não existirem na sua base, siga sem a chave e diga na entrega.

## O Mestre muda a ficha do jogador durante a sessão (dono, 24/12)
"em uma sessão o mestre consegue aplicar e mudar bastante coisa na ficha de um player". Vale para toda tela e todo serviço da ficha:
- O Mestre faz tudo de dentro da ficha do jogador e, as ações rápidas, do painel: dano, cura, essência, membro, condição, ajuste, XP, item, dinheiro, vantagem e Insólitus, prospecção.
- A tela do jogador mostra a mudança sozinha e diz o que foi ("O Mestre deu 5 de dano"), sem fechar o que ele está digitando.
- Dois mexendo ao mesmo tempo não se apagam: gravar manda só o que mudou, nunca a ficha inteira guardada no aparelho; o servidor soma a partir do valor atual. Teste obrigatório: Mestre muda X enquanto o jogador, com a tela velha, grava Y; ficam os dois.
