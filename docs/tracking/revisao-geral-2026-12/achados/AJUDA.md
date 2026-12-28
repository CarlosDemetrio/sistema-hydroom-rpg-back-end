# AJUDA · Pontos de ajuda por tela

Analista - Guia · 2026-12-24 · textos para `shared/ajuda/ajuda.textos.ts` (pacote [FE-19](../pacotes/FE-19.md)).

## Como ler

`chave` · onde fica o "?"
**Título.** Texto (até 3 frases). *Ex.:* exemplo com número.

- `{nome}` é trocado pelo valor do jogo. `{nome|reserva}` usa a reserva se o valor não vier. Exemplo com valor faltando não aparece.
- **⚠ Conferir**: não tem fonte suficiente, ou o glossário e o código discordam. Entra o texto escrito aqui (que evita afirmar o duvidoso); a pergunta está no fim.
- **⏳**: depende de pacote ainda não construído. A chave entra em `ajuda.textos.ts` já, mas só a tela daquele pacote a usa.
- Os exemplos são ilustrativos, não são os valores do padrão, salvo quando dizem "no padrão".

Valores mais usados: `{atributoVida}`, `{atributoEssencia}`, `{atributoCarga}` (até o BE-6: nome dos atributos de sigla VIG, SAB, FOR), `{nivel}`, `{teto}`, `{xpProximo}`, `{total}`.

## Onde NÃO colocar

1. Campos óbvios: nome, descrição, e-mail, busca, filtro, foto, título de imagem, notas, motivo.
2. Botões de ação (Salvar, Novo, Excluir, −1, +5). A consequência vai no texto da confirmação.
3. Em cada linha de lista ou cartão. O "?" fica **uma vez** no título da seção ou coluna; em 7 atributos há um "?" em "Atributos", não sete.
4. Dentro de `p-tab`, botão, link, menu, cabeçalho ordenável ou passo do stepper.
5. Na barra inferior da ficha, na linha de salvamento, nos toasts e nos estados de erro ou vazio (eles já explicam em texto).
6. Na aba Sessão, além dos títulos de Vida, Essência, Membros e Dados: ali se usa com o polegar.
7. Login, perfil, admin, lista de jogos do Mestre.
8. No máximo um "?" visível por linha, e cerca de 6 por tela de celular sem rolar.

---

# Mestre

## Menu de configuração: um "?" no título de cada tela

`config.atributo.tela` · título de Atributos
**Atributos.** São as características base de cada personagem, como força ou agilidade. Os bônus e outros cálculos partem deles. *Ex.:* com Força 15 e Agilidade 12, um bônus "(FOR + AGI) / 3" vale 9.

`config.tipoAptidao.tela`
**Tipos de aptidão.** São os grupos que organizam as aptidões na ficha. Cadastre os tipos antes das aptidões. *Ex.:* "Físicas" com 12 aptidões e "Mentais" com outras 12.

`config.aptidao.tela`
**Aptidões.** São as perícias usadas em testes específicos, como escalar ou mentir. Elas recebem pontos próprios, separados dos pontos de atributo. *Ex.:* o jogador põe 2 pontos em Furtividade e o total dela sobe 2.

`config.bonus.tela`
**Bônus.** São valores que o sistema calcula sozinho a partir dos atributos, para somar nas jogadas. O jogador não distribui pontos neles. *Ex.:* "(FOR + AGI) / 3" com 15 e 12 dá 9.

`config.membro.tela` ⏳(desligável no BE-6)
**Membros do corpo.** Permitem anotar o dano em uma parte específica. Cada parte aguenta uma porcentagem da vida total. *Ex.:* vida 40 e braço com 25% dão 10 ao braço.

`config.genero.tela`
**Gêneros.** São as opções que aparecem na criação do personagem. Sem nenhuma, a ficha não pode ser concluída.

`config.indole.tela`
**Índoles.** É a inclinação moral do personagem, entre o bem e o mal. Serve para guiar a interpretação. *Ex.:* 3 opções: Bom, Mau e Neutro.

`config.presenca.tela`
**Presenças.** É o jeito como o personagem lida com regras e ordem. Serve para guiar a interpretação. *Ex.:* 4 opções: Bom, Leal, Caótico e Neutro.

`config.classe.tela`
**Classes.** É o papel do personagem, como guerreiro ou mago. A classe pode dar bônus, pontos, vantagens e itens iniciais. *Ex.:* uma classe com +1 por nível em um bônus dá +5 no nível 5.

`config.raca.tela`
**Raças.** É o povo do personagem. A raça pode somar ou tirar atributos e limitar as classes. *Ex.:* +2 em Agilidade e −1 em Vigor transformam 5 e 5 em 7 e 4.

`config.nivel.tela`
**Níveis.** É a tabela de progressão: quanto XP pede cada nível e o que o personagem ganha. O sistema sobe o nível sozinho quando o XP chega. *Ex.:* se o nível 2 pede 3000 XP, quem tem 3500 está no nível 2.

`config.pontosVantagem.tela`
**Pontos de vantagem.** Define quantos pontos para comprar vantagens o personagem ganha em cada nível. Os pontos se acumulam. *Ex.:* 6 no nível 1 e 3 no nível 5 somam 9 no nível 5.

