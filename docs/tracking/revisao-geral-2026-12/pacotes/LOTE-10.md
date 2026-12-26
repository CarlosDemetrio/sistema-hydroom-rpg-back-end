# LOTE 10 · Regras escritas do Mestre (26/12)
Pedido do dono: implementar rápido o que está nos cinco PDFs. Textos fora do repositório, na pasta indicada na mensagem de cada agente.

**Vale para as quatro frentes**
- Os repositórios são públicos: nunca copiar os PDFs, nem nome de personagem, jogador ou cena da campanha. Só nome da regra, efeito e números, com texto próprio e curto.
- Decisão do dono que contraria o PDF vence: 100 Bronze = 1 Prata, 100 Prata = 1 Ouro, 1000 Ouro = 1 Joia; Força 8 kg por ponto. Dado rolado no aplicativo não muda nada: quem rola é a mesa e digita o resultado.
- Tudo configurável e desligável. Jogo, ficha e NPC existentes não mudam sozinhos. Colunas novas aceitam vazio. Sem Flyway.
- Testar só as classes mexidas, por `scripts/qa/testar.sh`. A suíte geral é do Orquestrador. Dois Mestres editando ao mesmo tempo: fora do escopo.
- Commit em português, `git add` por caminho, sem Co-Authored-By nem nome de modelo, sem push. Dúvida que muda regra: parar e relatar; o resto, decidir e anotar.

## BE-110 · Conteúdo de fábrica (jogo novo)
1. As 10 vantagens da lista "Vantagens renascidas" que faltam em `DefaultVantagensProvider`: Previsão de Combate Reativo, Consciência de Combate, Ameaça Ofensiva, Instintos de Guerra, Propriocepção Física, Foco Lendário, Herdeiro de Adônis, Herdeiro de Sísifo, Instinto Anti-Heroico, Corpo Forjado. Conferir a lista inteira, uma a uma, e se as existentes exigem renascimento; categoria e requisito como as vizinhas que já exigem. Previsão de Combate Defensivo e Ofensivo: ver se são as de Treinamento que já existem ou outras; não duplicar. Siglas únicas no jogo.
2. Os 11 Badalares como `HabilidadeConfig` de fábrica (hoje jogo novo não traz nenhuma): nome, o que faz, bônus usados, gasto em essência (`custoEssencia` é o de ativação; por turno vai no texto), bônus concedido, contramedida, e o teste de treino com as CDs e o resultado. Tags: "Badalar", "Fundamental" ou "Avançado". Conferir tamanho dos campos.
3. Riqueza, Herança, Ofício, Vínculo com Organização e Capangas: descrição por nível, com os valores do PDF em Prata e Ouro como texto, dizendo que é a moeda da mesa. Sem mudar custo nem nível máximo das que já existem.
4. Jogo existente recebe pelo caminho de trazer conteúdo que já existe, se houver para vantagem e habilidade; se não houver, relatar.

## BE-111 · Renascer (junta BE-88 e BE-89)
Os pacotes BE-88 e BE-89 valem inteiros. **Dúvidas 1 e 2 respondidas pelo PDF:** ficam Base, Outros, Vantagens e Glória; a coluna Nível recomeça; vantagem e aptidão se ganham de novo. BE-92 arquivado. Acréscimos:
1. `RegrasJogo`, anuláveis, editáveis junto da escada, exportar e duplicar: `renascerDadoBase` (nulo = 6), `renascerPontosVantagem` (nulo = 20), `renascerPontosOutros` (nulo = 20). Zero desliga cada um. Valem no renascimento e não na ascensão.
2. `RenascerRequest` ganha, no fim: `List<GanhoBase> ganhosBase` (`atributoConfigId`, `valor` de 0 ao dado) e `List<PontoOutros> outros` (`atributoConfigId` ou `bonusConfigId`, um dos dois; `valor` ≥ 1; soma até o limite). Ganho soma na base depois de `bases` e não consome ponto; Outros soma na coluna Outros. Faltou digitar ou distribuir: aviso na prévia, não barra.
3. Os pontos de vantagem do item 1 somam em `pontosVantagemGuardados`. Conferir antes se a tabela padrão já dá esses 20 no nível 0, para não dar em dobro.
4. Prévia ganha `dadoBase`, `pontosVantagemGanhos`, `pontosOutros` e `pontosOutrosUsados`. Desfazer devolve tudo, inclusive Outros.
5. Limitador acumula: em quem renasceu, teto = teto do nível atual + (renascimentos × maior teto da tabela). Quem nunca renasceu: igual a hoje.
6. **Fora:** "+10% de experiência por renascimento", à espera do dono.
Primeiro entregar o contrato (records e rotas) num commit, em até poucos minutos, para a frente das telas.

