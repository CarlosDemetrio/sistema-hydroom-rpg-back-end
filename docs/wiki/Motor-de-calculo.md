# Motor de cálculo

*Como a Força 6 de Bram vira o B.B.A 10 da ficha?*

O servidor pega a fórmula que o Mestre escreveu, troca cada sigla pelo valor daquele personagem, faz a conta e soma o que vem da classe, das vantagens e dos itens.

## Um exemplo do começo ao fim

Bram é guerreiro de nível 3, com Força 6 e Agilidade 3. B.B.A é o bônus base de ataque.

**1. A fórmula.** No jogo padrão, o B.B.A é `(FOR + AGI) / 3`. O Mestre pode trocar.

![Janela Editar Bônus com a sigla BBA, a fórmula (FOR + AGI) / 3 e os botões das siglas que podem ser usadas](imagens/formula-do-bonus-computador.webp)
*Os botões sob "Inserir variável" são tudo o que esta fórmula aceita: o nível e as siglas dos atributos.*

**2. As siglas viram números.** `(6 + 3) / 3 = 3`.

**3. As outras parcelas entram.**

| De onde vem | Quanto |
|---|---|
| Fórmula | 3 |
| Classe: Guerreiro, +2 por nível, no nível 3 | 6 |
| Vantagem: Treinamento em Combate Ofensivo | 1 |
| **B.B.A** | **10** |

**4. A ficha mostra a conta.** Lívia toca no +10 e vê as mesmas parcelas:

<img src="imagens/bba-na-ficha-celular.webp" alt="Ficha de Bram no celular com o B.B.A aberto: classe +6, vantagem +1, atributos +3, total 10" width="280">

*Todo número sublinhado abre assim.*

## E se algo mudar?

| Mudança | Conta | B.B.A |
|---|---|---|
| Força vai a 7 | `(7 + 3) / 3 = 3,33`, vira 3 | 10, não muda |
| Força vai a 8 | `(8 + 3) / 3 = 3,67`, vira 4 | 11 |
| O Mestre troca o 3 da fórmula por 2 | `(6 + 3) / 2 = 4,5`, vira 5 | 12 |

O bônus arredonda para o inteiro mais próximo, e o meio sobe. Para arredondar sempre para baixo, o Mestre escreve `floor((FOR + AGI) / 3)`.

Na última linha, ninguém edita ficha nenhuma: ao salvar a fórmula, o servidor refaz todas as fichas do jogo, NPCs inclusive. Só as de personagens mortos ou abandonados ficam como estavam. Se uma falhar, nada é gravado, nem a fórmula.

## A ordem das contas

A ordem importa porque cada passo usa o resultado do anterior.

```mermaid
flowchart TD
    A["1. Atributos<br/>pontos, nível, raça, vantagens, itens"] --> B["2. Excesso de peso<br/>pode reduzir o que o Mestre escolher"]
    B --> C["3. Bônus<br/>fórmula com os atributos prontos, mais as parcelas"]
    C --> D["4. Vida, essência e ameaça"]
```

Ajustes temporários e condições entram como mais uma parcela do número que mudam, e saem quando acabam. A vida de cada membro sai da vida total.

A vida começa na **vida inicial** do jogo (15, e o Mestre troca) e soma o resto. A ameaça soma o nível, 5 por renascimento e 2 por ascensão, também editáveis.

### Ataque contra defesa na luta

Cada lado soma o d20 ao seu bônus. A diferença entre os **bônus** para em 10, para mais ou para menos, e só depois entram os dois dados: com ataque 100 contra defesa 20, vale 10, e um d20 ruim ainda erra. O mesmo número decide o acerto e o dano. O Mestre muda o limite nas regras da luta; 0 desliga.

## As siglas

Atributos, bônus e vantagens têm sigla, e **ela é única no jogo inteiro**. Criar um bônus com a sigla `FOR` dá erro:

> Sigla 'FOR' já está em uso em atributo neste jogo. Siglas devem ser únicas por jogo.

Ter sigla não quer dizer entrar em fórmula. Cada fórmula aceita só isto:

| Fórmula de | Aceita |
|---|---|
| Bônus | siglas dos atributos, `nivel` |
| Ímpeto de um atributo | `total`, o valor daquele atributo |
| Custo de vantagem | `nivel_vantagem` (ou `nivel`), `custo_base` |
| Efeito de vantagem | siglas dos atributos, `nivel`, `nivel_vantagem` |
| Efeito de item | siglas dos atributos, `nivel` |

Maiúscula ou minúscula tanto faz. As funções e o arredondamento estão em [Fórmulas](Formulas.md).

## O que protege a conta

- **Fórmula errada não é salva.** `FOR + XYZ` volta com "Fórmula base usa variáveis não registradas no jogo: XYZ".
- **Sigla em uso não muda.** Trocar `FOR` por outra é recusado enquanto o B.B.A usar `FOR`.
- **Conta impossível vale zero.** Uma divisão por zero zera aquela parcela, e o resto da ficha continua de pé.

## No código

| Quero ver | Onde |
|---|---|
| A ordem das contas | `FichaCalculationService.recalcular` |
| O que uma fórmula aceita e como é lida | `FormulaEvaluatorService` |
| Sigla repetida | `SiglaValidationService` |
| Refazer as fichas quando a regra muda | `RecalculoFichasService` |
| Contas prontas para comparar | `src/test/resources/calculos/casos-calculo.json` |

**Próximo passo:** a tela mostra essas contas antes de o servidor responder. Veja como, em [Pacote de regras](Pacote-de-regras.md).