`config.categoriaVantagem.tela`
**Categorias de vantagem.** Agrupam as vantagens para facilitar a busca. Não mudam nenhum cálculo. *Ex.:* 64 vantagens em 8 categorias, como "Ação" e "Reação".

`config.vantagem.tela`
**Vantagens.** São poderes e talentos comprados com pontos de vantagem. Depois de comprada, o jogador não desfaz. *Ex.:* uma vantagem de 4 pontos deixa 2 para quem tinha 6.

`config.prospeccao.tela`
**Dados de prospecção.** São dados extras e raros que você entrega ao jogador para uma jogada importante. Cadastre aqui os tipos; a entrega é feita na ficha. *Ex.:* um d6 soma de 1 a 6 na jogada.

`config.habilidade.tela`
**Habilidades.** É o catálogo de habilidades do jogo para consulta. Só o Mestre edita, e o jogador lê. *Ex.:* "Golpe giratório", dano "2d6".

`config.badalar.tela`
**Badalares.** Badalar não é habilidade: é um fundamento, um ingrediente para criar um poder. Na tela de Habilidades, "Montar com Badalares" soma os custos e junta os efeitos. *Ex.:* um Badalar de ataque com um de movimento viram um golpe em investida.

`config.raridade.tela`
**Raridades.** Classificam os itens e decidem quais o jogador pode pegar sozinho. Cadastre antes dos itens. *Ex.:* "Comum" liberada para o jogador e "Lendário" só para o Mestre.

`config.tipoItem.tela`
**Tipos de item.** Organizam os itens em armas, armaduras, acessórios e outros grupos. Cadastre antes dos itens. *Ex.:* "Espada longa" na categoria Arma.

`config.item.tela`
**Itens.** É o catálogo que alimenta a mochila dos personagens. Um item equipado pode somar em valores da ficha. *Ex.:* um anel de +1 em Força leva Força de 10 para 11.

`config.kit.tela`
**Kits de aventureiro.** Um kit põe várias coisas na mochila de uma vez, cada uma como item separado. O preço é a soma das peças e serve de referência: nada sai da carteira. *Ex.:* corda, cantil e 2 tochas entram como itens soltos, que dá para gastar um a um.

`config.kit.forca`
**Quem consegue carregar.** É o menor valor do atributo de carga que aguenta o peso do kit com a mochila vazia. O que o personagem já leva conta à parte. *Ex.:* com 8 kg por ponto de Força, um kit de 15 kg cabe em quem tem Força 2.

`config.moeda.tela`
**Moedas.** São o dinheiro dos personagens e a medida do preço dos itens. Cada moeda vale uma quantidade da anterior na lista. *Ex.:* com 100 Bronze por Prata, 250 Bronze são 2 Prata e 50 Bronze.

`npc.tela`
**NPCs.** São os personagens que o Mestre controla: vilões, aliados e monstros. Cada um tem ficha própria, igual à de um jogador. *Ex.:* 1 chefe e 3 guardas prontos antes da sessão.

`config.npcDificuldade.tela` ⏳(FE-16/FE-17)
**Dificuldades de NPC.** São modelos prontos de atributos para criar NPCs depressa. Ao escolher um, os valores são preenchidos e você ainda pode mudar. *Ex.:* "Médio" preenche 5 em Força e 5 em Vigor.

`config.companheiroModelo.tela`
**Modelos de companheiro.** Cadastre um animal ou capanga uma vez e crie quantos quiser. Mudar o modelo vale para os próximos. *Ex.:* "Lobo" com Força 6 e 2 por nível nasce com Força 10 para um dono no nível 3.

`config.condicao.tela`
**Condições.** São estados passageiros, como caído ou envenenado, que mudam os números do personagem. Aplique na Sessão de cada um ou no painel, para vários de uma vez. *Ex.:* "Envenenado": Vigor −5 e 1 de dano por rodada, durante 3 rodadas.

## Campos

### Qualquer configuração

`config.ordemExibicao` · rótulo "Ordem de exibição"
**Ordem de exibição.** Define a posição na lista e na ficha. Números menores aparecem primeiro. *Ex.:* 1 aparece antes de 2.

`config.sigla` · rótulo "Sigla" ou "Abreviação" (atributo, bônus, vantagem)
**Sigla.** É o apelido curto que você usa dentro das fórmulas. Não pode repetir no mesmo jogo, nem entre tipos diferentes. *Ex.:* com "FOR" para Força, "FOR / 2" vale 6 quando Força é 12.

### Atributos

`config.atributo.formulaImpeto` · rótulo "Fórmula de ímpeto"
**Fórmula de ímpeto.** Transforma o total do atributo em um efeito prático. Use a palavra "total". *Ex.:* "total * 3" com total 15 dá 45.

`config.atributo.unidadeImpeto` · rótulo "Descrição do ímpeto" (ou unidade)
**Unidade do ímpeto.** Diz o que o número do ímpeto representa. Aparece ao lado do valor na ficha. *Ex.:* 45 com a unidade "kg" vira "45 kg".
⚠ Conferir qual campo da tela guarda a unidade e se a ficha a mostra.

