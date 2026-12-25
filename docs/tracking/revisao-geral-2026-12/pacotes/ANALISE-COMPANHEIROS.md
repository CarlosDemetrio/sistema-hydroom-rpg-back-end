# Análise: companheiros (2026-12-25)
Dono: "foi levado em consideração ficha a mais para um jogador? por exemplo ele é um caçador e tem uma águia, ai tem a ficha da águia. esse tipo dr coisa"

## Hoje
O jogador pode ter várias fichas no jogo, mas cada uma é um personagem completo e solto: raça, classe, altura, olhos e cabelo obrigatórios, 6 passos, XP próprio. Nada liga a águia ao caçador. O NPC é do Mestre e o jogador não joga com ele. O padrão já traz vantagens que dão aliados ("+1 aliado ou capanga leal por nível"), sem ficha para eles.

## O que se quer
O companheiro (águia, lobo, montaria, invocação, capanga) pertence a um personagem. O jogador cuida dos dois na mesma sessão, no celular, trocando com um toque.

## Pontos a resolver
1. **Ficha própria, porém curta:** o que uma águia precisa (nome, tipo, imagem, vida, atributos, bônus, ataques/habilidades, condições, descrição) e o que não se pede (classe, cabelo, dinheiro). Reaproveitar Ficha com um tipo e um dono, ou entidade nova? Decidir pelo menor risco: cálculo, SSE, painel, permissões, cache e impressão já funcionam para Ficha. Atenção às consultas que hoje separam só por isNpc.
2. **De onde vem:** o Mestre cadastra modelos (Águia, Lobo) e uma classe, raça ou vantagem pode dar um; ou o Mestre cria avulso; ou o jogador cria e o Mestre aprova. Definir o mínimo que resolve o caçador e a águia.
3. **Evolução:** configurável por jogo ou modelo, com padrão simples: acompanha o nível do dono. Alternativas: XP próprio, ou só o Mestre muda. "Subir de nível enche tudo" (BE-75) vale também.
4. **Na mesa:** aparece na Sessão do dono com vida e ação rápida; no Painel do Mestre, recuado embaixo do dono; recebe dano e condição como os outros. XP do grupo não conta o companheiro em dobro.
5. **Quem vê e mexe:** o dono da ficha e o Mestre. NPC também pode ter companheiro.
6. **Morte, saída do jogador, perda da vantagem, duplicar ficha e jogo:** o companheiro nunca some sozinho; dizer o que acontece em cada caso. Fichas nunca são apagadas.
7. Desligável por jogo; limite de companheiros por personagem configurável; nome da parte configurável só se for barato.
8. Encaixe com FE-120 a FE-125 (nova ficha), FE-94 (Painel) e FE-97, e com o MCP (a IA poder criar modelos, depois).

## Saída
`ux/PROPOSTA-COMPANHEIROS.md` com as telas em 390 e 1280 px (texto), o caso do caçador e da águia do começo ao fim e a primeira versão pequena; pacotes BE-77 em diante e FE-140 em diante prontos para construir. Decidir com padrão configurável em vez de deixar pergunta; só levar ao dono o que mudar regra do jogo dele.
