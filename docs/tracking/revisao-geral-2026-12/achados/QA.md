# Achados do passeio nas telas (QA - Vigia)

Ambiente: http://localhost:4211, 1440x900 e 390x844. Prints em `achados/prints/`.
Formato: `ID | severidade | arquivo:linha | o que o usuário vê | causa | correção exata | confirmado por`.
Quando a causa não foi lida no código, está marcada como "a apurar".

## 1. Mestre: navegação, jogos e contexto

- **QA-01 | P0** | `app.routes.ts` (rota `mestre/config`), `guards/role.guard.ts` | Recarregar (F5) ou abrir por link qualquer tela de `/mestre/config/*` joga o Mestre em `/dashboard`. | `authGuard` e `roleGuard` estão no mesmo array `canActivate`; o Angular roda os guards em paralelo, o `roleGuard` lê `currentUser()` ainda nulo e devolve `/login`, que redireciona para `/dashboard`. | Pôr o `authGuard` num nível de rota acima do `roleGuard`/`currentGameGuard`. | Tela: `load /mestre/config/classes` -> `/dashboard`; `/mestre/jogos/2`, `/mestre/npcs` e `/mestre/dashboard` recarregam bem. Print `config-atributos.png`.
- **QA-02 | P0** | `core/services/context.service.ts` (`activeContext`), `core/services/current-game.service.ts` | Cabeçalho mostra "Klayrah QA" enquanto a tela inteira trabalha em "Campanha Vigia": o Mestre edita a configuração do jogo errado sem perceber. | Dois estados independentes: `contextKey` (sessionStorage) e `currentGameId` (localStorage). "Usar como Atual" só troca o segundo. | Uma fonte só: `selectGame` deve atualizar o contexto. | Passos: criar 2º jogo, detalhe > "Usar como Atual", recarregar. Print `mestre-dashboard.png`, `config-atributos.png`.
- **QA-03 | P1** | `core/services/context.service.ts` | Criar um jogo não atualiza o seletor de contexto (só aparece depois de F5) e o jogo novo não vira o atual; nada leva o Mestre à configuração dele. | `contextOptions` vem de `user.jogos`, que não é recarregado após o POST. | Recarregar `/usuarios/me` após criar/editar/excluir jogo. | Print `jogo-criado.png`.
- **QA-04 | P1** | `core/services/auth.service.ts` x `/api/v1/usuarios/me` | Antes do primeiro F5 o cabeçalho não tem nome nem iniciais (bolinha azul vazia) e a home diz "Bem-vindo, Mestre !" | A API devolve `nome`; o front lê `name`. | Mapear `nome` -> `name` em um lugar só. | Print `home-mestre.png`.
- **QA-05 | P1** | `app.html:2` | Toast abre no meio da tela, translúcido, por cima da tabela: o texto se mistura com a linha de baixo e tampa os botões. | `position="center"` e fundo transparente. | `position="top-right"` e fundo opaco. | Print `jogo-criado.png`.
- **QA-06 | P2** | `jogos-list.component.ts` | Lupa da busca aparece acima do campo, fora dele, e desalinha os filtros. | Estilo do `p-iconfield` não aplicado. | Conferir uso do IconField/InputIcon. | Print `jogo-criado.png`.
- **QA-07 | P2** | `jogos-list`, `mestre-dashboard`, `jogo-detail` | "1 jogadores" / "Jogadores Ativos 2" em jogos sem nenhum jogador: conta o próprio Mestre. Sem singular. | Contagem inclui o participante MESTRE. | Contar só JOGADOR. | Print `jogo-criado.png`.
- **QA-08 | P2** | botões de ação (tema) | Lápis de editar, abas inativas e botão voltar em azul-escuro sobre azul-escuro, quase invisíveis; "Usar como Atual" parece desabilitado. Botões de ícone sem `aria-label`. | `severity="secondary"` sem contraste no tema escuro. | Ajustar token. | Prints `jogo-criado.png`, `jogo-detalhe.png`.
- **QA-09 | P2** | `header.component.ts` | Com um só jogo, o nome aparece três vezes no topo (rótulo, seletor e contexto). | Seletor e contexto simultâneos. | Manter um. | Print `home-mestre.png`.
- **QA-10 | P2** | `jogo-detail.component.ts` | Toast "Agora voce esta gerenciando este jogo" sem acento. | Texto. | "Agora você está gerenciando este jogo". | Tela.

## 2. Configurações e modais

