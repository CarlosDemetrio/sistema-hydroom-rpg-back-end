# QA - Vigia · 4ª publicação · tela 39e3879 (:4211), servidor 6a92151c (:8091), banco ficha_p3 · 390 px

**Resultado: nada impede publicar** (nada gravou errado, nada contou duas vezes, nenhum dado sumiu). **Os itens 8 e 9 não passaram inteiros.**

Prints em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/p4/

## Impede publicar
Nada encontrado. Por isso não houve entrega parcial "grave".

## Falhas (não impedem; o dono decide se publica com elas)

**9 · média · o erro sem servidor demora mais que 15 s, e com o servidor mudo não aparece.**
Simulado por um repassador meu; app já aberto, navegando pelo menu.
- Respondendo 503: a tela só troca aos 15 s (aviso "O servidor não respondeu"), fica em blocos de carregamento e o "Tentar novamente" aparece aos **30 s**. Medido em Minhas fichas; na ficha apareceu entre 20 e 66 s.
- Sem resposta nenhuma: em 80 s o menu continuou aberto na tela antiga, sem aviso nem erro. O botão "Atualizar" de Jogos, em 100 s, também não disse nada. 9-fim-mudo.png, 9-mudo-atualizar.png
- Abrindo o app (carga inicial) com 503: só "O servidor está demorando para responder", sem botão, por mais de 70 s; volta sozinho quando o servidor volta. Pode ser intencional (espera o servidor acordar); o roteiro fala em tela comum.
- Passou: nada de "Erro 503" cru; o aviso "demorando" não cobre botão. O aviso de erro que vem depois aparece no topo e **cobre por alguns segundos "Voltar", "Ações da ficha" e Vida/Essência**. 9-aviso-abas.png

**8 · média · dois toques rápidos em "Próximo" no passo 3 pulam Vantagens.**
Criação > Aptidões > dois toques. Um toque vai ao passo 4; dois vão ao 5 (3 de 3 com toque real; também com 120 ms de intervalo). Nada se perde, dá para voltar. Os dois toques no "+" contam 2 pontos, certo. 8-um-toque.png, 8-dois-toques.png

**8 · baixa · "172" + tecla Tab vira 20,00 m.**
"172" tocando em outro campo ou com Enter vira 1,72 m; "1,72" e "1.72" digitados tecla a tecla também. Só "172" saindo com Tab (teclado físico; não sei se o "Avançar" do celular manda Tab) fica 20,00 m, com aviso de fora da faixa. Se "1.72" for colado de uma vez, também vira 20,00 m.

## Resultado por item
| # | Item | Resultado |
|---|---|---|
| 1 | Jogo antigo sem moedas | PASSOU: ficha antiga abre e salva, Mochila sem erro, moedas padrão com um toque |
| 4 | Carteira do Jogador | PASSOU: ganhar, gastar, trocar, saldo insuficiente bloqueado, "2,5" recusado, "1.000" aceito, extrato em 3 páginas; voltar durante o envio não duplica; resposta perdida + "Tentar novamente" conta uma vez |
| 3 | Dinheiro inicial | PASSOU: aviso ao fechar sem salvar; ficha nova recebe 50 Prata (classe) e 3 Ouro (raça); trocar de classe não duplica |
| 7 | Títulos | PASSOU: dar do jogo e na hora (94 letras), escolher o que aparece (Mestre vê ao vivo), retirar; etiqueta "Título" no seletor de raça, "começa com o título" na criação; não aparece para comprar |
| 6 | Usar item | PASSOU: poção com pedido cortado avisa e não gasta; resposta perdida + repetir gasta uma só; durabilidade 3 > 0 e "Quebrado" |
| 8 | Criação e login | NÃO PASSOU inteiro (ver acima). Passou: login recusado com ?codigo= mostra o código |
| 2 | Moedas | PASSOU: criar, renomear, cor, valor, reordenar e voltar (valores voltam), excluir do meio diz em número o que muda, em uso é recusada com motivo e nomes, preço dos itens em Ouro |
| 5 | Mestre dá e tira de vários | PASSOU: Jogador vê sem recarregar; tirando mais do que um tem, diz de quem tirou e por que não do outro; repetir não tira de novo |
| 10 | Não quebrou | PASSOU: ficha do zero, nível 2 ao vivo, comprar vantagem, distribuir ponto, Vida e Essência entre os dois, anotação, NPC escondido e revelado, temas |
| 9 | Sem servidor | NÃO PASSOU (ver acima) |

