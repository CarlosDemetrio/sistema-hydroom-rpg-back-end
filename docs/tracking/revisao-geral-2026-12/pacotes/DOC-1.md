# PACOTE DOC-1 · Documentação, README dos dois repositórios e wiki
Dono: "bota um agente para documentar as coisas, mostrar como funciona e etc e preencher os reames de ambos os repositórios e fazer um bom wiki. mas bota ele para fazer por etapas, para ficar decente se fazer monte de coisa de uma vez vai ficar raso"

## Regras
- **Uma etapa por vez.** Entrega, o Orquestrador confere, só então a próxima. Nunca adiantar a seguinte.
- **Tudo conferido na fonte:** comando citado foi rodado, tela descrita foi aberta, regra citada tem arquivo e teste. O que não deu para conferir fica fora ou marcado. Documento antigo não é prova: há muita coisa velha em docs/.
- **Repositórios PÚBLICOS:** nada de e-mail, nome de pessoa, IP, nome de servidor, caminho da máquina, segredo, nome de banco de produção ou detalhe que ajude ataque. O que é do dono operar (publicar, restaurar) fica fora do público.
- Português claro, frases curtas, exemplos do jogo. Cada página responde a UMA pergunta de quem lê, começa pela resposta e termina com o próximo passo. Sem texto de enchimento, sem página que só lista nomes de arquivo, sem emoji.
- Prints de verdade, com dados de exemplo, claro e no celular quando for do jogador. Diagramas em Mermaid, poucos.
- Descrever o que está no ar ou integrado. O que está em construção entra quando integrar.

## Público
Jogador; Mestre; quem vai mexer no código. Cada um com a sua porta de entrada.

## Etapas
0. **Planta.** Inventário do que existe em docs/ dos dois repositórios (vale, velho, repetido), lista das páginas da wiki com a pergunta que cada uma responde, e onde a wiki mora. Proposta: `docs/wiki/` no repositório do servidor como fonte, copiada para a wiki do GitHub na publicação. Não apagar nada: só listar o que sugere arquivar.
1. **README do servidor.** O que é, um print, como subir do zero em uma máquina limpa (testado em pasta nova), como testar, mapa do código, onde ler mais.
2. **README das telas.** O mesmo, com o padrão de telas e temas.
3. **Wiki, arquitetura:** visão geral com diagrama, login e papéis, motor de cálculo e siglas (com um exemplo do começo ao fim), tempo real, pacote de regras.
4. **Wiki, regras do sistema:** fórmulas, bônus, vantagens e efeitos, requisitos, níveis e pontos, itens e carga, condições. Uma página por assunto, cada uma com exemplo calculado que bate com o sistema.
5. **Wiki, quem mexe no código:** criar uma configuração nova, uma tela nova, padrões de teste, armadilhas conhecidas.
6. **Guia do Mestre** e 7. **Guia do jogador:** só depois de integrar as telas novas (FE-94 a 99, FE-120 a 125), para os prints não nascerem velhos.
8. **Limpeza:** atualizar CLAUDE.md e docs/ com o que as etapas mostraram estar errado; arquivar o velho com ok do dono.

## Forma
Branch própria em cada repositório, commits em português por página ou assunto, `git add` por caminho, sem coautoria nem nome de modelo, sem push e sem publicar a wiki. Links conferidos. Cada entrega diz: o que escreveu, como conferiu cada afirmação importante, o que ficou de fora, e defeitos do sistema achados no caminho.

## Prints (dono: "pode por prints nos wikis e no readme")
- Nos dois README: 2 a 4 prints que mostrem o sistema de relance (Painel do Mestre no computador, ficha e criação no celular, os temas).
- Na wiki: um print sempre que a página falar de uma tela, com legenda que diz o que olhar.
- Só dados de exemplo inventados: nenhum nome, e-mail ou foto de gente de verdade. Jogo de exemplo com cara de jogo (nomes, raças e NPCs coerentes), não "teste 1".
- Imagens leves (WebP ou PNG comprimido), em `docs/wiki/imagens/`, com texto alternativo. Um roteiro que refaz todos os prints de uma vez, para atualizar quando a tela mudar.
- Telas que vão mudar (menu das configurações, ficha, Painel): nos README usar as que já estão estáveis e refazer os prints depois da integração.

## Decisões da etapa 0 (Orquestrador)
- Aceitas: a planta com a correção, as duas páginas a mais, `docs/wiki/` como fonte e o jogo "As Cinzas de Varnholt".
- Licença: não há arquivo de licença; tirar o selo MIT e não falar de licença até o dono decidir.
- E-mail citado no achado 1: conferido, é texto de exemplo e autores de fontes. Não é o do dono.
- Defeitos 1 a 4: pacote BE-83 (Builder BE - Escora). O README descreve o caminho que sair dele; o teste em pasta nova é feito depois dessa entrega, nas mesmas portas (8391, 4391, 8399, 5491), nunca ao mesmo tempo.
- README: usar "Meus jogos" e os temas agora; Painel, ficha e criação entram e são refeitos depois da integração.

## Licença (dono, 25/12: "deixa a licença do mit mesmo")
Substitui a decisão anterior sobre a licença. Criar `LICENSE` com o texto oficial da MIT, sem alterar nada nele, na raiz dos dois repositórios: ano 2026, titular igual ao `user.name` do git, sem e-mail. README volta a dizer MIT, com link para o arquivo. Conferir o campo `license` do `package.json` e do `pom.xml`. As fontes continuam com a licença própria delas, e o README diz isso numa linha.
