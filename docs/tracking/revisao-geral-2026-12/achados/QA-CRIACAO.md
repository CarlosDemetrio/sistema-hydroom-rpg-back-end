# QA - Vigia · criação de personagem (tela 33cf8e6, mesma 8091)
390 px úteis, claro e escuro, Jogador e NPC pelo Mestre (assistente em /mestre/fichas/criar). Pode juntar: nada grave.

| # | Critério | Resultado |
|---|---|---|
| 1 | Recarregar devolve só o que a pessoa mudou, com aviso | PASSOU (ver ressalva) |
| 2 | Queda de rede não perde nada | PASSOU |
| 3 | Dois em criação não se misturam | PASSOU |
| 4 | Voltar um passo; depois de Concluir não reabre | PASSOU |
| 5 | Nada coberto pela faixa de pontos | PASSOU no toque (ver observação) |
| 6 | "Mais" na Revisão em 390 reais | NÃO PASSOU |

## O que falhou
**Baixa · 6.** Com 390 px úteis, "Mais" continua numa segunda linha, sozinho, abaixo de Voltar e Concluir personagem. achados/prints/3b/vg-3c-mais-390.png

## Ressalva e observação
- 1: UMA vez, no NPC, um ponto de aptidão marcado não voltou depois de recarregar (tela ainda carregando aos 6 s; passo 3 ficou zerado). Não repeti em 6 tentativas.
- 5 (baixa, só teclado): no passo 3, voltando o foco de baixo para cima, alguns botões (ex.: Aumentar Acrobacia) ficam sob a faixa de 105 px. Medi com focus() por script; o portal não faz Shift+Tab. Passos 2 e 4 limpos.

## O que foi visto
1. Passo 1 antes e depois de criar (nome, raça, classe, descrição) e passos 2 e 3 (pontos) voltam, com "Recuperamos o que você tinha preenchido". Sem mexer, sem aviso. Mestre mudando outro campo: os dois ficam. Mesmo campo: vale o servidor, com aviso próprio.
2. Sem rede ao criar, ao gravar a descrição depois de criar, atributos, aptidões, compra de vantagem e Concluir: "Sem conexão. O que você fez continua aqui.", e repetir grava. Não duplicou ficha. (Compra: o aviso é o de sem conexão e os pontos não saem.)
3. Dois de Jogador e dois de NPC: cada ficha com os próprios nome e pontos.
4. Passo 5 ao 1 um por vez, depois a lista; após Concluir (Jogador e NPC) o voltar não reabre a ficha concluída. "Continuar aqui" não estraga o histórico.

Não testado: fotos, voltar com Detalhes aberto, tempo real, celular de verdade. Queda de rede simulada no navegador.

## Dados
Apaguei o jogo 18 "Prova 390 Trinco" e o meu 19 "VIGIA 3C". Portal de volta: jogador2, jogo 12, tema claro, 390x844.