## FE-183 · Renascer nas telas
O pacote FE-150 vale inteiro, contra o contrato do BE-111. Acréscimos no `renascer-dialog`, entre "Base que fica" e "o que fica":
1. "Role 1d6 para cada atributo e anote": um campo por atributo, de 0 ao dado. Vazio conta como 0, com aviso.
2. "20 pontos para Outros": escolher atributo ou bônus e quantidade, com "usados 12 de 20".
3. Regras do jogo, junto da escada: os três valores, com ajuda; zero diz "não ganha".

## BE-112 e FE-184 · Influência
Nome na tela: **Influência**, porque "Ameaça" já é outro número da ficha. Uma pessoa faz servidor e telas.
1. Parte do jogo que liga e desliga, no molde das outras. **Jogo existente nasce desligado; jogo novo, ligado.**
2. Configuração do jogo: lista de ações (nome, pontos, positivos ou negativos) com a tabela do PDF de fábrica; máximo de ganho (4) e de perda (3) por sessão; pontos por nível (3); nível inicial (5), de 1 a 10.
3. O Mestre fecha a sessão: escolhe a data, marca as ações de cada personagem de jogador, vê a soma já limitada e salva. Lançamento corrige e desfaz; nunca some. Saldo novo muda o nível a cada 3 pontos, para cima ou para baixo, e fica entre 1 e 10; o que sobra segue guardado.
4. Jogador vê o próprio nível e o que ele significa, sem as ações nem os motivos. Mestre vê tudo. Um jogador não vê o do outro.
5. Grupo: média dos níveis de quem participou da última sessão, para baixo, com o efeito da faixa e a sugestão de XP em texto. **Nada muda XP nem preço sozinho.**
6. Textos por faixa individual (1 a 3, 4 a 7, 8 a 10) e os privilégios de 7, 9 e 10, só informativos.
7. **Fora:** pontos de ameaça em grupo, faixas negativas do grupo e empréstimo.
8. Segurança: escrita só do Mestre aprovado; provar 403 para jogador e para Mestre de outro jogo. Tela pelo PADROES-UI, 390 px primeiro, com ajuda, vazio e erro que não apaga.

## Correção do Mestre (26/12) · vence o que está acima
**Influência** é instrumento do Mestre: em geral o jogador não vê.
- Regra do jogo "Jogador vê o próprio nível", **desligada** de fábrica. Desligada, a API não devolve nada disso ao jogador, nem em evento em tempo real; provar em teste.
- Texto das três faixas, para o Mestre: **alta**, o mundo colabora, muitas vezes sem pedir teste, e o que der errado vem fraco; **neutra**, joga o teste e a sorte decide; **baixa**, o mundo tenta tirar o personagem de cena, e quem aparece é o pior possível.
- O Mestre consulta o nível de cada um durante a sessão em um toque, na tela da mesa.

**Badalares não são habilidades nem classe.** São fundamentos: ingredientes para criar um poder. O item 2 do BE-110 está cancelado; nada de Badalar em `HabilidadeConfig` de fábrica.

## BE-113 e FE-185 · Badalares como receita de habilidade
1. Cadastro novo `BadalarConfig`, pelo roteiro do CLAUDE.md: nome, descrição, tipo (fundamental ou avançado), custo de ativação, custo por turno, bônus usados, bônus concedido, efeito que escala, contramedida, treino, ordem. Entra em exportar, duplicar, pacote de regras e trazer.
2. Parte do jogo que liga e desliga, **desligada em todo jogo**, novo ou existente: é ferramenta opcional. Os 11 do PDF vêm preenchidos em jogo novo; jogo existente os recebe pelo caminho de trazer. O Mestre disse que são uns 19: o resto será cadastro, sem mudar código.
3. Na tela de Habilidade, com a parte ligada: "Montar com Badalares". O Mestre escolhe os Badalares e vê a soma dos custos e os efeitos juntos; "Usar na habilidade" preenche o custo de essência e o texto, tudo editável. A habilidade guarda quais usou, para mostrar no detalhar.
4. Sugestão, nunca trava: criar habilidade livre continua igual. Sem IA. Apagar um Badalar não muda habilidade pronta.
5. Tela pela seção "Tela de cadastro nova" do PADROES-UI: detalhar, ajuda, busca, vazio e 390 px.

## BE-90 e FE-151 · Quem já renasceu antes (liberados, antes dos Badalares)
A mesa em andamento está na ascensão do d10: 5 renascimentos e 4 ascensões. Os pacotes BE-90 e FE-151 valem, com acréscimos:
1. Caso de prova: 5 renascimentos e 4 ascensões, nível no meio da tabela. Entra de uma vez só, e o próximo passo é a ascensão do d12.
2. O calculado soma os pontos de vantagem do renascimento (`renascerPontosVantagem` × renascimentos). Outros e Glória dos ciclos passados são digitados pelo Mestre, com o esperado ao lado. Glória acima do esperado: aviso, não barra. Conferir com o que o BE-94 já grava de Glória, sem contar em dobro.
3. Teto de atributo pela regra do limitador acumulado do BE-111; atributo acima dele avisa, não barra.
Quem faz: servidor, Carrilhão, depois do BE-111; telas, Jequitibá, depois do FE-183.