## Melhorias (não são falha)
- Título longo ocupa quase metade do topo da ficha no celular. 7-jogador-titulo.png
- Resposta perdida ao gastar durabilidade: o Mestre vê "Sem conexão" já com o valor novo na tela; pode tocar de novo achando que não gastou. 6-desgaste-perdido.png
- Excluir moeda em uso só recusa depois do "Sim, excluir".

## Limites
- Falhas de rede e servidor por repassador meu (:4212), já derrubado. A 8091 e a 4211 não foram tocadas.
- Alguns dados de apoio foram criados pela API como Mestre: itens na mochila, item "Tocha VG" (3 usos) e 25 movimentos para paginar.
- "Dar a vários" foi com duas fichas do mesmo Jogador. O "Desfazer" do item usado não foi testado. Seletor de classe com título: não testei à parte (testei o de raça).
- Temas novos medidos em Mochila, Moedas e painel do Mestre (6 combinações): sem contraste baixo nem rolagem lateral.

## Dados deixados no banco
VIGIA P3: moedas Bronze, Prata, Ouro, Joia e Diamante; Guerreiro dá 50 Prata; Humano dá 3 Ouro e o título "Filho da Muralha"; ficha "Bran P4" (nível 2); NPC "Ogro Escondido" visível; item "Tocha VG". Os portais continuam abertos.

---
# Vigia · repescagem · telas 29e0fef (:4211), servidor 6a92151c (:8091), ficha_p3 · 390 px

**Nada impede publicar.** (a), (b), (c) e (d) passaram, com uma ressalva: não existe botão de exportar o jogo na tela.

- (a) Passou. Próximo e Voltar com dois toques andam um passo (toque real e com 60, 120 e 300 ms). Altura 172 e 181 + Tab e 1.72 / 1.65 colados viram metros.
- (b) Passou. Repassador meu, 503 e mudo: Minhas fichas pelo menu 16,5 / 17,5 s; ficha 16,5 / 17,5 s; Atualizar de Jogos 15,5 / 16,5 s; entrada no app 12,8 / 14,9 s com "Tentar novamente". Nenhum aviso por cima dos botões durante o erro; em todos a tela voltou ao tocar.
- (c) Passou. Título de 94 letras fica em duas linhas com reticências, sem rolagem lateral. Na segunda linha só cabe "Guardião..." (o texto inteiro está em Ficha > Títulos).
- (d) Passou. Abrir ficha; −1 de vida e Aplicar dano 1, desfazer volta (conferido após recarregar); ganhar e gastar 1 Bronze; trocar VIGIA P3 → P3 B → P3 no topo.
  - Exportar: **não achei botão em nenhuma tela** (o código tem o serviço, nenhum componente o chama). Chamei a rota pela sessão do Mestre: 200, 122 KB, JSON completo com moedas. O ajuste 29e0fef não dá para ver na tela.

Visto de passagem (não bloqueia): depois de voltar do erro na ficha apareceu o aviso "Sua vida mudou: 2 → 1", que cobre "Voltar" e "Ações da ficha" por alguns segundos.

Deixado no banco: rascunho "Rep P4" no VIGIA P3. Repassador (:4212) derrubado; 4211 e 8091 no ar; portais abertos. Não rodei suíte.
Prints: docs/tracking/revisao-geral-2026-12/achados/prints/3b/p4/r-*.png