`config.atributo.faixa` · um "?" para "Valor mínimo / máximo"
**Mínimo e máximo.** São os limites deste atributo. O nível do personagem pode impor um teto menor. *Ex.:* máximo 120 e teto de 10 no nível 1: valem 10.
⚠ Conferir se o back aplica mínimo e máximo do atributo à ficha, além do teto do nível.

### Bônus, membros, classes, raças

`config.bonus.formulaBase`
**Fórmula do bônus.** Calcula o bônus usando as siglas dos atributos do jogo. O resultado é arredondado para o número inteiro mais próximo. *Ex.:* "(FOR + AGI) / 3" com 15 e 13 dá 9.

`config.membro.porcentagem`
**Porcentagem da vida.** É quanto da vida total este membro aguenta, arredondado para baixo. Com o dano igual ou maior que isso, o membro fica perdido ⏳. *Ex.:* vida 35 e 25% dão 8.
Até o BE-2 integrado, sem a frase do membro perdido.

`config.classe.bonus` · título da aba de bônus da classe
**Bônus da classe.** O valor é multiplicado pelo nível do personagem. *Ex.:* 0,5 por nível dá +3 no nível 6.

`config.classe.aptidoes`
**Aptidões da classe.** Soma um valor fixo nas aptidões escolhidas. Não cresce com o nível. *Ex.:* +2 em Furtividade: total 1 vira 3.

`config.classe.pontos` e `config.raca.pontos` · título "Pontos por nível"
**Pontos extras por nível.** São pontos de atributo ou de vantagem além dos da tabela de níveis. Aptidão não entra. *Ex.:* +1 de vantagem no nível 1 transforma 6 em 7.

`config.classe.vantagens` e `config.raca.vantagens` · "Vantagens iniciais"
**Vantagens iniciais.** O personagem recebe estas vantagens sem gastar pontos. *Ex.:* uma vantagem inicial e 6 pontos: os 6 continuam livres.
⚠ Conferir em que momento o back concede.

`config.classe.equipamento`
**Equipamento inicial.** São os itens que a classe entrega. Itens no mesmo grupo de escolha são alternativas. *Ex.:* grupo 1 com espada ou arco: o personagem leva 1.
⚠ Conferir se algum fluxo já entrega o equipamento na criação; se não, trocar "entrega" por "sugere".

`config.raca.bonusAtributo`
**Bônus da raça.** Soma no atributo sem gastar pontos. Valor negativo tira. *Ex.:* −2 em um atributo 5 deixa 3.

`config.raca.classesPermitidas`
**Classes permitidas.** Se você marcar classes, a raça só pode usar essas. Sem nenhuma marcada, vale qualquer uma. *Ex.:* marcar 3 de 12 deixa 3 na lista do jogador.

### Níveis e pontos

`config.nivel.numero`
**Nível.** É o degrau da progressão. Deixe a sequência sem buracos. *Ex.:* 0, 1, 2, 3.

`config.nivel.xp`
**XP necessária.** É o total acumulado para chegar ao nível, não o que falta desde o anterior. *Ex.:* nível 1 com 1000 e nível 2 com 3000: são 2000 entre eles.

`config.nivel.pontosAtributo`
**Pontos de atributo.** Quantos pontos este nível dá para distribuir nos atributos. *Ex.:* 3 pontos podem virar +2 em Força e +1 em Agilidade.
⚠ Ver pergunta 1 (o resumo hoje lê só o nível atual; o BE-2 passa a somar os níveis). Depois do BE-2, acrescentar "Os pontos se acumulam."

`config.nivel.pontosAptidao`
**Pontos de aptidão.** Quantos pontos este nível dá para as aptidões. Só a tabela de níveis dá esses pontos. *Ex.:* 3 pontos permitem +3 em uma aptidão.

`config.nivel.limitador`
**Limitador de atributo.** É o teto de cada atributo neste nível, contando os pontos distribuídos. Raça, vantagem e item ficam fora da conta. *Ex.:* teto 10 com 9 distribuídos permite só mais 1.

`config.nivel.renascimento`
**Permite renascimento.** Marca os níveis em que o personagem pode renascer, um recurso de fim de jornada. O glossário usa do nível 31 em diante. *Ex.:* marcado só no 31 ao 35.
⚠ Não há fluxo de renascimento no sistema; ver pergunta 3.

`config.pontosVantagem.pontos`
**Pontos ganhos.** Quantos pontos de vantagem o personagem recebe ao chegar neste nível. Zero é válido. *Ex.:* 3 no nível 5.

### Vantagens

`config.vantagem.nivelMaximo`
**Nível máximo.** Quantas vezes a mesma vantagem pode ser melhorada. *Ex.:* máximo 5 permite ir do 1 ao 5.

`config.vantagem.formulaCusto`
**Fórmula de custo.** Calcula quantos pontos custa ter a vantagem naquele nível. "nivel_vantagem" é o nível dela. *Ex.:* "nivel_vantagem * 2" custa 4 no nível 2.
⏳ BE-2: "nivel" vale o mesmo. ⏳ BE-6: a tela mostra o modo de custo do jogo (`config.regras.modoCusto`).

