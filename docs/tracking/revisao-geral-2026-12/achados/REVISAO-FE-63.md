# Tessela · parecer FE-63 miúdos (a70d086..1ebf23c) — AJUSTAR

Um ajuste, no item 2. Itens 1, 3 e 4: aprovados.

## 1. Gravar o resto apaga a liberação do Mestre
`ficha-wizard.component.ts`, `gravarSemOsPresos`: o "resto" leva os outros campos limitados pela raça (altura, peso, idade, cores) com o valor novo. O servidor só mantém a exceção de quem não é Mestre se NENHUM deles mudou
(`FichaAparenciaService.salvar`: `liberadoAntes && mudou.isEmpty()`).

Visto a 390, servidor `eece9019` e banco meus, ficha concluída, Humano (idade 16 a 90), Mestre liberou idade 100:
- jogador muda idade para 101 e peso de 70 para 80 (dentro da faixa) e toca Próximo;
- PUT `peso 80, idade 100, liberado true` -> 200 com `liberado: false`;
- a tela diz só "Só o Mestre pode mudar este valor liberado" e oferece "Voltar para 100";
- tocar em "Voltar para 100" e Próximo avança sem aviso. No servidor: idade 100, fora da raça, SEM liberação. Só o Mestre refaz.

**Antes desta mudança** o mesmo pedido era recusado inteiro (422) e a liberação ficava (conferido pela API: idade 100, peso 70, liberado true). A entrega chama isso de "regra que já existia"; a regra do servidor é antiga, mas quem passa a acioná-la junto de uma recusa é este código.

**Ajuste sugerido:** quando houver valor preso, o "resto" mantém os SEIS campos limitados iguais aos gravados (só `origem` vai nova); os outros limitados mudados continuam na tela como não gravados, com recado dizendo por quê (ex.: "Gravar o peso agora retiraria a liberação do Mestre"). Teste: preso + peso mudado -> PUT sem peso novo (ou nenhum PUT de aparência) e `liberado` continua true.
Se o dono preferir gravar o peso mesmo perdendo a liberação, a tela precisa avisar antes; é decisão dele.

## O que conferi e está certo
- Recusa só com `origem` junto: nada limitado muda, a liberação fica (código + testes).
- Nada é marcado como salvo sem estar: `aparenciaSalva` recebe só o que foi enviado; o campo preso segue pendente (sair pergunta, rascunho da aba guarda).
  Se o PUT do resto falhar, sobe o erro real, não a recusa do campo.
- Mestre, rascunho e troca de raça: caminho antigo (um PUT inteiro).
- Item 1: preenchido fora da raça vira "Fora do que a raça permite"; vazio segue "Falta em Quem é".
- Item 3: o erro da faixa some quando mínimo e máximo voltam a combinar.
- Item 4: sem commit, certo não mexer sem causa.

## Sugestão (não bloqueia)
Mestre olhando como Jogador (`ehMestreAtivo` falso) também leva a recusa, embora o servidor aceitasse.

## Checks meus
Um por vez, pela fila: ficha-wizard 114, aparencia-campos 13, racas-config 51, 0 falhas.
