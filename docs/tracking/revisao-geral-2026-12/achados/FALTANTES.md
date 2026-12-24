# O que foi prometido e ainda falta

Analista - Memória, 24/12/2026. **Só leitura do código: nada foi executado nem testado.**
Base lida: `fix/revisao-geral` (back `38dc23a`, que andou até `6683a73` durante a leitura; front `b53ed32`/`e0a1e09`), mais REGISTRO e pacotes.
Pacote ainda não integrado conta como "já em pacote", não como pronto.

Caminhos: `BE/` = `src/main/java/br/com/hydroom/rpg/fichacontrolador/`, `FE/` = `src/app/` do front, `docs/` do back.

## 1. Falta e ninguém planejou (ordem de importância para uma partida)

| # | Falta | O usuário não consegue | Tamanho |
|---|---|---|---|
| F1 | Equipamento inicial da classe | Receber o kit que o Mestre configurou | Médio |
| F2 | Ajuste avulso do Mestre (Outros, Glória, Títulos, Itens de ameaça) | Dar ou tirar bônus por um feito, sem criar vantagem ou item | Médio |
| F3 | Dado das vantagens (D.UP) | Ver na ficha que dado rolar em TCO, TCD, TM, CFM e Tenacidade | Médio |
| F4 | Requisitos de item (só "nível" vale) | Impedir que o personagem pegue item que não poderia | Pequeno a médio |
| F5 | Efeito em item próprio de um personagem (encantar, afiar, item único) | Ter arma modificada ou item criado na hora que mude a ficha | Médio |
| F6 | Histórico de XP e correção de XP | Saber quando, quanto e por que deu XP; desfazer XP errado | Pequeno |
| F7 | Descrição física | Registrar altura, peso, idade, olhos, cabelo e pele | Pequeno a médio |
| F8 | Sorte em aptidão (só API) | Mestre dar Sorte numa aptidão pela tela | Pequeno |
| F9 | Anotação compartilhada com o grupo | Jogadores lerem um aviso, pista ou diário comum | Médio |
| F10 | Efeitos "fórmula" e "dado" em item | Item com esses efeitos: a tela aceita a fórmula e nada muda | Pequeno a médio |
| F11 | Gastar consumível (quantidade) | Baixar de 10 para 9 flechas ou usar 1 poção sem apagar o item | Pequeno |
| F12 | Título heroico, origem, arquétipo | Registrar a identidade descrita no glossário | Pequeno |
| F13 | Modo sessão com "finalizar sessão" | Revisar o que cada um fez e calcular o XP ao fim | Grande |
| F14 | Ficha afiliada (invocação, animal, guarda) | Ter uma segunda ficha ligada ao personagem | Grande |
| F15 | Imprimir ou exportar a ficha em PDF | Levar a ficha para a mesa sem aparelho | Médio |
| F16 | Painel de siglas (só back) e "sair como jogador" (só back) | Ver siglas em uso; Mestre deixar de ser jogador do próprio jogo | Pequeno |
| F17 | Temas de cores escolhíveis | Trocar o tom (há só claro e escuro). O dono marcou "prioridade baixíssima" | Médio |

### F1. Equipamento inicial da classe nunca é entregue
- Prometido: `docs/specs/016-sistema-itens/spec.md:271` (RN-07, "aplicado na criação da ficha") e RF-15.
- Existe o cadastro, back e tela (`FE/.../classes-config/classe-equipamento-inicial/`).
- Prova: nenhum `Ficha*Service` usa `ClasseEquipamentoInicial`; só cadastro, duplicar, exportar e requisito. `BE/service/FichaItemService.java:320` tem o TODO do item obrigatório.
- Falta: entregar os obrigatórios ao concluir a ficha e um passo para escolher um por grupo. BE-3 e FE-10 mexem no cadastro, nenhum na entrega.

