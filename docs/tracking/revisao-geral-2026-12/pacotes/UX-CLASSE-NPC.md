# UX-CLASSE-NPC · Habilidades do NPC e edição de Classe e Raça

Lido em `fix/fe-juncao-13` (e1851d4e) e `wt-be-juncao` (c3d012b2). Só leitura de código: nada foi aberto na tela nem rodado.

## 1. Diagnóstico

### A. Habilidades do NPC
1. **O NPC de nível alto nasce só com as iniciais.** A tela cria o NPC no nível 1 e depois dá o XP (`npcs.component.ts`, `salvar` e `gravarXp`). No servidor, com a regra padrão do jogo (`JOGADOR_ADICIONA`), `HabilidadeProgressaoService.aoAlcancar` só entrega ao partir do nível 0; na subida 1 → 12 ele sai sem fazer nada. O jogador depois põe as dele; NPC não tem jogador, então ninguém põe.
2. O resultado muda com a regra do jogo, sem a tela dizer: `SOZINHA` entrega tudo até o nível; `MESTRE_ENTREGA` não entrega nenhuma.
3. A criação não cita habilidade. Na ficha, "Adicionar habilidade" põe uma por vez, num select com as 314, com busca só por nome.
4. A habilidade criada para um NPC fica só nele. Para repetir em outro, digita-se tudo de novo.

### B. Editar a classe
1. **O que a classe dá num nível está em três seções** (Habilidades, Pontos, Vantagens), e o bônus por nível numa quarta. Todas vêm fechadas. Não há onde ler "no nível 5 ela ganha isto".
2. **Duas regras de gravar na mesma janela.** "Salvar alterações" só grava nome, descrição e ordem. O resto grava em "Adicionar", "Mudar nível", "Salvar nível" ou "Salvar dinheiro inicial". Tanto que existe um aviso só para "Ficou sem adicionar".
3. **Nome e descrição mudados se perdem calados ao fechar:** `pendencias()` olha as seções e não o formulário principal.
4. **Bônus e aptidão não se editam:** só dá para apagar e pôr de novo. Vantagem também não troca de nível. Faltam as rotas de editar bônus.
5. Nomes trocados: a seção "Vantagens iniciais" tem dentro o título "Vantagens concedidas por nível". Cada seção repete o próprio título.
6. O formulário de adicionar fica sempre aberto embaixo de cada lista: no celular, são cinco formulários na mesma rolagem.

Raças têm os mesmos problemas 1 a 6 (sem habilidades, com atributos, classes permitidas e aparência). **O desenho serve às duas.**

## 2. Desenho

### A1. Novo NPC, seção Habilidades
Entra depois de Atributos e Glória, antes de "Mais detalhes". Some se a parte Habilidades estiver desligada no jogo.

Celular (390 px), uma coluna:
```
Habilidades · 6                              (?)
[ligado] Dar as da classe até o nível 12
         Kaymer: 5 habilidades

  Corte de Vidro                       [Tirar]
  Nível 1 · 2 de essência · 2D6
  Muralha II                           [Tirar]
  Nível 8 · entra no lugar de Muralha
  Sopro Gelado                         [Tirar]
  De Tyler · nível 5
  Grito do Capitão                     [Tirar]
  Só deste NPC

[ Escolher outras ]   [ Criar uma ]
```
- O interruptor nasce **ligado**. Trocar classe ou nível refaz a parte da classe; o que foi escolhido ou criado à mão fica.
- O que foi tirado à mão continua fora ao mudar o nível; trocar de classe esquece essas retiradas.
- **O que está na lista é exatamente o que o NPC recebe**, qualquer que seja a regra de entrega do jogo.
- Computador: a mesma seção na largura toda da janela, lista em 2 colunas.
- Com mais de 8 linhas, mostra 5 e "Ver todas (12)".