- **QA-11 | P0** | `config-layout.component.ts` + `base-config.component.ts` (`ngOnInit`) | Trocar o "Jogo sendo configurado" muda o rótulo para o outro jogo, mas a tabela continua com os itens do jogo anterior. O Mestre edita/exclui item de um jogo achando que é do outro. | `loadData()` só roda no `ngOnInit`. | Recarregar em reação a `currentGameId()`. | Klayrah QA tinha "QA Teste" em Tipos de Aptidão e a tabela não mostrou; nenhuma requisição saiu. Print `config-troca-jogo.png`.
- **QA-12 | P0** | `config-layout.component.ts`, `app-page-header` com `backRoute="/mestre/config"` | Não existe saída da área de configuração: nenhum link ou menu para jogos, NPCs, home ou logout. A seta "voltar" leva a `/mestre/config`, que redireciona para Atributos (em Atributos, não faz nada). Só sai pelo botão do navegador. | Rota fora do layout principal, sem cabeçalho. | Incluir cabeçalho do app ou link "Voltar ao jogo"; seta apontando para o detalhe do jogo. | Lista de links da página: zero fora de `/mestre/config`.
- **QA-13 | P0** | `pontos-vantagem-config` / service, `POST /api/jogos/{id}/config/pontos-vantagem` | Não dá para cadastrar pontos de vantagem: sempre "Dados inválidos". | O corpo vai sem `jogoId`, que o DTO exige (400 `jogoId: Jogo é obrigatório`). | Enviar `jogoId` ou deixar de exigir no DTO (já vem na URL). | Tela + resposta da API. Print da modal `modal-novo-pontos-vantagem.png`.
- **QA-14 | P1** | Todas as modais com rodapé dentro do conteúdo; visível em `atributos`, `vantagens` | Em 1440x900 os botões Cancelar/Criar ficam fora da área visível (conteúdo 922px e 1047px para 739px); o Mestre precisa rolar para descobrir como salvar. | Rodapé dentro do `form` rolável. | Usar o template `#footer` do `p-dialog`. | Prints `modal-novo-atributos.png`, `modal-novo-vantagens.png`.
- **QA-15 | P1** | modais com campo "Ativo" (atributos, aptidões, classes, raças, gêneros, índoles, presenças, membros) | "Ativo" abre desmarcado ao criar, embora o formulário declare `true`. | `resetForm()` chama `form.reset()` sem valores, apagando os padrões. | `reset({ativo: true, ...})`. | Todas as `modal-novo-*.png`.
- **QA-16 | P1** | todas as modais | Mensagens "Campo obrigatório" saem em branco (rgb 255,255,255), iguais ao texto normal; asterisco também. Em Níveis não aparece mensagem nenhuma, só um toast genérico. | Classe `text-red-400` não existe no CSS da aplicação. | Definir a classe ou usar `p-error`/token. | Cor computada em tela.
- **QA-17 | P2** | todas as modais | Larguras diferentes sem critério (420, 430, 532 e 784px); em Classe e Raça as abas não cabem e ficam cortadas atrás de uma seta; metade das telas tem título com seta de voltar e a outra metade não. | Cada tela define o próprio layout. | Padronizar 2 larguras e cabeçalho único. | Prints `modal-novo-*.png`.
- **QA-18 | P2** | `categorias-vantagem-config` | O seletor de cor mostra vermelho enquanto o campo diz `#6c757d` (cinza). | Picker sem o valor inicial. | Ligar os dois ao mesmo controle. | Print `modal-novo-categorias-vantagem.png`.
- **QA-19 | P2** | `tipos-item-config` | Botão "+ + Novo Tipo". | Rótulo com "+" além do ícone. | Tirar do rótulo. | Print `modal-novo-tipos-item.png`.
- **QA-20 | P2** | `itens-config` | Texto técnico para o usuário: "Durabilidade Padrão (null = indestrutível)". | Texto. | "deixe vazio para indestrutível". | Print `modal-novo-itens.png`.
- **QA-21 | P2** | `base-config-table` | Depois de criar, se o item cair em outra página da tabela ele some da vista: parece que não salvou. | Paginação não vai até o item. | Ir à página do item ou destacá-lo. | Aptidões, item 36.

- **QA-22 | P0** | `categorias-vantagem-config` / service, `POST /api/jogos/{id}/config/categorias-vantagem` | Não dá para criar categoria de vantagem: "Dados inválidos". A ordem de exibição digitada nem é enviada. | Mesma causa do QA-13: falta `jogoId` no corpo (400). | Igual ao QA-13. | Tela + resposta da API.
- **QA-23 | P1** | `vantagens-config` | A modal não marca "Fórmula de Custo" como obrigatória; ao salvar vazia vem só "Dados inválidos", sem dizer qual campo (a API responde `formulaCusto: Fórmula de custo é obrigatória`). | Validador ausente no front e o interceptor ignora `errors`. | Marcar obrigatório e mostrar os erros por campo. | Tela + resposta da API.

## 3. Fórmulas

- **QA-24 | P0** | `vantagens-config` (`openDialog`/`resetForm`), `POST /configuracoes/vantagens` | Não dá para criar vantagem comum: mesmo com tudo certo aparece "Violação de integridade dos dados". | O formulário manda `tipoVantagem: null` (mesma causa do QA-15: `form.reset()` apaga o padrão). | Preservar o padrão `VANTAGEM`. | 3 tentativas com custos diferentes, todas 409.
- **QA-25 | P0** | `vantagens-config` (dica do campo custo) x `VantagemConfiguracaoService:347` | A tela ensina a usar `nivel` ("Ex: nivel * 2"), e a API recusa: "variáveis inválidas: nivel. Permitidas: custo_base, nivel_vantagem". | Nomes de variável diferentes entre front e back. O próprio jogo padrão traz uma vantagem com `nivel * 5`. | Unificar os nomes. | Tela + resposta da API.
- **QA-26 | P0** | `FormulaEvaluatorService` | `min(total / 20, 3)` é recusada ("Unknown function 'min'"), embora a documentação prometa `min`/`max` e o atributo padrão INTU use exatamente essa fórmula. | O exp4j não tem `min`/`max`; faltam registrar como função. `calcularImpeto` engole o erro e grava 0. | Registrar `min` e `max` no builder; o `formula-editor` também precisa aceitar funções. | Tela + código; efeito na ficha verificado na seção 4.
- **QA-27 | P1** | `BonusConfiguracaoService`, `FormulaEvaluatorService.validarFormula` | Bônus aceita `FOR +` (incompleta), `FOR / 0` e `for + 1` (minúscula) com "Bônus criado com sucesso"; atributo aceita ímpeto `total +`. O cálculo falha calado e vira 0 na ficha. | `validate()` do exp4j sem valores não acusa operador sobrando; a checagem de sigla ignora maiúsculas, o cálculo não. | Validar avaliando com valores de teste; normalizar a sigla. | Tela (201) + código.
- **QA-28 | P1** | `atributos-config` | O editor mostra "Erro de sintaxe na fórmula" e mesmo assim o botão salva. | `formulaImpetoValida` não é consultado no `save()`. | Bloquear o envio com fórmula inválida. | `total +` salvo com o aviso na tela.
- **QA-29 | P1** | `bonus-config` | O campo de fórmula do bônus é um texto simples, sem variáveis clicáveis, validação ou prévia, ao contrário do atributo. A dica oferece `nivel`, `total` e `base`, que o cálculo não fornece (`buildVariaveisAtributos` só tem siglas de atributo): a fórmula é aceita e dá 0. | Editor não reutilizado; lista de variáveis divergente. | Usar `app-formula-editor` com as siglas reais; fornecer ou retirar as três variáveis. | Tela + `FichaCalculationService.recalcularBonus`.
- **QA-30 | P1** | `atributos-config` | Aceita valor mínimo 50 com máximo 5. | Sem validação cruzada. | Exigir mínimo menor ou igual ao máximo. | Atributo QAZ criado.
- **QA-31 | P1** | `FichaCalculationService.recalcular` passo 10 | Vida e essência dependem de atributos com siglas fixas `VIG` e `SAB`; renomear ou excluir uma delas zera essa parte sem aviso, num sistema em que tudo é configurável. | Sigla fixa no código. | Decisão pendente: campo de papel no atributo (Q16 já previa) ou aviso na tela. | Código; teste em tela na seção 5.

