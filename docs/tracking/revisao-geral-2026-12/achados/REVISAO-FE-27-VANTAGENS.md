# 3a · passos da criação, Cadarço: de2f23c a b3a8e2d: AJUSTES (1)

## 1. MÉDIO · falta parte do item 2 do pacote nas Vantagens (88f8405)
FE-27.md, "a pessoa entende o que está comprando": "Mesma coisa para o dado que evolui: dizer qual é no nível 1 e no próximo". `step-vantagens.component.ts` só escreve sigla por extenso (`porExtenso`, :71) e mostra a descrição; não diz o dado. Conferido lendo o código; não achei entrega que declare isso fora. Se o dado não chega à tela, basta registrar.

## Sobra, não bloqueia
- df0c331/b3a8e2d, segundo voltar com a pergunta aberta: no navegador, quando Minhas fichas é a primeira tela do app no histórico (app instalado ou aberto direto nela), o segundo voltar ainda sai do app e perde o digitado. Era assim antes.
- b3a8e2d, salto de várias entradas (voltar segurado) do passo 3 para fora + gravação que falha + "Continuar aqui": cai no passo 1, não no 3. As entradas dos passos têm o mesmo `ɵrouterPageId`, e o roteador anda só 1. Nada se perdeu no roteiro.

## Conferido
- b3a8e2d no navegador: voltar, "Continuar aqui", voltar de novo e "Sair sem salvar" terminam em Minhas fichas, sem apagar a entrada. Só a criação chama location.go/replaceState no app, e é a única rota com canDeactivate.
- de2f23c, df0c331, 5901a88, 3f136e2 lidos: "Próximo" com aria-label completo, "Rascunho salvo" some em 4 s e o erro fica, menu até o passo alcançado (no computador, ficha nova também não pula à frente), cores no resumo.
- Vantagens: categorias fechadas, abrem na busca, "O Mestre concede" fora de "Posso comprar".
- Specs: 6 arquivos em 3f136e2 = 135/135, tsc ok; casca e saída em b3a8e2d = 74/74. Sem lint nem build; Vantagens não vistas no navegador; prints não vistos. tsc não rodado em b3a8e2d.
- Não vi o efeito do 'computed' junto da recarga por versão nova (fix/fe-instalar): conferir na junta.