`config.vantagem.custoBase` ⏳(BE-6)
**Custo base.** Um número fixo que a fórmula de custo pode usar como "custo_base". *Ex.:* custo base 4 e "custo_base * 2" dão 8.

`config.vantagem.efeitos` · título "Efeitos"
**Efeitos.** É o que a vantagem muda na ficha. Cada efeito pode ter um valor fixo, um valor por nível, ou os dois. *Ex.:* fixo 1 e 2 por nível dão +7 no nível 3.

`config.vantagem.tipoEfeito`
**Tipo do efeito.** Escolhe o que muda: atributo, aptidão, bônus, vida, essência, um membro ou o dado. *Ex.:* "vida" com 5 por nível dá +10 no nível 2.

`config.vantagem.dadoUp`
**Evolução de dado.** A cada nível da vantagem, o dado sobe um degrau na lista de dados do jogo. *Ex.:* com d3, d4, d6 cadastrados, o nível 3 usa d6.

`config.vantagem.formulaCustomizada` ⏳(BE-6)
**Fórmula própria.** Com fórmula e alvo, o valor é calculado e somado. Sem um dos dois, é só descrição e não altera a ficha. *Ex.:* "nivel * 2" num bônus soma 4 no nível 2.

`config.vantagem.preRequisitos` · título da seção
**Pré-requisitos.** O que o personagem precisa ter para comprar. Itens do mesmo tipo: basta um; tipos diferentes: precisa de todos. *Ex.:* Força 5 e nível 3 pede os dois.

`config.vantagem.quemPode` ⏳(FE-9)
**Quem pode ter.** Limita a vantagem a raças, classes ou às duas juntas. Sem marcar, todos podem. *Ex.:* 1 raça e 1 classe marcadas: precisa ser as 2.

`config.vantagem.insolitus` · campo "Tipo: Vantagem ou Insólitus"
**Insólitus.** É um traço especial que só o Mestre concede, sem custo de pontos. O Mestre também pode tirar. *Ex.:* "Visão no escuro" concedida com 0 ponto.

### Dados, itens e raridades

`config.prospeccao.faces`
**Número de faces.** É o maior resultado do dado. A lista, do menor para o maior, também serve à evolução de dado. *Ex.:* 6 faces é um d6.
⚠ A evolução usa a **ordem de exibição**, não as faces: conferir.

`config.raridade.jogadorPode`
**Jogador pode adicionar.** Ligado, o jogador põe itens desta raridade na própria mochila. Desligado, só o Mestre. *Ex.:* 2 de 5 raridades liberadas.

`config.raridade.faixas` · um "?" para as quatro faixas
**Faixas de bônus.** Indicam quanto um item desta raridade costuma dar. *Ex.:* atributo de 1 a 2.
⚠ Conferir se as faixas travam o cadastro de itens ou são só referência; o texto assume referência.

`config.tipoItem.duasMaos`
**Requer duas mãos.** Marca armas que ocupam as duas mãos. *Ex.:* arco longo marcado, adaga não.
⚠ Conferir se algo impede equipar outra arma; hoje o texto só descreve.

`config.item.peso`
**Peso.** Conta na carga do personagem, multiplicado pela quantidade. *Ex.:* 3 unidades de 2 kg pesam 6 kg.
⚠ Conferir a multiplicação por quantidade em `FichaItemService`.

`config.item.durabilidade`
**Durabilidade.** Quanto o item aguenta antes de quebrar; vazio é indestrutível. Item quebrado não dá bônus. *Ex.:* com 0 de 10, o +1 deixa de somar.

`config.item.nivelMinimo`
**Nível mínimo.** Nível pedido para usar o item. *Ex.:* mínimo 5 e personagem no 3 não atende.
⚠ Conferir se é bloqueio ou aviso, e se o Mestre ignora.

`config.item.efeitos`
**Efeitos do item.** Só valem com o item equipado e inteiro. *Ex.:* +2 em um bônus 9 mostra 11.

### NPC, regras e jogo

`npc.dificuldade` · "Dificuldade" no diálogo Novo NPC
**Dificuldade.** Preenche os atributos com um modelo pronto. Você pode mudar cada valor antes de criar. *Ex.:* "Médio" preenche 5 em Força.

`config.npcDificuldade.tabela`
**Tabela por nível e etapa.** Quantos pontos tem um personagem de cada nível e etapa. A dificuldade usa uma porcentagem disso. *Ex.:* nível 20 tem 60 pontos. O Chefe, com 200%, recebe 120.

`config.npcDificuldade.foco` ⏳
**Foco.** Diz se o modelo é mais físico ou mágico, para achar mais rápido. *Ex.:* 2 modelos "Médio", um de cada foco.

`npc.visivel`
**Visível para os jogadores.** Desligado, só você vê os detalhes. Ligado, os jogadores veem o resumo do NPC. *Ex.:* revelar 1 vilão sem mostrar os outros 5.
⚠ Ver pergunta 4 (o que o jogador vê antes e depois).