### Regras dentro de classe, raça e vantagem

- **QA-32 | P0** | `classes-config`, `POST /configuracoes/classes/{id}/bonus` e `/aptidao-bonus` | Adicionar bônus ou aptidão com bônus a uma classe: "Erro interno do servidor" (500). | Os endpoints não existem no controller do back; o DTO existe e não é usado. Além disso o front manda `bonusConfigId`/`aptidaoConfigId` e o DTO espera `bonusId`/`aptidaoId`. | Expor os endpoints de sub-recurso e alinhar os nomes. | Tela; chamada direta com os nomes certos também dá 500, igual a uma rota inventada.
- **QA-33 | P0** | `racas-config`, `POST /configuracoes/racas/{id}/bonus-atributos` | Adicionar bônus de atributo à raça: 500. | Endpoint inexistente; front manda `atributoConfigId` e o DTO espera `atributoId`. | Igual ao QA-32. | Raças > editar > Bônus em Atributos.
- **QA-34 | P0** | `racas-config`, `POST /configuracoes/racas/{id}/classes-permitidas` | Definir classe permitida para a raça: 500. | Endpoint inexistente. | Igual ao QA-32. | Raças > editar > Classes Permitidas. Print `modal-raca-classes.png`.
- **QA-37 | P1** | back, tratamento de exceção | Rota inexistente responde 500 "Erro interno do servidor" em vez de 404, o que esconde este tipo de defeito. | Falta tratar rota não encontrada. | Mapear para 404. | Chamada direta a rota inventada.
- **QA-35 | P0** | `efeito-form.component.ts` (`podeSubmeter`) | "Salvar efeito" continua desabilitado com tudo preenchido (testado em Bônus em Atributo e Fórmula Customizada): não dá para dar efeito a uma vantagem. A prévia por nível também não aparece. | `computed()` lê `this.form`, que é objeto comum e não signal: não recalcula quando os campos mudam. | Transformar o estado do formulário em signal. | Prints `modal-efeito.png`, `modal-efeito-formula.png`.
- **QA-36 | P2** | aba Pontos por Nível: classe x raça | Mesmo recurso com dois formulários diferentes: na classe os campos já estão na aba; na raça é preciso clicar "Adicionar" para abri-los. | Implementações separadas. | Componente único. | Tela.

## 4. NPC e ficha com as regras novas

- **QA-38 | P0** | `npcs.component.ts` (`salvar`) | O Mestre digita os atributos do NPC, recebe "criado com sucesso" e a ficha nasce com todos os atributos em 0. | O DTO enviado não inclui os atributos nem a dificuldade; o formulário só os exibe. | Enviar os atributos junto ou gravar em seguida com `PUT /fichas/{id}/atributos`. | Goblin QA: 20 em todos os 11 atributos, API devolveu `base: 0` em todos.
- **QA-39 | P0** | `npcs.component.ts` + ausência de tela de configuração | "Nível de Dificuldade" vem sempre vazio e não há tela onde cadastrar: a API `/configuracoes/npc-dificuldades` existe, o menu não tem entrada. O jogo padrão também não traz nenhuma. | Tela não construída. | Criar a tela de configuração (ou esconder o campo enquanto não houver item). | Print `npc-modal.png`.
- **QA-40 | P1** | `NpcController`/mapper | Resposta da criação do NPC diz `isNpc: false` e `status: RASCUNHO`; não há na tela como concluir o NPC. | A apurar. | Devolver `isNpc: true`; decidir o status inicial de NPC. | Resposta da API.
- **QA-41 | P1** | `npcs.component.ts` | Modal longa (1082px em 739px visíveis), uma coluna só, botões fora da vista; atributos aparecem só como sigla, sem mínimo e máximo do atributo. | Layout. | Duas colunas, rodapé fixo, limites da configuração. | Print `npc-modal.png`.
- **QA-42 | P1** | todos os `p-select` | Lista vazia mostra "No results found", em inglês, sem dizer o que cadastrar. | Tradução do PrimeNG não configurada. | Configurar `translation` e `emptyMessage` com o caminho. | Print `npc-modal.png`.
- **QA-43 | P1** | `efeito-form`, `FichaCalculationService` | Efeito do tipo "Fórmula Customizada" é oferecido, aceita até fórmula inválida (`ZZZ +` deu 201) e não muda nada na ficha. | Tipo não implementado no cálculo (PA-004) e sem validação. | Implementar ou retirar da lista. | Vantagem com `QAX * 2 + nivel` sobre "QA Soma": total ficou 3, só a fórmula base.
- Funcionou: raça, classe, gênero, índole e presença novas aparecem e são gravadas; vantagens pré-definidas entram sozinhas no nível 1; efeito "Bônus em Atributo" soma certo (2 + 3 x 1 = 5); bônus `(QAX + FOR) / 2` calcula certo (3); pontos de classe e raça entram no saldo.

- **QA-44 | P0** | `app.config.ts` + pipe `number` com locale `pt-BR` em `ficha-resumo-tab` | Resumo da ficha quebra no meio: "XP Total" fica vazio, a barra de XP some e o console mostra NG0701. | `registerLocaleData(ptBr)` nunca é chamado. | Registrar o locale na inicialização. | Console + print `npc-ficha.png`.
- **QA-45 | P1** | `ficha-resumo-tab`, `ficha-header` | "Nenhum atributo distribuido ainda" com atributo em 5; etiquetas de nível e status esticadas; Vida e Essência coladas ao número e sem barra; sem botão de voltar; nada indica que é NPC. | Layout com classes sem efeito. | Refazer o cabeçalho da ficha. | Print `npc-ficha.png`.
- **QA-46 | P2** | ficha inteira | Textos sem acento: Essencia, Ameaca, Aptidoes, Anotacoes, Sessao, BONUS, ESTATISTICAS, distribuido. | Texto. | Corrigir. | Print `npc-ficha.png`.

### Criação de personagem (wizard)

