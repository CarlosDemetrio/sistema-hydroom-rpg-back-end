# BE-16A entregue · Algibeira

Branch `fix/be-itens-uso`, worktree `wt-itens`, rebaseada em `fix/revisao-geral` (9bfb5b5b). Sem push.

## Commits
- d7d1c164 feat(itens): usar e repor item na sessão, com desfazer
- d1b47a40 feat(itens): fórmula e dado em item passam a valer
- 119b1071 feat(itens): efeito próprio do item num personagem
- 9ff670d9 feat(itens): requisito só impede equipar, não receber
- d5993ba0 fix(itens): usar item não anuncia dano quando o peso muda a vida

## diff --stat
```
 docs/tracking/revisao-geral-2026-12/REGISTRO.md                       |   3 -
 docs/tracking/revisao-geral-2026-12/achados/QA-PESO-VOLTAR.md         |  58 -----
 docs/tracking/revisao-geral-2026-12/pacotes/FE-65.md                  |  12 -
 .../hydroom/rpg/fichacontrolador/controller/FichaItemController.java  |  86 +++----
 .../hydroom/rpg/fichacontrolador/dto/defaults/ItemEfeitoDefault.java  |  14 +-
 .../hydroom/rpg/fichacontrolador/dto/request/AcoesSessaoRequest.java  |  11 +-
 .../rpg/fichacontrolador/dto/request/FichaItemEfeitoRequest.java      |  22 ++
 .../fichacontrolador/dto/request/configuracao/ItemEfeitoRequest.java  |  16 +-
 .../rpg/fichacontrolador/dto/response/AcoesSessaoResponse.java        |   5 +-
 .../rpg/fichacontrolador/dto/response/ConfigExportResponse.java       |   7 +-
 .../rpg/fichacontrolador/dto/response/DadoVantagemResponse.java       |  11 +-
 .../rpg/fichacontrolador/dto/response/FichaEstadoCombateResponse.java |   6 +-
 .../hydroom/rpg/fichacontrolador/dto/response/FichaItemResponse.java  |  22 +-
 .../dto/response/configuracao/ItemEfeitoResponse.java                 |   9 +-
 .../br/com/hydroom/rpg/fichacontrolador/mapper/FichaItemMapper.java   |   7 +
 .../rpg/fichacontrolador/mapper/configuracao/ItemEfeitoMapper.java    |   4 +-
 .../br/com/hydroom/rpg/fichacontrolador/model/FichaAcaoSessao.java    |   7 +
 .../java/br/com/hydroom/rpg/fichacontrolador/model/FichaAmeaca.java   |   4 +
 .../java/br/com/hydroom/rpg/fichacontrolador/model/FichaItem.java     |  14 ++
 .../br/com/hydroom/rpg/fichacontrolador/model/FichaItemEfeito.java    |  44 ++++
 .../java/br/com/hydroom/rpg/fichacontrolador/model/ItemEfeito.java    |  15 ++
 .../rpg/fichacontrolador/repository/FichaItemEfeitoRepository.java    |   7 +
 .../hydroom/rpg/fichacontrolador/repository/FichaItemRepository.java  |   2 +-
 .../rpg/fichacontrolador/service/ConfigExportImportService.java       |  44 +++-
 .../hydroom/rpg/fichacontrolador/service/FichaCalculationService.java | 172 ++++++++++++--
 .../com/hydroom/rpg/fichacontrolador/service/FichaItemDetalhes.java   |  88 +++++++
 .../hydroom/rpg/fichacontrolador/service/FichaItemEfeitoService.java  | 141 ++++++++++++
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaItemService.java |  45 ++--
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaService.java     |  18 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/FichaVidaService.java | 114 +++++++++-
 .../rpg/fichacontrolador/service/GameConfigInitializerService.java    |   6 +-
 .../hydroom/rpg/fichacontrolador/service/JogoDuplicacaoService.java   |   4 +
 .../hydroom/rpg/fichacontrolador/service/KitInicialFichaService.java  |  17 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/NomesDosAlvos.java    |  43 ++++
 .../br/com/hydroom/rpg/fichacontrolador/service/OrigensCalculo.java   |   3 +-
 .../br/com/hydroom/rpg/fichacontrolador/service/RegraEfeitoItem.java  |  69 ++++++
 .../br/com/hydroom/rpg/fichacontrolador/service/TextoEfeitoItem.java  |  72 ++++++
 .../rpg/fichacontrolador/service/configuracao/ItemEfeitoService.java  |  97 ++++++--
 .../rpg/fichacontrolador/controller/ForaDoJogoIntegrationTest.java    |   9 +-
 .../rpg/fichacontrolador/service/FichaItemEfeitoIntegrationTest.java  | 391 ++++++++++++++++++++++++++++++++
 .../fichacontrolador/service/FichaItemRequisitoIntegrationTest.java   | 223 ++++++++++++++++++
 .../rpg/fichacontrolador/service/FichaItemUsoIntegrationTest.java     | 352 ++++++++++++++++++++++++++++
 .../service/configuracao/ItemConfigServiceIntegrationTest.java        |  12 +-
 .../service/configuracao/ItemEfeitoServiceIntegrationTest.java        | 199 ++++++++++++++++
 44 files changed, 2269 insertions(+), 236 deletions(-)
```

