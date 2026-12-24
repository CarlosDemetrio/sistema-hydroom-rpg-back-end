# QA - Vigia · R36 (quem saiu do jogo) + R34, R35, R48

## R36 · a segurança PASSOU; a tela tem 2 defeitos médios
4211/8091, 390 px. Banido, removido, pendente e desbanido; claro (todos) e escuro (banido e desbanido).

PASSOU
- API como quem saiu (banido, removido, pendente): leituras da ficha e todas as abas = 403 "Você não participa mais deste jogo."; PUT ficha, PUT vida e POST anotação = 403; listas de fichas do jogo = []. Vida no servidor não mudou.
- Toque com a ficha aberta, com rede e sem rede (nos três casos): ao voltar é recusado, "Não foi salvo: −1 de vida. Você não participa mais deste jogo.", com Tentar de novo e Descartar; Curar e dano travam.
- Recarregar: "Ficha indisponível · Voltar para as fichas". Jogos: "Banido · O Mestre não permite mais sua entrada"; pendente "Aguardando o Mestre"; removido volta a "Pedir para entrar".
- Sem tela em branco, sem erro cru, sem laço (45 s parado: 2 chamadas).
- Desbanido ou reaprovado: abas, ficha e gravação voltam.

DEFEITOS
Média 1. Ação recusada é aplicada depois, sem aviso. A tela diz "Não foi salvo: −1 de vida"; se o jogador não toca em Descartar, a ação fica guardada no aparelho (localStorage sessao:<usuario>:<ficha>) e, ao reabrir a ficha depois do desbanimento ou da reaprovação, entra sozinha (vida 1 para 0 no servidor, sem faixa nem toast). Repetiu com banido, removido e pendente.
  Passos: ficha aberta, Mestre bane, −1, Mestre desbane, reabrir a ficha.
  Esperado: descartar, ou mostrar a faixa de novo e só enviar se o jogador pedir.
Média 2. Com a ficha aberta, as outras abas culpam a internet: "Não foi possível carregar as vantagens / a mochila / as anotações / os atributos / as aptidões · Confira a conexão" + Tentar novamente, que nunca funciona. Junto sai o toast "Você não participa mais deste jogo" ou "Acesso negado" (na Mochila nem toast). Os dados já carregados continuam na tela (nome, vida, bônus).
  Esperado: dizer que não participa mais e oferecer a saída.
Baixa 3. Se o jogo da ficha é o jogo selecionado, recarregar estando banido cai em Jogos sem explicar; o "Banido" pode ficar fora da primeira tela.
Baixa 4. Pendente lê "Você não participa mais deste jogo" e "Esta ficha não existe ou você não tem acesso" na ficha; não diz que aguarda o Mestre (a tela Jogos diz).

Prints: achados/prints/3b/vg-r36-*.png (ban-*, semrede-*, rem-*, pend-*, removido-*, pendente-*, escuro-*).
Não testado: rejeitado, NPC revelado, celular de verdade. O "sem rede" é simulado no navegador.
Não avaliado: quem saiu ainda lê a configuração do jogo (GET configuracoes/racas = 200), mas o jar da 8091 é das 19:26, anterior ao merge ffd2c76 (19:32). Retestar com jar novo.

## Listas (a segunda passada do FE-25 ainda não entrou) · as três continuam
- R34 (baixa): ordem que falha por rede mostra dois avisos ("Sem conexão" + "Erro ao salvar a ordem"). vg-r36-r34.png
- R35 (baixa): máximo 2 < mínimo 10: campo diz certo, aviso diz "Preencha todos os campos obrigatórios". vg-r36-r35.png
- R48 (baixa): Descer pelo teclado salva, e o foco vai para o "Fechar" do aviso, não para o item movido.

## Dados
Criei o jogo 14 "VIGIA R36" (ficha 70, atributo não chegou a ser criado) e apaguei o jogo (204). Participei com mestre e jogador2. Não toquei nas contas qa-periscopio-*. Portal de volta como jogador2, jogo 12, tema claro.
