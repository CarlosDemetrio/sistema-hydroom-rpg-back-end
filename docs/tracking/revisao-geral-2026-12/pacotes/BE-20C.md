# PACOTE BE-20C · Desvantagens e penalidades no servidor

Ficha: [BE-20](BE-20.md), parte C (critérios 8 a 11). Regras: [FICHA](../FICHA.md) (a seção Testes vale sobre tudo).
Repo: ficha-controlador. Base: `fix/revisao-geral` **depois** do [BE-17A](BE-17A.md) (que vem depois do BE-13 e do BE-10). Branch `fix/be-desvantagens`, worktree própria.
Um commit por item, teste primeiro, português semântico, `git add` por caminho, sem push. Uma classe de teste por comando, pela fila. `ddl-auto=update`, sem Flyway. Raiz: `src/main/java/br/com/hydroom/rpg/fichacontrolador`.

**Objetivo:** o Mestre cadastra desvantagens; dá ou deixa o jogador escolher na criação; elas podem devolver pontos; todo efeito aceita valor negativo.

**Não mudar:** Insólitus; regras de compra, nível e revogação das VANTAGEM; fichas existentes; a fórmula de vida e essência e o piso zero (são do BE-17A); a coluna `ajuste` e condições (BE-17A/BE-18A).

## Como é hoje
- `VantagemEfeito`, item e bônus de raça **já aceitam negativo** e o cálculo soma com sinal. Não mexer.
- Barram: `FichaEssencia.vantagens` `@Min(0)` (efeito negativo de essência dá erro ao gravar); `ClasseBonusRequest.valorPorNivel` `@DecimalMin("0.01")`; `ClasseAptidaoBonusRequest` e `model/ClasseAptidaoBonus` `@Min(0)`.
- `model/enums/TipoVantagem { VANTAGEM, INSOLITUS }` em coluna `@Enumerated(STRING)`.
- Saldo: `PontosFichaService.calcularTotais(ficha).vantagem()` menos `vantagensGastas` (soma de `custoPago`).
- `FichaVantagemService`: `comprar` (:86), `aumentarNivel` (:137), `revogarVantagem` (:238, só Mestre), `listarDisponiveis` (:278), `novaOuRestaurada` (:373).

## Regras (decididas)
- Desvantagem é `VantagemConfig` com tipo `DESVANTAGEM` e efeitos negativos (efeito positivo junto é permitido: "+3 Força, -1 Agilidade"). Custo sempre 0.
- `permiteEscolhaJogador` (padrão não) e `pontosDevolvidos` **por nível** (padrão 0). Valem igual para a escolhida e para a dada.
- O valor devolvido fica gravado na ficha (como o `custoPago`): mudar a configuração não muda ficha antiga.
- Jogador: só escolhe as permitidas, só em RASCUNHO, com pré-requisitos. Pode retirar a que ele escolheu enquanto for RASCUNHO, se o saldo não ficar negativo.
- Mestre: dá qualquer uma, a qualquer hora, sem conferir pré-requisito (maldição); sobe nível e retira.
- Dada por classe ou raça (`SISTEMA`) não devolve ponto.

## Mudanças
1. **Tipo e CHECK**
   - `TipoVantagem`: acrescentar `DESVANTAGEM` (a coluna tem 20; cabe).
   - `config/ConstraintMigrationRunner`: um `ALTER TABLE ... DROP CONSTRAINT IF EXISTS` por item, cada um no seu `try`, para `vantagem_config` (`vantagem_config_tipo_vantagem_check`), `ficha_essencia` (`ficha_essencia_vantagens_check`) e `classe_aptidao_bonus` (`classe_aptidao_bonus_bonus_check`). **Antes de escrever, confirmar os nomes** em `pg_constraint` de um banco criado pela base no `rpg-qa-postgres`; se forem outros, usar os reais e anotar.
2. **Negativos**
   - `FichaEssencia`: tirar `@Min` só de `vantagens`.
   - `ClasseBonusRequest`: tirar `@DecimalMin`; recusar zero (422 "Informe um valor diferente de zero").
   - `ClasseAptidaoBonusRequest` e `ClasseAptidaoBonus`: tirar `@Min(0)`.
3. **Configuração**
   - `VantagemConfig`: `@Column(name="permite_escolha_jogador") Boolean permiteEscolhaJogador;` e `@Column(name="pontos_devolvidos") Integer pontosDevolvidos;` (sem anotação de validação na entidade).
   - `CreateVantagemRequest`, `UpdateVantagemRequest` (`@Min(0) @Max(100)` nos pontos), `VantagemResponse` (nunca nulos: `false`, `0`), mapper.
   - `VantagemConfiguracaoService`: para DESVANTAGEM, gravar `formulaCusto = "0"`; para os outros tipos, zerar os dois campos. `atualizarCampos` copia os dois quando vierem. Trocar o tipo **de ou para** DESVANTAGEM em vantagem que está em ficha → 409.
