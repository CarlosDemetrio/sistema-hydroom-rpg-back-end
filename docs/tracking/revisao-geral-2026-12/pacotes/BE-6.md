# PACOTE BE-6 · Regras do jogo configuráveis e avisos
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md inteira (a seção Testes vale sobre tudo). Worktree: a criar pelo Orquestrador. Depende de: BE-2 e BE-3 (mesmos arquivos de cálculo), BE-1 e BE-5 (mesmos arquivos de cópia). Depois vem o BE-8.
Decisão do dono (24/12): "pode aplicar as regras que achar que fazem sentido, como tudo é configurável essas coisas devem ser avisadas e bom, configuráveis né..."
Um commit por item, teste primeiro, português, semântico, git add por caminho, sem Co-Authored-By, sem push. Uma classe ou um spec por comando, pela fila, só do que tocou. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos testes, veredito do jev-decide gate, exemplos de JSON.

Objetivo: o que hoje é fixo no código vira configuração do Mestre, e configuração incompleta é avisada em vez de virar 0 em silêncio.
Não mudar: resultado das fichas e jogos que já existem. Sem registro novo, tudo calcula como hoje.
Schema por ddl-auto=update em banco já existente: prefira tabela nova; coluna nova em tabela existente é nullable ou tem DEFAULT na columnDefinition. Conferir também em PostgreSQL (rpg-qa-postgres, em um database próprio).

1. RegrasJogo (tabela nova, 1 por jogo): atributoVida, atributoEssencia, atributoCarga (FK opcionais para AtributoConfig), multiplicadorCarga (padrão 3), modoCustoVantagem. GET e PUT /api/v1/jogos/{id}/regras (leitura participante, escrita MESTRE). FichaCalculationService e FichaItemService usam as regras; papel não definido cai na sigla VIG, SAB ou FOR, como hoje. Jogo novo já nasce com os três papéis preenchidos. Atributo com papel não pode ser excluído (409). O GET devolve sempre os valores efetivos, mesmo sem registro (atributo pela sigla, 3, TOTAL), para a tela nunca abrir vazia. custoBase das vantagens padrão fica vazio: nenhuma fórmula padrão o usa.
2. custoBase em VantagemConfig (nullable, glossário 02 linha 184), usado na variável custo_base. Fórmula que usa custo_base sem o valor preenchido: 422 ao salvar, com mensagem clara. As vantagens existentes não mudam.
3. modoCustoVantagem: TOTAL (padrão, é o de hoje: a fórmula dá o custo total no nível atingido) ou POR_NIVEL (a fórmula dá o custo daquele nível e os anteriores somam). custoPago, saldo e custoProximoNivel respeitam o modo.
4. FORMULA_CUSTOMIZADA (specs/007, plan 2.8 e spec 3.8): com fórmula e alvo, avaliar com nivel_vantagem, nivel (personagem) e siglas dos atributos, e somar no alvo. Sem fórmula ou sem alvo é NARRATIVO: não calcula, e a resposta do efeito traz narrativo=true. Nas fórmulas padrão, "nivel" significa o nível da vantagem (ex.: "nivel * 2", +2 por nível): documente e trate essa ambiguidade sem mudar a configuração padrão. Fórmula inválida: 422 ao salvar.
   Atributo alvo de fórmula que usa atributo: usar o valor antes deste efeito, para não haver laço.
5. Variável base em fórmula de bônus: não tem significado definido. Recusar com 422 em fórmula nova ou alterada; fórmula já gravada continua carregando e aparece no diagnóstico.
6. Quem cria um jogo é o Mestre dele: POST /jogos aceita JOGADOR; ao criar, usuário com papel JOGADOR passa a MESTRE (o filtro atualiza a sessão na requisição seguinte). Ele continua podendo ser jogador nos jogos dos outros: testar os dois lados.
7. GET /api/v1/jogos/{id}/diagnostico (MESTRE): lista de avisos {codigo, severidade: BLOQUEIA|ATENCAO|INFO, mensagem em português simples, rota da tela que resolve, itens afetados, tipoPadrao (nulo, ou o tipo que o "completar com o padrão" do BE-8 preenche, quando o tipo está sem nenhum registro)}. Cobrir: sem raça, classe, gênero, índole, presença, atributo, aptidão ou nível (BLOQUEIA o que impede concluir a ficha); lacuna na sequência de níveis; papel de vida, essência ou carga sem atributo; fórmula com sigla inexistente ou variável base; bônus sem fórmula; raça sem classe permitida, dizendo o efeito real; membros do corpo ausentes; vantagem com custo_base sem valor; efeito com fórmula e sem alvo; item sem raridade ou tipo cadastrados. GET /api/v1/jogos/{id}/pronto-para-fichas (participante): {pronto, faltando[]} só com o que BLOQUEIA.
8. Duplicar, exportar e importar (BE-5) passam a levar RegrasJogo, custoBase e modo de custo. Arquivo antigo continua importável.