- **QA-47 | P0** | `ficha-wizard.component.ts` (fim do wizard) | Mestre termina a ficha do NPC, clica "Criar Personagem" e cai na página 404, sem toast. A ficha foi concluída, mas parece que deu errado. | `ficha-wizard.component.ts:638` navega para `/fichas/:id`, rota que não existe. | Ir para `/mestre/fichas/:id` (NPC) ou `/jogador/fichas/:id`, com toast. | `PUT /fichas/1/completar` 200 e URL `/404`.
- **QA-48 | P0, redesenho pedido pelo dono em 24/12 ("tá HORRÍVEL")** | `ficha-form/ficha-wizard.component.ts` e `steps/*` | A tela de criação de personagem precisa ser refeita, não só corrigida. Problemas vistos: (a) título "Criar Personagem" mesmo editando um NPC; (b) passos não clicáveis nem marcados como feitos, em azul quase invisível; (c) atributos e aptidões em linhas de tela cheia com contorno branco duro: o nome fica na ponta esquerda e o + na direita, 25 aptidões viram uma página enorme; (d) passo de vantagens com 4552px de altura e lista sem separar o que dá para comprar; (e) saldo de pontos no topo, some ao rolar; botões Voltar/Próximo só no fim da página; (f) não mostra o efeito das escolhas (vida, essência, bônus) enquanto distribui; (g) valor só por clique em +, um a um; (h) textos sem acento (Identificacao, Descricao, Proximo). | - | Layout em 2 ou 3 colunas compactas, barra fixa com saldo e navegação, passos clicáveis, resumo lateral ao vivo, entrada numérica direta. | Prints `npc-wizard-1.png` a `npc-wizard-4.png`.
- **QA-49 | P1** | `step-revisao` | A revisão afirma "13 ponto(s) de atributo nao distribuidos" e "3 ponto(s) de aptidao nao distribuidos" depois de tudo distribuído. | Usa o saldo carregado no início. | Recalcular com o que foi gasto. | Print `npc-wizard-4.png`; API: saldo 0 e 0.
- **QA-50 | P1** | `step-vantagens` | O preço aparece como fórmula crua: "Custo: nivel_vantagem * 2 pt", "Custo: 2 + pt". | Mostra o texto da configuração. | Mostrar o custo calculado do próximo nível. | Print `npc-wizard-3.png`.
- **QA-51 | P1** | `FichaVantagemService` | Vantagem com custo `custo_base * nivel_vantagem` sai de graça: saldo 11 antes e depois. | Não existe campo de custo base na configuração; a variável vale 0. | Retirar a variável ou criar o campo (decisão). | Compra de "QA Custo Base".
- **QA-52 | P0** | `FichaVantagemService` (compra) | Comprar vantagem no wizard não muda a ficha: "Treinamento em Combate Evasivo" promete +2 Reflexo e o Reflexo segue 0. | Compra não dispara recálculo (coincide com BE-31). | Recalcular após comprar, subir ou remover. | API `/resumo` após concluir a ficha.
- **QA-53 | P1** | `FichaCalculationService.calcularVidaTotal`/`calcularEssenciaTotal` | Ficha nova nasce ferida: vida 11/16 e essência 1/3. | O valor atual é fixado no primeiro cálculo, antes de distribuir pontos. | Igualar atual ao total ao concluir a ficha. | API `/resumo`.
- **QA-54 | P1** | `step-atributos` | "Bonus de raca: +5" num bônus que veio de vantagem; a raça não tem bônus. | Rótulo fixo para o campo `outros`. | "Outros bônus" ou separar as origens. | Atributo QA Teste.
- **QA-55 | P1** | erro de compra | Fórmula de custo quebrada gera dois toasts seguidos, com texto técnico em inglês ("Invalid number of operands"). | Interceptor e componente mostram o mesmo erro. | Um toast só, em linguagem do usuário. | Compra de "QA Custo Quebrado".
- **QA-26 confirmado na ficha:** INTU com total 4 deveria ter ímpeto 0,2 e fica 0.
- **Decisão pendente:** custo por nível. Com `nivel_vantagem * 2`, chegar ao nível 3 custa 6 no total (o custo do nível atual substitui o anterior), não 2+4+6. Confirmar a regra com o dono.

## 5. Causa única das telas "espremidas" e ações da ficha

- **QA-56 | P0 (vale por dezenas de telas)** | classes CSS em muitos componentes | Modais e telas com os campos lado a lado, espremidos: "Nova Anotação" (título com 20px de largura, texto cortado), "Adicionar Item" (busca vira uma faixa vertical, botão + cortado), cabeçalho da ficha. | O código usa classes do Tailwind (`flex-col`, `items-center`, `justify-between`, `grid-cols-N`, `space-y-N`), mas o projeto só carrega PrimeFlex, onde os nomes são `flex-column`, `align-items-center`, `justify-content-between`. Medido em tela: `flex-col` deixa `flex-direction: row`. `text-red-400` também não existe (QA-16). | Trocar as classes nos arquivos. Lista: anotacao-card ficha-anotacoes-tab ficha-aptidoes-tab ficha-atributos-tab ficha-detail ficha-equipamentos-tab ficha-galeria-tab ficha-header ficha-item-adicionar-dialog ficha-item-card ficha-item-detalhe-drawer ficha-resumo-tab ficha-sessao-tab ficha-vantagens-tab jogos-disponiveis level-up-atributos-step npc-visibilidade  | Prints `npc-add-item2.png`, `npc-anotacao.png`, `npc-ficha.png`.
- **QA-57 | P0** | `PUT /fichas/{id}/xp` | Conceder XP não funciona: "Dados inválidos" e em seguida outro toast "Erro ao conceder XP". Sem isso não há como subir de nível. | Front manda `{quantidade}`; a API exige `{xp}`. | Alinhar o nome e definir se é soma ou total. | Tela + resposta da API.
- **QA-58 | P0** | `FichaResumoService` | Ao subir para o nível 2 (XP dado pela API) a ficha não ganha nenhum ponto: continua 0 de atributo, 0 de aptidão, e o botão de distribuir não aparece. O nível 2 dá 3 e 3. | Saldo não acumula entre níveis (BE-33). | Somar os níveis de 1 ao atual. | API `/resumo` antes e depois.
- **QA-59 | P1** | aba Prospecção | Conceder um dado mostra sucesso, mas a aba segue "Nenhum uso registrado" e não diz quais dados a ficha tem, nem depois de reabrir. | A tela só lista usos, não saldo. | Mostrar os dados disponíveis e a quantidade. | Print `npc-prospeccao.png`.
- **QA-52, complemento:** o +2 de Reflexo só apareceu depois que o XP mudou e forçou o recálculo.

