# QA - Vigia · sexta leva · telas b781a89 (:4211), servidor 61e6409f (:8091), banco ficha_p3 · 390 px, amostra a 1440 e tema claro

## Impede publicar
**1 falha do roteiro (item 3): em campo já focado, o número digitado se junta ao que estava.**
Não é regressão (é a correção desta leva que não alcança este caso), mas grava número errado.

Passos: Painel do Mestre > "+ XP" num personagem (o campo abre com o último valor, 3000, focado e todo selecionado) > tocar no campo > digitar 100 > Dar XP.
- Esperado: 100.
- Visto: 3000100. Aconteceu de verdade: a Ayla foi do nível 1 ao 35 (corrigi depois pela tela).
- Também no "Corrigir XP" (abre com o valor negativo focado): digitar -3000000 virou "-3000100-3000000".
- Causa (lida no código): src/app/shared/selecionar-numero.ts trata o primeiro toque num campo que o diálogo já focou como "segundo toque" e põe o cursor no lugar tocado.
- Provado com clique do portal (mouse) e com toque simulado (a seleção vai de 0-7 para 7-7). Não testei em telefone físico. Se a pessoa digitar sem tocar, substitui certo.
- Prints: prints/3b/p6/3-xp-abre-selecionado.png e 3-xp-depois-do-toque.png

## Para o dono decidir (não seguraria)
- Item 1: no painel, "Dar XP" abre preenchido com o último valor, não vazio como diz o roteiro. É código antigo (painel-ultimo-xp). Na ficha abre vazio. Junto da falha acima, é o que torna o erro fácil.
- Item 11: deitado (844x390), sem condição, − e + de Vida aparecem (y 231-277). Com o cartão de Condições por cima (2 condições), saem da tela (y 558) e precisa rolar. Print 11-deitado-toque-ficha2.png.
- Item 6: se a resposta do "Avançar rodada" se perde, "Tentar de novo" não avança duas vezes, mas a lista de dano por rodada não volta; a tela só manda conferir.

## Por item
| # | Item | Resultado e prova |
|---|---|---|
| 1 | Conceder XP com motivo | PASSOU na ficha e no painel; histórico mostra motivo, autor e nível; jogador vê sem botões. Ressalva: painel não abre vazio |
| 2 | Corrigir lançamento | PASSOU: prévia "XP 3.000.150 → 150 · nível 35 → 1"; toque duplo gravou 1; original "Corrigido"; aviso "Sobra 1 ponto de atributo gasto a mais" (só prévia, no Bran); nada foi tirado |
| 3 | Números | **FALHOU** nos campos já focados (acima). Dano, dinheiro, custo de habilidade e mais/menos: certos |
| 4 | Cadastro de Condições | PASSOU: padrão, criar, editar −5 → −3 digitando, excluir em uso diz "2 fichas (Ayla P3 e Bran P4)" |
| 5 | Sessão | PASSOU: aplicar e retirar com 4-5 s de atraso, um envio só; acumulou ×2 (Vigor −10); ao retirar, números idênticos aos de antes; jogador só vê Caído e Sangrando, API recusa o resto (403) |
| 6 | Painel | PASSOU: "2 receberam. Não receberam: Fumaca P5"; rodada com toque e com resposta perdida avançou 1; fechar com dano pendente avisa |
| 7 | Descansar ("Restaurar tudo") | PASSOU: saem a de rodada e a "até descansar", fica "até retirar" |
| 8 | Morto | PASSOU: Mestre retira; jogador não tem o botão e a API recusa (422) |
| 9 | Desligar Condições | PASSOU: confirma "2 personagens usam"; números voltam, nada sobra no jogador (ao vivo), ficha e painel; religar devolve |
| 10 | Moedas | PASSOU: "1,5" recusado com texto; "1.500" gravou 1500; excluir em uso: "A moeda não foi excluída" |
| 11 | Aviso e deitado | PASSOU no aviso (y 600-653, Voltar livre); deitado com a ressalva acima |
| 12 | Fumaça | PASSOU: "Fumaca P6" até concluir, dano, cura, Golpe P5, gastar 5 Prata, ler o mural |

1440 e claro (condições, painel, sessão, histórico de XP, mural, habilidades): sem defeito visto e sem rolagem lateral. Condições e mural também a 390 claro.

## Limites
- Rede lenta e resposta perdida por repassador meu (:4212), derrubado. Nenhuma suíte rodada.
- Deitado: o portal tem ponteiro de mouse; emulei o toque (matchMedia e CSS) pelo repassador.
- Parte da preparação (aplicar condições, matar/devolver ficha, devolver XP) foi pela API como Mestre.

## Banco (ficha_p3)
Partes todas ligadas. Condições do Bran e da Ayla retiradas; XP da Ayla devolvido a 0 (ficam 4 lançamentos no histórico).
**Não dá para desfazer:** marquei a "Fumaca P5" como MORTA para o item 8 e o sistema não deixa voltar (estado final).
Ficaram: condições padrão e "P6 Fraqueza" no jogo VIGIA P3, ficha "Fumaca P6" (Golpe P5, 45 Prata).

Prints: prints/3b/p6/