`ficha.visibilidade` · painel de visibilidade do NPC
**Quem vê este NPC.** Escolha quais jogadores podem ver os valores dele. *Ex.:* 2 de 4 jogadores marcados.

`config.regras.tela` ⏳(FE-15)
**Regras do jogo.** Define como o seu jogo calcula vida, essência, carga e custo de vantagem. Já vem preenchida; só mude se quiser. *Ex.:* trocar o atributo da vida muda a vida de todas as fichas.

`config.regras.atributoVida` ⏳
**Atributo da vida.** O total dele entra na vida de cada personagem. *Ex.:* {atributoVida|o atributo} 18 no nível 5 dá 23 de vida, sem outros bônus.

`config.regras.atributoEssencia` ⏳
**Atributo da essência.** Entra na essência junto com o atributo da vida. *Ex.:* (10 + 12) / 2 = 11, mais o nível.

`config.regras.carga` ⏳ · um "?" para atributo de carga e multiplicador
**Carga.** O limite de peso é o total do atributo vezes o multiplicador. *Ex.:* 15 vezes 3 dá 45 kg.

`carga.penalidade`
**Excesso de peso.** Passar do limite de carga pode baixar números da ficha, conforme o Mestre definiu. Eles voltam sozinhos quando o peso diminui. *Ex.:* com limite de 32 kg, 42 kg passam 10 do limite.

`config.regras.carga.penalidade`
**Excesso de peso.** Quem passa do limite de carga perde os números da faixa mais alta que alcançou; as faixas não somam. Carregar exatamente o limite não tira nada. *Ex.:* com limite de 32 kg, a faixa de 150% vale acima de 48 kg.

`config.regras.entradaComAprovacao`
**Entrar com aprovação.** Desligado, quem tem a conta liberada toca em Entrar e já joga. Ligado, a pessoa só pede e você aprova ou recusa. Quem foi banido não entra de nenhum jeito. *Ex.:* ligue se o jogo é só do seu grupo.

`config.regras.modoCusto` ⏳
**Custo de vantagem.** "Total": a fórmula dá o custo de chegar ao nível. "Por nível": cada nível é pago à parte e somado. *Ex.:* "nivel * 2" até o nível 3 custa 6 no total, ou 12 por nível.

`config.regras.danoMembro` ⏳
**Usar dano por membro.** Ligado, dá para anotar dano em cada parte do corpo. Desligado, só existe a vida total e nada é apagado. *Ex.:* religar traz os 7 membros de volta.

`config.regras.escada` ⏳(FE-154)
**Renascimento e ascensão.** Cada renascimento troca o dado de prospecção por um maior. Depois do último vêm as ascensões, que só avançam com a Glória do ciclo. *Ex.:* 2º renascimento: até 6 prospecções de d6 por sessão.

`config.regras.danoAfetaVida` ⏳
**Dano no membro tira da vida.** Ligado, o mesmo dano sai do membro e da vida total. *Ex.:* 5 no braço tiram 5 do braço e 5 da vida.

`formula.ajuda` · título do editor de fórmulas (FE-12B já tem "Como escrever fórmulas": **não duplicar**; só usar onde não houver o editor)
**Fórmulas.** São contas com números, siglas e + − * /. *Ex.:* "total / 3" com total 12 dá 4.

`jogo.participantes` · título "Participantes"
**Participantes.** Quem pede para entrar fica esperando sua aprovação. Banir impede novo pedido; remover, não. *Ex.:* 1 pedido pendente aparece no topo.

`jogo.avisos` ⏳(FE-15)
**Avisos do jogo.** Mostram o que falta ou não bate na configuração. "Resolver" leva à tela certa. *Ex.:* 2 itens impedem criar fichas.

`painel.encerrarSessao`
**Encerrar a sessão.** Toque aqui quando o jogo do dia acabar. As prospecções ganhas com o 20 valem só até lá.

`painel.xp` · diálogo "Dar XP"
**Experiência.** O XP soma ao que o personagem já tem e o nível sobe sozinho. Os pontos novos ficam esperando o jogador distribuir. *Ex.:* 2500 + 500 = 3000 XP.

`painel.dano` · diálogo "Dano / cura"
**Dano e cura.** Altera a vida ou a essência atual, sem abrir a ficha. *Ex.:* 14 de vida com 5 de dano fica 9.

`painel.restaurar` · só no texto da confirmação, sem "?"

---

# Jogador (vale também para o Mestre na ficha)

`config.vantagem.desvantagem`
**Desvantagem.** É uma fraqueza: não custa pontos, pode devolver alguns e os efeitos costumam ser negativos. *Ex.:* "Manco", -1 em Agilidade, devolve 2 pontos.

`criacao.desvantagens`
**Desvantagens.** São fraquezas do personagem. Assumir uma devolve pontos de vantagem; enquanto a ficha é rascunho, dá para retirar. *Ex.:* com "Manco" você perde 1 em Agilidade e ganha 2 pontos.

`criacao.equipamentos`
"O que a classe e a raça dão para começar. Escolha um item de cada grupo e marque o que começa equipado."
Ex.: "Uma espada equipada já conta nos seus números; na mochila, só pesa."

