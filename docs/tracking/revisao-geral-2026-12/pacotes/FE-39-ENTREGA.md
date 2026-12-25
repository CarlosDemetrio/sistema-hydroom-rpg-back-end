# FE-39 · Imprimir ou salvar a ficha em PDF — entregue

Commit `928d93f` em `fix/fe-imprimir` (sobre `b781a89`), sem push.
6 arquivos, +941 −1: rota `fichas/:id/imprimir`, um item no menu do cabeçalho (com o spec dele) e a página `ficha-imprimir/` (componente, `folha.ts`, spec).

## Checks
- Specs (página, cabeçalho, ficha-detail, rotas, navegação, voltar-fecha.cobertura): 6 arquivos, 143/143.
- Vermelho antes: 11 falhas com a página vazia e o menu sem o item.
- A execução final rodou 3 vezes, não 1: o Vitest não resolve `templateUrl` (juntei no componente) e não entrega `input()` de sinal ao filho (substituto no spec).
- tsc, build e lint dos alterados limpos (o build mantém 2 avisos de arquivos que não toquei).
- jev-gate: `DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao`

## Prova (papiro-pdf/)
- `cheia-claro`, `cheia-escuro` (3 folhas A4); `vazia-claro`, `vazia-escuro` (2 folhas). Claro e escuro iguais pixel a pixel.
- `cheia-escuro-com-fundos`: com "gráficos de plano de fundo" a margem saía escura no tema escuro; corrigido.
- 390 px sem rolagem lateral; menu → folha → voltar; o Mestre abre; outro jogador vê "sem acesso" (com o aviso de erro que o app já mostra no 403).
- Os PDFs vêm do Chrome em modo sem janela. **Safari do iPhone não conferido.**

## Diferente do pacote
- Sem `preview {}`: o resumo já traz as origens. Sem a lista de títulos: o exibido vem na ficha.
- Condições valendo: uma linha no topo; os números são os do servidor.
- Jogo com moedas mostra o dinheiro mesmo zerado (some só sem moeda cadastrada).
- Parte desligada (aptidões, essência, ameaça, membros, habilidades, carga, condições): provada em teste, não no PDF.

## Não sai na folha
Dados de prospecção, dados dados por item, descrição do personagem, anotações, imagens, histórico.

## Sugestões (não feitas)
- Usar o nome do personagem no nome do arquivo PDF (hoje sai o título do app).
- Texto de ajuda sobre a impressão.
