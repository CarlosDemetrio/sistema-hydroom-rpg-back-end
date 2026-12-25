# QA - Vigia · tela 5072a92, servidor novo (8091) · 390 px, Mestre e Jogador ao mesmo tempo

**Resultado: não passa limpo.** Nada grava errado nem perde dado; 3 falhas médias e 3 baixas, todas de tela que não reage sozinha.

| # | Critério | Resultado |
|---|---|---|
| 1 | Tempo real | PASSOU nos dados (0,4 a 1,3 s); NÃO PASSOU na mudança de regra (B, D, E, F) |
| 2 | Canal cai e volta | PASSOU |
| 3 | Banir, remover, pendente | PASSOU, menos com diálogo aberto (A) |
| 4 | Aprovar conta e bloqueio | PASSOU; bloqueio não aparece sozinho (C) |
| 5 | Partes desligadas | Na criação do zero PASSOU; no meio da sessão ver B, D, E, F |
| 6 | Três temas | PASSOU |

## Falhas (prints em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/)

**A · média · banir com um diálogo aberto não tira nada da tela.**
1. Jogador: ficha > Diário > Nova anotação, escrever. 2. Mestre bane. 3. Esperar 35 s.
Esperado: aviso, dados somem, texto com Copiar. Visto: diálogo e dados continuam; por trás só "Isto mudou em outro lugar". Ao tocar em Criar anotação aparece certo. Sem diálogo leva 0,5 s.
Caminho Cancelar > Descartar: sai certo, mas o texto é descartado sem passar pelo Copiar. vg-duo-j-banido-dialogo.png (remoção com diálogo não testei à parte).

**B · média · Essência desligada ou religada não muda a aba Sessão aberta (Jogador e Mestre).**
1. Jogador na Sessão. 2. Mestre desliga Essência. Visto: cartão e rodapé continuam por 21 s; só recarregar resolve. Religar também não volta.
Se tocar em -1, vem "Não entrou... A essência está desligada neste jogo" e o cartão some. Membros, prospecção, ameaça, peso e aptidões mudam ao vivo.
Pista: na mudança de regra a tela não relê o estado-combate. vg-duo-j-ess-off-vivo.png / vg-duo-j-ess-off-reload.png

**C · média · conta bloqueada com a tela aberta não vê aviso sozinha.**
1. Jogador na ficha. 2. Admin bane a conta. 3. Esperar 90 s. Visto: ficha inteira na tela. No toque seguinte vai para o login com "Sua conta foi bloqueada" (certo). Confirmado na 4211. vg-duo-j-conta-banida-ficha.png

**D · baixa · Aptidões desligadas ao vivo deixam um cartão com texto enganoso** na aba Ficha: "Esta ficha ainda não tem aptidões. O Mestre precisa configurar as aptidões do jogo." Recarregando, a seção some. vg-duo-j-aptidoes-off-vivo.png

**E · baixa · criação aberta no passo Aptidões não reage** ao desligar. No Próximo vem "Erro: As aptidões estão desligadas neste jogo", o ponto marcado é descartado e passa a "3 de 4". Religar não traz o passo de volta na mesma tela (esperei 6 s). vg-duo-j-criacao-sem-aptidoes.png

**F · baixa · em "Minhas fichas" o menu não acompanha Habilidades** ligada ou desligada (30 s ou mais parado); só muda ao navegar.

## O que passou
- **Tempo real:** dano, cura e essência nos dois sentidos 1,2 a 1,3 s; XP 0,5 s; item 0,5 s; vantagem 0,6 s; ajuste 0,6 s; prospecção 0,4 s; anotação 0,7 s. Sem esqueleto nem salto de rolagem.
- **Digitação:** com "Nova anotação" (Jogador) e "Conceder XP" (Mestre) abertos, texto e foco ficaram; XP somou certo sem desfazer a vida.
- **Sem rede:** "Sem conexão · 2 guardadas"; na volta cada toque foi uma vez (Mestre pôs 20, ficou 18) e o que o Mestre mandou chegou, com um aviso só.
- **Acesso:** banir e remover sem diálogo 0,5 s ("Você não participa mais deste jogo"); pendente volta a Jogos com "aguardando o Mestre"; Copiar funciona.
- **Contas:** nova cai em "aguardando"; aprovada como Jogador entra pelo "Verificar de novo"; como Mestre cai em "Crie seu primeiro jogo"; recusada vê "conta bloqueada".
- **Partes desligadas antes de criar:** 4 passos, nenhum resto na criação, Ficha, Vantagens nem Mochila.
- **Temas:** Escama, Runa e Animus, claro e escuro, mantidos ao reabrir; 6 telas cada, sem falha de contraste.

## Como testei e limites
- Sem rede e queda do canal simuladas dentro da página (só no Jogador), não no Wi-Fi.
- Contas novas: cópia minha (mesmo jar na 8092, banco próprio, login falso 8098, repasse 4212 para a tela da 4211), porque a 8099 só tem 4 contas fixas. Já derrubada.
- "Ajuste do Mestre": não achei tela de ajustes nesta versão; criei pela API. O total muda no Jogador, mas o nome do ajuste não aparece na aba Ficha.
- Observação: "Conceder XP" reabre com o último número digitado depois de Cancelar.
- Não testado: fotos (nem a mensagem de indisponível), opção "Aparelho", temas no Mestre, voltar com diálogo aberto, celular de verdade.

## Dados
Apaguei o jogo de teste 20 "VIGIA DUO" e fechei o segundo portal que criei. Bani e desbani a conta jogador2 na 8091 (voltou Ativa). Portal: jogador2, jogo 12, Escama claro.
