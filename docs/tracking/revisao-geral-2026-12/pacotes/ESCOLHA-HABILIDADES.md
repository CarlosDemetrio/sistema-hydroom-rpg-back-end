# ESCOLHA-HABILIDADES · Escolher habilidades por nível, só as do personagem (28/12/2026)

**Substitui o FE-209** e as partes A1 a A4 de `UX-CLASSE-NPC.md`. BE-138 e FE-210 continuam valendo.
Base lida: telas `fix/fe-juncao-13` (f70956d4); servidor `wt-be-juncao` (c3d012b2) e BE-138 em construção (`wt-be-lote`). Só leitura de código e conta sobre `habilidades-prontas.json`: nada foi rodado nem aberto na tela.

## Resumo
1. O personagem escolhe **2 habilidades no começo e 1 em cada nível que tiver opção**. O Mestre muda os dois números ou desliga.
2. Uma peça só de escolher, já filtrada pelo servidor. Sem filtro à vista e sem "Marcar todas".
3. NPC nasce com as dele escolhidas; o Mestre troca se quiser.
4. Habilidade criada para NPC fica só para o Mestre até ele liberar.
5. **Hoje quase não há o que escolher:** fora do nível 1, só o Ceifador Sombrio tem duas opções no mesmo nível (8 e 14). Com 6 habilidades novas, as 26 classes passam a ter escolha nos níveis 1, 5 e 8.

## 1. O que existe hoje
- 314 habilidades, 26 classes, **nenhuma "de todas as classes"**: 313 têm uma classe e uma tem duas (Aura de Yarun: Warlock e Hydroarcanis). Uma bola de fogo não chega hoje ao jogador guerreiro. Quem vê as 314 juntas é o Mestre, no "Da lista" da ficha.
- O problema apareceria com a próxima habilidade geral, inclusive a criada para um NPC: sem classe, ela serve a todos.
- As de nível 1 entram sozinhas. As outras ficam "disponíveis" e o jogador pode pôr **todas** as que alcançou.
- O jogador pode tirar da ficha qualquer habilidade, mesmo depois de finalizar. Com escolha limitada, isso viraria troca livre.

## 2. A regra

### Quantas
**Uma forma só: por nível, igual para todas as classes.** Não por classe: seriam 26 números para manter. O mago continua com mais porque tem **mais níveis com habilidade**. Com o LOTE-17, um mago dos povos faz 2 + 17 = 19 escolhas até o 35; um lutador dos povos, 2 + 11 = 13.

Em Regras do jogo > Habilidades, só quando "Quem põe na ficha" é "O jogador escolhe":

| Campo | Padrão | Opções |
|---|---|---|
| Quantas no começo | 2 | Todas, 1 a 5 |
| Quantas em cada nível | 1 | Todas, 1 a 5 |

"Todas" nos dois desliga a escolha e volta exatamente ao de hoje. "Entra sozinha" e "O Mestre entrega" não mudam e não usam os números.

### O que acontece em cada caso
| Caso | Regra |
|---|---|
| Opções iguais ou menos que a quantidade | Entram sozinhas, sem pergunta |
| A única opção é evolução | Pergunta com um toque, porque tira a anterior: "Muralha sai e Muralha II entra" |
| Evolução e opção nova no mesmo nível | Disputam a mesma escolha. A evolução só aparece para quem tem a anterior |
| Evolução sem a anterior, única opção do nível | Se a anterior ainda pode ser escolhida, ela vem primeiro. Se não pode mais, a evolução aparece inteira, como hoje: ninguém fica com o nível vazio |
| Adiar | Pode. Nunca trava ficha, finalizar nem subir. A escolha fica esperando |
| Pular vários níveis | Um grupo por nível, do menor ao maior, na mesma tela |
| Renascer | Tudo fica. No novo ciclo só escolhe em nível onde ainda não tem nenhuma. Escolha adiada espera ele alcançar o nível de novo (**pergunta 2**) |
| Trocar de classe no rascunho | As iniciais da antiga saem, como hoje, e abre a escolha da nova |
| Trocar de classe depois | As antigas ficam, com o aviso de hoje, e não contam. Abre a escolha da classe nova, também como hoje |
| Trocar a escolha | Em rascunho, livre. Depois de finalizar, só o Mestre: ele tira, e a vaga daquele nível reabre |
| O Mestre deu uma a mais | O Mestre não tem limite. A da classe conta no nível dela; a de outra classe não gasta escolha |
| Companheiro | Não tem classe: fica como hoje |

### Fichas atuais
- **Nada sai de nenhuma ficha.** A conta é feita na hora, pelo que a ficha tem: `faltam = quantidade − as que já tem daquele nível`, nunca menos que zero.
- Sem dívida: quem já tem a do nível não recebe pedido novo. Quem nunca pegou vê a escolha aberta, que é o aviso que já aparece hoje.
- Conteúdo novo num nível já resolvido não abre escolha. Num nível em que ele não tinha nada (3, 7, 13 dos magos), abre 1, como o LOTE-17 previa.
- Muda só isto: quem deixou para depois a segunda opção do mesmo nível (iniciais acima de 2; níveis 8 e 14 do Ceifador Sombrio) deixa de poder pegar as duas. O Mestre pode dar.
- Se o Mestre **aumentar** um número, a tela avisa antes: "Quem já passou desses níveis também ganha a escolha."

### Quem combina com quem
`classeIds` resolve o que existe hoje, mas para uma habilidade geral obrigaria a marcar 11 classes e a lembrar da próxima classe criada. As tags não servem: dizem o que a habilidade faz ("ataque", "cura"), e classe não tem tag.

