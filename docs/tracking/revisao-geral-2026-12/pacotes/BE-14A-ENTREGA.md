# Entrega BE-14A · kit inicial no servidor

Worktree `wt-kit`, branch `fix/be-kit-inicial`, base `547bf938`. Sem push. `.claude/` e `.mcp.json` intocados.

| Commit | O que traz |
|---|---|
| `e862105b` | kit da raça (cadastro, exportar, importar, duplicar, uso) e 422 para opcional sem grupo |
| `1ca714b8` | jogo novo nasce com os 12 kits de classe |
| `38ebb68c` | entrega no rascunho, escolha, equipados, requisitos, `/fichas/{id}/kit-inicial` |

`git diff --stat 547bf938..HEAD`: 39 arquivos, +2214 −21.

## Verificação
- Uma execução por `um-teste.sh`, 20 classes (as do pacote e todas as que concluem ficha): **277 testes, 0 falhas, 0 erros**. Suíte geral é sua.
- PostgreSQL próprio (container `alforje-pg`, já removido):
  - banco velho (jar de `547bf938`, com jogo e ficha, depois o jar novo): sem erro de DDL; `ficha_itens.origem_kit`, `ficha_itens.kit_equipamento_id` e `fichas.kit_pulado` anuláveis; `raca_equipamentos_iniciais` criada; ficha antiga abre e salva.
  - banco novo: 12 kits, 56 linhas; 4 PUT simultâneos, todos 200, sem item duplicado.
- `jev-gate`: `DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao` (a 1ª rodada deu RETRY só por não receber os critérios).
- `jev-decide gate`: `COMPLETE conf=0.96 scope_creep=0.38 security=0.3`. O `classify` inicial deu `ESCALATE conf=0.92`; não criei subagente (isso é do Orquestrador). **Peça a revisão no Opus.**

## Perguntas e avisos (leia antes de integrar)
1. **Ordem dos erros ao concluir.** Segui o pacote à letra: o kit é cobrado *antes* de `validarCompletude`. Quem não escolheu vê só `kit.*`; raça, aparência etc. aparecem na tentativa seguinte. Se preferir cobrar o kit depois, é mover um bloco. Qual você quer?
2. **Jogos já existentes não ganham kit.** Só jogo novo. Neles `temKit=false` até o Mestre cadastrar.
3. **Dado antigo `obrigatorio=false` sem grupo** não entra no kit, e agora **qualquer atualização** dessa linha (até só a quantidade) devolve 422 até informar o grupo.
4. **Publicar junto com o FE-29.** Sem a tela, rascunho de classe padrão não conclui.
5. **`motivos` no GET** descontam os bônus diretos dos itens do kit já equipados. Bônus indireto (derivado que sobe por fórmula de atributo) não é descontado: nesse caso raro o GET pode dizer `podeEquipar=true` e o PUT recusar. A resposta do PUT é exata.
6. Item fixo removido pela Mochila no rascunho volta no próximo salvar/concluir; escolha removida volta a ficar pendente.

## Fora do que o pacote previa
- **`FichaService.completar` mudou de ordem:** o acesso é conferido na linha travada e o kit é acertado nela, antes da leitura com `JOIN FETCH`. Sem isso o recálculo do kit fazia a ficha **concluir com classe, gênero, índole ou presença excluídos** (o teste `concluirComExcluido` pegou).
- **Testes antigos:** 5 arquivos passaram a escolher o kit antes de concluir (`KitDeTeste.escolher`). Nenhuma asserção mudou.
- `KitInicialContratoIntegrationTest` (HTTP: rotas, permissões, 422) e `ContagemConfiguracoes` com o kit da raça.

## Para a tela
`GET /api/v1/fichas/{id}/kit-inicial` e `PUT` (mesma resposta). `PUT` é o estado inteiro; `null` mantém, lista vazia limpa.

```json
{"pular": false,
 "escolhas":  [{"origem":"CLASSE","equipamentoId":618},{"origem":"CLASSE","equipamentoId":621}],
 "equipados": [{"origem":"CLASSE","equipamentoId":617}]}
```
- `equipados` pode incluir fixos e escolhidos. Quem não atende requisito volta `equipado=false` com `motivos`, sem erro.
- `escolhidoId` é o `equipamentoId` da opção. `fichaItemId=null`: não entregue.
- `categoria`: `ARMA`, `ARMADURA`, `AVENTURA`, `CONSUMIVEL` etc. `equipavel=false` só em consumível.
- `podePular` só é `true` para o Mestre em NPC no rascunho.

