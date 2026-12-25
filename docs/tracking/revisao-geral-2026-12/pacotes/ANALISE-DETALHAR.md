# Análise: detalhar as coisas (2026-12-25)
Pedido do dono, com print da lista de Vantagens (computador, claro): "sentindo falta de um detalhar nas coisas".
Antes: "era bom ter imagens para as raças também ao detalhar elas, com a descrição delas e tals" e "cade as descricoes ???? como verifico isso".

## O que se quer
- Tocar na linha (nome) abre o detalhe só de leitura, sem entrar na edição. Vale para TODAS as listas de configuração do Mestre, com um padrão só, e onde o jogador vê essas coisas (ficha, criação, adicionar item) quando ainda não houver.
- O detalhe mostra o que importa daquele cadastro, em ordem de leitura: imagem quando houver, descrição, o que faz (efeitos em frase, não em código), quanto custa em cada nível, quem pode ter, requisitos, ligações (ex.: classes e raças que dão a vantagem) e tags. Campo vazio não aparece. Editar fica à mão no detalhe.
- Coisas ligadas abrem o detalhe delas (vantagem -> raça -> vantagem), com volta simples.
- Passar para a próxima/anterior da lista sem fechar, se couber sem poluir.
- Celular primeiro (390 px, tela cheia ou folha de baixo; 44 px) e no computador aproveitar a sobra à direita que o print mostra. PrimeNG 21.1.1 no padrão, 3 temas, claro e escuro, regras de PADROES-UI.
- Arrastar para ordenar, o menu Ações e a busca continuam como estão. Segredo do Mestre não aparece ao jogador.
- Usar o que já está guardado no aparelho; dizer se falta algo do servidor.
- Aproveitar o que FE-87 (detalhe da raça e do item, com imagem) já construiu na branch fix/fe-imagens-tags: um componente só, não dois jeitos.

## Saída
Pacotes FE-90 (peça única + vantagens, raças, classes, itens, habilidades) e, se ficar grande, FE-91 (as outras listas). Formato da seção 6 de ~/.claude/MAESTRI.md, com tabela "cadastro -> o que o detalhe mostra" e um esboço em texto para 390 px e 1280 px. Dizer o que conflita com FE-88 (tags) e FE-89 (cache). Não escrever código do sistema.
