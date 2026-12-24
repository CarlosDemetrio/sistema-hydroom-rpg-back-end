# Padrões · o Mestre cria o jogo e já joga

Pedido do dono (24/12): "só tomar cuidado para já deixarmos configurado várias coisas padrão, para a configuração das coisas não ficar extremamente exaustiva".
Meta: jogo novo jogável sem configurar nada; o Mestre só ajusta o que quiser. Tudo abaixo foi lido no código; nada foi executado.

## 1. O que o jogo novo já traz (`GameConfigInitializerService` + `config/defaults`)

| Configuração | Traz | Observação |
|---|---|---|
| Atributos | 7, com ímpeto, mínimo 1 e máximo 120 | edição de Intuição quebrada até o BE-4 |
| Tipos de aptidão / aptidões | 2 / 24 | |
| Bônus | 9, todos com fórmula e sigla | |
| Níveis | 0 a 35, XP, 3 pontos de atributo, 3 de aptidão, limitador e renascimento | |
| Pontos de vantagem | níveis 1 a 35 | |
| Categorias / vantagens | 9 / 65, com efeitos e pré-requisitos | maioria dos efeitos é `FORMULA_CUSTOMIZADA` (BE-6 item 4) |
| Classes | 12, com pontos, bônus, aptidões e vantagens iniciais | **24 vantagens iniciais não são criadas** (BE-29, corrigido no BE-4 só para jogo novo) |
| Raças | 6, com bônus de atributo, pontos e vantagens raciais | sem restrição de classe (vazio = todas); Karzarcryer e Atlas sem pontos por nível |
| Dados / gêneros / índoles / presenças / membros | 7 / 3 / 3 / 4 / 7 | |
| Raridades / tipos / itens | 7 / 20 / 40 | efeito "Percepcao" perdido até o BE-4 |

## 2. O que nasce vazio ou incompleto

| ID | Falta | Impede jogar? | Solução mais simples | Pacote |
|---|---|---|---|---|
| PD-01 | Dificuldades de NPC: nenhuma, e **não existe tela** (QA-39) | NPC com dificuldade, sim | 10 modelos de fábrica (sugestão, seção 4) e tela | BE-8, FE-17 |
| PD-02 | Papéis de vida, essência, carga, multiplicador e modo de custo | não (cai em VIG, SAB, FOR, 3, total) | jogo novo nasce preenchido; a API devolve o valor efetivo | BE-6 |
| PD-03 | Custo base das vantagens | não: nenhuma fórmula padrão usa `custo_base` | deixar vazio, sem valor sugerido | BE-6 (já está) |
| PD-04 | Vantagens iniciais de classe em jogos que já existem | não, mas a classe vem incompleta | "Completar com o padrão" | BE-8, FE-17 |
| PD-05 | Jogo antigo, ou esvaziado pelo Mestre, sem um tipo inteiro | pode | "Completar com o padrão" | BE-8, FE-17 |
| PD-06 | Equipamento inicial de classe, habilidades, classes permitidas por raça | não | **ficam vazios**: não há fonte no glossário nem no código | nenhum |

## 3. Onde configurar cansa

| ID | Onde | Cansaço | Solução | Pacote |
|---|---|---|---|---|
| PD-10 | Formulários de configuração | ordem, sigla, mínimo/máximo, faces do dado, categoria e custo começam vazios; "Novo nível" começa em 1, que já existe, com XP 0 | valor sugerido editável | FE-17 |
| PD-11 | Níveis e pontos de vantagem | um diálogo por nível (36) | criar ou alterar uma faixa | FE-17 |
| PD-12 | Pontos por nível de classe e raça | um por vez, até 35 por classe | "de X a Y, a cada N níveis" | FE-17 |
| PD-13 | Segundo jogo | a API duplica jogo, mas **nenhuma tela chama** | "Começar com: padrão ou cópia de um jogo meu" | FE-17 (depende do BE-5) |
| PD-14 | Atributos do NPC | 7 campos a cada NPC | PD-01 + FM-76 (FE-13 já grava) | BE-8 |

Sugestão fora dos pacotes: ação "Duplicar" na linha de vantagem e item; bônus de classe e raça com seleção múltipla.

## 4. Valores sem fonte (todos SUGESTÃO, o Mestre edita)

**Dificuldades de NPC.** Os nomes Fácil, Médio, Difícil, Elite, Chefe e os focos Físico e Mágico têm fonte (`docs/HANDOFF-SESSAO.md`, `FocoNpc`). Os números **não têm**:

| Modelo | Atributos do foco | Demais |
|---|---|---|
| Fácil | 3 | 2 |
| Médio | 5 | 3 |
| Difícil | 7 | 4 |
| Elite | 9 | 5 |
| Chefe | 10 | 6 |

Foco físico: FOR, AGI, VIG. Foco mágico: SAB, INT, INTU. Todos ficam em até 10, o limitador do nível 1 (`DefaultNiveisProvider`), para o NPC novo poder ser salvo.

**Formulários.** Com fonte no código: mínimo 1 e máximo 120; dado de 6 faces ("o dado padrão do sistema"); XP do nível n = 1000 × n × (n+1) / 2 (reproduz a tabela padrão); limitador 10 (níveis 0 e 1), 50, 75 (21), 100 (26), 120 (31). Sugestão sem fonte: custo de vantagem "4" (é o dos treinamentos), sigla tirada do nome, ordem = maior + 1.

Nenhum valor padrão existente muda.

## 5. Dois conflitos que os pacotes precisam evitar

1. **NPC e saldo de pontos:** o BE-2 passa a recusar (422) atributos acima do saldo. NPC de nível 1 tem 3 pontos; qualquer modelo estoura. NPC não valida saldo (hoje já não valida). Ideal isentar já no BE-2; o BE-8 confere.
2. **Excluir atributo:** o BE-3 bloqueia atributo usado em `NpcDificuldadeAtributo`. Com os modelos de fábrica, nenhum atributo poderia mais ser excluído. Valor de modelo não bloqueia: sai junto (BE-8).

## 6. Divergências do glossário (nada muda; só avisar o dono)

`02-configuracoes-jogo.md` diz 6 bônus (código 9), 6 dados (7), 8 categorias (9), braço 25% e tronco 100% (código 10% e 35%).

## 7. Ordem e donos

Back: BE-2 > BE-3 > BE-5 > BE-6 > BE-8 (BE-4 antes do BE-8).
Front: FE-2, FE-9, FE-10, FE-12, FE-13 > FE-15 > FE-17. O FE-17 é o último e reabre arquivos já entregues, um dono por vez.
FE-17 itens 1 a 4 não dependem do back; 5 depende do BE-5; 6 e o "Preencher com o padrão" dependem do BE-8.
