# Goniômetro · 3a do BE-17A (9180e275): AJUSTES

O motor está certo em ficha ativa. Os defeitos estão em volta dele: desfazer, duplicar, rascunho e restaurar abaixo de zero. São 4 ajustes, todos reproduzidos em teste. Caminhos em `src/main/java/br/com/hydroom/rpg/fichacontrolador/service/`.

## Ajustes
1. **Desfazer um dano com penalidade ativa perde vida.** `FichaVidaService.java:333` (`desfazer`), `:353` e `:364`.
   Vida 11/11, penalidade −5, dano de 1, desfazer, retirar a penalidade: fica **6**, não 11. Essência igual. Um toque errado do Mestre, já desfeito, custa 5.
   Conserto: gravar na ação quanto foi cortado (gravado − mostrado; coluna anulável em `FichaAcaoSessao`, uma para vida e outra para essência) e devolver no desfazer, sem passar do total sem penalidade.
2. **A cópia de ficha ferida muda sozinha.** `FichaService.java:531` e `:541`.
   Original 9 de 11 com −5: a cópia nasce com 9 e vai a **11** no primeiro recálculo (ela é rascunho). O teste `duplicarFeridoComPenalidade` (`FichaAjusteIntegrationTest.java:405`) não vê porque não recalcula. Conserto: regra do ponto 8.
3. **Rascunho ferido é curado por penalidade grande.** `FichaCalculationService.java:253-260` (`ajustarAtual`).
   Vida 3 de 11, −10, retirar: volta com **10**. A perda é medida contra o total já reduzido, e o zero come o resto.
4. **Restaurar com penalidade maior que o total cura a mais.** `PenalidadesTemporarias.java:27` e `:31`, usados em `FichaVidaService.java:429`.
   Vida 11, −100, restaurar grava 100; entra um +5 e sai a penalidade: fica **16**, o certo é 11. A conta parte do total já cortado em zero.

**Um conserto só para 3 e 4 (sugestão):** guardar em `FichaVida` e `FichaEssencia` o teto já calculado no recálculo (coluna anulável; nulo = total). O rascunho mede a perda contra o teto anterior, e restaurar grava o teto. Sai a segunda conta em `PenalidadesTemporarias`.

## Decisão do dono
Dano com penalidade ativa sai do valor mostrado: 11/11, −5, dano de 1 e, sem a penalidade, fica **5**, não 10. O teste do autor fixa o desconto sobre o valor mostrado, e a tela fica coerente. Mas a penalidade passa a custar vida de verdade no primeiro golpe, e o item 2 do pacote diz que ela não tira a atual. Não peço mudança sem a resposta. Com excesso de peso o caso só aparece se o Mestre puser vida, essência, Vigor ou Sabedoria numa faixa.

## Os oito pontos
1. **Os três da entrega.** (1) Rascunho cheio fica no total sem penalidade: certo para quem não perdeu nada; ferido, ver ajuste 3. (2) Penalidades somadas à parte dos bônus: certo. (3) Glória de OUTROS para GLORIA: coerente com o pacote.
2. **Atual e total.** Em ficha ativa, sorteei 12 sequências de 14 passos (pôr e retirar bônus e penalidade em vida, essência, Vigor e Sabedoria, e mudar de nível): o gravado voltou exato em todas. Editar foi coberto só pelo teste do autor. Falham desfazer, duplicar, rascunho e restaurar (ajustes 1 a 4). "Vencer" ainda não existe neste pacote.
3. **Recálculo repetido.** Dois recálculos a mais depois de cada passo do sorteio: nada mudou. Exceção: a cópia do ajuste 2.
4. **Acesso.** Certo. Gravar exige papel MESTRE e ser Mestre daquele jogo (`FichaAjusteService.java`, `travarParaGravar`); o dono da ficha lê os ajustes e as origens. ADMIN de fora recebe 403, por leitura do código.
5. **Duas pessoas.** Certo. O ajuste trava, relê e só então calcula; o recálculo de item, vantagem e nível usa a mesma trava. Os 8 testes de concorrência passaram em H2; não repeti em PostgreSQL. `PUT /vida` continua sem trava, como antes.
6. **Tela de hoje.** Não quebra, por leitura do front (`79a5786`): os campos são só acrescentados e origem desconhecida é ignorada. Até o FE-34, no passo de atributos o total vem certo, mas o resumo "o que veio" omite o ajuste. Publicar junto, como o pacote diz.
7. **FonteEfeitosTemporarios e BE-32.** Não há laço de cálculo se o limite usar a Força sem a própria penalidade. **Mas a porta atual não basta:** `daFicha(fichaId)` roda antes da conta e vê a Força antiga. Provei com uma fonte de teste: Força cai de 10 para 4, o 1º recálculo não penaliza e o 2º põe Agilidade −2. Não trava o BE-17A. Pôr no pacote do BE-32:
   - calcular o peso dentro do recálculo, depois de itens e ajustes e antes dos totais, com a Força daquele momento sem o efeito de peso. Assim o preview também acerta;
   - tirar `calcularCapacidadeCarga` de `FichaItemService.java:111`: ele depende de `FichaService` e, usado pela fonte, fecha um ciclo entre os serviços;
   - recalcular também ao adicionar ou remover item não equipado e ao mudar peso ou quantidade; hoje só o equipado recalcula;
   - restaurar e duplicar chamam a fonte fora do recálculo; com o teto gravado, deixam de precisar.
8. **Duplicar ficha ferida: a cópia nasce sempre cheia**, com ou sem penalidade. É a mais simples e segura: já é a regra sem penalidade, o dano nos membros já nasce zerado e o recálculo em rascunho já enche até o total sem penalidade. Basta apagar `manterGravadoSobPenalidade` (`FichaService.java:531` e `:541-554`) e trocar o teste do ferido por "nasce cheia, continua cheia após recalcular e ao retirar". O dono só precisa confirmar que cópia não leva ferimento.

## Sugestão, fora do pedido
`PUT /vida` com vida ou essência informada grava o valor mostrado por cima do guardado. Não achei tela que chame essa rota hoje.

## Testes
- Classes do autor e vizinhas: 11 classes, **141 testes, 0 falhas**.
- Meus: 8 testes. 7 falham: cinco são os ajustes 1 (vida e essência), 2, 3 e 4; um é a decisão do dono; um é o BE-32. O sorteio passa.
- Foram 3 idas à fila, não 1: na primeira os meus 8 pararam num dado inválido que eu criei; na segunda o sorteio falhou porque meu teste não voltava ao nível 1; corrigi e repeti só ele.
- Suíte geral não rodada. Worktree do autor intacta, nada commitado; trabalhei num clone.
- Meu teste, para o autor aproveitar: `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/goniometro-RevisaoGoniometroTest.java.txt`

## Decisões do Orquestrador (24/12, 20:44)
- Duplicar: a cópia nasce sempre cheia, com ou sem penalidade.
- Ajustes 1, 3 e 4: aceitos, com o teto gravado em FichaVida e FichaEssencia.
- Dano com penalidade ativa: fica como está, sai do valor mostrado; tirar a penalidade devolve o máximo, não o que o golpe levou. Informado ao dono; muda se ele pedir.
- BE-32: valem as quatro observações do ponto 7.