**Proposta: grupo de classes.** Cada classe diz seus grupos, e a habilidade pode ser de um grupo. Lista livre, editada pelo Mestre. Vem pronto:

| Grupo | Classes |
|---|---|
| Combate | Caçador, Guerreiro Atlas, Liberun, Batedor, Dialteruz, Kaymer, Yliako, Tenart, Espadart, Lonart, Artista Marcial, Samurai, Kyrie, Venumbra, Tryfler |
| Magia | Phaedrus, Tyler, Shusai, O Coletor, Noel, Tecnomancer, Enirah, Lignus, Warlock, Hydroarcanis, Ceifador Sombrio |
| Furtivo (a mais) | Shusai, Venumbra, Tryfler |
| Cura (a mais) | Enirah, O Coletor, Noel, Hydroarcanis, Kyrie |

- Serve se a classe está na lista **ou** tem um dos grupos. Sem classe e sem grupo: serve a todas, como hoje.
- No cadastro é um campo só, **"Para quem"**: grupos em cima, classes embaixo.
- Nada some: o jogador continua lendo as de outras classes onde já lê hoje. Só não aparecem na escolha dele.
- Desligável: "Só as que combinam com a classe" (ligado). Desligado, o jogador escolhe entre as de todas as classes.

## 3. Telas

### 3.1 A peça de escolher (igual para todos)
390 px, tela cheia:
```
< Escolher habilidades
Kaymer · nível 8

Escolha 1 do nível 5                  0 de 1
+------------------------------------------+
| ( ) Armamento de Ártemis                 |
|     2 de essência · 2D6              [i] |
+------------------------------------------+
| ( ) Tiro de Cobertura                    |
|     Defesa de 1 aliado               [i] |
+------------------------------------------+

Escolha 1 do nível 8                  1 de 1
| (o) Muralha II                       [i] |
|     Entra no lugar de Muralha            |
--------------------------------------------
[ Pôr 1 habilidade ]        Escolher depois
```
Os nomes e textos do desenho são exemplo.
- Tocar no cartão marca. "Detalhes" (o [i], com texto para leitor de tela) abre a descrição no próprio cartão, sem janela sobre janela.
- Quantidade 1: tocar em outra troca. Maior que 1: cheio, os outros dizem "Você já escolheu 2. Tire uma para trocar."
- Marcar a anterior faz a evolução aparecer no nível dela; desmarcar tira as duas.
- Só aparecem níveis com escolha aberta. Em rascunho, todos os que têm mais opções que a quantidade, com as escolhidas marcadas.
- Computador: cartões em 2 colunas, mesma ordem.
- Vazio: "Nada para escolher agora." Erro: "Tentar novamente", sem perder o que foi marcado.

**Só para o Mestre**, no fim, fechados:
```
> Mais de Kaymer (9)
> Ver de outras classes
```
"Ver de outras classes" abre uma linha por classe ("Tyler · 14"), e cada classe abre por nível. As gerais e as "Só o Mestre vê" ficam em "Sem classe". Ali não há limite. Só com esse bloco aberto aparece uma busca por nome.

### 3.2 Criação
Passo **Habilidades**, depois de Vantagens. **Só existe se houver escolha de verdade**; senão as iniciais entram sozinhas e a Revisão as lista. "Próximo" sem escolher passa, e a Revisão diz "Falta escolher 1 habilidade. Dá para escolher depois.", com "Escolher".

### 3.3 Onde o jogador vê que falta escolher
1. **Sessão**, no topo: "Escolha 1 habilidade do nível 5" + "Escolher". Com vários níveis: "Você tem 3 habilidades para escolher".
2. **Ficha**, no aviso que já existe ("Habilidade nova disponível"), com o mesmo texto e botão.
3. **Habilidades**, no lugar dos blocos com "Pôr na ficha".

O mesmo cálculo alimenta os três. Ao subir de nível o aviso aparece sozinho, porque a tela já relê quando o nível muda. O Mestre vê "Falta escolher 1 do nível 5" e pode escolher. Sem janela que abre sozinha no meio do jogo.

### 3.4 Novo NPC
```
Habilidades
6 de Kaymer até o nível 12, já escolhidas
Asa Cortante, Vigia, Muralha e mais 3
[ Trocar ]   [ Criar uma ]
```
- "Trocar" abre a peça com tudo marcado e os dois blocos do Mestre. O que está ali é exatamente o que o NPC recebe.
- Sugestão: em cada nível, a evolução do que ele já tem; senão, a primeira na ordem do cadastro.
- Mudar classe ou nível refaz a sugestão e mantém o que o Mestre pôs a mais ou criou.
- NPC que sobe de nível depois recebe a sugestão sozinho. Hoje não recebe nada.

### 3.5 Criar uma
Os quatro campos de hoje e:
```
[desligado] Guardar no jogo para usar em outros NPCs
            Só você vê, até liberar para os jogadores.
```
No cadastro ela aparece com "Só o Mestre vê". Para liberar, é editar e desligar "Só o Mestre vê"; se "Para quem" estiver vazio, a tela pergunta antes, para não ir a todos sem querer. Esconder de novo não tira de quem já tem.