### F2. O cálculo soma campos que ninguém consegue preencher
- Prometido: `docs/gaps/PERGUNTAS-PENDENTES-PO.md:51` (dono: o Mestre dá ou tira pontos num "outros"); `docs/glossario/02-configuracoes-jogo.md:81` (5 fontes, com Glória e Outros); `03-termos-dominio.md:74` (ameaça com títulos e itens).
- Sem nenhum caminho de escrita: `BE/model/FichaBonus.java:71,76` (glória, outros), `FichaVida.java:57`, `FichaEssencia.java:63`, `FichaAmeaca.java:42,48` (itens, títulos, outros). O próprio cálculo diz "entrada manual do Mestre" (`BE/service/FichaCalculationService.java:421`).
- "Outros" de atributo é ignorado na entrada (`BE/service/FichaService.java:715`, R17) e zerado no recálculo (`FichaCalculationService.java:674` em diante), assim como o de aptidão. Isso está certo para a parte calculada; o ajuste manual precisa de campo separado.
- Efeito hoje: ameaça = nível + renascimentos. A ajuda diz que Glória é "anotado pelo Mestre" (`achados/AJUDA.md:339`), o que a tela não permite (o FE-4B já segura esse "?").
- Contorno: criar vantagem Insólitus ou item com o efeito.

### F3. O dado da vantagem é calculado e jogado fora
- Prometido: `docs/glossario/03-termos-dominio.md:113` (D.UP) e spec 007. Cinco vantagens padrão usam (`BE/config/defaults/DefaultVantagensProvider.java:91,95,102,144,150`).
- Prova: o resultado vai para `FichaProspeccao.dadoDisponivel` (`BE/model/FichaProspeccao.java:56`) e nenhum DTO devolve. Nenhuma tela lê.
- Além disso, `calcularDadoUp` (`FichaCalculationService.java:387-414`) calcula **um** dado para a ficha inteira, usando a lista de dados de prospecção, e não um por vantagem.
- Contorno: o jogador lê o texto do efeito e conta o nível.

### F4. Requisitos de item
- Prometido: `specs/016/spec.md:267` (RN-06) e sete tipos de requisito.
- Prova: `BE/service/FichaItemService.java:356-367` valida só NIVEL e ignora os outros ("não implementado"). O campo "Nível mín." do item (`itens-config.component.ts`) não é conferido em lugar nenhum.

### F5. Item próprio de um personagem não tem efeito
- Prometido: `specs/016/spec.md:275` (RN-08, lista de efeitos do próprio item) e `docs/PO-backlog/inventario-armas.txt` (a arma é copiada na ficha e pode ser encantada, afiada, reparada).
- Prova: `FichaItemCustomizadoRequest.java:15` tem só nome, raridade, peso, quantidade e nota; o cálculo pula item sem catálogo (`FichaCalculationService.java:744`, `getItemConfig() == null`).

### F6. Histórico de XP
- Prometido: `docs/historico/backlogs-iniciais/PRODUCT-BACKLOG.md:1350` (quem deu, quando, quanto). **Adiado, não cortado**: `docs/gaps/BA-GAPS-2026-04-02.md:49` (dono: não é MVP, "seria interessante para o mestre ter um registro"); `specs/006/tasks/B4-T4-endpoint-xp-mestre.md:31,165` (fica para spec futura). Essa spec nunca foi escrita.
- Hoje: o motivo só vai para o log (`BE/service/FichaService.java:636-637`); o FE-14 já tirou o campo.
- O que fazer: tabela nova (ficha, XP, total depois, motivo, quem, quando); gravar em `concederXp` e no `PUT /fichas/{id}` com `xp` (`FichaService.java:337`); `GET` do histórico; lista na ficha; voltar o campo Motivo. **Um pacote de back e um pequeno de front.** O XP em grupo do FE-14 chama ficha a ficha, então entra sozinho. Motivos antigos não são recuperáveis pelo sistema.
- Correção: a concessão exige XP ≥ 1 (`ConcederXpRequest`). O `PUT` da ficha aceita gravar o total, mas não achei tela que o use.

### F7. Descrição física
- Prometido: `PRODUCT-BACKLOG.md:802` (US-039) e `specs/GLOSSARIO-GAPS.md:388`. A task `006/F7-T7-passo2-descricao-fisica.md:19,147` mandou não construir porque o back não tinha os campos, e deixou a decisão para o dono.
- Prova: a linha nasce vazia (`FichaService.java:894`), nenhum request a altera, nenhuma resposta a devolve. `FE/features/jogador/pages/ficha-form/sections/descricao-fisica-section.component.ts` existe e nada o usa. Só há o texto livre `descricao`.