## BE-114 e FE-186 · Subir fica mais difícil a cada renascimento
Resposta do dono (26/12) sobre o "+10% de experiência por renascimento": **o personagem precisa de mais XP**.
1. `RegrasJogo.renascerXpAMais`, por cento, anulável, junto dos outros três ganhos da escada, exportar e duplicar. Jogo novo: 10. **Jogo existente: vazio, que vale 0**; o Mestre liga. Zero desliga.
2. XP necessário de cada nível = tabela × (1 + por cento × renascimentos ÷ 100), arredondado para cima. Soma simples: 5 renascimentos = +50%. Ascensão não soma. NPC e companheiro: sem mudança.
3. Uma função só no servidor, usada em todo lugar que compara XP com a tabela: dar, corrigir, desfazer renascimento, criar, prévia, promessa de nível e resumo. O resumo devolve o XP do nível atual e do próximo já ajustados; a tela não refaz a conta.
4. Ninguém perde nível por causa da regra: ligar, mudar o valor ou anotar renascimento não recalcula nível de ficha pronta, e ganhar XP nunca abaixa o nível. Provar com ficha no nível 20 e 5 renascimentos, ligando a regra depois.
5. O renascimento novo começa no nível 1 já com a tabela mais cara; a prévia diz "Cada nível pede 10% a mais de XP".
6. Telas: o campo nas Regras do jogo, com ajuda; barra e texto de XP usando o valor do servidor; a tabela de Níveis continua mostrando o valor de base, com uma linha explicando.
Servidor: Carrilhão, depois do BE-90. Telas: Jequitibá.

## BE-115 / FE-187 · Item: cadastrar tudo de uma vez, com listas de escolha
Pedido do dono (26/12): "tentei criar um requisito de que só 1 raça mas não apareceu o select das raças para eu escolher; toda seleção deveria abrir o select correspondente SEMPRE" e "não consegui editar o efeito e as outras coisas dos itens enquanto cadastrava".
Não mudar: como o requisito é avaliado (`AvaliadorRequisitosItem`), o alvo continua guardado como texto; efeitos, preços, ícones e o resto do cadastro.

### Contrato (vale para os dois lados)
- `POST /configuracoes/itens` aceita, opcionais, `efeitos: ItemEfeitoRequest[]` e `requisitos: ItemRequisitoRequest[]` (os mesmos corpos de hoje). Tudo numa transação: um inválido recusa o item inteiro, com a mensagem de hoje. Ausentes = como hoje. A resposta traz os dois já gravados.
- `PUT /configuracoes/itens/{id}/requisitos/{reqId}`, só o Mestre do jogo, corpo `ItemRequisitoRequest`, resposta `ItemRequisitoResponse`. `PUT /{id}/efeitos/{efeitoId}` já existe.
- O PUT do item não mexe em efeitos nem requisitos.

### BE-115
Base `fix/be-juncao-10`. Reaproveitar as validações de `ItemEfeitoService` e `ItemRequisitoService`, sem copiar. Uma única versão de regras por criação. Testes: criar com 2 efeitos e 2 requisitos; efeito inválido não deixa item gravado; sem as chaves, igual a hoje; PUT do requisito (Mestre, jogador 403, requisito de outro item).

### FE-187
Base `fix/fe-juncao-8`. Em `itens-config.component.ts`:
1. Requisito: ao escolher o tipo, aparece a lista daquele cadastro (raça, classe, atributo, bônus, aptidão, vantagem), com o nome do tipo no rótulo, filtro acima de 8 opções e "Falta cadastrar..." quando vazia, como já é nos efeitos. Vai o nome no `alvo`. Nível só pede o valor; raça e classe não pedem valor; os outros pedem valor mínimo a partir de 1. "Adicionar" só liga com tudo escolhido, e diz o que falta. Vantagem com nome acima de 50 letras vai pela sigla; sem sigla, aparece desligada com o motivo.
2. Várias raças (ou classes) já valem como "uma destas": dizer isso na tela em uma frase.
3. Item novo: abas Efeitos e Requisitos abertas desde o início. O que for posto fica no diálogo e vai junto no Salvar. Trocar de aba não perde nada; o aviso de descartar conta também esses dois. Recusa do servidor mantém tudo o que foi preenchido e mostra o motivo.
4. Editar efeito e requisito já adicionados, no item novo e no salvo: abre os mesmos campos preenchidos, com Salvar e Cancelar. Alvo que não existe mais aparece como excluído e pede troca.
5. Varrer as outras telas de cadastro atrás de texto livre que deveria ser lista de algo cadastrado, e de aba ou seção bloqueada até salvar. Corrigir as pequenas; listar as outras na entrega.
390 px: alvos de 44 px, campos um embaixo do outro. Testes dos itens 1, 3 e 4.