### Resposta (real, cortada para 2 opções por grupo)
```json
{
 "temKit": true,
 "editavel": true,
 "pulado": false,
 "podePular": false,
 "pendencias": [],
 "fixos": [
  {
   "origem": "CLASSE",
   "origemNome": "Guerreiro",
   "equipamentoId": 617,
   "itemConfigId": 457,
   "fichaItemId": 1,
   "nome": "Couro Batido",
   "quantidade": 1,
   "descricao": null,
   "propriedades": "armadura leve",
   "peso": 11.3,
   "categoria": "ARMADURA",
   "raridadeNome": "Comum",
   "raridadeCor": "#9d9d9d",
   "efeitos": [
    "+2 Defesa"
   ],
   "equipavel": true,
   "podeEquipar": true,
   "motivos": [],
   "equipado": true
  },
  {
   "origem": "CLASSE",
   "origemNome": "Guerreiro",
   "equipamentoId": 623,
   "itemConfigId": 476,
   "fichaItemId": 2,
   "nome": "Kit de Aventureiro",
   "quantidade": 1,
   "descricao": null,
   "propriedades": "mochila, ração 10 dias, corda, archote",
   "peso": 12.0,
   "categoria": "AVENTURA",
   "raridadeNome": "Comum",
   "raridadeCor": "#9d9d9d",
   "efeitos": [],
   "equipavel": true,
   "podeEquipar": true,
   "motivos": [],
   "equipado": false
  }
 ],
 "grupos": [
  {
   "origem": "CLASSE",
   "origemNome": "Guerreiro",
   "grupo": 1,
   "escolhidoId": 618,
   "opcoes": [
    {
     "origem": "CLASSE",
     "origemNome": "Guerreiro",
     "equipamentoId": 618,
     "itemConfigId": 443,
     "fichaItemId": 4,
     "nome": "Espada Longa",
     "quantidade": 1,
     "descricao": null,
     "propriedades": "versátil",
     "peso": 1.36,
     "categoria": "ARMA",
     "raridadeNome": "Comum",
     "raridadeCor": "#9d9d9d",
     "efeitos": [],
     "equipavel": true,
     "podeEquipar": true,
     "motivos": [],
     "equipado": false
    },
    {
     "origem": "CLASSE",
     "origemNome": "Guerreiro",
     "equipamentoId": 619,
     "itemConfigId": 447,
     "fichaItemId": null,
     "nome": "Machado de Batalha",
     "quantidade": 1,
     "descricao": null,
     "propriedades": "versátil",
     "peso": 1.8,
     "categoria": "ARMA",
     "raridadeNome": "Comum",
     "raridadeCor": "#9d9d9d",
     "efeitos": [],
     "equipavel": true,
     "podeEquipar": true,
     "motivos": [],
     "equipado": false
    }
   ]
  },
  {
   "origem": "CLASSE",
   "origemNome": "Guerreiro",
   "grupo": 2,
   "escolhidoId": 621,
   "opcoes": [
    {
     "origem": "CLASSE",
     "origemNome": "Guerreiro",
     "equipamentoId": 621,
     "itemConfigId": 464,
     "fichaItemId": 5,
     "nome": "Escudo de Aço",
     "quantidade": 1,
     "descricao": null,
     "propriedades": "escudo",
     "peso": 2.72,
     "categoria": "ARMADURA",
     "raridadeNome": "Comum",
     "raridadeCor": "#9d9d9d",
     "efeitos": [
      "+2 Bloqueio"
     ],
     "equipavel": true,
     "podeEquipar": true,
     "motivos": [],
     "equipado": false
    },
    {
     "origem": "CLASSE",
     "origemNome": "Guerreiro",
     "equipamentoId": 622,
     "itemConfigId": 455,
     "fichaItemId": null,
     "nome": "Lança",
     "quantidade": 1,
     "descricao": null,
     "propriedades": "arremesso, versátil",
     "peso": 1.36,
     "categoria": "ARMA",
     "raridadeNome": "Comum",
     "raridadeCor": "#9d9d9d",
     "efeitos": [],
     "equipavel": true,
     "podeEquipar": true,
     "motivos": [],
     "equipado": false
    }
   ]
  }
 ]
}
```

### Antes de escolher (`pendencias` do GET)
```json
[{"origem": "CLASSE", "origemNome": "Guerreiro", "grupo": 1}, {"origem": "CLASSE", "origemNome": "Guerreiro", "grupo": 2}]
```

### Erros
`PUT` fora do kit (422):
```json
{"timestamp":"2026-12-24T22:21:25.745567","status":422,"message":"Item fora do kit atual da classe e da raça.","path":"/api/v1/fichas/12/kit-inicial","errors":{"escolhas":"Item fora do kit atual da classe e da raça."}}
```
Outros 422: duas escolhas no grupo, equipado não entregue, ficha fora do rascunho. 403: ficha de outro, NPC para jogador, `pular=true` sem ser Mestre ou fora de NPC.

Concluir sem escolher (`PUT /fichas/{id}/completar`, 422):
```json
{"status":422,"message":"Falta escolher o kit inicial",
 "errors":{"kit.CLASSE.1":"Escolha um item do grupo 1 da classe Guerreiro",
           "kit.CLASSE.2":"Escolha um item do grupo 2 da classe Guerreiro"}}
```

### Kit da raça
`/api/v1/configuracoes/racas/{racaId}/equipamentos-iniciais` (GET, POST, PUT `/{id}`, DELETE `/{id}`), igual ao da classe, com `racaId` e `racaNome`:
```json
{"id":1,"racaId":73,"racaNome":"Humano","itemConfigId":441,"itemConfigNome":"Adaga","itemRaridade":"Comum","itemRaridadeCor":"#9d9d9d","itemCategoria":"ARMA","obrigatorio":true,"grupoEscolha":null,"quantidade":1,"dataCriacao":"2026-12-24T22:21:25.532405"}
```
Classe e raça: `obrigatorio=false` sem `grupoEscolha` → 422 `errors.grupoEscolha="Informe o grupo de escolha"`; `obrigatorio=true` grava o grupo nulo.

## Sugestão (não feita)
Impedir o jogador de remover item fixo depois de concluir (TODO em `FichaItemService.removerItem`).

## Decisões do Orquestrador (24/12, 22:27)
- Pergunta 1: nem antes nem depois. Concluir devolve um 422 só, com as pendências do kit e as da ficha juntas em `errors`.
- Jogo existente continua sem kit até o Mestre cadastrar.
- Linha antiga opcional sem grupo: 422 ao atualizar está certo; a tela do Mestre (FE-29/FE-30) mostra o campo do grupo.
- Item fixo removível depois de concluir fica como está.