### 3.6 Cadastro de Habilidades
```
[ Buscar por nome ou efeito ]
> Caçador (13)
v Kaymer (13)
    Asa Cortante
    Nível 1 · 2D6
    Vigia
    Nível 1 · +2 em Percepção
    Armamento de Ártemis
    Nível 5 · ataque
> Magia · geral (2)
> Sem classe (1)
```
- Abre com tudo fechado: 26 linhas, não 314. Dentro da classe, em ordem de nível, com o nível em cada linha.
- Buscar abre só os grupos com resultado. Quem está em duas classes aparece nas duas.
- Saem da vista os filtros de classe e nível, que o agrupamento substitui. Tag vai para "Mais filtros", fechado.
- "Nova habilidade" ganha "Para quem" e "Só o Mestre vê".

## 4. Conteúdo: a conta
Há escolha quando o nível tem mais opções que a quantidade: 3 no nível 1, 2 nos outros.

Hoje, no nível 1, 11 classes têm 2 opções, 11 têm 3 e 4 têm 4. No nível 5 todas têm 1. No nível 8, 24 têm 1, o Ceifador tem 2 e o Hydroarcanis, nenhuma.

| Etapa | O que entra | Novas | Resultado |
|---|---|---|---|
| **1. Escolha para todos** | Nível 1: 1 de Combate. Nível 5: 1 de Combate e 1 de Magia. Nível 8: 1 de cada e 1 só do Hydroarcanis | **6** | As 26 classes escolhem nos níveis 1, 5 e 8 |
| **2. LOTE-17 dos magos** | Amostra (11) e o resto (48), já propostos | **59** | Mais níveis com habilidade para os magos. Nenhuma cai no 1, 5 ou 8 |
| **3. Escolha com cara de classe** | Próprias: 18 no nível 1, 26 no 5, 25 no 8 | **69** | 4 opções no nível 1 e 3 nos níveis 5 e 8 |
| **4. Do 11 ao 35** | 1 de Combate e 1 de Magia nos níveis 11, 14, 17, 20, 23, 26, 29, 32 e 35 | **18** | Escolha em todos os níveis comuns |
| | **Total** | **152** | |

- Sem habilidade de grupo, a etapa 1 pediria 63 (11 + 26 + 26) em vez de 6.
- Os níveis próprios dos magos (3, 7, 13...) têm uma só: entram sozinhas.
- Na etapa 4, classe de Spiritia sem habilidade num desses níveis ganha uma escolha a mais. Conferir no balanceamento antes de escrever.
- Conteúdo segue a regra da casa: nasce do documento do dono, amostra antes da massa, depois da estabilidade.

## 5. Perguntas ao dono
1. **No começo da campanha, quantas ele escolhe?** Recomendo **2**: 15 das 26 classes já teriam escolha hoje. Mas mago novo começa com 2, não com 3 ou 4 como agora, e pode ficar sem o ataque inicial se não o escolher. Com **3**, só quatro classes escolhem até chegar conteúdo.
2. **Quem renasce escolhe de novo ao subir?** Recomendo **não**: fica com tudo o que tem e só escolhe onde faltar. Se escolher de novo a cada ciclo, com 5 renascimentos e 4 ascensões ele teria quase todas da classe.

Os pacotes seguem as recomendações. A resposta 1 muda só um número. A 2, se for "sim", pede guardar o ciclo de cada escolha: vira outro pacote.

## 6. Ordem e o que não roda junto

| Pacote | Espera | Não roda junto com |
|---|---|---|
| **BE-139** Para quem é | BE-138, BE-136, BE-137 e BE-17 juntados | os mesmos (`ConfigExportImportService`, `JogoDuplicacaoService`, `Jogo`, `JogoRepository`, `ConteudoProntoRunner`) |
| **BE-140** Escolha por nível | BE-139 | BE-139, BE-17 (`RegrasJogo`, `PartesDoJogo`) |
| **FE-212** Peça e ficha | BE-140 | qualquer pacote em `ficha-detail/` (pacote 3 do ONDE-EDITA) |
| **FE-213** Criação | FE-212, FE-211 | FE-211 (`ficha-form/`) |
| **FE-214** NPC | FE-212, FE-17 | FE-17 (`npcs/`), pacote 5 do ONDE-EDITA |
| **FE-215** Regras e ajuda | BE-140, FE-17 | FE-17 (`regras-config/`, `partes-jogo.service.ts`, `ajuda.textos.ts`) |
| **FE-216** Cadastro agrupado | FE-212, FE-210 | FE-210 (`classes-config/`, `config-api.service.ts`), pacote 2 do ONDE-EDITA |

- FE-213, FE-214, FE-215 e FE-216 podem ser feitos **ao mesmo tempo**: não dividem arquivo. Só o FE-215 mexe em `ajuda.textos.ts`.
- **Publicar BE-140 e FE-215 juntos ou em seguida**: sem o FE-215 o Mestre não tem onde mudar os números. A tela antiga funciona com o servidor novo: as opções somem quando o nível está completo.
- Testes só pela fila `scripts/qa/testar.sh`. Commits em português, sem coautor. Sem push.

---

## PACOTE BE-139 · Para quem é a habilidade: grupos e "só o Mestre vê"
**Objetivo:** uma habilidade pode ser de um grupo de classes e pode ficar escondida dos jogadores.
**Não mudar:** habilidade sem classe e sem grupo serve a todas; quem cria e edita hoje; `disponiveis`; o contrato do `/lote`.
**Repo:** ficha-controlador, worktree nova da junção que tiver BE-138, BE-136, BE-137 e BE-17; branch `feat/be-habilidade-para-quem`.

