# BE-60 · mensagens sem nome interno (Bambu)

Worktree `wt-be-msg`, branch `fix/be-mensagens`, base 075f60f6. Sem push. Árvore limpa.

## Portão
- Testes: lista abaixo, execução final limpa: **1053 testes, 0 falhas, 0 erros, 1 ignorado, BUILD SUCCESS**.
- Jev: **COMPLETE, mas abaixo de 0,90** (0,88 e, na segunda consulta, 0,64; scope_creep 0,41; security 0,09). Revisei o diff de src/main: só textos, mais o mapa de nomes em `ResourceNotFoundException`. Não atende ao critério de 0,90: decisão de aceitar é do Orquestrador.
- Vermelho antes: 83 falhas em 100 (testes novos + RAR-05).
- Depois da 1ª execução verde houve 1 falha do próprio teste novo (o trecho casava um javadoc); corrigido com fixup no commit de situação e a lista inteira rodada de novo.

`um-teste.sh ./mvnw -B test -Dtest=` `mensagens.*Test, Raridade*, *Efeito*, ItemRequisito*, Vantagem*, *PreRequisito*, Ficha*, JogoParticipante*, Prospeccao*, ClassePontos*, RacaPontos*, ClasseVantagem*, RacaVantagem*, Classe*, Raca*, UsuarioAdmin*, NpcDificuldade*, ItemConfig*, Habilidade*, TipoItem*, ConfiguracaoSoDoJogo*, ConfiguracaoEmUso*, LimparOpcional*, Bloco*, Moeda*, Carteira*` (todos com sufixo Test)

## Commits
```
6da9a77f fix(api): validar os pedidos com texto de gente, sem nome de campo
811fd50a fix(api): não mostrar nome de classe quando o registro não existe ou é de outro dono
ff0d06da fix(ficha): falar da situação e da visibilidade sem nomes de enum ou de campo
dfe528c7 fix(vantagem): explicar pré-requisito incompleto sem nomes internos
17c56456 fix(efeitos): explicar campos obrigatórios de efeito e requisito sem nomes internos
dac31a4f fix(raridade): trocar nomes de campo por texto de gente nas mensagens

 .../dto/request/AlterarStatusUsuarioRequest.java   |  2 +-
 .../dto/request/AlterarTipoUsuarioRequest.java     |  2 +-
 .../dto/request/AtualizarAptidaoRequest.java       |  4 +-
 .../dto/request/AtualizarAtributoRequest.java      |  6 +--
 .../dto/request/AtualizarProspeccaoRequest.java    |  2 +-
 .../dto/request/AtualizarStatusFichaRequest.java   |  2 +-
 .../dto/request/AtualizarVidaRequest.java          |  2 +-
 .../AtualizarVisibilidadeGlobalRequest.java        |  2 +-
 .../configuracao/ClasseAptidaoBonusRequest.java    |  2 +-
 .../request/configuracao/ClasseBonusRequest.java   |  2 +-
 .../CreateNpcDificuldadeConfigRequest.java         |  2 +-
 .../NpcDificuldadeAtributoRequest.java             |  2 +-
 .../configuracao/RacaBonusAtributoRequest.java     |  2 +-
 .../configuracao/RacaClassePermitidaRequest.java   |  2 +-
 .../exception/ResourceNotFoundException.java       | 35 +++++++++++++++-
 .../fichacontrolador/model/JogoParticipante.java   |  2 +-
 .../fichacontrolador/service/FichaItemService.java |  2 +-
 .../service/FichaPreviewService.java               |  6 +--
 .../rpg/fichacontrolador/service/FichaService.java | 12 +++---
 .../service/FichaVantagemService.java              |  6 +--
 .../service/FichaVisibilidadeService.java          |  2 +-
 .../service/JogoParticipanteService.java           |  2 +-
 .../service/ProspeccaoService.java                 |  6 +--
 .../configuracao/ClassePontosConfigService.java    |  4 +-
 .../ClasseVantagemPreDefinidaService.java          |  2 +-
 .../service/configuracao/ItemEfeitoService.java    |  8 ++--
 .../service/configuracao/ItemRequisitoService.java |  2 +-
 .../configuracao/RacaPontosConfigService.java      |  4 +-
 .../RacaVantagemPreDefinidaService.java            |  2 +-
 .../configuracao/RaridadeItemConfigService.java    |  6 +--
 .../configuracao/VantagemConfiguracaoService.java  | 16 ++++----
 .../configuracao/VantagemEfeitoService.java        | 12 +++---
 .../mensagens/MensagemDeNaoEncontradoTest.java     | 27 +++++++++++++
 .../mensagens/MensagensDeEfeitoTest.java           | 32 +++++++++++++++
 .../mensagens/MensagensDeEntradaTest.java          | 46 ++++++++++++++++++++++
 .../mensagens/MensagensDePreRequisitoTest.java     | 27 +++++++++++++
 .../mensagens/MensagensDeRegistroTest.java         | 31 +++++++++++++++
 .../mensagens/MensagensDeSituacaoTest.java         | 31 +++++++++++++++
 .../RaridadeItemConfigServiceIntegrationTest.java  |  4 +-
 39 files changed, 295 insertions(+), 66 deletions(-)
```

