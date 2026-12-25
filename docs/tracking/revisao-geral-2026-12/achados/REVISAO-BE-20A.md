# 3a · BE-20A · aparência e origem (Alicate)

`fix/be-aparencia` 06b856dc contra `fix/revisao-geral`. Provado em cópia minha; a worktree do autor não foi tocada.

## AJUSTES (1 bloqueia)

### Bloqueia

**1. Concluir não trava a ficha, então a aparência pode mudar no meio.** `service/FichaService.java:580-591` (`completar`)
Gravar aparência trava e relê (`FichaAparenciaService.java:71-73`), mas concluir lê sem trava. A trava de um lado só não protege.
Prova, com a ordem forçada: concluir valida altura 170 → chega um PUT com 300, que ainda vê RASCUNHO, aceita e grava (200) sem esperar → concluir confirma. Final: `status=ATIVA, altura=300, fora_da_raca_liberado=false`. É a ficha que a regra diz que não pode existir.
Pode acontecer sem má intenção, se a tela gravar a aparência perto do toque em concluir ou com dois aparelhos.
Ajuste: em `completar`, `findByIdParaAlterar` e releitura antes de conferir acesso, situação e aparência, como em `salvar`. Teste: com a conclusão aberta, o PUT espera e depois recebe 422.

### Não bloqueia, recomendo entrar junto

**2. Arquivo editado à mão entra sem conferência.** `service/ConfigExportImportService.java:1036` (`comAparencia`)

| No arquivo | Resultado |
|---|---|
| mínimo 200, máximo 100 | 204, gravado; nenhuma altura serve e ninguém dessa raça conclui sem exceção |
| altura de -5 a -1 | 204, gravado; mesmo efeito |
| cor nula | 204; vira a cor `"null"` nas opções |
| cores em branco e repetidas | 204, gravadas |
| cor de 5.000 letras | 204, gravada; o jogador só pode escrever 100 |
| cor com quebra de linha | 204; vira duas cores |
| peso 5000 | 409 "Violação de integridade dos dados", sem dizer onde; nada gravado |
| texto no lugar de número | 400; nada gravado |

Só afeta o jogo do próprio Mestre e ele corrige pela tela da raça; por isso não bloqueia. A regra já existe em `RacaConfiguracaoService.atualizarAparencia`: usar a mesma conferência na importação, com o nome da raça na mensagem.

### Decisão sua ou do dono
**3.** Em ficha ATIVA, o jogador pode **apagar** altura, idade, olhos e cabelo (PUT `{}` → 200). O pacote só proíbe valor novo fora da raça, então o código está de acordo. Se os obrigatórios devem continuar obrigatórios depois de concluir, falta regra.

## O foco pedido
| Ponto | Resultado |
|---|---|
| Acesso | **Passa**, GET e PUT iguais. Mestre: ficha e NPC 200. Dono: ficha 200, NPC 403, inclusive NPC revelado. Outro jogador, Mestre de fora, banido, pendente, rejeitado e removido: 403. Aparência da raça: só o Mestre do jogo |
| Exceção só do Mestre | **Passa.** `true` vindo do jogador é ignorado; `false` vindo dele também não derruba |
| Exceção cai | **Passa.** Cai ao trocar de raça e quando o jogador muda valor. Fica ao mudar só a origem, ao salvar com a mesma raça e quando o Mestre muda valor. Com a raça excluída, cai ao escolher a próxima |
| Trava e releitura | Certa em `salvar`; **falta em `completar`** (item 1) |
| Banco povoado | **Passa** no H2: raça e ficha com colunas nulas leem, gravam e exportam; exceção nula vale como "não"; ficha sem a linha de descrição abre e grava |
| Arquivo antigo | **Passa:** sem o bloco, com bloco nulo ou vazio, importa e a raça fica livre |
| Raça excluída | Concluir responde 400 "Raça é obrigatória", sem erro interno |
| Escopo | Dentro do pacote; não achei mudança não pedida |

Duplicar a ficha leva a exceção junto, também quando quem duplica é o jogador. É o que o pacote manda.

## Testes
- Pela fila: `FichaAparencia` (13), `ForaDoJogo` (12), `ConfiguracaoSoDoJogo` (26), `RacaConfiguracaoService` (14) e `ConfigExportImport` (19): **84, 0 falhas**.
- 4 sondas minhas, que só medem. As execuções terminaram em BUILD FAILURE por erros das sondas (nome de usuário curto demais e um corte de texto), não do código revisado. A de acesso foi corrigida e refeita. Na de importação, tudo da tabela saiu; a duplicação do jogo com raça antiga respondeu sem corpo de erro, mas a sonda parou antes de imprimir o código.
- Não repeti a prova no PostgreSQL (vale a do autor), nem as outras 18 classes dele, nem a suíte geral.
- Falta no pacote de testes do autor: concorrência entre concluir e gravar.
- Junta com a `fix/revisao-geral` atual sem conflito de texto. Continua valendo: só integrar com o FE-33.

Logs: `/private/tmp/claude-501/s/097339375182/scratchpad/be20a.log` e `/private/tmp/claude-501/s/097339375182/scratchpad/be20a2.log`. Sondas: `/private/tmp/claude-501/s/097339375182/scratchpad/copiaB/src/test/java/br/com/hydroom/rpg/fichacontrolador/controller/SondaAparenciaTest.java`.

## Decisões do Orquestrador (24/12, 20:45)
- Itens 1 e 2: corrigir. Item 3: depois de concluída, quem não é Mestre não apaga altura, idade, olhos nem cabelo já preenchidos (422 com a chave do campo); o Mestre pode; NPC livre; ficha antiga que nunca teve os valores continua gravando o resto.