**Mudanças**
1. `HabilidadeConfig`, colunas novas que aceitam nulo (o banco é atualizado pelo Hibernate):
```java
/** Grupos de classe a que serve, além das classes. */
@Builder.Default
@Convert(converter = ListaTextoConverter.class)
@Column(name = "grupos", columnDefinition = "TEXT")
private List<String> grupos = new ArrayList<>();

/** Só o Mestre vê e entrega. Nulo é falso. */
@Column(name = "so_mestre")
private Boolean soMestre;

/** Sem classe nem grupo, serve a todas. */
public boolean serveA(ClassePersonagem classe) {
    if (classeIds.isEmpty() && grupos.isEmpty()) return true;
    return classe != null && (classeIds.contains(classe.getId())
            || grupos.stream().anyMatch(g -> classe.getGrupos().stream().anyMatch(g::equalsIgnoreCase)));
}
public boolean escondida() { return Boolean.TRUE.equals(soMestre); }
```
   `ListaTextoConverter` já devolve lista vazia para coluna nula.
2. `ClassePersonagem.grupos`: igual, coluna `grupos`. Entra em `CreateClasseRequest`, `UpdateClasseRequest`, `ClasseResponse`, mapper e serviço, com `Tags.limpar`. Ausente mantém, `[]` limpa. **`PacoteRegrasController.emOrdem` monta `ClasseResponse` à mão: incluir o campo.**
3. `HabilidadeConfigRequest`, `UpdateRequest`, `Response` e mapper: `grupos` e `soMestre`. Gravar por `HabilidadeConfigService.ligar`, que já barra o jogador (`SO_O_MESTRE_DEFINE`). Estender a comparação "nada mudou", `copiarProgressao` e `copiarSubRegistros`: habilidade excluída que volta não pode voltar escondida nem liberada por engano.
4. Esconder do jogador. Quem decide é `authz.isMestreNoJogo(jogoId)`, não o papel da conta:
   - `HabilidadeConfigController.listar` sem as escondidas; `buscar`, `atualizar` e `deletar` dão o mesmo 404 de id inexistente.
   - `PacoteRegrasService.montar`: `habilidades.listar(jogoId)` filtrado quando `!mestre`. O pacote já é guardado por papel; liberar muda a versão pelo mesmo evento de hoje.
   - `HabilidadeProgressaoService.daProgressao`: nunca traz escondida.
   - `FichaHabilidadeService.recusarAoJogador`: escondida dá `DE_OUTRO_JOGO`, para não confirmar que existe.
   - Na resposta do jogador, `evoluiDeId` que aponta para escondida vai nulo.
   - A que já está na ficha dele continua na lista da ficha.
5. `FichaHabilidadeService.porPropria`: a criada com `guardarNoJogo` nasce com `.soMestre(true)`.
6. Levar os campos em `ConfigExportImportService` (habilidade e classe; arquivo antigo sem eles importa igual), `JogoDuplicacaoService` e `ExecutoresDeCadastro.manterAusentes`.
7. Conteúdo pronto: `grupos` em `classes-prontas.json` conforme a tabela da seção 2, lido por `DefaultClassesProntasProvider` e usado no jogo novo. Jogos que existem: um passo no `ConteudoProntoRunner`, uma vez por jogo, com marca em `Jogo` no molde de `classesComunsRetiradasEm`. Preenche pelo nome só a classe sem grupo.

**Teste primeiro**
- `HabilidadeProgressaoIntegrationTest`: habilidade do grupo Magia serve ao Tyler e não ao Caçador; classe criada depois com o grupo passa a servir; sem classe e sem grupo serve a todos; "magia" e "Magia" são o mesmo grupo.
- `HabilidadeConfigServiceIntegrationTest`, `ForaDoJogoIntegrationTest` e `PacoteRegrasIntegrationTest`: jogador não vê a escondida na lista, por id, no pacote nem em `disponiveis`; Mestre vê; quem é jogador neste jogo e Mestre em outro não vê; liberar faz aparecer.
- `FichaHabilidadeIntegrationTest`: `guardarNoJogo` nasce escondida; jogador não põe escondida pelo id; a que o Mestre pôs continua na ficha.
- Exportar e importar, e duplicar, mantêm os campos. O passo do conteúdo roda uma vez e não sobrescreve.

**Verificação:** `scripts/qa/testar.sh HabilidadeProgressaoIntegrationTest FichaHabilidadeIntegrationTest HabilidadeConfigServiceIntegrationTest ForaDoJogoIntegrationTest PacoteRegrasIntegrationTest ConfigExportImportServiceIntegrationTest JogoDuplicacaoServiceIntegrationTest ConteudoProntoIntegrationTest JogoPadraoCompletoIntegrationTest VersaoDasRegrasTest`
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes e veredito.

---

## PACOTE BE-140 · Escolher N habilidades por nível
**Objetivo:** o servidor diz o que o personagem pode escolher em cada nível, limita o jogador e escolhe pelo NPC.
**Não mudar:** `SOZINHA`, `MESTRE_ENTREGA`, `por`, `/lote`, habilidade própria, vantagens. Com os dois números em 0, tudo igual a hoje, inclusive o jogador tirar da ficha.
**Repo:** ficha-controlador, sobre o BE-139; branch `feat/be-escolha-de-habilidade`.

**Mudanças**
1. `RegrasJogo`, com `PartesDoJogo`, `PartesDoJogoService`, `AtualizarRegrasJogoRequest`, `RegrasJogoResponse`, `RegrasJogoService`, exportação e duplicação, no molde de `entregaHabilidade`:

| Campo | Coluna | Nulo | Faixa |
|---|---|---|---|
| `habilidadesNoComeco` | `habilidades_no_comeco` | 2 | 0 a 5; 0 = todas |
| `habilidadesPorNivel` | `habilidades_por_nivel` | 1 | 0 a 5; 0 = todas |
| `habilidadesDeQualquerClasse` | `habilidades_de_qualquer_classe` | falso | |

2. `service/EscolhasDeHabilidade.java` (novo), conta pura, sem banco:
```java
public record Opcao(HabilidadeConfig habilidade, boolean escolhida, boolean sugerida, Long precisaDe) {}
/** quantas nulo: todas */
public record Nivel(int nivel, Integer quantas, int faltam, List<Opcao> opcoes) {}
static List<Nivel> montar(List<HabilidadeConfig> doJogo, ClassePersonagem classe, int nivel,
                          List<FichaHabilidade> atuais, PartesDoJogo regras)
```
   - Candidatas: `nivelMinimo` ≤ nível, não escondida, e `serveA(classe)` ou `habilidadesDeQualquerClasse`.
   - `jaPassou`: a mesma conta de `HabilidadeProgressaoService` (o que tem e as anteriores na corrente). `tem(L)` = candidatas do nível L em `jaPassou`.
   - Níveis em ordem crescente. Quantidade: nível 1 usa `habilidadesNoComeco`; os outros, `habilidadesPorNivel`.
   - Evolução sem nenhuma anterior em `jaPassou`: se a anterior ainda pode ser escolhida, vai com `precisaDe` = id dela; senão, se o nível tem opção que não é evolução, não vai; senão, vai livre.
   - `faltam` = menor entre `max(0, quantas − tem)` e as que dá para pegar. Com 0 = todas, as que dá para pegar.
   - `sugerida`: preenche os `faltam` de cada nível, primeiro a evolução do que já tem ou já foi sugerido, depois `ordemExibicao`.
3. Rotas:

| Rota | Quem | Faz |
|---|---|---|
| `GET /api/v1/fichas/{fichaId}/habilidades/escolhas` | quem lê a ficha | `{podeEscolher, podeTrocar, faltam, niveis}` |
| `POST /api/v1/fichas/{fichaId}/habilidades/escolhas` `{habilidadeConfigIds}` (máx. 50) | dono ou Mestre | grava e devolve a mesma resposta |
| `GET /api/jogos/{jogoId}/config/habilidades/escolhas?classeId=&nivel=` | Mestre | os níveis sem ficha, para o NPC novo |

   Cada opção leva `HabilidadeConfigResponse`, `escolhida`, `sugerida` e `precisaDe`. `podeEscolher` segue o `podeAdicionar` de hoje e exige ficha não encerrada. `podeTrocar`: rascunho. Companheiro: `niveis` vazio. Com `SOZINHA`, `MESTRE_ENTREGA` ou os dois números em 0, `faltam` é 0 para o jogador e a tela segue com o que mostra hoje.
4. POST, tudo ou nada, com a trava de `paraMudar`:
   - Rascunho: o pedido é a escolha inteira. Sai da ficha a candidata, vinda da lista do jogo, que não veio; própria, escondida e de outra classe ficam.
   - Fora do rascunho: só acrescenta. Pedido repetido não falha nem duplica.
   - Pôr do menor nível ao maior e, no mesmo nível, pela corrente, refazendo a conta a cada uma. Sem vaga: `"Você já escolheu as do nível %d."`; que não é candidata: as recusas de hoje.
   - Um evento só: "escolheu N habilidades".
5. Fechar os desvios, só para quem não é Mestre, com `JOGADOR_ADICIONA` e a quantidade daquele nível maior que 0:
   - `recusarAoJogador`: sem vaga, a mesma recusa. `disponiveis` só traz as que dá para pegar.
   - `remover`: fora do rascunho, da lista do jogo e com `nivelMinimo`: `"Depois de finalizar, só o Mestre tira uma habilidade escolhida."` Própria continua livre.
6. `HabilidadeProgressaoService.aoAlcancar`, em `JOGADOR_ADICIONA`:
   - NPC que não é companheiro: põe as `sugerida` de `(de, ate]`.
   - Os outros, nível a nível: se as que dá para pegar são no máximo `faltam` **e nenhuma é evolução**, entram sozinhas; senão, nenhuma entra.
   - Quantidade 0: nível 1 entra tudo, os outros não entram, como hoje.
   - Mantém o limite de 50, o nome repetido e nunca derrubar a subida.
   - `ConteudoProntoService` chama isto com `de = 0` em ficha que já existe: conferir que quem já tem a do nível não recebe outra.

**Teste primeiro**
- `EscolhasDeHabilidadeTest`, sem banco: 3 opções e quantidade 2; já tem 1; tem 3 e quantidade 2 dá zero, nunca negativo; os quatro casos de evolução da seção 2; pular do 1 ao 11; corrente em círculo termina; qualquer classe ligado.
- `HabilidadeProgressaoIntegrationTest`: ficha nova com 3 iniciais nasce sem nenhuma e com `faltam` 2; com 2, nascem as 2; subir com uma opção entra sozinha; só evolução não entra e fica aberta; NPC de XP alto recebe as sugeridas; renascido com a do nível 5 não ganha outra; quantidade 0 repete o de hoje.
- `FichaHabilidadeIntegrationTest`: jogador troca no rascunho e não troca depois; não passa do limite pelo POST antigo nem tirando; Mestre tira e a vaga reabre; falha no meio não grava nada; dois pedidos juntos não passam do limite; ficha antiga com mais que a quantidade fica intacta.
- `PartesDoJogoIntegrationTest`: padrões, 0 e 6 (recusado); exportar e duplicar.
- Testes atuais que contam com iniciais entrando sozinhas: ajustar **só** os que têm mais de 2 iniciais, e listar quais na entrega.