- **QA-60 | P0, redesenho pedido pelo dono em 24/12 ("ridícula de ruim")** | `ficha-anotacoes-tab.component.ts` | Modal "Nova Anotação": rótulos, campos e editor numa linha só; título com cerca de 20px, onde não se lê o que digita; barra do editor quebrada em 7 linhas; opção "Compartilhar com todos os participantes" cortada na borda; textos sem acento. | QA-56 (`flex-col` sem efeito) mais layout. | Além de trocar as classes: título em largura total, editor largo com barra em uma linha, tipo e compartilhamento numa linha abaixo, rodapé fixo. | Print `npc-anotacao.png`. Salvar funciona (201).

- **QA-61 | P0** | `ficha-item-adicionar-dialog.component.ts` | Não dá para adicionar item com o mouse: ao escolher um item, o painel com quantidade e "Confirmar Adicao" abre fora da borda da modal, inalcançável. | QA-56. | Trocar as classes; painel abaixo da lista. | Print `npc-item-adicionado.png`.

- **QA-62 | P1** | aba Sessão x `ficha-header` | Depois de "Resetar", a aba mostra vida 17/17 e o topo da mesma tela segue 11/17 (essência 4 x 1). | Cabeçalho não recarrega o resumo. | Atualizar o resumo após mudar o estado. | Print `npc-sessao.png`.
- **QA-63 | P1** | aba Sessão e botão "Resetar Estado" | "Resetar (Mestre)" apaga o estado de combate sem pedir confirmação. | Sem confirmação. | Confirmar antes. | Tela.
- **QA-64 | P2** | `ficha-equipamentos-tab`, `ficha-item-card` | Capacidade "0.0 / 0 kg" mesmo com item de 0,45 kg; o mesmo item recebe as etiquetas "Do catalogo" e "Customizado"; mostra o e-mail de quem adicionou; não oferece quantidade. | A apurar. | Corrigir cálculo e etiquetas; mostrar o nome. | Print `npc-equipamentos.png`.

- **QA-65 | P1** | `ficha-sessao-tab` | A vida por membro do corpo (Cabeça, Tronco...), que a API entrega em `/estado-combate`, não aparece em lugar nenhum: não há como registrar dano por membro. T-03 não pode ser testado por isso. | Tela não mostra `membros`. | Listar membros com dano. | API devolve 7 membros ou mais; nenhum na tela.
- **QA-66 | P2** | `duplicar` | A cópia de uma ficha ativa nasce como Rascunho, sem aviso. | A apurar. | Avisar ou manter o status. | Goblin Copia.
- Funcionou: salvar vida e essência, resetar, duplicar, equipar, conceder dado.

## 6. Edição, busca, reordenação e exclusão

- **QA-67 | P1** | `aptidoes-config` | A sigla digitada na aptidão é aceita e some: ao reabrir para editar o campo está vazio. | A API não tem o campo. | Retirar o campo ou gravar. | Aptidão "QA Teste" criada com sigla QAX.
- **QA-68 | P1** | modais com "Ativo" | A caixa "Ativo" não faz nada: a API não devolve nem guarda esse valor em classe (`GET /classes/25` sem `ativo`), e ao editar a caixa volta desmarcada. | Campo sem correspondente no back. | Retirar o campo. | Resposta da API; demais entidades a conferir no CONTRATO.md.
- Editar e buscar funcionam em: atributos, aptidões, tipos de aptidão, classes, raças, prospecção, presenças, gêneros, índoles, membros, tipos de item, habilidades, bônus e vantagens. Raridades edita, mas não tem busca.

- **QA-69 | P0** | `base-config-table.component.ts` (`handleRowReorder`) | Arrastar para reordenar mostra "Ordem salva com sucesso", mas ao reabrir a tela volta tudo como era. Vale para todas as telas com alça. | O PrimeNG já reordena o array recebido (`reorderArray(this.value, ...)` em `onRowDrop`) e o componente move de novo sobre a lista já movida: o envio sai na ordem original. Além disso a coluna "Ordem" não se atualiza, e com busca ativa ou outra página só parte da lista é enviada. | Usar a lista já movida pelo PrimeNG, sem segundo `splice`; recarregar após salvar; desligar a alça com busca ativa. | Tela (atributos, bônus, gêneros recarregados) + fonte do PrimeNG 21.1.1.
- **QA-70 | P0** | `classes-config`, `racas-config` | Reordenar classes ou raças dá "Erro interno do servidor". | `ClasseController` e `RacaController` não têm `/reordenar`. | Criar os endpoints. | 500 nas duas telas.
- **QA-71 | P2** | habilidades, categorias de vantagem, tipos de item, raridades, itens | Sem alça de arrastar, embora tenham "Ordem de Exibição". | Não habilitado. | Padronizar. | Tela.

## 7. Configuração excluída com fichas em uso (T-01)

- **QA-72 | P0** | todas as exclusões de configuração; `classes-config`, `racas-config`, `atributos-config` | Excluir classe, raça ou atributo usado por ficha ativa passa direto: a confirmação não diz que há fichas usando nem quantas. Na ficha, raça e classe somem e o atributo desaparece com os pontos gastos nele. A regra do projeto diz que classe usada em ficha ativa deveria dar 409. | Sem verificação de uso. | 409 com quantidade e nomes das fichas (BE-10); mostrar na confirmação. | Goblin QA usava classe 25, raça 13 e atributo QAX; três exclusões 204. Print `ficha-config-excluida.png`.
- **QA-73 | P2** | `BaseConfigComponent.delete` | "Classe excluído com sucesso", "Raça excluído com sucesso". | Concordância fixa no masculino. | Tratar gênero. | Tela.
- **QA-74 | P0, o mais grave da área de configuração** | listagens de configuração no back (relações com `@SQLRestriction`) | **Excluir um único item da configuração padrão derruba outras telas do jogo com erro 500, sem volta pela interface.** Medido em jogos novos: excluir o atributo VIG derruba Raças; excluir o bônus B.B.A derruba Classes e Vantagens; excluir o tipo de aptidão FISICA derruba Aptidões, Classes e Vantagens. A tela mostra "Nenhuma aptidão cadastrada", como se tudo tivesse sido apagado, e sem a lista de classes ninguém cria ficha. A confirmação ainda promete "As aptidões vinculadas ficarão sem tipo". | O item excluído (soft delete) fica referenciado por outros registros; ao listar, o Hibernate não o encontra. Exceção exata a confirmar no log. | Impedir a exclusão em uso (409 com a lista) ou desligar as referências junto; e as listagens devem tolerar referência excluída. | `saude` de 20 endpoints antes e depois de cada exclusão; prints `config-aptidoes-sem-tipo.png`, `wizard-apos-exclusao.png`.
- **QA-75 | P0** | ficha com raça/classe/gênero excluídos | Editar a ficha volta ao passo 1 e o "Próximo" fica travado, sem dizer o motivo; com o QA-74 a lista de classes nem carrega e a ficha não pode mais ser editada. | Campos obrigatórios nulos após a exclusão. | Avisar o que foi excluído e permitir escolher outro. | Goblin QA; print `wizard-apos-exclusao.png`.
- **QA-76 | P1** | `FichaCalculationService` | Excluir o atributo QAX, usado na fórmula de "QA Soma", passa sem aviso: o bônus continua +5 até o próximo recálculo e então vira 0. | Fórmulas não são conferidas ao excluir a sigla. | Avisar quais fórmulas usam a sigla. | API antes e depois de mudar o XP.
- **QA-31 confirmado:** jogo sem o atributo VIG cria NPC com vida total 1, sem aviso.
- Raridades e tipos de item em uso são recusados com 409: comportamento correto, a copiar para as demais.