### A2. Escolher outras (a mesma peça na criação e na ficha)
Não é janela sobre janela: ocupa o lugar do formulário, com "Voltar" no topo. O voltar do celular desfaz só esse passo.
```
< Escolher habilidades
[ Buscar por nome ou efeito            ]
[ Classe: Kaymer  v ] [ Até o nível 12 v ]
[ Tipo: todos     v ]
14 habilidades              [Marcar todas]

[x] Corte de Vidro
    Nível 1 · 2 de essência · 2D6
[ ] Muralha
    Nível 1 · defesa
 -  Passo Leve
    Já está na ficha
------------------------------------------
[ Pôr 3 habilidades ]            Cancelar
```
- Abre filtrada na classe e no nível do personagem; limpar o filtro mostra as de todas as classes.
- "Tipo" são as tags que já existem (ataque, defesa, cura, área...). Não há campo novo.
- "Marcar todas" marca só as que estão na lista filtrada.
- De uma evolução fica uma só: marcar "Muralha II" desmarca "Muralha", e a linha diz "entra no lugar de Muralha".
- Computador: filtros numa linha e lista em 2 colunas.

### A3. Criar uma
Os quatro campos de hoje (nome, dano ou efeito, custo, descrição) e:
```
[desligado] Guardar no jogo para usar em outros NPCs
            Os jogadores também vão poder vê-la e escolhê-la.
[ Criar habilidade ]                Cancelar
```

### A4. Ficha pronta, Habilidades > Adicionar habilidade
Para o Mestre, "Da lista" passa a ser a peça A2 (várias de uma vez) e "Criar a minha" ganha o "Guardar no jogo". Para dar as da classe até o nível: abrir, "Marcar todas", "Pôr". Para o jogador, nada muda.

### B1. Editar classe: quatro abas no lugar de nove seções
A janela continua (é ela que segura a lista, o detalhe e o voltar), com abas:

| Aba | Classe | Raça |
|---|---|---|
| **Por nível** (abre nela) | habilidades, vantagens, pontos | vantagens, pontos |
| **Sempre** | bônus por nível, aptidões | atributos, classes permitidas |
| **Começa com** | equipamento, dinheiro | equipamento, dinheiro |
| **Nome e descrição** | nome, descrição, ordem | nome, descrição, imagem, aparência, ordem |

Uma regra só, escrita no topo das três primeiras: **"O que você põe, muda ou tira aqui já fica salvo."** Nelas o rodapé tem só "Fechar". "Salvar nome e descrição" aparece só na última aba. Dinheiro e aparência continuam com o botão deles.

### B2. Aba Por nível
Celular:
```
Kaymer
[Por nível] [Sempre] [Começa com] [Nome...]
O que você põe, muda ou tira aqui já fica salvo.

Em todo nível: +1 B.B.A, +0,5 Bloqueio   Mudar

Nível 1
  Corte de Vidro                     [Ações]
  Habilidade · 2 de essência · 2D6
  Visão no Escuro                    [Ações]
  Vantagem
  +2 de atributo                     [Ações]
  Pontos
Nível 5
  Muralha                            [Ações]
  Habilidade · Defesa
Sem nível: o Mestre entrega
  Juramento                          [Ações]
2 habilidades valem para qualquer classe.
------------------------------------------
[ Adicionar ]                       Fechar
```
Computador: tabela, uma linha por nível, colunas **Nível · Habilidades · Vantagens · Pontos**, "Adicionar" acima dela. Só aparecem níveis em que a classe dá algo.

- **Ações:** "Mudar nível" (ou "Mudar pontos") e, por último, "Tirar", que confirma como hoje.
- **Adicionar** ocupa o lugar da lista: primeiro "O quê" (Habilidade, Vantagem, Pontos), depois o nível e a escolha com busca. Botão "Pôr no nível 5". Em Habilidade, também "Criar nova".
- "Mudar", na linha "Em todo nível", leva à aba Sempre. Em Raça essa linha não existe.
- Vazia: "Esta classe ainda não dá nada por nível." + "Adicionar".

### B3. Aba Sempre
Lista com o valor e "Ações": **Mudar valor**, Tirar. "Adicionar bônus" e "Adicionar aptidão" abrem o formulário no lugar da lista, com o exemplo de hoje ("Exemplo no nível 5: +5").

### B4. Classe nova
Só nome, descrição e ordem, com "Criar classe" e "Salvar e criar outro". Criada, abre em "Por nível" (hoje abre os bônus).

