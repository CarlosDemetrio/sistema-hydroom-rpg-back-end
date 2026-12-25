# Análise de UI/UX: bônus + dado (2026-12-25)
Dono: "quero um botaozinho nos bonus e na aptidão na visão do jogador/mestre que mostra o valor do bonus + a jogada de dados, ai mostrar o bonus tirando de 1 a 20. mas tem que passar por um ui ux pra refinar a ideia"

## Entendimento
Ao lado de cada bônus (B.B.A, B.B.M, Defesa, Esquiva...) e de cada aptidão, na ficha vista pelo jogador e pelo Mestre (NPC incluído), um botão pequeno abre o total para cada resultado do d20: tirou 1 = bônus+1 ... tirou 20 = bônus+20. A mesa joga com dado físico: a pessoa olha o dado e lê o total, sem fazer conta.

## A refinar
1. **Forma no celular, com uma mão, no meio da jogada:** tabela 1 a 20 inteira à vista sem rolar; tocar no número que saiu e ver o total grande; ou os dois. Escolher UMA e justificar. Quantos toques até o total?
2. **Rolar pelo aplicativo** ("a jogada de dados" pode incluir isso): vale um botão "Rolar" que sorteia de 1 a 20 na mesma peça? Dizer se entra agora, como opção desligável pelo Mestre, e se a mesa vê o resultado. Não deixar complicar o principal.
3. **Onde fica o botão:** a linha já abre o detalhe "de onde vem" (atributo hoje; bônus no FE-111, em construção). Como conviver sem dois alvos confusos de 44 px? Talvez um lugar só com as duas coisas.
4. **Chegar rápido:** hoje testar aptidão exige rolar mais de duas telas. A aba Sessão deveria ter os testes à mão (favoritos, últimos usados, busca)? O Mestre precisa disso no Painel e no NPC.
5. **Regras:** consultar docs/glossario. O dado de teste é sempre d20? Há dado configurável por jogo, crítico no 20 ou falha no 1, modificador de condição, valor negativo? Nada de regra inventada; o que variar por mesa vira configuração com padrão, e a parte é desligável.
6. Atualiza na hora se a condição ou o equipamento mudar com a peça aberta. Funciona sem rede.
7. Leitor de tela, contraste nos 3 temas claro e escuro, 390 px primeiro e 1280/1440.

## Saída
`docs/tracking/revisao-geral-2026-12/ux/PROPOSTA-ROLAGEM.md`, curta: a ideia escolhida, desenho das telas em texto, estados, textos; e uma página HTML de demonstração, que abra sozinha no celular e no computador, com as cores e fontes do sistema, para o dono tocar e ver. Pacote(s) FE-112 em diante (e BE-73 se precisar de configuração) prontos para construir, no formato da seção 6 de ~/.claude/MAESTRI.md. PADROES-UI e PrimeNG 21.1.1 no padrão, sem CSS por cima.
