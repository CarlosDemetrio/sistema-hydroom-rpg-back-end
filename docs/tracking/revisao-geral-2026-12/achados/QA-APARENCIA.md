# QA - Vigia · aparência do personagem (tela 163b577, servidor novo) · 390 px

**Passa.** Nenhuma falha grave nem perda de dado gravado; 1 falha baixa e 3 observações.

| # | Item | Resultado |
|---|---|---|
| 1 | Criação com aparência | PASSOU, com a falha A |
| 2 | Mestre configura raça e abre exceção | PASSOU |
| 3 | "Quem é" na ficha; NPC sem cobrança | PASSOU |
| 4 | Miúdos | Concluir e foto PASSOU; foco no passo 3 só em parte provado |

## Falha
**A · baixa · a Revisão diz "Falta" para o que está preenchido fora da raça.**
1. Jogador preenche altura 1,72, idade 30, olhos violeta, cabelo preto. 2. Troca a raça para uma que não aceita (Atlas). 3. Ir à Revisão.
Esperado: dizer que os valores estão fora da raça. Visto: "Falta em Quem é: altura, idade, olhos, cabelo", e logo abaixo os quatro valores. O passo 1 explica certo. vg-duo-j-rev-fora.png

## O que passou
- **Faltas:** Concluir sem altura, idade, olhos e cabelo leva ao passo 1; "Voltar e preencher" foca a altura com "Informe...".
- **Limites:** fora da faixa mostra o valor e a faixa na hora; cores são só as da lista da raça (cor nova do Mestre aparece para o Jogador).
- **Cor fora da lista (troca de raça):** o valor fica, com "não existe em... Opções:" e "Ajuste o valor ou peça uma exceção ao Mestre". O servidor recusa concluir.
- **Rascunho:** recarregar no passo 1 devolve altura, idade, peso, olhos, cabelo e origem.
- **Mestre, raça:** faixas e cores gravam; mínimo maior que máximo é recusado; "Salvar alterações" sem salvar a Aparência avisa que falta.
- **Exceção:** a chave só aparece para o Mestre; o Jogador não se libera (a API ignora); com ela o personagem conclui. "Quem é" mostra cada valor fora com "(liberado pelo Mestre)", claro e escuro.
- **Jogador com exceção:** mudar só a origem grava e mantém a exceção.
- **NPC:** criado sem pedir aparência, fica Ativa, campos sem asterisco, sem "Falta" na Revisão.
- **Celular:** Voltar, Concluir e Mais na mesma linha.
- **Foto:** escolhi uma grande e, 30 ms depois, uma pequena: a prévia e o envio foram a pequena. O envio agora funciona (201), não veio "indisponível".

## Observações (decidir, não contei como falha)
1. Jogador com exceção que muda um valor liberado (idade 30 para 31): "Próximo" dá "Erro Aparência fora do que a raça permite". O 31 fica no rascunho do aparelho e, enquanto estiver, bloqueia também gravar outros campos, até voltar para 30. vg-duo-j-excecao-31-erro.png
2. Aparência da raça: depois de corrigir o mínimo, "O mínimo não pode passar do máximo" continua na tela (vi antes de salvar de novo).
3. A primeira abertura de Configurações > Raças pelo Mestre ficou em branco (escuro, com botões "Tentar novamente" e "Agora não" no DOM); recarregar resolveu. Vi 1 vez, não investiguei.

## Limites
- **Foco no passo 3:** o portal não faz Shift+Tab e o focus() por script não rola a tela. Só provei que a folga de rolagem (108 px) cobre a faixa (105 px); com scrollIntoView, 11 de 12 botões "Aumentar" visíveis ficaram livres e Acrobacia, o último, parou em y=73. Vale conferir no teclado de verdade.
- A foto foi escolhida por script na própria página (o seletor do portal não abriu).
- Não testado: celular de verdade, tempo real da aparência, desvantagens, ajuste do Mestre e peso (sem tela).

Prints: /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/vg-duo-*.png (m-raca-*, j-rev-falta, j-fora-raca, j-troca-*, m-excecao*, j-quem-e, m-npc-*, j-troca-foto).

## Dados
Apaguei o jogo de teste 21 "VIGIA APAR" (e a imagem enviada) e fechei o portal do Mestre que abri. Portal: jogador2, jogo 12, Escama claro.