## Testes (um-teste.sh)
- Execução dos relacionados, antes do rebase: 560 testes, 1 falha, a de `VersaoDasRegrasTest` (kit da raça), que era da base antiga.
- Depois do rebase (só mudou esse teste e docs): `VersaoDasRegrasTest` 6/6.
- Depois do último commit: `FichaItemUso`, `FichaAcoesSessao*`, `LigacaoEventos`, `ExcessoDePeso` verdes.
- Suíte geral não rodei.
- Vermelho antes: visto no item D e no conserto do aviso. Em A, B e C os testes foram escritos antes, mas só rodei depois do código (não compilavam sem ele).

## PostgreSQL 16 (bancos próprios no rpg-qa-postgres, porta 8137; login falso 8139; já apagados e derrubados)
- Banco velho (povoado pela versão da base) e banco novo: subiram, 0 linhas ERROR.
- Colunas novas anuláveis: ficha_acoes_sessao.item_id/item_valor, item_efeitos.alvo_formula/dado_*; tabela ficha_item_efeitos.
- Efeitos antigos voltaram com `problema`.

## Vereditos
- jev-gate: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao
- jev-decide gate: COMPLETE conf=0.44 scope_creep=0.49 security=0.66. **Abaixo dos 0,90 que o pacote pede.** Os dois vereditos são anteriores ao commit de correção do aviso.

## O que decidi onde o pacote não fechava (confirmar)
1. **Ameaça negativa.** `ficha_ameaca.itens` tem CHECK >= 0 no banco que já existe e ddl-auto não remove. A coluna guarda a parte positiva; a negativa fica só no cálculo (campo @Transient). Total e origens fecham.
2. **Importar arquivo antigo.** Fórmula sem nenhum alvo e dado sem faces entram como estão (com `problema`, fora da conta). Só o que declara alvo ou faces passa pela regra nova. Aplicar a regra nova a tudo faria arquivo antigo não importar.
3. **Peso.** O pacote diz que quantidade não muda conta; segui o seu recado: usar/repor recalcula quando o jogo penaliza peso.
4. **Restaurar tudo** continua travando o desfazer do que veio antes, inclusive uso de item (mesmo DESFAZER). RESTAURAR não mexe na quantidade.
5. **Fórmula `nivel +`.** O validador atual aceita (vale para vantagem também, não mexi). Na fórmula de item acrescentei um ensaio de cálculo que recusa.
6. Efeito próprio em parte desligada do jogo (essência, ameaça, aptidões) é aceito; o pacote não pede recusa.

## Mudanças em comportamento ou contrato a avisar
- Erros novos de efeito de item são 422; os antigos (alvo/valor faltando) seguem 400.
- `FORMULA_CUSTOMIZADA` sem alvo e `EFEITO_DADO` sem faces agora dão 422: publicar junto com FE-41/FE-42.
- Dois testes antigos de `ItemConfigServiceIntegrationTest` foram ajustados à regra nova.
- `ItemEfeitoService` segue chamando `RecalculoFichasService`; o arquivo não foi tocado.

## Sugestões (não fiz)
- O validador de fórmula de vantagem aceitar `nivel +` merece tarefa própria.

## Para a tela
Ação de item: `{"id":"…","tipo":"ITEM","itemId":2,"valor":-1}` em `sessao/acoes` (desfazer igual ao de hoje).
Efeito próprio: POST/PUT `.../itens/{itemId}/efeitos[/{efeitoId}]` com `{"alvo","alvoConfigId","valor","nome"}`; DELETE 204.
Efeito do catálogo: campos novos `alvoFormula`, `dadoNome`, `dadoFaces`, `dadoQuantidade`, `problema`.