### F8. Sorte
- `docs/glossario/02-configuracoes-jogo.md:55`. O back grava se quem envia é o Mestre (`FichaService.java:766`); as telas só mostram, e FE-4C e FE-5D mandam não enviar.

### F9. Anotação compartilhada
- Prometido: `specs/011-galeria-anotacoes/spec.md:330` ("visível para todos os participantes do jogo **com acesso a ficha**"), `:350`, `:458-459` (autor ou Mestre ligam).
- A spec se contradiz: só dono e Mestre têm acesso à ficha de um jogador, então "todos" não alcança ninguém a mais.
- O back grava (`BE/model/FichaAnotacao.java:75`) e a listagem ignora (`FichaAnotacaoService.java:96`, só próprias + `visivelParaJogador`). Nem o caso que a spec cobre funciona: nota do Mestre só com "todos" não aparece ao dono.
- Para funcionar de verdade: (a) o dono escolher quem é "todos"; (b) lista por jogo, só para participante aprovado, com autor, incluindo notas de NPC; (c) uma tela "Mural do grupo" e a volta do interruptor; (d) pastas compartilham ou não (PA-012). Médio.
- Já decidido no FE-7B: o interruptor sai da tela.

### F10 a F12
- F10: `FichaCalculationService.java:789` ignora `FORMULA_CUSTOMIZADA` e `EFEITO_DADO` de item; a tela pede a fórmula (`itens-config.component.ts:721`). O BE-6 trata só o efeito de **vantagem**.
- F11: `specs/016/spec.md:295` (RN-13). `FichaItemController` adiciona, equipa, muda durabilidade e remove; nada altera a quantidade.
- F12: `docs/glossario/03-termos-dominio.md:94` e seguintes. `BE/model/Ficha.java` não tem os campos. Só apareceu como sugestão de spec (`GLOSSARIO-GAPS.md:388`).

### F13 a F17
- F13: `docs/PO-backlog/modo-sessao.txt`. Existem vida, essência, XP e reset; o BE-10 grava as ações, mas declara "nada de tela ou consulta de histórico".
- F14: `docs/PO-backlog/ficha-afiliada.txt`. Nada no modelo.
- F15: `PRODUCT-BACKLOG.md:1074` (US-053). Nada no front.
- F16: `PRODUCT-BACKLOG.md:643` (US-031), `BE/controller/configuracao/SiglaController.java:30` sem chamada no front. `BE/controller/JogoParticipanteController.java:221`; `FE/core/services/api/jogo-contexto-api.service.ts:36` sem quem chame.
- F17: `docs/PO-backlog/temas.txt`. O FE-23 fez uma identidade.

## 2. Gravado e nunca usado

Varredura: campos das entidades sem leitura em service, controller ou repository, conferida à mão. Não é prova exaustiva: campo que só é copiado ou exportado pode ter escapado.

| Campo | Situação | Item |
|---|---|---|
| `FichaAnotacao.visivelParaTodos` | grava, não filtra nada | F9 |
| XP `motivo` | só log | F6 |
| `FichaProspeccao.dadoDisponivel` | calculado, nunca sai do servidor | F3 |
| `FichaDescricaoFisica` (6 campos) | ninguém grava nem lê | F7 |
| `ClasseEquipamentoInicial` (item, obrigatório, grupo, quantidade) | configurado, nunca aplicado | F1 |
| `ItemRequisito` não-NIVEL, `ItemConfig.nivelMinimo` | não conferidos | F4 |
| Fórmula de efeito de item | não calculada | F10 |
| `RaridadeItemConfig` faixas de bônus | só validadas entre si | a spec diz que são orientação ao Mestre; nada a fazer |
| `TipoItemConfig.requerDuasMaos` | sem efeito | o dono cortou os espaços por membro (Q-ITEM-03) |
| `NivelConfig.permitirRenascimento`, `Ficha.renascimentos` | sem fluxo | renascimento cortado |

O inverso (o cálculo lê, ninguém grava) está em F2.
`visivelParaJogador` funciona.

## 3. Situação do que foi prometido