## Telas que comparam texto (não mudei)
- `carteira/envio.ts:26`: `404 && message.startsWith('Moeda')`. "Moeda com ID N não encontrado" ficou igual, e há teste para isso.
- `ficha-detail.component.ts:1042 e 1177`: `includes('não participa')`. A mensagem não tinha nome interno.

## Não mudei (sugestões)
- O formato "X com ID N não encontrado": ainda mostra "ID" e sai no masculino para nomes femininos ("Raça ... encontrado"). A carteira e testes dependem do começo/formato.
- Anotações de validação sem `message` própria devolvem o texto padrão da biblioteca; não revisei.
- `ValidationMessages` de Provider (dado interno do login) e variáveis de fórmula (`custo_base`, `nivel_vantagem`), que a pessoa digita.
- Visibilidade: a mensagem deixou de trazer fichaId e jogadorId.

## Antes e depois
| Onde | Antes | Depois |
|---|---|---|
| RaridadeItemConfigService | bonusAtributoMin não pode ser maior que bonusAtributoMax | O bônus mínimo de atributo não pode ser maior que o máximo. |
| RaridadeItemConfigService | bonusDerivadoMin não pode ser maior que bonusDerivadoMax | O bônus derivado mínimo não pode ser maior que o máximo. |
| RaridadeItemConfigService | Já existe uma raridade com ordemExibicao N neste jogo | Já existe uma raridade na posição N neste jogo |
| VantagemEfeitoService | atributoAlvoId é obrigatório para BONUS_ATRIBUTO | Escolha o atributo que recebe o bônus. |
| VantagemEfeitoService | aptidaoAlvoId é obrigatório para BONUS_APTIDAO | Escolha a aptidão que recebe o bônus. |
| VantagemEfeitoService | bonusAlvoId é obrigatório para BONUS_DERIVADO | Escolha o bônus que recebe o valor. |
| ItemEfeitoService | atributoAlvoId é obrigatório para BONUS_ATRIBUTO | Escolha o atributo que recebe o bônus. |
| ItemEfeitoService | aptidaoAlvoId é obrigatório para BONUS_APTIDAO | Escolha a aptidão que recebe o bônus. |
| ItemEfeitoService | bonusAlvoId é obrigatório para BONUS_DERIVADO | Escolha o bônus que recebe o valor. |
| VantagemEfeitoService | membroAlvoId é obrigatório para BONUS_VIDA_MEMBRO | Escolha o membro do corpo que recebe o bônus. |
| VantagemEfeitoService | formula é obrigatória para FORMULA_CUSTOMIZADA | Escreva a fórmula do efeito. |
| VantagemEfeitoService | Ao menos valorFixo ou valorPorNivel deve ser informado para o tipo <TIPO> | Informe o valor fixo ou o valor por nível. |
| ItemEfeitoService | valorFixo é obrigatório para o tipo <TIPO> | Informe o valor do efeito. |
| ItemRequisitoService | alvo é obrigatório para requisito do tipo <TIPO> | Escolha o que o requisito exige. |
| VantagemConfiguracaoService | requisitoId é obrigatório para pré-requisito do tipo VANTAGEM. | Escolha a vantagem exigida. |
| VantagemConfiguracaoService | racaId é obrigatório para pré-requisito do tipo RACA. | Escolha a raça exigida. |
| VantagemConfiguracaoService | classeId é obrigatório para pré-requisito do tipo CLASSE. | Escolha a classe exigida. |
| VantagemConfiguracaoService | atributoId é obrigatório para pré-requisito do tipo ATRIBUTO. | Escolha o atributo exigido. |
| VantagemConfiguracaoService | valorMinimo é obrigatório para pré-requisito do tipo ATRIBUTO. | Informe o valor mínimo do atributo. |
| VantagemConfiguracaoService | valorMinimo é obrigatório para pré-requisito do tipo NIVEL. | Informe o nível mínimo exigido. |
| VantagemConfiguracaoService | aptidaoId é obrigatório para pré-requisito do tipo APTIDAO. | Escolha a aptidão exigida. |
| VantagemConfiguracaoService | valorMinimo é obrigatório para pré-requisito do tipo APTIDAO. | Informe o valor mínimo da aptidão. |
| FichaService | Não é possível alterar o status de uma ficha em RASCUNHO. | Não é possível mudar a situação de uma ficha em rascunho. |
| FichaService | Fichas com status <STATUS> são estados finais e não podem ser alteradas. | A situação de uma ficha <morta\|abandonada> não pode mais ser mudada. |
| FichaService | Status inválido para transição: <STATUS>. Use ATIVA, MORTA ou ABANDONADA. | A ficha não pode passar para <rascunho\|completa>. Escolha ativa, morta ou abandonada. |
| FichaService | visivelGlobalmente é aplicável apenas a NPCs. | Só NPCs podem ficar visíveis para todos. |
| FichaService | Atributo de ficha não encontrado para atributoConfigId: N | Este atributo não existe nesta ficha: N |
| FichaService | Aptidão de ficha não encontrada para aptidaoConfigId: N | Esta aptidão não existe nesta ficha: N |
| JogoParticipanteService | ... participante com status <STATUS>. | ... participante com situação <pendente\|aprovado\|...>. |
| ProspeccaoService | Não é possível reverter um uso com status <STATUS>. Apenas usos PENDENTES podem ser revertidos. | Não é possível reverter um uso já <confirmado\|revertido>. Só usos pendentes podem ser revertidos. |
| ProspeccaoService | Não é possível confirmar um uso com status <STATUS>. Apenas usos PENDENTES podem ser confirmados. | Não é possível confirmar um uso já <confirmado\|revertido>. Só usos pendentes podem ser confirmados. |
| FichaVisibilidadeService | Visibilidade não encontrada para fichaId=N e jogadorId=N | Este jogador não tem liberação para ver esta ficha. |
| FichaVantagemService | Use o endpoint de compra para vantagens normais. | Vantagens comuns são compradas, não concedidas. |
| FichaItemService | ItemConfig não encontrado: N | Item do catálogo não encontrado: N |
| ProspeccaoService | DadoProspeccaoConfig não encontrado: N | Dado de prospecção não encontrado: N |
| FichaVantagemService | FichaVantagem não encontrada: N | Vantagem da ficha não encontrada: N |
| FichaPreviewService | FichaVida não encontrada para ficha: N | Dados de vida não encontrados para ficha: N |
| FichaPreviewService | FichaEssencia não encontrada para ficha: N | Dados de essência não encontrados para ficha: N |
| FichaPreviewService | FichaAmeaca não encontrada para ficha: N | Dados de ameaça não encontrados para ficha: N |
| ClassePontosConfigService | ClassePontosConfig não pertence à classe informada. | Esses pontos não são desta classe. |
| RacaPontosConfigService | RacaPontosConfig não pertence à raça informada. | Esses pontos não são desta raça. |
| ClasseVantagemPreDefinidaService | ClasseVantagemPreDefinida não pertence à classe informada. | Essa vantagem pré-definida não é desta classe. |
| RacaVantagemPreDefinidaService | RacaVantagemPreDefinida não pertence à raça informada. | Essa vantagem pré-definida não é desta raça. |
| ResourceNotFoundException | AptidaoConfig com ID N não encontrado | Aptidão com ID N não encontrado |
| ResourceNotFoundException | AtributoConfig com ID N não encontrado | Atributo com ID N não encontrado |
| ResourceNotFoundException | BonusConfig com ID N não encontrado | Bônus com ID N não encontrado |
| ResourceNotFoundException | MembroCorpoConfig com ID N não encontrado | Membro do corpo com ID N não encontrado |
| ResourceNotFoundException | ClasseEquipamentoInicial com ID N não encontrado | Equipamento inicial da classe com ID N não encontrado |
| ResourceNotFoundException | ClassePersonagem com ID N não encontrado | Classe com ID N não encontrado |
| ResourceNotFoundException | ItemConfig com ID N não encontrado | Item com ID N não encontrado |
| ResourceNotFoundException | NpcDificuldadeConfig com ID N não encontrado | Nível de dificuldade de NPC com ID N não encontrado |
| ResourceNotFoundException | Raca com ID N não encontrado | Raça com ID N não encontrado |
| ResourceNotFoundException | RacaEquipamentoInicial com ID N não encontrado | Equipamento inicial da raça com ID N não encontrado |
| ResourceNotFoundException | ClasseAptidaoBonus com ID N não encontrado | Bônus de aptidão da classe com ID N não encontrado |
| ResourceNotFoundException | ClasseBonus com ID N não encontrado | Bônus da classe com ID N não encontrado |
| ResourceNotFoundException | ClassePontosConfig com ID N não encontrado | Pontos da classe com ID N não encontrado |
| ResourceNotFoundException | ClasseVantagemPreDefinida com ID N não encontrado | Vantagem pré-definida da classe com ID N não encontrado |
| ResourceNotFoundException | ItemEfeito com ID N não encontrado | Efeito do item com ID N não encontrado |
| ResourceNotFoundException | ItemRequisito com ID N não encontrado | Requisito do item com ID N não encontrado |
| ResourceNotFoundException | JogoParticipante com ID N não encontrado | Participante com ID N não encontrado |
| ResourceNotFoundException | Participacao com ID N não encontrado | Participação com ID N não encontrado |
| ResourceNotFoundException | RacaBonusAtributo com ID N não encontrado | Bônus de atributo da raça com ID N não encontrado |
| ResourceNotFoundException | RacaClassePermitida com ID N não encontrado | Classe permitida da raça com ID N não encontrado |
| ResourceNotFoundException | RacaPontosConfig com ID N não encontrado | Pontos da raça com ID N não encontrado |
| ResourceNotFoundException | RacaVantagemPreDefinida com ID N não encontrado | Vantagem pré-definida da raça com ID N não encontrado |
| ResourceNotFoundException | RaridadeItemConfig com ID N não encontrado | Raridade com ID N não encontrado |
| ResourceNotFoundException | TipoItemConfig com ID N não encontrado | Tipo de item com ID N não encontrado |
| ResourceNotFoundException | HabilidadeConfig com ID N não encontrado | Habilidade com ID N não encontrado |
| ResourceNotFoundException | VantagemConfig com ID N não encontrado | Vantagem com ID N não encontrado |
| ResourceNotFoundException | VantagemEfeito com ID N não encontrado | Efeito da vantagem com ID N não encontrado |
| ResourceNotFoundException | VantagemPreRequisito com ID N não encontrado | Pré-requisito da vantagem com ID N não encontrado |
| AtualizarAtributoRequest | atributoConfigId é obrigatório | Escolha o atributo |
| AtualizarAtributoRequest | base não pode ser negativo | O valor base não pode ser negativo |
| AtualizarAtributoRequest | nivel não pode ser negativo | O nível não pode ser negativo |
| AtualizarAptidaoRequest | aptidaoConfigId é obrigatório | Escolha a aptidão |
| AtualizarAptidaoRequest | base não pode ser negativo | O valor base não pode ser negativo |
| AtualizarStatusFichaRequest | status é obrigatório | Escolha a situação da ficha |
| AtualizarVisibilidadeGlobalRequest | visivelGlobalmente é obrigatório | Informe se o NPC fica visível para todos |
| AlterarStatusUsuarioRequest | Role deve ser MESTRE ou JOGADOR | O papel deve ser Mestre ou Jogador |
| AlterarTipoUsuarioRequest | Role deve ser MESTRE ou JOGADOR | O papel deve ser Mestre ou Jogador |
| AtualizarProspeccaoRequest | ID do dado de prospecção é obrigatório | Escolha o dado de prospecção |
| AtualizarVidaRequest | ID do membro é obrigatório | Escolha o membro do corpo |
| RacaClassePermitidaRequest | ID da classe é obrigatório | Escolha a classe |
| ClasseBonusRequest | ID do bônus é obrigatório | Escolha o bônus |
| ClasseAptidaoBonusRequest | ID da aptidão é obrigatório | Escolha a aptidão |
| CreateNpcDificuldadeConfigRequest | ID do jogo é obrigatório | Jogo é obrigatório |
| NpcDificuldadeAtributoRequest | ID do atributo é obrigatório | Escolha o atributo |
| RacaBonusAtributoRequest | ID do atributo é obrigatório | Escolha o atributo |
| JogoParticipante | Role é obrigatório | O papel é obrigatório |