## 3. O que fica igual
- A regra de entrega de habilidades do jogo, a subida de nível, a troca de classe e tudo o que vale para personagem de jogador.
- Trava de pontos, dificuldade, tabela de valores, Glória e a ordem de gravação do NPC; entra um passo só.
- Os avisos de habilidade na classe: "Muda também para...", evolução, nível recusado e a pergunta de apagar do jogo quando só esta classe usa.
- A lista de Classes e de Raças, a gaveta de detalhe, reordenar, excluir, a tela de Habilidades e os componentes de equipamento e de dinheiro.
- O limite de 50 habilidades por ficha.

## 4. Pergunta ao dono (regra da mesa)
**Habilidade de NPC guardada no jogo: os jogadores podem vê-la e escolhê-la?**
Hoje toda habilidade do cadastro aparece para eles, e a sem classe serve a qualquer personagem. Os pacotes seguem assim, com o aviso escrito no botão. Se a resposta for "só o Mestre", é preciso um campo novo no servidor: vira outro pacote e não trava estes.

## 5. Ordem e conflitos
- **BE-138 sobe antes** de FE-209 e FE-210. As duas telas podem ser construídas em paralelo: não dividem arquivo.
- **FE-209 só começa depois de `feat/fe-balanceamento` (FE-17) ser juntada:** ela tem mudanças ainda não gravadas em `npcs.component.ts`, no spec dele e em `ajuda.textos.ts`.
- Os números BE-138, FE-209 e FE-210 são sugestão; conferir no REGISTRO.
- `achados/ONDE-EDITA.md` ainda não existia ao fechar este pacote. Se a varredura trouxer achado em NPC, Classes ou Raças, comparar antes de construir.
- Testes só pela fila `scripts/qa/testar.sh`. Commits em português, sem coautor. Sem push.

---

## PACOTE BE-138 · Várias habilidades de uma vez e editar bônus
**Objetivo:** o Mestre grava num pedido só as habilidades de uma ficha e muda o valor de um bônus sem apagar.
**Não mudar:** `aoAlcancar`, `por`, `disponiveis`, as rotas atuais e as recusas ao jogador.
**Repo:** ficha-controlador, worktree nova a partir de `ensaio-13` (o que está no ar), branch `feat/be-habilidades-em-lote`.

**Mudanças**
1. `dto/request/HabilidadesEmLoteRequest.java` (novo):
```java
public record HabilidadesEmLoteRequest(
        @NotNull @Size(max = 50) List<@NotNull Long> habilidadeConfigIds,
        @NotNull @Size(max = 50) List<@NotNull @Valid Propria> proprias,
        /** Tira da ficha as da lista do jogo que não vieram; as próprias nunca saem. */
        boolean soEstas) {
    public record Propria(
            @NotBlank @Size(max = 100) String nome,
            @Size(max = 500) String danoEfeito,
            @Size(max = 1000) String descricao,
            @Min(value = 0, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            @Max(value = ValidationMessages.Limites.CUSTO_ESSENCIA_MAX, message = ValidationMessages.Habilidade.CUSTO_ESSENCIA_FAIXA)
            Integer custoEssencia,
            boolean guardarNoJogo) {}
}
```
2. `FichaHabilidadeService.porEmLote(Long fichaId, HabilidadesEmLoteRequest)`, `@Transactional`, devolve a lista final da ficha. Tudo ou nada, nesta ordem:
   1. `paraMudar(fichaId)`; se `!authz.isMestreNoJogo(jogoId)`, `ForbiddenException`.
   2. Ids sem repetição. Cada um precisa ser do jogo, senão `DE_OUTRO_JOGO`.
   3. Com `soEstas`: apagar (`delete()` + `save`) as linhas da lista do jogo cujo id não veio. **Fica** a que é anterior, na `corrente`, de uma pedida: ela será trocada pela evolução.
   4. Pôr as que faltam, da menor para a maior `HabilidadeProgressaoService.corrente(config).size()`, usando `porDaLista`. Pular a que a ficha já tem. Reler `atuais` depois de cada uma. Vindo a anterior e a evolução no mesmo pedido, sobra a evolução.
   5. Próprias: pular a que a ficha já tem pelo nome, sem diferenciar maiúscula (repetir o pedido não duplica). Sem `guardarNoJogo`: `criarPropria`. Com ele: criar `HabilidadeConfig` por `HabilidadeConfigService.criar` (jogo da ficha, sem classe, sem nível, ordem 0) e pôr por `porDaLista`. Nome que já existe no jogo dá o 409 de hoje e nada é gravado.
   6. Um evento só: "pôs N habilidades"; nenhum se nada mudou.
   - `HabilidadeConfigService` não depende de serviço de ficha: não há círculo.