## 8. Jogo sem nenhuma configuração (jogo 5, esvaziado)

- **QA-77 | P0** | `step-identificacao` + modal de NPC | A modal do NPC diz que raça, classe, gênero, índole e presença são opcionais e cria só com o nome; ao editar esse NPC, o wizard exige os cinco e o "Próximo" fica apagado. Em jogo sem essas configurações é impossível sair do passo 1, e a tela não diz por quê. | Regras diferentes entre a modal e o wizard; sem tratamento de lista vazia. | Mesmo critério nas duas; aviso "Este jogo não tem raças cadastradas" com link. | NPC Vazio; print `vazio-wizard.png`.
- **QA-78 | P1** | modais de aptidão, vantagem e item em jogo vazio | O campo obrigatório (tipo, categoria, raridade) abre "No results found" e nada explica que é preciso cadastrar outra configuração antes. | Sem estado vazio. | Texto e link para a tela que falta. | Tela.
- Nenhuma tela quebra com jogo vazio: listas dão 200 e mostram o estado vazio com botão de criar.

## 9. Jogador

- **QA-79 | P0** | `role.guard.ts` + `context.service.ts` | Jogador novo não consegue entrar em jogo nenhum: o único botão da home, "Buscar Jogos", leva a "403 Acesso Negado: área restrita a mestres". Todas as rotas `/jogador/*` ficam fechadas. | O papel ativo vem dos jogos da pessoa; sem jogo, `activeRole()` é nulo e o guard nega. | Sem contexto, cair no papel do usuário (`user.role`); mensagem do 403 sem citar mestres. | Conta "Jogador QA" recém-criada; print `jogador-jogos.png`.
- **QA-80 | P0** | `GET /api/v1/jogos` e `/jogos/meus` | Mesmo com a tela aberta não haveria o que pedir: a API só devolve jogos de que a pessoa já participa. Não existe lista de jogos abertos, código ou convite. | Falta listagem de jogos ativos para quem não participa. | Endpoint de jogos abertos ou convite por link (decisão). | API devolveu `[]` com 5 jogos ativos. O pedido abaixo foi feito por chamada direta para seguir o teste.
- **QA-81 | P1** | `jogador-dashboard` | "Bem-vindo, !" sem nome; manda "selecionar um jogo no topo", mas o jogador não tem seletor no topo. | QA-04; texto. | Corrigir. | Home do jogador.

- **QA-82 | P0** | `shared/layout/header.component.ts:221` + `current-game.service.ts` | Jogador já aprovado não consegue ver nem criar ficha: "Nenhum jogo selecionado. Selecione um jogo no menu superior", com o topo mostrando "Klayrah QA / Jogador" e sem seletor para clicar. "Nova Ficha" fica apagado. F5, home e lista de jogos não resolvem. | A lista de jogos que alimenta o "jogo atual" só é carregada se `isMestre()`; para jogador fica vazia e nenhum jogo é escolhido. | Carregar para qualquer usuário autenticado e alinhar com o contexto do topo (ver QA-02). | Repetido com armazenamento limpo e com `currentGameId=1`; print `jogador-fichas.png`; código.
- **QA-83 | P0** | `GET /api/v1/jogos` (campo `meuRole`) + `jogos-disponiveis.component.ts` | Em "Jogos Disponíveis" o jogador aparece com a etiqueta "Mestre" e sem os botões "Entrar", "Solicitar Entrada" ou "Cancelar": a tela não faz nada. | A API devolve `meuRole: null` para o jogador (`JogoMapper.java:38 e 49` ignoram o campo; `/usuarios/me` devolve JOGADOR certo) e a tela trata tudo que não é JOGADOR como mestre. | Preencher `meuRole`; não supor mestre no `@else`. | Resposta da API, com pedido pendente e aprovado; print `jogador-jogos-aprovado.png`.

- **QA-47 ampliado:** o jogador também cai em 404 ao clicar "Criar Personagem". A ficha 6 "Aria QA" foi criada (200 em `/completar`), mas a pessoa vê "Página não encontrada". **QA-49 ampliado:** com os 4 pontos de atributo e 3 de aptidão gastos, a revisão diz "4 ponto(s) de atributo nao distribuidos" e "3 ponto(s) de aptidao nao distribuidos".
- Wizard do jogador (jogo com configuração padrão): os seis passos salvam sozinhos e avançam. Só foi alcançado passando antes por `/jogador/habilidades`, que é a única rota de jogador que carrega o jogo (contorno do QA-82).

- **QA-84 | P1** | `ficha-detail.component.ts:681-714` + `ficha-resumo-tab` | A ficha abre no Resumo dizendo "Nenhum atributo distribuido ainda", mesmo com os pontos gastos. Só depois de abrir a aba Atributos e voltar os valores aparecem. | Os atributos só são carregados ao abrir a outra aba. | Carregar junto com a ficha. | Aria QA: antes e depois de abrir Atributos.
- Jogador, funcionou: salvar vida, abrir catálogo de itens, criar habilidade. Permissões corretas (403) para mudar XP, apagar ficha, ver NPC e criar configuração.
- **Decisão do dono:** jogador pode criar, editar e excluir as habilidades do jogo inteiro (a API libera de propósito). Confirmar se é o desejado.