## Entrar

`jogador.jogos` · título de Jogos
**Entrar em um jogo.** Peça para entrar e aguarde o Mestre aprovar. Depois de aprovado, você cria o personagem.

## Criação do personagem (um "?" no título de cada passo)

`criacao.quemE`
**Quem é.** Escolha nome, raça, classe e o jeito do personagem. Raça e classe mudam os valores, e abaixo de cada uma aparece o que ela dá. *Ex.:* uma raça com +1 em Força leva 3 para 4.

`criacao.atributos`
**Atributos.** Distribua os pontos entre as características. Cada uma tem um teto pelo nível. *Ex.:* cada atributo pode receber até {teto} neste nível.

`criacao.aptidoes`
**Aptidões.** São as perícias para testes específicos. Têm pontos próprios, separados dos atributos. *Ex.:* 3 pontos: 2 em Furtividade e 1 em Atletismo.

`criacao.vantagens`
**Vantagens.** Compre poderes com os pontos de vantagem. O que sobrar fica guardado, e só o Mestre desfaz uma compra. *Ex.:* com 6 pontos, uma de 4 deixa 2.

`criacao.revisao`
**Revisão.** Confira tudo antes de concluir. O personagem sai do rascunho e fica pronto para jogar. *Ex.:* 2 pontos sobrando não impedem concluir.

`criacao.saldo` · barra de pontos
**Seus pontos.** É o que ainda dá para distribuir. Eles vêm do nível e, em atributos, também da raça e da classe. *Ex.:* 10 pontos, 4 usados, restam 6.

`criacao.npc` · interruptor "Este personagem é um NPC"
**NPC.** É um personagem do Mestre, sem jogador. Não trava por pontos nem por teto. *Ex.:* um chefe pode ter 80 pontos no nível 1.

## Aba Ficha: cada número diz de onde vem

`ficha.nivel` · ao lado de "Nível · XP"
**Nível e XP.** O Mestre dá XP, e o nível sobe quando você alcança o valor da tabela do jogo. *Ex.:* você tem {xp|3500} XP; o próximo nível pede {xpProximo|6000}.

`ficha.atributos` · título "Atributos"
**De onde vem o total.** Soma os pontos da criação (base), os de nível e "outros" (raça, vantagens e itens). *Ex.:* 3 + 1 + 2 = 6.

`ficha.impeto` · ao lado do primeiro "ímpeto" (ou no título, junto)
**Ímpeto.** É o efeito prático do atributo, calculado do total pela fórmula do Mestre. *Ex.:* "total * 3" com 15 dá 45.
Valores opcionais: `{atributo}`, `{formula}`, `{unidade}`, se a tela mostrar o ímpeto em detalhe: "Ex.: {atributo} usa {formula}."

`ficha.bonus` · título "Bônus"
**De onde vem o bônus.** Parte de uma fórmula com seus atributos e soma classe, vantagens, itens, glória e outros. *Ex.:* 9 + 1 + 2 = 12.

`ficha.gloria` · só se a coluna "glória" aparecer
**Glória.** Bônus por feitos do personagem, anotado pelo Mestre. *Ex.:* +2 por um feito marcante.
⚠ Conferir quem pode editar.

`ficha.aptidoes` · título "Aptidões"
**De onde vem a aptidão.** Soma seus pontos (base), sorte, classe e outros (vantagens e itens). *Ex.:* 2 + 0 + 1 + 0 = 3.

`ficha.sorte`
**Sorte.** É um bônus de talento ou favor anotado na aptidão. *Ex.:* +1 em Furtividade.
⚠ Conferir quem pode editar e quando se ganha.

`ficha.vida`
**De onde vem a vida.** Soma {atributoVida|o atributo de vida}, o nível, vantagens, itens, renascimentos e outros. *Ex.:* 18 + 5 + 10 = 33.

`ficha.essencia`
**Essência.** É a energia para magias e poderes. Vem da média entre {atributoVida|o atributo da vida} e {atributoEssencia|o da essência}, arredondada para baixo, mais nível, vantagens, itens e outros. *Ex.:* 10 e 13 dão 11; no nível 2, total 13.

`ficha.ameaca`
**Ameaça.** Mostra o quanto o personagem representa de perigo. Soma nível, itens, títulos, renascimentos e outros. *Ex.:* 10 + 3 + 2 + 1 = 16.

`ficha.pontos` · aviso "Você tem pontos para distribuir"
**Pontos a distribuir.** Chegam quando você sobe de nível e ficam guardados até você usar. *Ex.:* 3 de atributo, 3 de aptidão e 2 de vantagem.

`ficha.status` · etiqueta de Rascunho (não em Morta/Abandonada, que já têm texto)
**Rascunho.** O personagem ainda não foi concluído. Toque em "Continuar" para terminar. *Ex.:* faltando 1 de 5 passos.

`ficha.titulos`
**Títulos.** Apelidos que o Mestre dá ao personagem pelo que ele fez. Você escolhe qual aparece junto do nome. *Ex.:* Aldric, o Matador de Dragões.

