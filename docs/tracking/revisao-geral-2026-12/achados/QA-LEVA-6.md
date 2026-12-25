# QA - Vigia · tela d30a844 (:4211) · servidor qa-r5 (:8091) · 390 px, Mestre e Jogador ao mesmo tempo

**Resultado: não passa.** 3 falhas: texto perdido ao banir (média), conta bloqueada com diálogo aberto (média) e Vida antiga na reabertura da Sessão (média/baixa). Nada gravou errado.

Prints em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/ (vg-r5-*).

| Item | Resultado |
|---|---|
| 1. Falha A (banir com diálogo aberto) | NÃO PASSOU: a tela sai na hora, mas o texto se perde |
| 1. B (Essência ao vivo) | PASSOU, Jogador e Mestre (2 s) |
| 1. C (conta bloqueada) | PASSOU sem diálogo (5 s); com diálogo aberto NÃO PASSOU |
| 1. D, E, F (Aptidões, criação, menu) | PASSOU |
| 1. Quem digita não perde texto em mudança ao vivo | PASSOU no editor do Diário (Essência, Aptidões, Habilidades e XP mudando) |
| 2. Miúdos 1, 2, 3 | PASSOU |
| 2. Miúdo 4 (Raças em branco) | Abriu normal, não reproduziu |
| 3. Abrir, ficha, trocar de ficha e de conta, sair | PASSOU: nada de outra ficha ou conta |
| 3. F5 / reabrir na Sessão | NÃO PASSOU: valor antigo por instantes |
| 3. Sem rede depois | PASSOU |

## Falhas

**A · média · banir apaga o texto digitado, sem "Copiar".**
1. Jogador: ficha > Diário > Nova anotação, escrever. 2. Mestre bane.
Esperado: aviso, dados somem, "Este texto não foi salvo" com Copiar. Visto: só "Você não participa mais deste jogo" + Meus jogos; o texto some. 3 de 3 vezes.
vg-r5-A1-digitando.png, vg-r5-A2-banido-sem-texto.png
Pista (medida com window.ng): o texto É guardado em `textoPerdido`, mas o `app-ficha-detail` é recriado logo depois (o elemento deixa de ser o mesmo) e a instância nova, com `textoPerdido` nulo, substitui a antiga. Suspeita, não provada: o `getUserInfo()` de `perderAcesso` faz o layout recriar o outlet.

**C' · média · conta bloqueada com "Nova anotação" aberta: não diz o motivo e salvar não faz nada.**
1. Jogador escrevendo no Diário. 2. Admin bloqueia a conta.
Visto: aparece só "Descartar anotação?" (nenhum aviso de bloqueio). Em "Continuar escrevendo", o topo vira "Entrar", a ficha continua à vista por trás e "Criar anotação" leva 401 sem mensagem nem ir ao login. O texto fica na tela.
Esperado: aviso de conta bloqueada, dados somem, texto com Copiar.
vg-r5-C-bloqueada-com-dialogo.png, vg-r5-C-bloqueada-continuar.png

**R1 · média/baixa · reabrir a Sessão mostra a Vida antiga até o servidor responder.**
1. Jogador na Sessão (Vida 3/4). 2. Sai do app. 3. Mestre muda para 1/4. 4. Jogador reabre, com rede lenta.
Visto: 3/4, com os botões, sem dizer que é antigo, até a leitura do estado chegar (cerca de 4 s com 4 s de atraso); depois 1/4. No F5 apareceu igual (2/4 com o servidor em 3/4, 1,5 s).
É a mesma ficha e a mesma conta: parece o "último visto" guardado para funcionar sem rede. O pedido era "nenhum dado velho, nem por um instante"; decidir se vale manter com um marcador "atualizando" ou esconder quando há rede. vg-r5-R1-vida-velha.png

## O que passou
- **D:** a seção de Aptidões some ao vivo, sem o cartão enganoso, e volta.
- **E:** criação no passo Aptidões pula para "3 de 4: Vantagens" com aviso; religando volta "de 5" e o ponto marcado continua.
- **F:** item Habilidades do menu acompanha, com o menu aberto ou fechado.
- **Miúdo 1:** "Falta em Quem é: olhos. Fora do que a raça permite: idade."
- **Miúdo 2:** 95 → 96 com origem: recusa no campo com "Voltar para 95", origem gravada, 95 e exceção mantidas; Voltar + Próximo segue.
- **Miúdo 3:** "O mínimo não pode passar do máximo" aparece e some ao corrigir; grava.
- **Abertura lenta (1,5 a 4 s por chamada):** abrir o app, abrir ficha, trocar de ficha (inclusive voltando no meio do carregamento), sair (aparelho fica sem dados guardados), entrar com outra conta, abrir pela URL a ficha da conta anterior: nada de outra ficha ou conta apareceu em nenhum quadro.
- **Sem rede:** "Sem conexão · 2 guardadas"; fechei o app e reabri com rede: chegaram uma vez só (4 → 2), fila vazia.

## Como testei e limites
- Rede lenta e sem rede por um repasse meu (:4212 → :4211) que também gravava o texto da tela a cada quadro, inclusive entre os F5. Já derrubado. O "sem rede" não é Wi-Fi de celular.
- F5 sem rede não foi testado.
- A digitação durante mudança ao vivo foi testada no Diário; não repeti "Conceder XP" do Mestre.
- Remover (em vez de banir) com diálogo aberto não foi testado.
- Desvantagens ignoradas, como pedido.

## Dados
Apaguei o jogo de teste 23 "VIGIA R5". jogador2 foi bloqueado e reativado (está Ativa). O portal "QA Vigia" voltou a jogador2, em Jogos. Criei os portais "Vigia Mestre" e "Vigia Admin" e deixei abertos (não fecho portal sem pedido).