- **QA-85 | P0** | `ficha-detail.component.ts:390` | O botão laranja "1 atrib. para distribuir" não faz nada ao abrir a ficha. Só funciona depois de a pessoa visitar a aba Atributos, e aí a modal salta sozinha. | A modal exige `atributos().length > 0`, e os atributos só carregam nessa aba (mesma causa do QA-84). | Carregar os atributos com a ficha. | Clique real e repetido; Aria QA nível 2.
- **QA-86 | P0** | `level-up-dialog.component.ts` | Modal de subir de nível: atributos lado a lado numa fila cortada (só dá para ver 2 dos 7), "Cancelar" e "Próximo" fora da área visível, o número de pontos disponíveis não aparece, passos numerados 0, 1, 2 e limite "1/999" em vez de 10. | QA-56 (classes Tailwind) e limite não vindo do nível. | Lista vertical, rodapé fixo, passos 1 a 3, `limitadorAtributo` do nível. | Print `jogador-levelup-dialogo.png`. **Entra na lista de redesenho de telas.**
- **QA-58 confirmado também para jogador:** nível 2 deu só 1 ponto, que veio da classe; os 3 do nível não acumulam com os do nível 1.

- Funcionou: subir de nível grava o ponto (coluna Nível); prospecção completa: Mestre concede, jogador usa, Mestre confirma em Prospecção Pendentes.

## 10. Itens T e telas restantes do Mestre

- **QA-87 | P0** | `ficha-detail.component.ts:882` | Depois de excluir um NPC (ou qualquer ficha como Mestre), a pessoa cai em "404 Página não encontrada". | Navega para `/mestre/fichas`, rota que não existe. | Ir para `/mestre/npcs` ou para o jogo. | Goblin Copia: 204 e `/404`.
- **T-01:** QA-72 a QA-75. **T-02:** raça sem classe permitida mostra todas as classes (12 de 12), coerente com "Sem restrições" da lista. **T-03:** não testável, membros não aparecem na ficha (QA-65).
- **QA-88 | P1** | `itens-config` | Criar item sem "Ordem de Exibição" dá 400 "Dados inválidos". O campo não tem asterisco nem vem preenchido, e a modal não diz qual campo falta. | A API exige `ordemExibicao`, o formulário não. | Preencher sozinho com a próxima ordem ou tornar opcional no back. | 400 sem a ordem; 201 com 90.
- **T-04:** com a modal aberta, a máscara cobre o seletor de jogo; a troca não é possível pelo mouse. Sem defeito. **T-05:** não há níveis de dificuldade (QA-39). Se os valores fossem enviados, seriam recusados: 80 em NPC de nível 1 dá 400 "excede o limitador do nível 1 (10)".
- Excluir jogo: funciona, com confirmação. Editar jogo: a tela abre preenchida; o salvamento não foi testado.

## 11. Admin

- **QA-89 | P0** | `filter/RefreshAuthoritiesFilter.java:51-63` | O Administrador não consegue usar "Painel Admin": o menu existe, mas leva a "403 Acesso Negado: área restrita a mestres". Gestão de usuários inteira inacessível. | A cada requisição o filtro compara e troca a permissão pelo campo legado `role` (JOGADOR ou MESTRE), apagando o `ROLE_ADMIN` dado no login. Vale também para admin promovido pelo sistema, que recebe `role = MESTRE`. | Usar no filtro a mesma regra do login (`resolveRoleGlobal`). | `GET /api/v1/admin/usuarios` 403 com `/usuarios/me` dizendo ADMIN; repetido com armazenamento limpo; código.
- **QA-90 | P1** | `mestre-dashboard`, header | O Admin sem jogo vê a home do Mestre ("Bem-vindo, Mestre !", "Criar Novo Jogo"), sem nenhum caminho para a administração além do menu do avatar. | Home sem variação para admin. | Levar o admin ao painel ou pôr um atalho. | Print `admin-dashboard.png`.
- **Não testado por causa do QA-89:** lista, busca, troca de tipo, banir e reativar usuários.

## 12. Excluir jogo tranca o Mestre fora do sistema

- **QA-91 | P0, o mais grave de todos** | exclusão de jogo + `UsuarioService.java:50-68` | **O Mestre que exclui um jogo não consegue mais entrar.** Na próxima vez que carregar o sistema ou fizer login, volta sempre para a tela de login, sem mensagem. Não há como resolver pela interface. | Excluir o jogo não encerra as participações. `/usuarios/me` percorre as participações e lê o nome do jogo excluído (`primeiro.getJogo().getNome()`), que o soft delete esconde: 500. O `authGuard` trata qualquer erro como "não logado". | Encerrar as participações junto com o jogo; ignorar participação de jogo excluído em `/usuarios/me`; no guard, só mandar ao login em 401. | Mestre QA travado após excluir o jogo 3. No banco, jogo 3 excluído e participação ativa; ao encerrar só essa participação, `/usuarios/me` voltou de 500 para 200. Pela mesma leitura, **os jogadores aprovados no jogo excluído também ficariam trancados** (não testado).

## 13. Celular, 390x844 (T-06)

- **MOBILE · QA-92 | P1** | `ficha-resumo-tab` | Resumo da ficha em três colunas espremidas: a coluna de XP e estatísticas sai da tela e a página ganha rolagem lateral (529px em 390). | QA-56. | Uma coluna no celular. | Print `mobile-ficha.png`.
- **MOBILE · QA-93 | P1** | `ficha-wizard` (`p-steps`) | Passos do wizard: nomes grudados ("IdentificacaoDescricaoAtributos") e o passo 6 cortado; a página rola para o lado. | Os 6 nomes não cabem. | No celular, "Passo 3 de 6: Atributos". | Print `mobile-wizard.png`.
- **MOBILE · QA-94 | P2** | telas de configuração, jogos, NPCs | A tabela passa da largura (543px): as ações só aparecem rolando para o lado, sem indicação. O topo não mostra o jogo atual. | Tabela sem versão estreita. | Cartões no celular; mostrar o jogo. | Print `mobile-config-atributos.png`.
- Funciona no celular: abas da ficha rolam com seta; modal de Classe cabe (370px), com abas roláveis e botões visíveis. A distribuição de atributos é legível.