**Verificação:** `scripts/qa/testar.sh EscolhasDeHabilidadeTest HabilidadeProgressaoIntegrationTest FichaHabilidadeIntegrationTest PartesDoJogoIntegrationTest ClassesComunsRetiradasIntegrationTest PacoteRegrasIntegrationTest ConfigExportImportServiceIntegrationTest JogoDuplicacaoServiceIntegrationTest ForaDoJogoIntegrationTest`
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes e veredito.

---

## PACOTE FE-212 · A peça de escolher, na ficha
**Objetivo:** jogador e Mestre escolhem na ficha pela mesma peça (3.1, 3.3).
**Não mudar:** habilidade própria do jogador, "Próximas", a escada do detalhe, o uso na Sessão.
**Repo:** ficha-controlador-front-end, worktree nova da junção do momento; branch `feat/fe-escolher-habilidades`.

**Arquivos (só estes, com os specs)**
- `core/models/ficha-habilidade.model.ts`, `core/models/habilidade-config.model.ts` (`grupos?`, `soMestre?`), `core/services/api/ficha-habilidade.service.ts`
- `shared/components/escolher-habilidades/escolher-habilidades.component.ts`, `escolha.ts` e `outras-habilidades.component.ts` (novos)
- `shared/components/habilidade-propria/habilidade-propria.component.ts` (novo)
- `ficha-detail/components/ficha-habilidades/ficha-habilidades.component.ts`, `ficha-detail/ficha-detail.component.ts`

**Mudanças**
1. Serviço, com `semAviso()`: `escolhas(fichaId)`, `escolher(fichaId, ids)`, `porEmLote(fichaId, dto)` e `escolhasDaClasse(jogoId, classeId, nivel)`. **Não tocar em `config-api.service.ts`** (é do FE-210).
2. `escolha.ts`, puro: `alternar(marcadas, opcao, niveis)` (troca quando `quantas` é 1, recusa quando cheio, solta a evolução se a anterior sai), `visiveis(nivel, marcadas)` (esconde a de `precisaDe` não atendido), `total`.
3. `app-escolher-habilidades`. Entradas: `niveis`, `titulo`, `comEssencia`, `modo` (`'completar' | 'trocar'`), `extras` (Mestre), `jogoId`, `jaTem`, `salvando`, `erro`. Saídas: `confirmou` (`{escolhidas, extras}`) e `cancelou`. `p-radiobutton` com quantidade 1, `p-checkbox` com mais; cartão inteiro tocável, 44 px. Não decide regra: usa o que o servidor mandou.
   - `app-outras-habilidades`: os dois blocos do Mestre. Só chama `listHabilidades` e `listClasses` ao abrir. Usa `habilidadesDaClasse` para agrupar por nível. Marcar evolução desmarca a anterior.
4. `app-habilidade-propria`: os quatro campos do diálogo atual, com os mesmos `id`, limites e textos; entrada `comGuardar`, só para o Mestre e só ao criar.
5. `ficha-habilidades`:
   - Com `niveis` que tenham `faltam` > 0: um aviso e "Escolher" no lugar do bloco "Habilidade nova disponível". O bloco continua quando `faltam` é 0 e `disponiveis` não é vazio (quantidade "Todas", `MESTRE_ENTREGA`).
   - A peça abre no `p-dialog` que já existe, tela cheia no celular. Jogador grava por `escolher`.
   - Mestre: `escolhidas` e `extras` num pedido só, `porEmLote` com `soEstas: false`. Havendo troca por evolução, confirmar com "Muralha sai e Muralha II entra."
   - Em rascunho, "Trocar habilidades" abre em `'trocar'`.
   - "Adicionar habilidade": o Mestre abre a peça com `extras`; o jogador abre direto em "Criar a minha". **"Da lista" do jogador fica só se houver habilidade sem nível que sirva a ele**, como hoje.
   - "Tirar da ficha" some para o jogador quando o servidor recusaria; o detalhe diz "Só o Mestre troca depois de finalizar."
   - Detalhe de habilidade que não está em `todas` mas está na ficha: mostrar os dados da ficha em vez de "saiu da lista do jogo".
6. `ficha-detail`: `escolhas` lida junto com `progressao`, com a mesma chave e a mesma proteção contra resposta atrasada. O aviso da aba Ficha passa a usar o texto de 3.3 e ganha um igual no topo da aba Sessão. "Escolher" troca de aba e abre a peça. Falha ao ler: sem aviso novo, tudo como hoje.

**Teste primeiro**
- `escolha.spec.ts`: troca com 1; cheio com 2; anterior marcada mostra a evolução; desmarcar leva as duas.
- `escolher-habilidades.component.spec.ts`: um grupo por nível; nenhum filtro à vista; jogador não vê os blocos do Mestre; abrir "outras classes" é que lê o catálogo; erro mantém as marcas; Tab e espaço marcam.
- `ficha-habilidades.component.spec.ts`: um pedido só com escolhidas e extras; jogador finalizado não vê "Tirar"; quantidade "Todas" mantém a tela de hoje.
- `ficha-detail`: aviso nas duas abas, singular e plural; some após escolher; não aparece em ficha morta.