## POST .../itens/{itemId}/efeitos (resposta 201)
```json
{
  "id": 1,
  "alvo": "BONUS",
  "alvoConfigId": 1,
  "alvoNome": "B.B.A",
  "valor": 1,
  "nome": "Espada afiada"
}
```

## GET .../itens (um item com efeitos)
```json
{
  "id": 1,
  "fichaId": 1,
  "itemConfigId": 3,
  "nome": "Espada Longa",
  "equipado": true,
  "duracaoAtual": null,
  "duracaoPadrao": null,
  "quantidade": 1,
  "peso": null,
  "pesoEfetivo": 1.36,
  "notas": null,
  "adicionadoPor": "Admin QA",
  "raridadeId": 1,
  "raridadeNome": "Comum",
  "raridadeCor": "#9d9d9d",
  "dataCriacao": "2026-12-24T23:16:49.28548",
  "categoria": "ARMA",
  "consumivel": false,
  "efeitos": [
    "Vida: nivel * 2",
    "Dado: 2D6 Fogo"
  ],
  "efeitosProprios": [
    {
      "id": 1,
      "alvo": "BONUS",
      "alvoConfigId": 1,
      "alvoNome": "B.B.A",
      "valor": 1,
      "nome": "Espada afiada"
    },
    {
      "id": 2,
      "alvo": "AMEACA",
      "alvoConfigId": null,
      "alvoNome": "Ameaça",
      "valor": -5,
      "nome": "Discreta"
    }
  ],
  "dados": [
    {
      "nome": "Fogo",
      "dado": "2D6"
    }
  ],
  "podeEquipar": true,
  "motivos": []
}
```

## POST .../sessao/acoes {tipo: ITEM, itemId, valor: -1} → resultados
```json
[
  {
    "id": "exemplo-uso-0001",
    "vida": 0,
    "essencia": 0,
    "membroId": null,
    "membro": 0,
    "motivo": null,
    "restauracaoId": null,
    "itemId": 2,
    "item": -1
  }
]
```

## GET .../estado-combate
```json
{
  "vidaAtual": 1,
  "vidaTotal": 3,
  "essenciaAtual": 1,
  "essenciaTotal": 1,
  "membros": [
    {
      "membroCorpoConfigId": 1,
      "nome": "Cabeça",
      "vida": 2,
      "danoRecebido": 0,
      "vidaRestante": 2,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 2,
      "nome": "Tronco",
      "vida": 1,
      "danoRecebido": 0,
      "vidaRestante": 1,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 3,
      "nome": "Braço Direito",
      "vida": 0,
      "danoRecebido": 0,
      "vidaRestante": 0,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 4,
      "nome": "Braço Esquerdo",
      "vida": 0,
      "danoRecebido": 0,
      "vidaRestante": 0,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 5,
      "nome": "Perna Direita",
      "vida": 0,
      "danoRecebido": 0,
      "vidaRestante": 0,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 6,
      "nome": "Perna Esquerda",
      "vida": 0,
      "danoRecebido": 0,
      "vidaRestante": 0,
      "perdido": false
    },
    {
      "membroCorpoConfigId": 7,
      "nome": "Sangue",
      "vida": 3,
      "danoRecebido": 0,
      "vidaRestante": 3,
      "perdido": false
    }
  ],
  "podeEditar": true,
  "restauracaoId": null,
  "dados": [
    {
      "nome": "Fogo",
      "dado": "2D6",
      "proximoDado": null,
      "proximoNivel": null,
      "proximaVantagem": null,
      "origem": "Espada Longa"
    }
  ],
  "carga": {
    "peso": 3.26,
    "limite": 0.0,
    "temFaixas": true,
    "faixa": null,
    "aliviar": null
  },
  "itens": [
    {
      "id": 2,
      "nome": "Flecha",
      "quantidade": 19
    }
  ]
}
```


## Decisões do Orquestrador (24/12, 23:22)
- Itens 1 a 6 aceitos. No 1, o revisor confere que total, origens e prévia fecham com ameaça negativa depois de reler do banco.
- "nivel +" aceito pelo validador das vantagens: vira o BE-43.
- Publica só com FE-41 e FE-42.