## 14. Modo claro

- **QA-95 | P1** | `theme/custom-preset.ts`, cores fixas dos componentes | No modo claro os textos e botões azuis têm contraste baixo (2,5 a 2,8 para 1; o mínimo é 4,5 em texto comum e 3 em texto grande): "Novo NPC", "Nova Vantagem", "Editar", "Proximo", títulos dos atalhos da home. As siglas amarelas das tabelas de configuração quase somem (1,5 para 1). | Azul claro demais como cor primária; amarelo do tema escuro mantido no claro. | Azul mais escuro no claro; etiqueta de sigla com cor própria do tema. | Medição por script em 7 telas (textos sobre gradiente ficaram fora); prints `claro-*.png`.
- **QA-96 | P1** | `mestre-dashboard` | Na home em modo claro os cartões "Jogadores Ativos" e "Fichas Criadas" mostram um vazio no lugar do ícone. "Fichas Criadas" diz 0 com fichas existentes. | A apurar. | Corrigir a cor do ícone e a contagem. | Print `claro-dashboard.png`.
- **QA-97 | P2** | `ficha-wizard` passo de atributos | Cartões com borda preta forte no claro (branca no escuro), destoando do resto. | Classe `border` sem cor do tema. | Usar a cor de borda do tema. | Prints `claro-wizard.png`, `mobile-wizard.png`.
- **QA-49 ampliado:** ao editar ficha já distribuída, o passo de atributos mostra "Pontos utilizados: 4 / 0".
- O tema escolhido continua após F5. As modais quebradas (anotação, level up) quebram igual nos dois temas: print `claro-anotacao.png`.

## 15. MOBILE: telas do jogador em 390x844 (repetidas em 360x800)

Critério: seção "Celular primeiro" da FICHA. **Resultado: a ficha e o wizard do jogador estão reprovados no celular.**

| Tela | Largura da página em 390 | Alvos menores que 44px |
| --- | --- | --- |
| Home, Jogos, Perfil, Habilidades, Minhas Fichas | cabe | 4/4, 3/3, 5/5, 10/11, 5/5 |
| Ficha: Resumo | 465 | 5/14 |
| Ficha: Atributos | 544 | 5/14 |
| Ficha: Aptidões | 391 | 6/15 |
| Ficha: Vantagens | 497 | 8/17 |
| Ficha: Anotações | cabe | 6/16 |
| Ficha: Equipamentos | 678 | 6/17 |
| Ficha: Prospecção | 686 | 6/16 |
| Ficha: Galeria | 460 | 6/16 |
| Ficha: Sessão | 653 | 10/19 |
| Wizard, passos 1 a 6 | 413 | 9/9, 5/5, 19/19, 55/55, 71/71, 9/9 |

Em 360x800 o conteúdo não encolhe: as páginas largas ficam com os mesmos valores.

- **MOBILE · QA-98 | P0** | `ficha-sessao-tab` | Na aba mais usada em jogo, os cartões de vida e essência passam da borda e "Salvar estado" fica fora da tela: só aparece arrastando a página para o lado. | QA-56. | Uma coluna; botão fixo embaixo ou salvar sozinho. | Print `mobile-jogador-sessao.png`; página com 653px.
- **MOBILE · QA-99 | P0** | `ficha-item-adicionar-dialog` | Adicionar item: a busca vira uma faixa vertical de 20px, a lista mostra só o começo dos nomes e o "+" fica em x=655, fora da tela de 390. | QA-56. | Tela cheia, busca no topo, lista em cartões. | Print `mobile-jogador-item.png`.
- **MOBILE · QA-100 | P0** | modal Nova Anotação | Título é uma faixa vertical de 20px, impossível de ler o que se digita; compartilhar sai cortado. | QA-56, junto do QA-60. | Tela cheia, campos empilhados. | Print `mobile-jogador-anotacao.png`.
- **MOBILE · QA-101 | P1** | abas Resumo, Atributos, Vantagens, Equipamentos, Prospecção e Galeria | A página inteira rola para o lado; vantagens em colunas estreitas, com as raciais cortadas. | QA-56 e tabelas largas. | Lista ou cartões em uma coluna. | Prints `mobile-jogador-vantagens.png`, `mobile-jogador-atributos.png`.
- **MOBILE · QA-102 | P1** | `ficha-detail` | Sessão é a nona aba: no celular é preciso rolar a barra de abas até o fim para mexer na vida. A regra pede no máximo um toque. | Ordem das abas. | Vida e essência editáveis no topo da ficha. | Tela.
- **MOBILE · QA-103 | P1** | geral | Quase todos os botões têm menos de 44px (no wizard, todos), e busca e nome têm letra menor que 16px, o que provoca zoom no iPhone. | Tamanhos padrão do tema. | Ajustar no tema, não tela a tela. | Medição na tabela acima.
- Passos 1 a 6 do wizard avançam no celular. Não repetido em 390: modal de subir de nível (QA-86, já quebrada em 1440).

## 16. Últimas verificações e fechamento

- **QA-104 | P0** | `vantagens-config`, aba Pré-requisitos | Adicionar pré-requisito do tipo Vantagem sempre dá erro 400. | O front envia `preRequisitoId`; a API exige `requisitoId`. | Alinhar o nome do campo. | Vantagem 1: 400 "requisitoId é obrigatório". Os outros 5 tipos não foram testados.
- **QA-105 | P1** | `ficha-anotacoes-tab` | A lixeira apaga a anotação na hora, sem pedir confirmação. | Sem confirmação. | Confirmar ou permitir desfazer. | Aria QA, 204 direto.
- Funcionou: salvar edição de jogo (com aviso de sucesso duplicado, como no QA-55), aprovar e banir participante, conceder Insólitus, excluir anotação.

**Não testado:** painel do Admin (bloqueado pelo QA-89); editar anotação; envio de imagem na galeria; salvar equipamentos iniciais de classe; efeitos e requisitos de item; rejeitar e desbanir participante; configuração parcial além das exclusões da seção 7; T-03 (QA-65); subir de nível em 390px; telas do Mestre no modo claro além das 7 medidas; modo claro no celular.

**Total: 105 achados. P0: 43. P1: 44. P2: 18.**

**Dados alterados no banco de QA:** além do que criei pelas telas, encerrei por SQL a participação do Mestre QA no jogo 3, para sair do bloqueio do QA-91.