4. **Ficha**
   - `FichaVantagem`: `@Column(name="pontos_devolvidos") Integer pontosDevolvidos;`. `FichaVantagemResponse` ganha `pontosDevolvidos` no fim.
   - `comprar`, quando DESVANTAGEM: não Mestre exige `permiteEscolhaJogador` e ficha RASCUNHO (422 "Só o Mestre pode dar esta desvantagem" / "Desvantagem só pode ser escolhida na criação"); Mestre pula pré-requisitos. `custoPago = 0`, `pontosDevolvidos = config × 1`, origem `MESTRE` + `concedidoPeloMestre` quando for o Mestre, senão `JOGADOR`.
   - `aumentarNivel`: `custoPago` continua 0, `pontosDevolvidos = config × novoNivel`; não Mestre só em RASCUNHO e origem JOGADOR.
   - `revogarVantagem`: além do Mestre, o dono da ficha quando DESVANTAGEM + origem JOGADOR + RASCUNHO; se o saldo depois ficar negativo → 422 "Você já usou os pontos desta desvantagem. Peça ao Mestre para retirá-la." (NPC não valida saldo). Ajustar o `@PreAuthorize` do DELETE na controller.
   - `novaOuRestaurada` e `concederInsolitus`: zerar `pontosDevolvidos` antes de preencher.
   - `FichaService.copiarSubRegistros` (:1022): copiar `pontosDevolvidos`.
5. **Saldo:** `PontosFichaService.calcularTotais` soma ao `vantagem` os `pontosDevolvidos` das vantagens ativas da ficha (`FichaVantagemRepository`). Assim resumo, compra e conclusão usam o mesmo número. Ficha sem id (se houver) soma 0.
6. **`listarDisponiveis`:** DESVANTAGEM com `custo = 0`; para não Mestre, só entra a permitida ou a que a ficha já tem, e fora de RASCUNHO leva o motivo "Só na criação".
7. **Cópia do jogo:** `VantagemExport` ganha `permiteEscolhaJogador` e `pontosDevolvidos` no fim (nulo aceito); export, import e `JogoDuplicacaoService` (:304).
8. **Padrão do jogo novo:** categoria "Desvantagem" (`#c0392b`, ordem 10). `VantagemConfigDTO` ganha os dois campos; `createVantagens` os passa. Em `DefaultVantagensProvider` (tipo DESVANTAGEM, fórmula "0", devolve 0, textos com acento):

| Sigla | Nome | Níveis | Efeito | Jogador escolhe |
|---|---|---|---|---|
| DCFR | Corpo Fraco | 1 | -2 VIG | sim |
| DDES | Desajeitado | 1 | -2 AGI | sim |
| DSFR | Saúde Frágil | 3 | -5 de vida por nível | sim |
| DSPE | Sangue Pesado | 1 | +3 FOR, -1 AGI | sim |
| DMAL | Maldição do Vazio | 3 | -5 de essência por nível | não (só o Mestre) |

Siglas não podem colidir com as existentes; se colidir, PARE. Os títulos de exemplo vêm no BE-20B. Jogos já criados não mudam.

A origem (BE-13) não muda: a desvantagem sai como `VANTAGEM`, com o nome e o valor negativo.

## Testes a escrever primeiro
`service/FichaDesvantagemIntegrationTest`:
1. Desvantagem de -2 VIG: atributo cai; com base 0 fica -2; vida e essência nunca abaixo de 0.
2. Essência negativa por vantagem grava sem erro.
3. Jogador escolhe a permitida em rascunho: saldo sobe `pontosDevolvidos`; não permitida ou ficha ATIVA → 422.
4. Subir nível multiplica o devolvido; mudar a configuração não mexe na ficha.
5. Jogador retira a própria em rascunho; com os pontos gastos → 422; a dada pelo Mestre → 403.
6. Mestre dá em ficha ATIVA sem pré-requisito; retira; o saldo pode ficar negativo.
7. Ficha duplicada mantém o saldo.

Também: configuração (fórmula forçada "0"; tipo em uso → 409); classe com bônus negativo em `bonus` e `aptidao-bonus` entra no cálculo; exportar/importar, duplicar jogo e jogo novo levam as cinco desvantagens. Ajustar contagens de vantagens padrão nos testes que as fixarem, sem afrouxar.

## Verificação
`/Users/carlosdemetrio/IdeaProjects/ficha-controlador/scripts/qa/um-teste.sh ./mvnw -q test -Dtest=<Classe>`, uma por vez.
**Obrigatório no `rpg-qa-postgres`, database próprio:** criar o banco com a base, povoar um jogo, subir este branch por cima e provar (a) os três CHECK sumiram, (b) criar desvantagem funciona, (c) essência negativa grava, (d) subir de novo não dá erro. H2 não mostra isso.

Pronto quando: verde, prova no PostgreSQL e `jev-decide gate` COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
Entrega: hashes, `diff --stat`, saídas, veredito, saída do `pg_constraint` antes e depois.

## Conflitos
| Pacote | Onde | Como tratar |
|---|---|---|
| BE-13, BE-10, BE-17A | `FichaCalculationService`, `FichaVantagemService`, `FichaVantagemResponse` | Depois dos três; campo novo no fim |
| BE-3 bloco 3 | `FichaVantagemService`, export, `FichaService` | Depois dele |
| BE-12 | `DefaultVantagensProvider` | Depois dele |
| BE-20A | export, `GameConfigInitializerService`, `JogoDuplicacaoService` | Depois dele |
| BE-14A, BE-15A | export, duplicação, `copiarSubRegistros` | Um por vez; rebase simples |
| BE-6 | `VantagemConfiguracaoService` (`custoBase`, fórmula), `VantagemExport` | BE-20C antes; o BE-6 mantém fórmula "0" na DESVANTAGEM |
| BE-18A, BE-19A | cálculo | Depois deste |

Publicar **junto** com o [FE-37](FE-37.md): a tela antiga mostraria a desvantagem como vantagem de custo 0.