**Verificação:** `scripts/qa/testar.sh` com os specs acima e `src/app/shared/voltar-fecha/voltar-fecha.cobertura.spec.ts`; lint; `npx tsc --noEmit -p tsconfig.app.json`. 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## PACOTE FE-213 · Escolher habilidades na criação
**Objetivo:** o personagem novo escolhe as iniciais no assistente (3.2).
**Não mudar:** os outros passos, o kit, o que impede finalizar.
**Repo:** ficha-controlador-front-end, sobre FE-211 e FE-212; branch `feat/fe-habilidades-na-criacao`.
**Arquivos:** `ficha-form/ficha-wizard.component.ts`, `ficha-form/steps/step-habilidades/step-habilidades.component.ts` (novo), `ficha-form/steps/step-revisao/step-revisao.component.ts` e os specs.

**Mudanças**
1. `ChavePasso` ganha `'habilidades'`, depois de `'vantagens'`. `chaves` hoje escolhe entre duas listas fixas (`SEM_KIT_PASSOS`, `COM_KIT_PASSOS`): passar a montar a lista com os dois passos opcionais. Há um uso de `SEM_KIT_PASSOS.length` para achar a Revisão (linha ~2311): trocar por `indexOf('revisao')`.
2. O passo existe quando a ficha está em rascunho, a parte HABILIDADES está ligada e algum nível tem mais opções que `quantas`. Ler `escolhas` depois de gravar o passo 1 e a cada troca de classe. O passo que some ou aparece não pode deslocar quem está mais adiante: seguir o que já é feito com Equipamentos.
3. O passo usa `app-escolher-habilidades` em `'trocar'`, sem o rodapé da peça. "Próximo" grava por `escolher` só se mudou. Vazio passa.
4. Revisão: lista as habilidades, "Falta escolher N" e "Escolher", que volta ao passo. Não entra em `textoDoQueFalta`.
5. Falha ao ler as escolhas: o assistente segue sem o passo, e a Revisão diz "Não foi possível carregar as habilidades. Dá para escolher na ficha."

**Teste primeiro:** 3 opções mostra o passo e 2 não mostra; trocar de classe refaz; passar sem escolher finaliza; retomar o rascunho mostra as marcadas; com e sem kit a Revisão é sempre a última; erro não trava.
**Verificação:** `scripts/qa/testar.sh` com os specs de `ficha-form`; lint; tsc; 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## PACOTE FE-214 · Habilidades do NPC já escolhidas
**Objetivo:** o NPC nasce com as habilidades que a tela mostra (3.4, 3.5).
**Não mudar:** trava de pontos, dificuldade, Glória, a ordem dos passos que já existem.
**Repo:** ficha-controlador-front-end, sobre FE-212 e FE-17; branch `feat/fe-habilidades-do-npc`.
**Arquivos:** `features/mestre/pages/npcs/npcs.component.ts`, `features/mestre/pages/npcs/habilidades-do-npc.component.ts` (novo) e os specs.

**Mudanças**
1. `app-habilidades-do-npc`: lê `escolhasDaClasse` quando classe ou nível muda, com a espera de `ESPERA_DOS_VALORES` e descarte da resposta atrasada. Começa com as `sugerida`. Guarda `trocadas` (nulo até o Mestre mexer), `extras` e `criadas`. Mudou classe ou nível: `trocadas` volta a nulo, `extras` e `criadas` ficam. Expõe `pedido()` com `soEstas: true`, `temMudanca()` e `limpar()`.
2. "Trocar" e "Criar uma" ocupam o lugar do formulário: `painel = signal<'escolher' | 'criar' | null>(null)`, formulário com `[hidden]`, `passosNoVoltar(() => (this.painel() ? 1 : 0), () => this.painel.set(null))`. X e Esc com painel aberto voltam ao formulário. O Mestre não tem limite: exceder a quantidade é pelos blocos do fim.
3. Passo `'habilidades'` em `PASSOS`, `Pendencia` e `O_QUE_FALTOU` (`nome: 'as habilidades'`, `sozinho: 'as habilidades não foram gravadas'`), **depois de `gloria` e antes de `completar`**. `gravarGloria` termina em `gravarHabilidades`, que chama `porEmLote` e depois `concluir`. Pular com a parte desligada ou sem as escolhas carregadas. Lista vazia vai: a tela mostrou zero.
4. A falha ao ler não liga `erroConfig`: "Não foi possível carregar as habilidades. O NPC nasce com as sugeridas pela classe.", "Tentar novamente", e a criação segue.
5. `tentarFechar` pergunta quando `temMudanca()`; `abrirDrawer` chama `limpar()`. Nome criado igual a um da lista é recusado no campo. Mais de 50: "São no máximo 50 por ficha".

**Teste primeiro:** nível 12 sem tocar em nada manda as sugeridas, depois da Glória; trocar uma muda o pedido; trocar de classe refaz e mantém a criada; falha no lote não repete a criação do NPC; parte desligada não mostra nem chama; erro ao ler ainda cria.
**Verificação:** `scripts/qa/testar.sh` com `npcs.component.spec.ts` e o spec novo; lint; tsc; 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## PACOTE FE-215 · Regras da escolha
**Objetivo:** o Mestre muda ou desliga a escolha num lugar só (seção 2).
**Não mudar:** as outras regras e "Quem põe na ficha".
**Repo:** ficha-controlador-front-end, sobre o FE-17; branch `feat/fe-regras-da-escolha`.
**Arquivos:** `regras-config/regras-config.component.ts`, `core/services/regras/partes-jogo.service.ts`, `shared/ajuda/ajuda.textos.ts`, `config/config-telas.ts` (só `palavras`: "escolha", "quantas habilidades") e os specs.

