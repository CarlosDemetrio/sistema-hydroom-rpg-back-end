# BE-52 · Ajustes do dinheiro no servidor: APROVADO, com uma decisão do dono

Revisado: `86d6993f..99ea07fd` e os conflitos de `43181124`.
Provas em PostgreSQL 16 meu, numa execução: 13 testes, 0 falhas (7 meus e os 6 de `CarteiraConcorrenciaTest`).
Roteiro e saída: `entregas/cunho-provas/servidor/`.

## Impede publicar
Nada que eu recomende segurar. O item abaixo contraria a regra do pacote ("trocar de classe em círculo não cria dinheiro"); se o dono fizer questão dela, corrija antes.

## Decisão do dono: câmbio no rascunho cria dinheiro
A dívida do dinheiro inicial vale por moeda. Quem troca moedas no rascunho e depois muda de classe fica com os dois:

- **Um passo:** a classe A dá 10 Ouro. Trocar por 1.000 Prata e passar para a classe B, que dá 1.000 Prata: a ficha fica com 2.000 Prata.
- **Em círculo:** três classes que dão o mesmo valor em moedas diferentes: 100.000 → 200.000 → 300.000 bronzes. Para aí, porque cada moeda só rende uma vez.

Por que não seguro a publicação: tem teto, exige classes com moedas diferentes mais câmbio no rascunho, aparece no extrato e o Mestre pode tirar. Além disso, o jogador já pode tocar em "+" à vontade, então não abre uma trapaça nova. O risco é o saldo errado sem ninguém perceber.

Correção mais curta: recusar a troca de moedas (422) enquanto a ficha é rascunho, em `CarteiraService.trocar`. Muda comportamento, por isso é do dono.
Ela não cobre gastar o Ouro inicial e depois receber a Prata de outra classe, limite que o autor já declarou.

## O que foi procurado

| Ponto | Resultado |
|---|---|
| Círculo na mesma moeda, com raça, gastando tudo a cada troca | Gasto mais saldo = 19, o maior inicial possível. Não cria |
| Classe e raça com moedas diferentes, sem câmbio, 4 voltas | 105.000 → 105.000 |
| Dinheiro do Mestre | Os 10 ficam depois das trocas de classe, e também na cópia |
| Importar em jogo com moeda em uso | As quatro moedas e valores iguais, saldo igual; a nova entra no fim, sem valor |
| Importar com moeda usada só em dinheiro inicial | Preservadas |
| Importar em jogo com as padrão intactas | Substituídas pela lista do arquivo |
| Vantagem retirada pelo Mestre | Não volta na cópia, nem depois de salvar e subir de nível, nem na cópia da cópia; inclui vantagem já excluída do jogo |
| `@NotNull @Valid` na junção | Mantidos. Nulo em moedas, dinheiro de classe e de raça, equipamentos e atributos: recusado. Pela API, 400 com o campo |
| Coluna nova em banco existente | Banco criado com o jar de `43ff016e`, 25 saldos. O jar novo subiu, criou `inicial_restante` com 0, manteve os saldos e lançou normalmente |

## Travas: há choque, sem perda de dinheiro (corrigir depois)
Nove ações sem parar por 20 s (trocar, lançar, salvar, duplicar, mudar relação, criar e excluir moeda, dinheiro inicial):

- O PostgreSQL acusou 21 impasses, sempre entre **mexer na configuração de moedas** e **trocar ou lançar em várias moedas**. Salvar ficha, duplicar e gravar dinheiro inicial não falharam.
- Nada ficou preso: nenhuma ação que falhou ou passou levou mais de 5 s. O banco desfaz uma das duas.
- Extrato e saldo bateram em todas as moedas das duas fichas; nenhum saldo negativo.
- Causa: o lançamento trava as moedas na ordem do pedido, e a configuração altera várias em outra ordem.
- Pela leitura, quem perde recebe 500, porque o `GlobalExceptionHandler` não trata esse erro. A carteira da tela já oferece repetir com o mesmo `id`, então não conta duas vezes.

Só acontece se o Mestre mexer nas moedas no mesmo instante de uma troca. Depois: travar em ordem de id e responder 409.

## Não verifiquei
Suíte geral, a tela de moedas com a relação guardada na primeira moeda e o restante da junção `43181124` além dos conflitos e da validação.

Servidor, portas e banco derrubados. Nada alterado na worktree.

## Decisões do Orquestrador (25/12, 02:07)
Câmbio no rascunho fica como está: o jogador já pode tocar em "+" à vontade, tudo aparece no extrato e o Mestre corrige. Travas em ordem: BE-54.
