# Revisão 3a do FE-5D (0aa89fe): AJUSTES. Revisor - Quilate, 24/12
W = features/jogador/pages/ficha-form/ficha-wizard.component.ts. "Sonda" = teste do revisor que reproduziu o caso na classe, sem navegador.
## Altos
- A1. W:1066-1079, 1165-1190: ponto tocado durante o salvamento se perde; tela e Revisão mostram 6, servidor ficou com 4 (sonda). Vale para passo 1 e aptidões. Travar o passo enquanto ocupado(), ou regravar se ainda mudou() antes de avançar; concluir() não segue com mudança pendente. Teste com Subject.
- A2. W:1149-1154, 1066-1089: trocar para raça ou classe com menos pontos, depois de gastar, prende no passo 1 (422 do PUT; todo caminho regrava o passo 1).
  a) Front: não mandar PUT do passo 1 sem mudança; na recusa, dizer o que fazer, oferecer desfazer a troca e ir para Atributos.
  b) Back: ver Decisões.
## Médios
- M1. W:948-951, 1080-1086: sem rede, Sair e Voltar não funcionam. "Sair sem salvar" com confirmação; Voltar mantém o que está na tela.
- M2. W:1140-1147: depois de criar, pôr ?fichaId= no endereço com replaceUrl; hoje recarregar abre formulário em branco e cria segundo rascunho.
- M3. Sem canDeactivate nem beforeunload: Voltar do navegador, menu e troca de jogo perdem pontos não gravados. Gravar ou perguntar.
- M4. W:1040-1049, 1024-1036: na Revisão, falha ao carregar vantagens vira "Nenhuma vantagem" e falha do saldo esconde a sobra. Tratar como erro com "Tentar novamente"; saldo entra em revisaoPronta (W:704).
- M5. W:1126, 948: Sair sem nome válido descarta tudo sem avisar. Avisar antes.
## Baixos
- B1. W:841-849: regra mudada no meio não atualiza total de pontos nem listas. Fechar até o FE-20.
- B2. "Rascunho salvo" continua escrito com mudança pendente.
- B3. Resposta perdida ao criar: "Tentar novamente" cria outro rascunho. Para o back.
- B4. Montar o template em pelo menos um teste, junto com A1.
- B5. h2 dos passos em text-2xl; rótulo de categoria sem maiúsculas.
- NPC: faltam asserções de voltar para /mestre/npcs a partir de NPC existente e do título "Criar NPC".
## Certo
Toque duplo, trava da compra, R23 (NPC sem teto), rotas ao concluir, troca de raça e classe recarrega listas, jogo sem raça ou classe com motivo, lista do 400 ao concluir.
## Decisões (Orquestrador)
- A2b: SIM. Em RASCUNHO o back aceita a troca e o saldo fica negativo; o resumo devolve o negativo de verdade (hoje FichaResumoService corta em 0); completar() passa a validar atributo e aptidão além de vantagem, com mensagem que diz quanto retirar. Fora de RASCUNHO e NPC: sem mudança. Feito por Alicerce no BE-3 bloco 3. Front mostra "8 pontos a mais: retire 8" e só bloqueia Concluir.
- A1: travar os campos durante a gravação E conferir antes de avançar.
- B3: chave de criação enviada pelo front, junto com o BE-14A ou depois; não trava a entrega.
## Roteiro do QA (390x844, 360x800, 1440; claro e escuro)
1. Criar do zero e comparar todos os números da Revisão com a ficha. 2. Rede lenta: mexer em + durante "Salvando", nos passos 1, 2 e 3. 3. Gastar tudo com classe que dá extra e trocar para uma que dá menos; idem raça, e raça que proíbe a classe. 4. Sem rede em cada salvamento e ao entrar em cada passo. 5. Recarregar e expirar a sessão em cada passo; contar rascunhos. 6. Voltar do navegador com pontos não gravados; sair sem nome com história. 7. Toque duplo em Próximo, Concluir e Tentar novamente. 8. Rede lenta comprando vantagem: Próximo, Voltar, bolinhas, Sair, Voltar do navegador. 9. Mestre exclui raça, classe ou gênero com rascunho aberto. 10. Jogo sem raça, classe, níveis, atributos ou aptidões. 11. Pontos sobrando. 12. NPC: criar e editar com atributos em 40; Voltar leva aos NPCs. 13. Celular: "Mais", "Ver resumo", teclado aberto.