3. `FichaHabilidadeController`: `@PostMapping("/lote")`, `@PreAuthorize("hasRole('MESTRE')")`, 200 com `List<FichaHabilidadeResponse>`.
4. Editar valor, no molde do adicionar e do remover de cada um (mesma conferência de dono, `recalculoFichas.recalcular` e `eventos.regras`):

| Rota | Corpo | Método |
|---|---|---|
| `PUT /api/v1/configuracoes/classes/{id}/bonus/{bonusId}` | `{valorPorNivel}` | `ClasseConfiguracaoService.mudarBonus`; zero recusado com o texto de hoje |
| `PUT /api/v1/configuracoes/classes/{id}/aptidao-bonus/{aptidaoBonusId}` | `{bonus}` | `ClasseConfiguracaoService.mudarAptidaoBonus` |
| `PUT /api/v1/configuracoes/racas/{id}/bonus-atributos/{bonusAtributoId}` | `{bonus}` | `RacaConfiguracaoService.mudarBonusAtributo` |

   Corpos: `ValorPorNivelRequest(@NotNull BigDecimal valorPorNivel)` e `ValorBonusRequest(@NotNull Integer bonus)`. Autorização igual à do POST da mesma coleção.

**Testes primeiro**
- `HabilidadeProgressaoIntegrationTest`: dado NPC no nível 12 com `JOGADOR_ADICIONA`, quando o lote manda as da classe até 12 com `soEstas`, então a ficha tem exatamente essas. O mesmo com `SOZINHA` e uma de fora: a de fora sai. Anterior e evolução juntas: fica a evolução, com `anteriores`. Pedido repetido não duplica nem falha.
- `FichaHabilidadeIntegrationTest`: jogador recebe 403; id de outro jogo não grava nenhuma; passar de 50 não grava nenhuma; `guardarNoJogo` cria no cadastro e liga à ficha; nome já existente no jogo dá 409 e nada muda; sem `soEstas` nada sai; própria nunca sai.
- `ClasseSubRecursosIntegrationTest` e `RacaSubResourcesIntegrationTest`: mudar o valor recalcula a ficha; aptidão de 3 para 5 e de 3 para 0 chega à ficha; bônus de outra classe é recusado; zero em bônus por nível é recusado.

**Verificação:** `scripts/qa/testar.sh HabilidadeProgressaoIntegrationTest FichaHabilidadeIntegrationTest ClasseSubRecursosIntegrationTest RacaSubResourcesIntegrationTest ForaDoJogoIntegrationTest`
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte.
**Entrega:** hash, diff --stat, saída dos testes e veredito.

---

## PACOTE FE-209 · Habilidades na criação e na ficha do NPC
**Objetivo:** o NPC nasce com as habilidades que o Mestre vê na lista, e a ficha aceita várias de uma vez (A1 a A4).
**Não mudar:** o diálogo do jogador na ficha; trava de pontos, dificuldade, Glória; a ordem dos passos que já existem. `habilidades-da-classe.ts`, `escada-habilidade.ts` e `config-api.service.ts` só se importam: são do FE-210 ou de outras telas.
**Repo:** ficha-controlador-front-end, worktree nova a partir da junção que já tiver o FE-17, branch `feat/fe-habilidades-do-npc`.

**Arquivos (só estes, com os specs)**
- `core/calculo/habilidades-do-npc.ts` (novo)
- `shared/components/escolher-habilidades/escolher-habilidades.component.ts` (novo)
- `shared/components/habilidade-propria/habilidade-propria.component.ts` (novo)
- `features/mestre/pages/npcs/habilidades-do-npc.component.ts` (novo)
- `features/mestre/pages/npcs/npcs.component.ts`
- `features/jogador/pages/ficha-detail/components/ficha-habilidades/ficha-habilidades.component.ts`
- `core/services/api/ficha-habilidade.service.ts`, `core/models/ficha-habilidade.model.ts`
- `shared/ajuda/ajuda.textos.ts`: só a chave nova `npc.habilidades`