`ficha.carteira`
**Dinheiro.** O que o personagem tem em cada moeda. Toque em + ao ganhar e em − ao gastar. O saldo não fica negativo. *Ex.:* com 10 de Prata, gastar 3 deixa 7.

`ficha.xpHistorico`
**Histórico de XP.** Mostra quando, quanto e por que o XP mudou. O Mestre conserta um erro com uma correção, e o lançamento antigo continua na lista. *Ex.:* deu 1000 em vez de 100: a correção é -900.

`mural.tela` · título da tela do mural
**Mural do grupo.** Avisos do Mestre para todos da mesa. Suas anotações continuam só suas e do Mestre, no Diário. *Ex.:* Próxima sessão sábado, 19h.

## Aba Sessão

`sessao.vida` · título "Vida"
**Vida.** Toque em −1 ou −5 quando levar dano e em +1 ou +5 ao se curar; salva sozinho. O total vem de {atributoVida|um atributo}, do nível e de bônus. *Ex.:* 14 − 5 = 9.
⏳ FE-6A. Antes dele, sem "salva sozinho".

`sessao.essencia`
**Essência.** Gaste ao usar magia ou poder. Em zero, não dá para usar mais. *Ex.:* 4 − 1 = 3.
⚠ "Em zero não dá para usar" vem do glossário.

`sessao.membros` ⏳
**Membros do corpo.** Toque na parte atingida para anotar o dano. Com dano igual ou maior que a vida dela, o membro fica perdido. *Ex.:* braço com 9 e 9 de dano: perdido.

`sessao.prospeccao`
**Dados de prospecção.** São dados extras e raros que o Mestre entrega. Ao usar um, some o resultado à jogada e o Mestre confirma. Quem renasceu toca em "Tirei 20" quando tirar 20 no dado da mesa (o do aplicativo não conta) e ganha uma, que pode se perder no fim da sessão. *Ex.:* você tem 2 d6; usando 1, sobra 1.

`sessao.combate` · "Números de combate"
**Números de combate.** São seus bônus e ímpetos, para somar nas jogadas. *Ex.:* bônus 6 com 12 no dado dá 18.
⚠ O dado usado em cada teste não está no sistema; o "12" é só ilustração.

`sessao.condicoes`
**Condições.** É o que o personagem está sofrendo ou recebendo agora. Os números da ficha já contam esses efeitos, e eles voltam quando a condição sai. *Ex.:* Vigor 15 com "Vigor −5" fica 10.

`painel.rodada` · painel do Mestre
**Avançar rodada.** Cada condição contada em rodadas perde uma, e a que chega a zero sai. O dano por rodada só é avisado: você confirma antes de tirar a vida. *Ex.:* faltavam 2 rodadas, passa a faltar 1.

## Vantagens, mochila e subir de nível

`vantagens.saldo` · "Pontos de vantagem"
**Pontos de vantagem.** Vêm dos níveis e, às vezes, da raça e da classe. *Ex.:* 9 ganhos, 4 gastos, restam 5.

`vantagens.custo` · na gaveta da vantagem, ao lado do botão "Subir"
**Custo.** Segue a fórmula que o Mestre definiu para esta vantagem. Ao subir, você paga a diferença. *Ex.:* se o nível 1 custou 2 e o nível 2 custa 4, você paga 2.
⏳ BE-2/BE-6 (no modo "por nível", o exemplo é outro: `vantagens.custoPorNivel`).

`vantagens.custoPorNivel` ⏳
**Custo.** Cada nível é pago à parte, pela fórmula do Mestre. *Ex.:* se o nível 2 custa 4, você paga 4.

`vantagens.origem` · na gaveta, "Origem"
**De onde veio.** Comprada, dada pela classe ou raça, ou concedida pelo Mestre. As dadas não gastam pontos. *Ex.:* uma vantagem dada pela classe aparece com custo 0.

`vantagens.insolitus` · título do grupo "Insólitus"
**Insólitus.** São traços especiais que o Mestre concede sem custo. Só ele tira. *Ex.:* 1 traço, 0 pontos.

`mochila.carga`
**Carga.** É o peso que você leva contra o seu limite. O limite é {atributoCarga|o atributo de carga} vezes {multiplicador|um número do jogo}. *Ex.:* 15 vezes 3 dá 45 kg.
Antes do BE-6, `{multiplicador}` = 3.

`mochila.equipado` · título "Equipados"
**Equipados.** Só itens equipados dão bônus. *Ex.:* espada guardada soma 0; equipada com +1 soma 1.

`mochila.durabilidade`
**Durabilidade.** Quanto o item ainda aguenta; em zero ele quebra e para de dar bônus. O Mestre ajusta. *Ex.:* 3 de 10.

`mochila.raridade` · só na tela de adicionar
**Itens disponíveis.** Algumas raridades só o Mestre entrega. *Ex.:* você pode pegar "Comum", não "Lendário".

`subirNivel.tela` · título do diálogo
**Você subiu de nível.** Distribua os pontos novos. O máximo de vida e de essência já subiu; os pontos atuais continuam como estavam. Pode deixar para depois. *Ex.:* 3 de atributo, 3 de aptidão, 2 de vantagem.

