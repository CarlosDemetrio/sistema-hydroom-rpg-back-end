# Ficha Controlador · servidor

Fichas de RPG de mesa que fazem as contas sozinhas, com as regras que o Mestre escolher.

Este repositório é o servidor: guarda os jogos e as fichas, calcula os números e decide quem pode ver o quê. As telas ficam em [sistema-hydroom-rpg-front-end](https://github.com/CarlosDemetrio/sistema-hydroom-rpg-front-end).

![Tela Meus jogos com três campanhas; a atual, As Cinzas de Varnholt, aparece maior](docs/wiki/imagens/meus-jogos-computador.webp)
*Cada campanha tem as próprias regras. Mudar uma fórmula em "As Cinzas de Varnholt" não mexe nas outras duas.*

## O que ele faz

Um jogo novo já nasce com regras prontas: atributos, raças, classes, vantagens, itens. O Mestre muda o que quiser, e as fichas acompanham.

Um exemplo. No jogo padrão, o bônus de ataque (B.B.A) é a fórmula `(FOR + AGI) / 3`. Bram, guerreiro de nível 3, tem Força 6 e Agilidade 3:

1. o servidor troca as siglas pelos valores: `(6 + 3) / 3 = 3`;
2. soma o que vem da classe (6) e das vantagens (1): **B.B.A 10**.

Se o Mestre trocar o 3 da fórmula por 2, a conta dá 4,5, que arredonda para 5, e o B.B.A de Bram vira **12**. Todas as fichas em jogo são refeitas na hora, sem ninguém editar nada.

## Subir na sua máquina

Só precisa de Git e Docker. A entrada é de teste: não pede conta no Google.

```bash
git clone https://github.com/CarlosDemetrio/sistema-hydroom-rpg-back-end.git
git clone https://github.com/CarlosDemetrio/sistema-hydroom-rpg-front-end.git
cd sistema-hydroom-rpg-back-end
docker compose -f compose.yaml -f compose.teste.yaml up -d --build
```

Em algumas instalações o comando é `docker-compose`, com hífen; o resto é igual.

A primeira subida baixa tudo e leva alguns minutos. Quando http://localhost:4201 abrir:

1. Toque em **Entrar com Google** e escolha **Mestre QA**. A conta nasce esperando aprovação.
2. Saia, entre como **Admin QA** e aprove o Mestre QA, com o papel de Mestre.
3. Entre de novo como Mestre QA e crie um jogo.

| O quê | Onde |
|---|---|
| Telas | http://localhost:4201 |
| Servidor | http://localhost:8081 |
| Banco | `localhost:5453` |
| Entrada de teste | http://localhost:8399 |

As duas pastas precisam ficar lado a lado. Se as telas estiverem em outro lugar, ponha `FRONTEND_DIR=caminho` antes do comando.

Para parar, use o mesmo comando com `down` no lugar de `up -d --build`. Com `down -v`, o banco vai junto, com tudo o que você criou.

A entrada de teste é só para desenvolvimento: com ela, o servidor se recusa a partir no perfil de produção.

## Testar

```bash
./mvnw test                                # tudo
./mvnw test -Dtest=CasosCalculoTest        # uma classe
```

Não precisa de banco nem de Docker: os testes usam um banco em memória (H2). Só é preciso ter o Java 25. A classe do exemplo é um bom começo: são as contas do sistema, uma por linha, em [casos-calculo.json](src/test/resources/calculos/casos-calculo.json).

O H2 aceita coisas que o PostgreSQL recusa. Mudança em consulta ou em tabela merece uma volta no sistema de verdade antes de ser dada como pronta.

## Mapa do código

Tudo em `src/main/java/br/com/hydroom/rpg/fichacontrolador/`. Um pedido passa por `controller`, `service` e `repository`, nessa ordem.

| Quero mexer em | Comece por |
|---|---|
| Uma conta da ficha | `service/FichaCalculationService` |
| O que uma fórmula aceita | `service/FormulaEvaluatorService` |
| Um cadastro do Mestre (raças, itens, condições) | `service/configuracao/`; o que é comum a todos está em `AbstractConfiguracaoService` |
| As regras com que um jogo novo nasce | `config/defaults/` |
| Quem pode ver ou mudar | `service/AuthorizationService` |
| Os avisos que atualizam a tela dos outros | `service/eventos/` |
| O texto de um erro | `constants/ValidationMessages` e `exception/GlobalExceptionHandler` |

Quatro coisas que surpreendem quem chega:

- **O servidor tem a palavra final.** A tela calcula para responder na hora, mas o número que vale é o que volta daqui.
- **A sigla é única no jogo inteiro.** Se `FOR` é a Força, nenhum bônus ou vantagem daquele jogo pode usar `FOR`: a fórmula não saberia qual dos dois ler.
- **Excluir um jogo, uma ficha ou um cadastro não apaga.** O registro recebe uma data em `deleted_at` e some das consultas. Só linhas de detalhe, como um efeito ou um requisito, saem do banco.
- **Não há arquivos de migração.** O Hibernate cria e atualiza as tabelas a partir das classes em `model/`.

## Onde ler mais

- [Como o sistema funciona](docs/wiki/Home.md): a wiki, com as peças do sistema e as regras do jogo em exemplos calculados.
- [Endereços da API](http://localhost:8081/swagger-ui.html), com o servidor no ar.
- [Como escrever um teste](docs/backend/09-testing.md).
- [Glossário](docs/GLOSSARIO.md): o que quer dizer ímpeto, Insólitus, B.B.A. Os termos valem; algumas quantidades do jogo padrão mudaram desde que ele foi escrito.
- [Refazer os prints](scripts/prints/README.md) desta documentação.

## Licença

Código sob a licença [MIT](LICENSE). As fontes guardadas neste repositório seguem a licença própria de cada uma, no arquivo `LICENCA-*.txt` ao lado delas.