Teste primeiro: jogo com atributo de vida trocado de VIG para outro: a vida segue o novo. Jogo padrão: diagnóstico sem BLOQUEIA. Jogo vazio: lista cada configuração que falta.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-27 (P1), e a variável `total` do QA-29:** `FOR +` e `FOR / 0` são aceitas em bônus, e `total +` no ímpeto. Depois do BE-4, validar avaliando com valores de teste (não zero), em bônus, ímpeto e efeito: fórmula incompleta ou divisão fixa por zero dá 422. Em bônus, `total` segue a mesma regra de `base` (item 5): recusar em fórmula nova ou alterada, pois o cálculo não a fornece. Conferir antes que nenhuma fórmula padrão de bônus usa `total`; se usar, PARE. No ímpeto, `total` continua válida. `for + 1` é do BE-4 (BE-13).
- **QA-55 (P1, parte do back):** a compra com fórmula quebrada responde texto em inglês ("Invalid number of operands"). Responder 422 em português, com o nome da vantagem e "fórmula de custo inválida".

Acréscimo (D-N1): RegrasJogo ganha danoMembroAfetaVidaTotal, padrão TRUE para jogos novos e existentes (regra do dono, 24/12; o comportamento entra no BE-2, aqui só a opção de desligar).

Acréscimo do dono (24/12): "até essa parte de membro pode ser configurável e desativada". RegrasJogo ganha usaDanoPorMembro (padrão true). Desligado: a API ignora e não devolve membros na sessão, só existe vida total, nada é apagado (religar traz de volta), e o diagnóstico não cobra membros do corpo.

Contrato do PUT /vida (TELAS-2 2.2): o desconto entra no BE-2. Aqui, só respeitar `danoMembroAfetaVidaTotal` desligado quando `vidaAtual` vier ausente.

Regra do dono (24/12): vantagem pode ser exclusiva de uma classe, de uma raça, ou de raça + classe. Já é representada por pré-requisitos RACA e CLASSE (OU dentro do tipo, E entre tipos: Elfo + Mago exige os dois).
Diagnóstico: avisar vantagem exclusiva de raça ou classe excluída, e raça + classe impossível porque a raça não permite aquela classe.

Da revisão do FE-12B: sigla com acento ("FÉ") é aceita no cadastro, mas validarFormula a recusa (regex só ASCII) e a minúscula falha no cálculo. Aceitar letras acentuadas nas fórmulas, na validação e no cálculo, com teste.

Do FE-9: o efeito FORMULA_CUSTOMIZADA ignora o alvo escolhido (resolverAlvo): gravar e aplicar o alvo. Lido no código, confirmar com teste.

Do FE-8 (MB-11): GET /jogos devolve também nomeMestre e o status de quem pede, numa consulta só, sem N+1. Campos novos, nada sai. Hoje a tela do jogador faz uma consulta de status por jogo.

Do QA (R9 do QA-3B.md): conta banida com sessão aberta continua recebendo 200. Banir encerra na hora: toda chamada autenticada confere o status e responde como o login já responde a um banido, sem consulta extra pesada por chamada; o canal de eventos (BE-9) também fecha. Teste pela API: sessão aberta, banir, próxima chamada recusada; desbanir volta a funcionar.
(R10) Banido que tenta entrar volta ao login sem mensagem: a falha do OAuth redireciona para o login com o motivo no endereço.

Do BE-2 (Fole): requisito de ATRIBUTO confere só a base; o jogador vê base + pontos de nível na ficha. Conferir base + pontos distribuídos, sem bônus de vantagem ou item. Teste pela API.

Do FE-4B: bônus do resumo da ficha na ordem do Mestre (ordemExibicao) e com as parcelas da conta (base da fórmula, vantagens, classe, raça, itens), para o "?" explicar de onde veio cada número. Campo novo, nada sai.

Do BE-10 (integra antes): trocar o corpo de RegrasSessaoService.doJogo pelas regras do jogo e, com membro desligado, não devolver membros. Depois disso o QA roda o item 11 e o resto do 7 do roteiro do FE-6A.

Mudança (24/12): multiplicadorCarga sai deste pacote (a carga vem da fórmula do atributo, BE-23). RegrasJogo nasce no BE-24A, com as chaves de ligar e desligar; aqui ficam os atributos de vida, essência e carga e o modo de custo.
