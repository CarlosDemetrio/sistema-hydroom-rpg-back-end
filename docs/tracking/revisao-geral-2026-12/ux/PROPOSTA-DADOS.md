# Proposta: rolar dados no aplicativo
Pedido do dono (25/12). Vale no lugar da parte 4 de `PROPOSTA-ROLAGEM.md`, que deixava o sorteio de fora.
**Prioridade dele: a mesa usa dado físico.** A tabela vem primeiro; o dado do aplicativo é um extra discreto.
Demonstração: `demo-dados.html`, na pasta de entregas. Abre sozinha, sem rede.

## 1. Na gaveta do bônus
```
B.B.A +6                                  ×
Ache o número do d20. O total      ⬡ Rolar
está embaixo.
[ 1→7 ] [ 2→8 ] [ 3→9 ] ...
```
- "Rolar" é botão só de texto, na linha da frase. Quem usa dado físico lê a tabela e nem encosta nele.
- Ao tocar, o d20 cai por cima da tabela, quica e para no canto da linha, em 0,95 s. A frase vira **"14 + 6 = 20"** e a casa 14 fica marcada. **A tabela não sai do lugar.**
- Tocar no meio pula para o fim. Tocar depois rola de novo.
- Usa o dado escolhido no jogo (BE-73). Fechar a gaveta limpa a marca: a próxima abertura é a tabela pura.

## 2. Aba "Dados"
Último item do menu, sem destaque, com ou sem jogo escolhido.
- Tocar num dado junta: d2, d4, d6, d8, d10, d12, d20, d100 e "Outro" (2 a 1000 lados). Tocar em "2d6 −" tira um.
- "Somar ao total" e, com dois dados ou mais, "O que vale": todos, só o maior ou só o menor.
- Mostra cada dado, a conta e o total grande. Embaixo, as dez últimas rolagens.
- O d100 são dois dados de dez, como na mesa: 40 e 7 são 47; 00 e 0 são 100.

**Ficou de fora, para manter enxuto:** escrever a fórmula e guardar combinações. A última combinação continua montada enquanto o aplicativo está aberto.

**Limites:** 30 dados por vez; soma de −999 a +999. Até 12 peças rolam; acima disso o resultado sai direto. O d100 conta como duas.

## 3. O que o resultado não faz
Não muda ficha, não vai ao servidor, não avisa a mesa e não fica gravado. As últimas rolagens somem ao recarregar. Sair no meio não perde: o número foi sorteado antes e já está nelas, inclusive o da gaveta.

## 4. Decisões técnicas
| Caminho | Peso (gzip) | Por que sim ou não |
|---|---|---|
| **Desenho próprio em canvas** | **5 KB, com o sorteio** | **Escolhido.** Só trabalha enquanto rola |
| CSS 3D | perto de zero | Cada face é um elemento: 12 d20 dão 240 camadas. Sombra e quique variáveis pediriam código do mesmo jeito |
| three.js 0.188 (MIT) | 138 KB na cena mínima | Peso alto para um extra; não traz a física |
| dice-box 1.1 (MIT) | mais de 250 KB somando código e física | Pronta, mas o número sai da física dela, não do nosso sorteio |

- **Sorteio:** `crypto.getRandomValues`, jogando fora o que sobra da divisão. Primeiro sorteia, depois monta o movimento de trás para a frente, da face sorteada até a mão. Não há troca de número no fim.
- **Movimento:** queda, três quiques cada vez menores e uma acomodada. Eixo, força e desvio mudam a cada rolagem.
- **Cores:** as do tema. O número parado tem o contraste do botão principal.
- **"Reduzir movimento":** resultado na hora. Leitor de tela ouve só "Total 20". Vibração curta no Android; o iPhone não oferece ao navegador. Sem som.

**Medido** com o processador reduzido em 4x (Chrome, Mac M4): 120 quadros por segundo na gaveta, com 5 dados e com 12 d20. Falta um celular de verdade.

## 5. Interruptor do Mestre
"Rolar dados no aplicativo", em Regras do jogo, ligado por padrão. Desligado, somem o botão da gaveta e a aba, com aquele jogo escolhido. A tabela para o dado físico continua.

## 6. Ordem
1. **FE-116**: sorteio, dado e aba. Pode começar já.
2. **FE-117**: botão na gaveta, depois do FE-112 e do FE-116.
3. **BE-76**: interruptor, depois do BE-73. Sem ele, tudo ligado.
