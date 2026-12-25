# Pergaminho · FE-38 títulos na tela

Branch `fix/fe-titulos` (worktree `wt-fe-titulos`), sem push, sobre `201dffd`. Árvore limpa.
- `aee7e6f` feat(titulos): o Mestre dá títulos e o dono escolhe qual aparece junto do nome
- `ffad860` fix(titulos): a lista do jogador mostra o título de um NPC na hora
- `bf9640e` fix(titulos): no celular o tipo da vantagem é escolhido numa lista

## Antes de integrar
1. **Servidor: `fix/be-titulos` e `fix/be-npc-visivel` conflitam** (`FichaController.java`, `FichaResponse.java`).
   Na junção, `soNomeEImagem()` precisa levar o `titulo`, senão o NPC travado perde o título.
   Com o `a458094e` sozinho, o jogador que abre o NPC travado vê "Ficha indisponível".
2. **`setupInsolitusEffect` só existe no `fix/revisao-geral` antigo.** Aqui já é `setupTipoEffect`, e o defeito não
   acontece. Na integração, fica o `setupTipoEffect`. Os testes novos passam no código atual; o vermelho foi
   provado recolocando temporariamente um efeito que troca Título por Vantagem.
3. **AJUDA.md (repo do back) sem a chave `ficha.titulos`.** Não editei. A cópia das chaves no spec do front já tem.
   Texto: "Apelidos que o Mestre dá ao personagem pelo que ele fez. Você escolhe qual aparece junto do nome."
   Exemplo: "Aldric, o Matador de Dragões."

## Checks
- 19 specs tocados, uma execução: 627/627 (antes do último commit, que só mexeu no template do tipo).
  Depois dele: 9 specs alterados, 260/260; tsc 0; eslint 0 erros (77 avisos); ng build 0. Suíte geral não rodei.
- Vermelho antes: `pergaminho-vermelho.log`, `-vermelho2.log`, `-vermelho3.log`.
  A troca por `p-select` no celular foi medida no navegador, sem spec.
- `jev-decide gate`: COMPLETE conf=0.96, scope_creep=0.44, security=0.12.
- `jev-gate`: **DECISAO=RETRY REVISAO=OPUS RISCOS=permissao**. Com critérios um por linha nenhum ficou "SEM PROVA"
  (0,61 a 0,76). Deu testes_falharam 0,53 a 0,75 com o log sem nenhuma falha; não descobri o que ele leu como falha.

## diff --stat
```
 src/app/core/models/ficha-titulo.model.ts          |  18 +-
 src/app/core/models/ficha.model.ts                 |   5 +-
 src/app/core/models/vantagem-config.model.ts       |   2 +-
 src/app/core/services/api/fichas-api.service.ts    |  21 ++
 .../ficha-header/ficha-header.component.spec.ts    |  14 +
 .../ficha-header/ficha-header.component.ts         |   7 +-
 .../ficha-resumo-tab.component.spec.ts             |  14 +-
 .../ficha-resumo-tab/ficha-resumo-tab.component.ts |  16 +
 .../ficha-titulos/ficha-titulos.component.spec.ts  | 217 +++++++++++
 .../ficha-titulos/ficha-titulos.component.ts       | 397 +++++++++++++++++++++
 .../ficha-travada/ficha-travada.component.spec.ts  |   9 +
 .../ficha-travada/ficha-travada.component.ts       |   3 +-
 .../ficha-vantagens-tab.component.spec.ts          |  13 +
 .../ficha-vantagens-tab.component.ts               |   6 +-
 .../pages/ficha-detail/ficha-detail.component.ts   |   9 +-
 .../pages/ficha-form/ficha-wizard.component.ts     |   2 +-
 .../step-vantagens.component.spec.ts               |  16 +
 .../step-vantagens/step-vantagens.component.ts     |   2 +
 .../fichas-list/fichas-list.component.spec.ts      |  35 +-
 .../pages/fichas-list/fichas-list.component.ts     |   6 +-
 .../vantagens-config.component.spec.ts             |  87 +++++
 .../vantagens-config/vantagens-config.component.ts |  97 +++--
 .../pages/dashboard/dashboard-mestre.component.ts  |   3 +
 .../pages/jogo-detail/jogo-detail.component.ts     |   3 +
 .../features/mestre/pages/npcs/npcs.component.ts   |  12 +-
 src/app/shared/ajuda/ajuda.textos.spec.ts          |   1 +
 src/app/shared/ajuda/ajuda.textos.ts               |   5 +
 27 files changed, 968 insertions(+), 52 deletions(-)
```

## Prova na tela (`pergaminho-prints/`)
390, 360 e 1440, claro e escuro. Ao vivo: troca do dono chega ao Mestre; "Nenhum" limpa; criar e retirar do Mestre
chegam ao jogador; título de NPC chega à lista do jogador.
- Jar do `a458094e`; para o NPC travado, jar da junção dos dois branches, conflitos resolvidos só em cópia temporária.
- A conta de administrador fez de Mestre. Ficha marcada ATIVA por SQL no meu banco para o painel.
- A linha do título em `jogo-detail` (aba Fichas) não foi fotografada.
- Banco, portas 5767, 8467, 8468 e 4367 e processos derrubados.

## Escolhas e sugestões
- A lista do jogador agora relê, sem esqueleto, a cada mudança de ficha que chega para ele.
- Classe e raça continuam podendo dar título (o servidor permite).
- Sugestão, não feita: em 390 px, nome longo + título ocupa quase meia tela no topo (coluna estreita ao lado do nível).