**Mudanças**
1. `habilidades-do-npc.ts`, funções puras:
   - `daClasseAteNivel(todas, classeId, nivel)`: a mesma regra de `disponiveis` no servidor: `nivelMinimo` preenchido e ≤ nível, `classeIds` vazio ou com a classe, e só a mais alta de cada corrente de `evoluiDeId`. Sem classe, só as de `classeIds` vazio.
   - `semAnteriores(ids, todas)`: tira a que é anterior de outra escolhida.
   - `listaFinal({ligado, daClasse, tiradas, escolhidas}, todas)`: (da classe − tiradas) + escolhidas, passando por `semAnteriores`.
   - Todas param em corrente que dá a volta (guardar os ids vistos).
2. `FichaHabilidadeService.porEmLote(fichaId, dto)`: `POST .../habilidades/lote`, com `semAviso()`. Tipos no model, iguais aos do BE-138.
3. `app-escolher-habilidades` (A2). Entradas: `catalogo`, `classes`, `classeId`, `nivel`, `jaTem` (ids), `comEssencia`. Saídas: `confirmou` (ids) e `cancelou`. Busca com `comparavel`; tipo com `tagsUsadas` e `temTodas` num `p-multiselect`; `p-checkbox` por linha, linha inteira tocável, mínimo de 44 px. "Marcar todas" não marca as de `jaTem`. "Pôr N habilidades" desabilitado em zero, com "Escolha ao menos uma."
4. `app-habilidade-propria` (A3): os quatro campos tirados do diálogo atual da ficha, com os mesmos `id`, limites e textos; entrada `comGuardar`. O diálogo da ficha passa a usá-lo; para o jogador e na edição, `comGuardar` é falso.
5. `app-habilidades-do-npc` (A1): guarda `ligado`, `tiradas`, `escolhidas` e `criadas`. Entradas: catálogo, classes, `classeId`, `nivel`, `comEssencia`. Expõe `pedido()` com `soEstas: true`, `temMudanca()` e `limpar()`. Nome criado igual a um da lista final é recusado no campo. Mais de 50 no total: diz "São no máximo 50 por ficha" e trava o criar.
6. `npcs.component.ts`:
   - Ler `listHabilidades` junto das outras listas, **fora** do `ou(...)`: a falha não liga `erroConfig`. A seção mostra "Não foi possível carregar as habilidades. O NPC vai nascer com as que o jogo entrega sozinho." com "Tentar novamente", a criação segue e o passo é pulado.
   - `painel = signal<'escolher' | 'criar' | null>(null)`. Com painel aberto, o formulário fica com `[hidden]` (não se destrói), e cabeçalho e rodapé trocam. `passosNoVoltar(() => (this.painel() ? 1 : 0), () => this.painel.set(null))` no construtor. X e Esc com painel aberto voltam ao formulário.
   - Passo novo `'habilidades'` em `PASSOS`, `Pendencia` e `O_QUE_FALTOU` (`nome: 'as habilidades'`, `sozinho: 'as habilidades não foram gravadas'`), **depois de `gloria` e antes de `completar`**. `gravarGloria` termina em `gravarHabilidades`, que chama `porEmLote` e depois `concluir`. Pular quando a parte HABILIDADES estiver desligada ou o catálogo não tiver carregado. Lista vazia **vai**: a tela mostrou zero.
   - `tentarFechar` também pergunta quando `temMudanca()`. `abrirDrawer` chama `limpar()`.
   - Com falha neste passo ou antes dele, a seção continua editável; gravado o passo, trava.
7. `ficha-habilidades.component.ts` (A4): com `isMestre()`, "Da lista" mostra `app-escolher-habilidades` e grava por `porEmLote` com `soEstas: false`; "Criar" com `guardarNoJogo` ligado também vai por ele, e desligado usa o `criar` de hoje. Com evolução, a confirmação lista as trocas: "Muralha sai e Muralha II entra."

