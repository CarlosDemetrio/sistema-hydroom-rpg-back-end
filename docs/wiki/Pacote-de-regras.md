# Pacote de regras

*Por que a tela calcula na hora, e quem tem a palavra final?*

A tela guarda no aparelho uma cópia das regras do jogo e faz a conta ali mesmo, sem esperar a internet. **A palavra final é do servidor:** ele refaz a conta, e o número dele substitui o da tela.

![Criação de personagem: Força 3, e ao lado o B.B.A passando de 3 para 4](imagens/criacao-ao-vivo-computador.webp)
*Caio pôs três pontos em Força e o B.B.A foi de 3 para 4 no mesmo toque. Nada foi gravado ainda.*

## O que acontece nesses três toques

1. A cada toque, a tela refaz os bônus com as fórmulas guardadas: `(3 + 0) / 3 = 1`, mais 2 da classe e 1 de vantagem, dá 4.
2. Quando Caio para de tocar, a tela pergunta ao servidor quanto dá, sem gravar.
3. A resposta toma o lugar da conta da tela. Se o servidor não responder, a conta continua à mostra com o aviso "Ainda não conferido pelo servidor."
4. Ao salvar, o servidor calcula de novo e é esse o número que fica.

A tela não refaz tudo. O que vem de classe, raça, vantagem e item já chega somado do servidor; ela só recalcula o que os pontos novos mudam.

## O que vai no pacote

Numa resposta só: atributos, bônus e suas fórmulas, classes, raças, níveis, vantagens, aptidões, membros do corpo e as outras listas que a ficha usa. O pacote do Jogador é menor que o do Mestre: os Insólitus, vantagens que só o Mestre concede, não vão, nem pelo nome.

## Como a cópia não fica velha

Cada jogo tem um número de versão das regras, que sobe toda vez que o Mestre muda alguma.

```mermaid
flowchart TD
    A[Abrir o jogo] --> B{Tem cópia no aparelho?}
    B -- não --> C[Baixa o pacote inteiro]
    B -- sim --> D[Usa a cópia já]
    D --> E["Pergunta: a versão 7 ainda vale?"]
    E -- vale --> F[Não baixa nada]
    E -- mudou --> C
    M[O Mestre muda uma regra] -. aviso com a versão nova .-> E
```

Com o jogo aberto, o aviso chega pelo canal de [tempo real](Tempo-real.md) e a pergunta é feita na hora.

## Duas contas, uma lista de provas

A mesma conta existe em dois lugares: em Java no servidor e em TypeScript nas telas. Para não se separarem, os dois são testados com o mesmo arquivo de exemplos, `casos-calculo.json`. **Mudou uma conta? Mude dos dois lados e acrescente um caso ao arquivo.**

## No código

| Quero ver | Onde |
|---|---|
| Montar o pacote | `PacoteRegrasService` |
| Tirar o que o Jogador não pode ver | `PacoteRegrasController` |
| Somar a versão e avisar | `Eventos.regras` |
| Guardar e conferir, nas telas | `core/services/regras/regras-jogo.service.ts` |
| A conta das telas | `core/calculo/calculo-ficha.ts` |

**Próximo passo:** para experimentar, suba o sistema pelo [README](https://github.com/CarlosDemetrio/sistema-hydroom-rpg-back-end#subir-na-sua-máquina), troque a fórmula do B.B.A e veja as fichas mudarem.
