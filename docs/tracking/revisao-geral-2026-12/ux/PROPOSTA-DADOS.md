# Proposta: rolar dados no aplicativo
Pedido do dono (25/12). Vale no lugar da parte 4 de `PROPOSTA-ROLAGEM.md`, que deixava o sorteio de fora.
**Prioridade dele: a mesa usa dado físico.** A tabela vem primeiro; o dado do aplicativo é um extra discreto.
Demonstração: `demo-dados-3d.html`, na pasta de entregas. Abre sozinha, sem rede. O desenho próprio (`demo-dados.html`) foi reprovado pelo dono e sai.

## 1. Na gaveta do bônus
```
B.B.A +6                                  ×
Ache o número do d20. O total      ⬡ Rolar
está embaixo.
[ 1→7 ] [ 2→8 ] [ 3→9 ] ...
```
- "Rolar" é botão só de texto, na linha da frase. Quem usa dado físico lê a tabela e nem encosta nele.
- Ao tocar, o d20 rola e para na linha, em cerca de 1 s. A frase vira **"14 + 6 = 20"** e a casa 14 fica marcada. **A tabela não sai do lugar.**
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

## 4. Dados 3D: o dono escolhe
| | **A: `@diegesis/dice` 0.2.1** (recomendada) | **B: `pollyroll` 0.6.2** |
|---|---|---|
| Aparência | A mais real: luz de estúdio, número gravado, sombra de verdade | Limpa: cantos arredondados, vista de cima, sombra suave |
| Baixa ao rolar pela primeira vez | perto de 310 KB | 27 KB |
| Código nosso para manter | controlador da física, 1 arquivo | quase nada |
| Na gaveta | dado grande, no canto que quisermos | dado pequeno, no meio da linha |
| Licença | MIT; texturas e luz feitas por nós | MIT; não tem arquivos |
| Risco | projeto novo, um autor só | projeto novo, um autor só |

Três estilos em cada uma: **pedra** (muda com o tema), **osso** e **metal**. Recomendação: A, em osso, que se lê bem nos três temas, claro e escuro.

- **Sorteio:** nosso, `crypto.getRandomValues`, jogando fora o que sobra da divisão. A biblioteca recebe o número e para nele.
- **Abertura do site:** zero a mais. O 3D só baixa quando alguém rola.
- **Sem WebGL, sem rede na primeira vez ou "Reduzir movimento":** resultado na hora. Leitor de tela ouve só "Total 20". Sem som.
- **Bibliotecas trocáveis:** versão exata fixada; tudo atrás de `app-mesa-de-dados`.

**Medido** com o processador reduzido em 4x (Chrome, Mac M4): 60 quadros por segundo nas duas, com 1, 5 e 12 dados. Na A, 12 dados levam cerca de 0,3 s para começar a rolar. Falta celular de verdade.

## 5. Interruptor do Mestre
"Rolar dados no aplicativo", em Regras do jogo, ligado por padrão. Desligado, somem o botão da gaveta e a aba, com aquele jogo escolhido. A tabela para o dado físico continua.

## 6. Ordem
1. **FE-116, parte 1**: sorteio e aba. Pode seguir já.
2. **O dono escolhe** a opção e o estilo.
3. **FE-116, parte 2**: dados 3D na aba.
4. **FE-117**: botão na gaveta, depois do FE-112 e do FE-116 inteiro.
5. **BE-76**: interruptor, depois do BE-73. Sem ele, tudo ligado.