**Mudanças**
1. Embaixo de "Quem põe na ficha", só com `JOGADOR_ADICIONA` e com servidor que mande os campos: dois `p-select` ("Todas", 1 a 5) e o interruptor "Só as que combinam com a classe", ligado, que grava o inverso de `habilidadesDeQualquerClasse`.
2. Apoio: "No começo" e "Ao chegar em cada nível com habilidade. Se houver só uma, ela entra sozinha."
3. Aumentar um número ou passar a "Todas" pergunta antes: "Quem já passou desses níveis também ganha a escolha. Nada sai de nenhuma ficha." Diminuir grava direto.
4. Apoio de `JOGADOR_ADICIONA`: "Ele escolhe as dele em cada nível, sem gastar pontos."
5. Textos de ajuda `ficha.habilidades` e `config.habilidade.tela`: explicar a escolha, grupo de classes e "Só o Mestre vê". Nenhuma chave nova.

**Teste primeiro:** padrões 2 e 1; 0 aparece como "Todas"; aumentar pergunta e cancelar volta; some com `SOZINHA`; servidor antigo não mostra; falha volta ao valor anterior.
**Verificação:** `scripts/qa/testar.sh` com `regras-config.component.spec.ts`, `ajuda.textos.spec.ts` e o spec de `config-sidebar`; lint; tsc; 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## PACOTE FE-216 · Cadastro de Habilidades por classe e nível
**Objetivo:** o Mestre acha pela classe e diz para quem é cada habilidade (3.5, 3.6).
**Não mudar:** detalhe, excluir, Badalares, "Trazer habilidades prontas", as outras telas que usam a tabela comum e o agrupar por tag delas.
**Repo:** ficha-controlador-front-end, sobre FE-210 e FE-212; branch `feat/fe-habilidades-agrupadas`.
**Arquivos:** `configs/habilidades-config/habilidades-config.component.ts` e `por-classe.ts` (novo); `configs/classes-config/classes-config.component.ts` (só o campo "Grupos" na aba Nome e descrição); `core/models/config.models.ts` (`grupos?` na classe); `shared/components/detalhe/detalhe-habilidade.ts` e os specs.

**Mudanças**
1. `por-classe.ts`, puro: `porClasse(habilidades, classes, abertos, busca)` devolve as linhas que `app-base-config-table` já aceita em `[grupos]` (`CabecalhoDeGrupo`, com `chaveDaLinha` única: a mesma habilidade em duas classes não pode repetir a chave). Ordem: classes na ordem do jogo, "<Grupo> · geral", "Sem classe", "Classe excluída". Dentro, por nível e `ordemExibicao`.
   - **O nível é a coluna "Nível", não um segundo cabeçalho**: a tabela comum só tem um nível de grupo. No celular ele abre a linha de apoio: "Nível 5 · 2D6". Se a tabela não permitir isso sem mudança nela, PARE e reporte.
2. Fechados por padrão. Com busca, só os grupos com resultado, abertos. Depois de salvar, o grupo da habilidade fica aberto.
3. Saem `filtroClasse`, `filtroNivel` e o botão "Agrupar por tag" **desta tela**. O filtro de tag fica em "Mais filtros", fechado, e diz quantos estão ativos.
4. Formulário: "Classes" vira **"Para quem"**, um `p-multiselect` com `[group]="true"` ("Grupos", "Classes"), que grava em `grupos` e `classeIds`. Apoio: "Vazio: qualquer classe." Interruptor "Só o Mestre vê".
5. Liberar é desligar "Só o Mestre vê" no formulário. Ao salvar sem classe nem grupo, perguntar: "Todos os personagens vão poder escolhê-la." com "Liberar para todos" e "Escolher para quem". Na lista, o apoio diz "Só o Mestre vê". Sem ação nova na tabela comum.
6. Detalhe: linha "Grupos" e "Só o Mestre vê".
7. Classe: campo "Grupos" com `app-campo-tags`, sugestões dos grupos do jogo.
8. **Todo PUT de habilidade manda ou omite os campos novos de propósito.** `corpoDoPut` (`habilidades-da-classe.ts`) omite: ausente mantém. Ela recusa `classeIds` vazio; conferir que habilidade só de grupo não passa por ali.

**Teste primeiro:** 314 em 26 classes desenha 26 cabeçalhos e nenhuma linha; busca abre só os grupos certos; em duas classes aparece nas duas e conta uma vez no total; "Magia" grava em `grupos` e "Tyler" em `classeIds`; liberar sem destino pergunta, e "Escolher para quem" não grava; as outras telas da tabela comum passam sem editar spec.
**Verificação:** `scripts/qa/testar.sh` com os specs de `habilidades-config`, `classes-config`, `base-config-table` e `detalhe-habilidade`; lint; tsc; 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte. Não improvise.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## 7. Fora dos pacotes, para o Orquestrador decidir
- **O jogador pode criar, editar e apagar habilidades do cadastro do jogo** pela rota (ele só não muda classe, nível e evolução). É de propósito no código, mas permite reescrever o texto de uma habilidade de todos. Não foi mudado.
- **"Criar a minha" continua livre** para o jogador e não conta na escolha.
- Aviso no Painel do Mestre de quem ainda não escolheu.