**Testes primeiro**
- `habilidades-do-npc.spec.ts`: dado classe com níveis 1, 5, 8 (evolui da 1) e 14, quando nível 12, então vêm 5 e 8; sem nível fica fora; a de qualquer classe entra; corrente em círculo termina.
- `npcs.component.spec.ts`: nível 12 e tudo padrão manda no lote as da classe, depois da Glória e antes de concluir; tirar uma a deixa fora do pedido; trocar de classe refaz e mantém a escolhida à mão; desligar o interruptor manda só as escolhidas; falha no lote não repete o POST do NPC; parte desligada não mostra a seção nem chama; catálogo com erro ainda cria.
- `escolher-habilidades.component.spec.ts`: filtros somados; "Marcar todas" respeita filtro e `jaTem`; evolução desmarca a anterior.
- `ficha-habilidades.component.spec.ts`: Mestre põe três num pedido só; jogador continua com o select e o POST de um. Os testes atuais do jogador passam **sem edição**.

**Verificação:** `scripts/qa/testar.sh` com os quatro specs acima, mais `src/app/shared/ajuda/ajuda.textos.spec.ts`; lint e `npx tsc --noEmit -p tsconfig.app.json`. Olhar em 390 e 1440 px, claro e escuro.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## PACOTE FE-210 · Classe e Raça em quatro abas, com tudo por nível num lugar
**Objetivo:** o Mestre lê e muda numa aba só o que a classe ou a raça dá em cada nível (B1 a B4).
**Não mudar:** lista, detalhe, reordenar, excluir; `classe-equip-inicial` e `dinheiro-inicial`; os avisos de habilidade; a proteção contra resposta atrasada (`guardaDoEnvio`) e contra toque duplo. Não tocar em `ajuda.textos.ts`: usar as chaves `config.classe.*` e `config.raca.*` que já existem.
**Repo:** ficha-controlador-front-end, worktree nova a partir da mesma junção, branch `feat/fe-classe-por-nivel`.

**Arquivos (só estes, com os specs)**
- `configs/classes-config/por-nivel/por-nivel.ts` e `por-nivel.component.ts` (novos)
- `configs/classes-config/sempre/lista-de-valores.component.ts` (novo)
- `configs/classes-config/classe-habilidades/`: o componente vira `habilidades-da-classe.service.ts`
- `configs/classes-config/pontos-nivel/`: sai, absorvido por `por-nivel`
- `configs/classes-config/classes-config.component.ts`, `configs/classes-config/resumo-config.ts`
- `configs/racas-config/racas-config.component.ts`
- `core/services/api/config-api.service.ts`: só os três PUT do BE-138
- `features/mestre/pages/config/config-troca-de-jogo.spec.ts`: importa ou cita `pontos-nivel`; ajustar sem perder o caso

**Mudanças**
1. `por-nivel.ts`, puro:
```ts
export type TipoDeGanho = 'HABILIDADE' | 'VANTAGEM' | 'PONTOS';
/** nivel nulo: "Sem nível: o Mestre entrega" */
export interface Ganho { tipo: TipoDeGanho; id: number; nivel: number | null; nome: string; apoio: string; }
export interface NivelComGanhos { nivel: number | null; ganhos: Ganho[]; }
/** Níveis em ordem, o sem nível no fim; dentro do nível: habilidade, vantagem, pontos */
export function porNivel(ganhos: Ganho[]): NivelComGanhos[];
```
   Pontos viram um ganho só: "+2 de atributo, +1 de vantagem". Nível com pontos 0 e 0 também aparece ("Sem pontos a mais"), para poder ser tirado.