| Área | Classificação | Observação |
|---|---|---|
| Convite, aprovação, rejeição, banimento | existe (leitura) | descoberta por lista pública (decisão D01); avisos em FE-8/FE-20. Convite por e-mail (`PRODUCT-BACKLOG.md:1225`) foi substituído; motivo do banimento (US-060) não existe |
| Estado de combate, dano por membro | em pacote | endpoint existe; FE-6A + BE-10 |
| Fórmula personalizada de vantagem | em pacote | BE-6 item 4, FE-15. De item: falta (F10) |
| Prospecção | existe (leitura) | conceder, usar, reverter, pendentes; FE-6B melhora |
| Essência e reset | existe (leitura) | BE-10 reforça |
| NPC: criar, listar, excluir, visibilidade | existe (leitura) | duplicar em FE-4A; dificuldades só no back, em FE-16 e BE-8 |
| Itens: catálogo, adicionar, equipar, bônus, durabilidade | existe (leitura) | tela em FE-7A, FE-11. Faltas: F1, F4, F5, F10, F11 |
| Carga e peso | existe (mostra) | penalidade adiada pelo dono (Q-ITEM-05, `PERGUNTAS:289`) |
| Galeria e anotações com pastas | existe / em pacote | FE-7B (criar pastas, J47). Compartilhar: F9 |
| XP e subir de nível | existe (leitura) | em grupo no FE-14, aba no FE-4C. Histórico: F6 |
| Ficha morta ou abandonada | só no back | `PUT /status` sem chamada; FE-4A (FX-20) |
| Insólitus | existe (leitura) | FE-4C |
| Pré-requisitos e exclusivas de vantagem | existe / em pacote | BE-2, FE-9, FE-4C |
| Regras do jogo (vida, essência, carga), avisos | em pacote | BE-6, FE-15 |
| Tempo real | em pacote | BE-9, FE-20 |
| Duplicar jogo | só no back | FE-17 |
| Dificuldades de NPC | só no back | FE-16 |
| Exportar e importar configurações | só no back | **cortado** (`docs/MASTER.md:117`, PA-017-04); o BE-5 completou o back e não há tela |
| Reordenar com persistência | pela metade | BE-8 (QA-71), FE-17 |
| Perfil e administração | existe (leitura) | |
| Habilidades | existe (leitura) | catálogo do jogo, como a spec 021 |

### Cortado ou adiado pelo dono
- Renascimento: `PERGUNTAS-PENDENTES-PO.md:71`, `docs/SPRINT-ATUAL.md:383`.
- Exportar/importar, documentação técnica, cobertura de testes, refactor de papéis (spec 010): `docs/MASTER.md:32`.
- Espaços de equipamento por membro (Q-ITEM-03) e penalidade de carga (Q-ITEM-05).
- Auditoria de alterações da ficha (US-052): `gaps/BA-GAPS-2026-04-02.md`, GAP-11.
- Notificação por e-mail ou push, transferência de jogo: `specs/GLOSSARIO-GAPS.md`, seção 6.

### Parece feito e não é
- Subclasse de profissão (`PO-backlog/subclasse.txt`): dá para montar como vantagem cara com categoria própria; não há conceito próprio.

## 4. Decisões que só o dono pode tomar

1. **Ajuste avulso (F2):** quer o campo "Outros/Glória/Títulos" do Mestre na ficha, separado do calculado, ou basta criar vantagem ou item?
2. **Compartilhamento (F9):** "todos" são todos os jogadores aprovados do jogo? Vale para nota de NPC e para pasta?
3. **Histórico de XP (F6):** entra agora? O jogador vê o motivo ou só o Mestre?
4. **Dado das vantagens (F3):** um dado por vantagem (como diz o texto de cada uma) ou um só por ficha (como o código calcula)?
5. **Equipamento inicial (F1):** entregar também às fichas que já existem?
6. **Descrição física e identidade (F7, F12):** quer os campos, ou o texto livre basta?
7. **Exportar/importar:** continua cortado, ganhando tela nenhuma?
8. **Modo sessão com fechamento (F13) e ficha afiliada (F14):** entram no produto ou saem da lista?
9. **Renascimento:** continua fora? Há campo e ajuda sem fluxo.
