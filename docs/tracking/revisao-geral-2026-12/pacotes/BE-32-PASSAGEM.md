# Roldana · passagem (BE-32 e BE-17A)

Worktree /private/tmp/claude-501/s/713755736772/scratchpad/wt-be17. Sem push.
- fix/be-ajuste-dado em 9180e275 (o BE-17A revisado; não toquei depois). Os 4 ajustes são do Contrapeso.
- fix/be-peso-penalidade saiu de 9180e275. COMMIT: __HASH__

## BE-32 pronto
- Faixas em RegrasJogo.faixasCarga (JSON numa coluna TEXT nova, faixas_carga): model/FaixaCarga, FaixasCargaConverter.
- GET e PUT /api/v1/jogos/{id}/regras/faixas-carga (participante lê, Mestre do jogo grava; lista inteira).
  Pedido: {"faixas":[{"aPartirDe":100,"penalidades":[{"alvo":"ATRIBUTO","alvoConfigId":3,"valor":2}]}]} (valor positivo = quanto cai).
  Resposta: [{"aPartirDe":100,"penalidades":[{"alvo":"ATRIBUTO","alvoConfigId":3,"alvoNome":"Agilidade","valor":2}]}]
- Mochila e estado de combate ganharam "carga": {peso, limite, temFaixas, faixa|null, aliviar|null}; carga nula com Peso e carga desligada.
- CargaService (novo): peso, limite sobre a Força sem a penalidade de peso, faixa mais alta e só acima dela.
- Jogo novo nasce com 100% AGI -2 e 150% AGI -5; duplicar, exportar e importar levam as faixas; alvo de faixa conta como em uso.
- Origem CONDICAO, nome "Excesso de peso".

## Diante dos quatro acréscimos do pacote
1. Peso dentro do recálculo, depois de itens e ajustes e antes dos totais: FEITO. FichaCalculationService.recalcular recebe
   peloTotal (Function<atributos, efeitos>); FichaService e FichaPreviewService passam cargaService.efeitos.
2. calcularCapacidadeCarga fora de FichaItemService: PELA METADE. A conta está no CargaService (sem ciclo), mas
   FichaItemService ainda tem calcularCapacidadeCarga, calcularPesoTotal e calcularPesoEfetivo delegando (o controller usa). Apagar se quiser ao pé da letra.
3. Recalcular ao adicionar, remover, mudar peso/quantidade de item não equipado: FEITO para adicionar (catálogo e
   customizado), remover e peso do item do catálogo (ItemConfigService passou a "afetar cálculo" quando há faixas).
   Não achei rota que mude peso ou quantidade de um item já na ficha. Só recalcula se o jogo tem faixas.
4. Restaurar e duplicar com o teto gravado, sem chamar a fonte: FALTA. Depende do teto gravado em FichaVida/FichaEssencia,
   que é o conserto dos ajustes 1-4 do BE-17A. Depois do merge: em FichaVidaService.encher e FichaService
   (manterGravadoSobPenalidade, que o parecer manda apagar) saem as chamadas a cargaService.efeitos; some PenalidadesTemporarias.

## Testes
- Vermelho antes: ExcessoDePesoIntegrationTest 6 de 7. 
- Conjunto relacionado: 1000 testes, 1 falha (PartesDoJogoIntegrationTest exigia jogo novo sem linha de regras; ajustei a asserção).
- Depois dos consertos (partes, itens, jogo, configuração): verde.
- Último, ConfiguracaoSoDoJogoIntegrationTest com as faixas por HTTP: __ULTIMO__
- Suíte geral não rodada. Não rodei em PostgreSQL com a coluna nova. jev-decide gate do BE-32 não passado.

## Armadilhas
- Merge: textual limpo não basta; o BE-33 tirou um import e só a compilação acusou.
- O teste de concorrência faz spy de FichaCalculationService.recalcular pelo número de parâmetros (hoje 18 any()).
  Mudou a assinatura, mude o stub, senão o teste trava sem avisar o motivo. Ele tem banco próprio e grava de verdade.
- PostgreSQL nesse teste: as properties do @SpringBootTest vencem; é preciso trocar url, usuário, senha, driver,
  database-platform E spring.jpa.properties.hibernate.dialect (senão "type enum does not exist"). Não commitar.
  Contêiner próprio com POSTGRES_HOST_AUTH_METHOD=trust; o hook bloqueia ler o ambiente do contêiner do QA.
- Trava: quem grava usa findByIdParaAlterar antes de qualquer leitura e, se a ficha já estava carregada,
  entityManager.refresh (FichaAjusteService.travarParaGravar). PUT /vida segue sem trava. Recálculo de item
  e de faixas passa por recalcularFicha.
- Motor: vida/essência gravadas podem passar do total; a leitura corta. Em rascunho o atual acompanha o total
  (ajustarAtual). O recálculo zera e refaz as colunas ajuste; chame-o mais de uma vez no teste para ver idempotência.
- Testes com SQL direto: entityManager.flush() e clear() antes de recalcular.
- Fila: um-teste.sh é único na máquina e demora; não edite a worktree enquanto o seu teste espera, ele compila o que houver na hora.