2. `app-por-nivel` só desenha e pergunta; quem grava é a tela. Entradas: `ganhos`, `tipos` (raça e jogo sem habilidades não têm HABILIDADE), `opcoes` por tipo, `emTodoNivel` (texto), `rodape` (a frase das de qualquer classe), `carregando`, `erro`, `gravando`, `recusa`. Saídas: `por`, `mudar`, `tirar`, `criarNova`, `irParaSempre`, `tentarNovamente`. Celular (`TelaCelular`): lista por nível; computador: `p-table`. O formulário ocupa o lugar da lista, com `passosNoVoltar`. Expõe `temPendencia()`: formulário aberto com algo mudado.
3. `HabilidadesDaClasse` (serviço, em `providers` da tela de Classes): leva de `ClasseHabilidadesComponent`, **sem mudar regra nem texto**, `carregar`, `mudarNivel`, `tirar`, `adicionar`, `criarNova`, `avisoDeOutras`, `recusar`, `perguntarSe`, `gravar` e `enviar`. O `classe-habilidades.component.spec.ts` é portado para o serviço com **todas** as asserções. `app-habilidades-config [novaNaClasse]` passa a ser desenhado pela tela de Classes.
4. Gravar, por tipo:
   - Habilidade: pelo serviço acima.
   - Pontos: POST, PUT e DELETE de hoje. Pôr pontos num nível que já tem abre a edição dele.
   - Vantagem, mudar nível: não há PUT. **Pôr no nível novo e só depois tirar do antigo.** Se o segundo falhar, reler e avisar: "Ficou nos dois níveis. Tire a do nível 3."
5. `app-lista-de-valores` (B3): linhas com nome, valor e "Ações", mais o formulário de adicionar. Serve bônus por nível (passo 0,5, exemplo no nível 5, fórmula), aptidões e atributos da raça. "Mudar valor" usa os PUT novos: `updateClasseBonus`, `updateClasseAptidaoBonus`, `updateRacaBonusAtributo`. Valor apagado não é gravado. Classes permitidas da raça seguem como lista simples nessa aba.
6. `classes-config` e `racas-config`: `p-tabs` com `[(value)]="aba"` no lugar dos `p-fieldset`, no molde de `itens-config`. Abrir em edição começa em `'nivel'`; novo registro mostra só o formulário, sem abas; depois de criar, vai para `'nivel'`. Rodapé conforme B1. As abas ficam montadas ao trocar: o que foi digitado não some. Aptidões desligadas no jogo continuam escondidas.
7. `pendencias()`: trocar `secao` pela aba e incluir **`form.dirty`** ("Nome e descrição"). Ao fechar com pendência, abrir a aba da primeira e perguntar como hoje. `loadData` depois de uma gravação não pode limpar o `dirty` do nome ainda não salvo.
8. `resumo-config.ts`: ajustar textos a "aba" e aos botões novos; manter `comSinal`, `resumir` e o resumo da lista.

**Testes primeiro**
- `por-nivel.spec.ts`: dado habilidade no 5, vantagem no 1 e pontos no 5, então nível 1 e nível 5 em ordem, com habilidade antes de pontos; sem nível por último.
- `classes-config.tela.spec.ts`: abrir a classe já mostra os três tipos no nível certo, sem outro toque; mudar o nome e fechar pergunta antes; mudar um bônus usa PUT e não apaga; mudar o nível da vantagem põe antes de tirar, e a falha no segundo avisa; em "Por nível" não há botão Salvar.
- `racas-config.tela.spec.ts`: a mesma aba, sem habilidades; atributo muda por PUT.
- Os testes que falam de seção recolhida, de legenda com contagem e de `app-pontos-nivel` são **reescritos para a aba equivalente**. Os de resposta lenta, toque duplo, jogo trocado, "Salvar e criar outro", imagem, aparência e cadastro vazio mantêm as asserções. Listar na entrega cada teste apagado e onde ficou coberto.

**Verificação:** `scripts/qa/testar.sh` com os specs das pastas `classes-config` e `racas-config`, `config-troca-de-jogo.spec.ts` e `src/app/shared/components/detalhe/detalhe-classe.spec.ts`; lint e `npx tsc --noEmit -p tsconfig.app.json`. Olhar em 390 e 1440 px, claro e escuro, sem rolagem lateral nas abas.
**Pronto quando:** testes verdes e jev gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte.
**Entrega:** hash, diff --stat, saída dos testes, veredito e prints.

---

## 6. Modelo sugerido
BE-138: Sonnet. FE-209 e FE-210: Sonnet ou Codex high; são grandes demais para o Codex low. Revisão do FE-210 por Opus: reescreve duas telas com muitos testes.

## 7. Sugestões, fora dos pacotes
- Dar ao jogador a mesma peça de escolher várias habilidades.
- "Guardar no jogo" para habilidade que já existe só num NPC.
- Escolher habilidades também no companheiro.