`diario.visibilidade` · campo de visibilidade da anotação
**Quem vê.** Define se a anotação é só sua ou também de outros. *Ex.:* 1 nota secreta e 1 compartilhada.
⚠ Conferir as opções reais da tela e ajustar.

`habilidades.tela` · título de Habilidades (jogador)
**Habilidades.** É o catálogo do jogo, para consultar na mesa. Só o Mestre edita. *Ex.:* "Golpe giratório", dano "2d6".

---

# Guias de primeiros passos (`guia.textos.ts`)

## Mestre · "Primeiros passos do Mestre"

| # | Título | Frase | "Ir" |
|---|---|---|---|
| 1 | Crie o jogo | Dê um nome à campanha. Ela já vem com regras prontas. | `/mestre/jogos/novo` |
| 2 | Confira as regras | Veja atributos, raças e classes e mude o que quiser. | `/mestre/config` |
| 3 | Convide os jogadores | Avise-os para abrir "Jogos" e tocar em "Pedir para entrar". | `/mestre/jogos` |
| 4 | Aprove quem chegar | Os pedidos aparecem no seu jogo. | `/mestre/jogos` |

Não há convite por link no sistema.

## Jogador · "Primeiros passos do Jogador"

| # | Título | Frase | "Ir" |
|---|---|---|---|
| 1 | Entre em um jogo | Peça para entrar e espere o Mestre aprovar. | `/jogador/jogos` |
| 2 | Crie seu personagem | São poucos passos, e dá para parar e continuar depois. | `/jogador/fichas` |
| 3 | Use na sessão | Abra a ficha e anote dano, cura e essência. | `/jogador/fichas` |
| 4 | Toque no "?" | Ele explica cada número e cada escolha. | sem botão |

Antes do FE-5D são 6 passos na criação; o texto não cita quantidade.

---

# Para conferência (perguntas ao Orquestrador / dono)

1. **Pontos por nível.** `FichaResumoService` hoje conta atributo e aptidão só do nível atual; o BE-2 passa a somar. Os textos assumem a soma (decisão GAP-06). Os exemplos de "pontos se acumulam" só valem com o BE-2.
2. **Glossário desatualizado** (não usado nos textos): o padrão do código tem 9 bônus (o glossário diz 6), Defesa = VIG/5, braços e pernas 10% e tronco 35% (o glossário diz 25% e 100%), XP e vantagens iniciais próprios. A ajuda não cita números do padrão como regra.
3. **Renascimento:** sem tela nem fluxo. Manter o campo com o texto acima, ou tirar o "?"?
4. **NPC visível:** o que o jogador vê sem revelação (nome, título, imagem) e com revelação (resumo, DP-2). Confirmar antes de publicar `npc.visivel`.
5. **Ordem dos dados** na evolução de dado: ordem de exibição, não faces (`calcularDadoUp`). O texto de `config.prospeccao.faces` deve perder a segunda frase se o Mestre puder ordenar fora do tamanho.
6. Demais itens marcados ⚠: unidade do ímpeto, mínimo/máximo do atributo, vantagens e equipamento iniciais, faixas de raridade, duas mãos, nível mínimo do item, peso por quantidade, glória, sorte, visibilidade da anotação.

## Ajustes ao texto seguro dos itens ⚠

Até a resposta, o arquivo entra assim: `config.atributo.unidadeImpeto`, `config.classe.equipamento`, `config.tipoItem.duasMaos`, `config.item.nivelMinimo`, `diario.visibilidade`, `ficha.gloria` e `ficha.sorte` **têm chave, mas as telas não colocam o "?"**. Os demais entram como escritos.

## Acrescentadas em 28/12

`npc.semLimite`
**Sem limite de pontos.** Desligado, vale o mesmo total de pontos de um jogador. Ligado, dá para passar do total, e o placar só informa. Só o Mestre vê e muda. *Ex.:* um chefe de nível 5 com 80 pontos de atributo.

`npc.aMais`
**Quanto tem a mais.** Compara com um jogador do mesmo nível, raça, classe e renascimentos. O que passa vem dos valores da dificuldade ou do que você pôs à mão. Só o Mestre vê. *Ex.:* 353 pontos contra 300 de um jogador: 53 a mais.

`config.regras.renascidoCumpreNivelDoItem`
**Renascido e nível do item.** Quem renasce volta ao nível 1. Ligado, o item que pede nível olha o maior nível que ele já alcançou. *Ex.:* quem foi ao nível 35 usa um item de nível 20 mesmo no nível 3.

`config.regras.vidaInicial` (sobe com o balanceamento)
**Vida inicial.** Vida que todo personagem, NPC e companheiro já tem, antes do atributo, do nível e do resto. *Ex.:* Com 15, quem tem atributo 1 no nível 1 fica com 17.

`mesa.online`
**Mesa online.** Para jogar à distância. O Mestre chama quem rola, e o resultado aparece para todos. Nada muda na ficha sozinho; a voz continua no Discord. *Ex.:* Cuidado: se o Mestre compartilhar a tela, os segredos do Painel aparecem.
