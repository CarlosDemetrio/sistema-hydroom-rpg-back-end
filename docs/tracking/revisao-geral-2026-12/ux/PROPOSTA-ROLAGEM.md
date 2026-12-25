# Proposta: o bônus com o dado
Pedido do dono (25/12): "um botaozinho nos bonus e na aptidão (...) mostrar o bonus tirando de 1 a 20".
Combina com `PROPOSTA-JOGADOR.md`: usa os três lugares que ela reservou e entra depois do FE-120 e do FE-121. Demonstração para tocar: `demo-rolagem.html` (na pasta de entregas; abre sozinha, sem internet). **Nada é construído sem o ok do dono.**

## 1. A ideia
**O próprio número é o botão.** Bônus e aptidões ganham o contorno de botão e um d20 desenhado ao lado. Um toque abre uma gaveta só, com duas partes:
1. **a tabela de 1 a 20 inteira**, sem rolar em 390x844: em cima o número do dado, embaixo o total;
2. **"De onde vem o +6"**, a mesma conta que o FE-111 fez.

```
┌ B.B.A +6                                    × ┐
│ Ache o número do d20. O total está embaixo.   │
│ ┌──1──┐ ┌──2──┐ ┌──3──┐ ┌──4──┐ ┌──5──┐       │
│ │  7  │ │  8  │ │  9  │ │ 10  │ │ 11  │       │
│   ... 4 linhas de 5, até 20 = 26              │
│ De onde vem o +6                              │
│ Atributos  (FOR + AGI) / 3 = (10 + 5) / 3  +5 │
│ Classe: Guerreiro                          +1 │
│ Total                                      +6 │
└───────────────────────────────────────────────┘
```

**Por que a tabela, e não tocar no número que saiu:** a tabela pede 1 toque e um olhar; tocar no número pede 2 toques, e o segundo exige pontaria com uma mão só. A tabela também mostra quanto é preciso tirar para chegar num valor.

**Por que uma gaveta só:** com dois botões por linha (dado e origem), a pessoa teria de lembrar qual é qual. Assim, o contorno com o dado diz "isto se testa", e o pontilhado diz "isto só tem conta". Atributo e ímpeto continuam pontilhados, como hoje.

## 2. Chegar rápido
| Tarefa no celular | Hoje | Depois |
|---|---|---|
| Total de um bônus | rolar, ler e somar de cabeça | 1 toque; os seis primeiros à vista ao abrir, sem condição ativa |
| Total de uma aptidão usada há pouco | 2 toques, mais de 2 telas de rolagem e a soma | 1 toque, com pouca rolagem |
| Total de outra aptidão | o mesmo | 2 toques, com busca |
| Mestre: teste de um jogador ou NPC | abrir a ficha e procurar | 2 toques no Painel |

- **Sessão, cartão "Para rolar":** os bônus; abaixo, "Aptidões", com as últimas quatro usadas e o botão "Ver as 24 aptidões", que abre a lista com busca. No celular o cartão já fica logo depois da Essência (FE-121).
- **As quatro não trocam de lugar.** A nova entra no lugar da mais antiga, e o dedo acha a de sempre no mesmo ponto. Não há favorito para configurar. A lista fica guardada no aparelho.
- **Aba Ficha:** o mesmo botão nos bônus de Números e em cada linha de Aptidões (FE-120). O meio da linha fica vazio: o botão é o próprio total, à direita.
- **Painel do Mestre:** botão "Testes" em cada personagem e NPC, com bônus e aptidões na mesma gaveta. Abrir um número troca o conteúdo; a seta volta. Nunca há uma gaveta por cima da outra.
- **Ficha do NPC, vista pelo Mestre:** é a mesma tela, ganha tudo junto. Jogador olhando NPC liberado continua como hoje, só com os números.

## 3. Regras: o que o glossário diz
| Dúvida | Resposta |
|---|---|
| O dado é sempre d20? | O glossário não diz. O d20 vem do pedido do dono. Fica como padrão, e o Mestre pode trocar (d4 a d20) |
| 20 é crítico, 1 é falha? | Não existe no glossário. O 1 e o 20 não têm destaque nem texto |
| Condição muda o teste? | Sim, e o total já conta. Aparece em "De onde vem": "Condição: Caído −2" |
| Total negativo ou zero? | Mostrado como é: com −3, tirar 1 dá −2. Nada é cortado em zero |
| Dado de prospecção | Continua somado por fora, como hoje |

Um ponto a saber: no cadastro padrão, Defesa é "redução passiva de dano" e Esquiva é "valor de referência". Pelo pedido, elas também ganham o dado.

**Configuração do Mestre** (Regras do jogo, "Na mesa"): "Dado nos testes", ligado, d20. Desligado, os números voltam a abrir só "De onde vem".

## 4. "Rolar" pelo aplicativo: não entra agora
A mesa usa dado físico. Um sorteio no aplicativo levanta outras perguntas: quem vê, se vale repetir, se fica registrado. Sem essas respostas, atrapalha o principal. Se o dono quiser, vira pacote próprio, desligado por padrão. A tabela não muda.

## 5. Estados e textos
| Estado | O que aparece |
|---|---|
| Condição ou equipamento muda com a gaveta aberta | A tabela se refaz e surge "Mudou agora: era +6, ficou +4." O leitor de tela lê |
| Sem rede, ficha já aberta | Funciona: a conta é feita na tela, com os últimos números lidos |
| Sem rede e recarregando a página | Não abre, como hoje. Depende do FE-89 |
| Servidor não mandou a origem | A tabela aparece; embaixo, "Sem detalhes desta conta" |
| Nenhuma aptidão usada ainda | Só o botão "Ver as 24 aptidões" |
| Busca sem resultado | Nenhuma aptidão com "xyz" |
| Aptidões desligadas | A parte some da Sessão e do Painel |
| O número deixa de existir | A gaveta fecha |

Leitor de tela: botão "B.B.A: +6. Ver com o dado"; cada casa, "Dado 12, total 18".

## 6. Ordem de construção
0. **FE-111, FE-120 e FE-121** antes: mexem nos mesmos arquivos.
1. **FE-112**: a gaveta com a tabela, na Sessão e na Ficha. Já entrega o pedido.
2. **FE-113**: aptidões na Sessão.
3. **FE-114**: "Testes" no Painel. Depois do FE-94.
4. **BE-73 e FE-115**: trocar ou desligar o dado. Sem eles, vale d20 ligado.

## 7. Perguntas ao dono
1. A mesa tem regra para 20 ou 1 no dado? Se tiver, vira configuração; se não, fica sem destaque.
2. "Jogada de dados" era só a tabela, ou também sortear no aplicativo? Recomendo só a tabela por agora.
