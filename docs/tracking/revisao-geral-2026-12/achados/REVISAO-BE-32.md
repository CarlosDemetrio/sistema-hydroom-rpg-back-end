# BE-32, penalidade por peso: AJUSTES (3a, Goniômetro)

Revisado: `1f91afb7..37cadee9`, em clone próprio. A regra do dono está certa. Faltam três ajustes: o primeiro deixa número errado na ficha; os outros dois são pequenos. Há uma pergunta para o dono, que não bloqueia.

## Ajustes

**1. Item e faixas mudando ao mesmo tempo deixam a penalidade errada na ficha.**
`service/FichaItemService.java:91`

`recalcularPeloPeso` lê as faixas antes de travar a ficha. Se outra gravação está em curso, ele espera a trava e segue com a leitura velha. Reproduzi os dois sentidos no PostgreSQL 16:
- O Mestre tira as faixas enquanto entra um item pesado: a Agilidade fica em 8, e deveria ser 10. O jogo já não tem faixa nenhuma.
- O Mestre cria a faixa enquanto entra um item pesado: a Agilidade fica em 10, e deveria ser 8.

O erro fica gravado até o próximo recálculo da ficha.

Correção: chamar `fichaRepository.findByIdParaAlterar(ficha.getId())` antes de ler as faixas. Testei essa linha só no meu clone: os dois casos passaram, e dez itens ao mesmo tempo também. Levar os dois casos para um teste de concorrência.

**2. Criar ou editar qualquer item do catálogo recalcula todas as fichas vivas do jogo.**
`service/configuracao/ItemConfigService.java:52-62`

Um item novo não está com ninguém, e mudar só a descrição não muda peso. Mesmo assim, cada gravação trava e recalcula todas as fichas, e todo jogo novo já nasce com faixas. Provei com a criação de um item; a edição sem mudança de peso li no código.

Correção: recalcular só quando o peso mudar. O pacote pede recálculo por mudança de peso, não por qualquer gravação.

**3. Arquivo de importação com penalidade sem `alvo` dá erro interno.**
`service/ConfigExportImportService.java:733`

`x.alvo().temConfig()` lança NullPointerException, em vez da recusa clara que o serviço já dá para corte e valor ausentes. Correção: recusar com `BusinessException`.

## Pergunta para o dono (não bloqueia)

**Força zerada tira a penalidade.** Limite zero é tratado como "sem limite" (`service/CargaService.java:124`), como o aviso de sobrecarga já fazia. Com isso, um personagem com dez vezes o limite e Agilidade −5 recupera os 5 pontos quando um ajuste leva a Força a 0.

Se a resposta for "Força 0 penaliza", há um cuidado: ficha nova também começa com Força 0 e seria penalizada com qualquer peso.

## O que você pediu para procurar

| Ponto | Resultado |
| --- | --- |
| Penalidade mudar o próprio limite, ou laço | Certo. Penalidade em Força não baixa o limite. Em 8 sequências sorteadas de 12 passos, recalcular de novo não mudou nada, e a ficha voltou ao início ao tirar tudo |
| Peso no exato limite | Certo em 100% e em 150%; 0,01 kg acima já muda de faixa |
| Item dado ou tirado, peso mudado no catálogo | Certo em sequência; ao mesmo tempo, ajuste 1. Não há rota que mude peso ou quantidade de item já na ficha |
| Faixa com atributo excluído | A exclusão é recusada; provei também para aptidão e bônus. Alvo apagado direto no banco não quebra recálculo, combate, exportação nem duplicação |
| Jogo sem Peso e carga | Não calcula nem mostra |
| Acesso às rotas | Participante lê, só o Mestre do jogo grava, quem é de fora recebe 403 |
| Exportar e duplicar | Levam as faixas, com os alvos religados ao jogo novo, inclusive aptidão e bônus |
| Prévia | Usa a Força simulada e não grava |

## Observações, sem pedido de mudança

- Dar ou tirar item de ficha morta agora a recalcula, se o jogo tem faixas. Equipar já fazia isso; o recálculo geral pula mortas e abandonadas.
- Com Peso e carga desligada, dar item ainda recalcula a ficha. O resultado é certo, só há trabalho a mais.
- `scope_creep` 0,63 do Jev: não achei mudança fora do pacote no diff.

## Testes

- Do projeto, classes do BE-32 e vizinhas: 178, nenhuma falha.
- Minhas sondas em H2: 9, com 5 aprovadas. As 4 falhas são o ajuste 2, a pergunta ao dono e as duas primeiras observações.
- Minhas sondas em PostgreSQL 16: 4, com 1 aprovada. As 3 falhas são os ajustes 1 (duas) e 3.
- Não rodei a suíte geral, que é sua, nem refiz a prova de migração do autor.

Não editei a worktree do autor nem commitei. O contêiner que criei foi removido. As sondas estão em `/private/tmp/claude-501/s/713755736772/scratchpad/entregas/goniometro-provas-be32/`.

## Decisões do Orquestrador (24/12, 21:36)
- Ajustes 1, 2 e 3: corrigir.
- Força 0 fica como está (sem limite, sem penalidade), para não punir ficha nova; perguntado ao dono.
- Observações: ficha morta ou abandonada não recalcula ao dar ou tirar item pelo peso; com Peso e carga desligada, não recalcular pelo peso. Se for uma condição só, fazer junto.
