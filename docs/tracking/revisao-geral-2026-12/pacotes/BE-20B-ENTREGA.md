# Betume · BE-20B: títulos no servidor

Branch `fix/be-titulos`, sem push. `0c4cdc48` intocada.
- `25fada5b` feat(titulos): o Mestre dá títulos e o personagem escolhe qual aparece
- `a458094e` feat(titulos): jogo novo vem com a categoria Título e três exemplos

Dois commits, e não um por item do pacote: os itens 1 a 8 só compilam juntos.
24 arquivos, +892 / -36 (`git diff 0c4cdc48 --stat`).

## Para decidir antes de integrar
1. **4 testes falham, e já falhavam antes.** `FichaAparenciaIntegrationTest` (liberacaoCaiSemCampoFora,
   liberacaoFicaComOutroCampoDentroDaRaca, mestreNaoMuda, valorNovoForaDaRacaERecusado): "Falta escolher o kit
   inicial" no `completar`. Mesmo resultado em `78e7b671`, sem nada meu. Não mexi. O `0c4cdc48` foi entregue
   sem rodar essa classe.
2. **Pacote de regras leva a configuração de título ao jogador** (`PacoteRegrasService` só filtra Insólitus).
   O pacote não pedia mudança ali. Se a tela monta a compra a partir dele, precisa excluir `TITULO`.

## Testes e gate
- Execução única por `um-teste.sh`: 753 testes, 0 falhas, 4 erros (os de cima).
  `-Dtest='Ficha*Test,Vantagem*Test,*Vantagem*Test,DefaultGameConfig*Test,GameConfig*Test,ConfigExportImport*Test,JogoDuplicacao*Test,PacoteRegras*Test,Jogo*Test,*Schema*Test,*Constraint*Test'`
- `FichaTituloIntegrationTest`: 11/11. A suíte geral não rodei.
- `DefaultGameConfigProviderImplTest`: ajustado para 11 categorias, 73 vantagens e sigla com `T` no título.
- `jev-decide gate`: COMPLETE conf=0.35 (abaixo do 0,90 do pacote), scope_creep=0.50, security=0.23.
- `jev-gate`: critérios 0,90 a 0,98; **DECISAO=RETRY REVISAO=OPUS RISCOS=permissao** (testes_falharam=0.92, pelos 4 erros).

## PostgreSQL 16 próprio, pelos endpoints
Banco criado e povoado pelo jar da base; CHECK antigo de `tipo_vantagem` posto à mão; depois o jar novo no mesmo banco.
- Antes: sem `ficha_titulos`, sem colunas. Depois: tabela, 2 colunas em `fichas`, CHECK removido, ficha antiga intacta.
- Ficha antiga: `titulo` nulo e `/titulos` = `[]`. TITULO criado no jogo antigo (custo "0", 1 nível).
- Jogador: dar título 422, criar avulso 403, ficha alheia 403, id de fora 422.
- Cópia leva títulos e escolha. Jogo novo tem os três; o antigo não muda.
Portas 5583, 8383, 8384; processos e container derrubados.

## Contrato para as telas (FE-38)
`FichaResponse` e `FichaResumoResponse`: campo novo no fim, `titulo: string | null` (já sem a vírgula).
Vem em GET da ficha, listas, NPCs e resumo, inclusive para o jogador sem acesso aos números do NPC.

`GET /api/v1/fichas/{id}/titulos` (quem pode ler a ficha)
```json
[{"tipo":"CADASTRADO","id":1,"nome":"o Teimoso","descricao":null,"exibido":false},
 {"tipo":"AVULSO","id":1,"nome":"o Sem Sombra","descricao":"Perdeu a sombra num acordo","exibido":true}]
```
`id` se repete entre os tipos: a chave na tela é `tipo` + `id`.

| Ação | Chamada | Quem | Resposta |
|---|---|---|---|
| Criar na hora (sem efeito) | `POST /fichas/{id}/titulos` `{nome (100), descricao? (500)}` | Mestre | 201 com o título |
| Retirar o criado na hora | `DELETE /fichas/{id}/titulos/{idAvulso}` | Mestre | 204 |
| Escolher o exibido | `PUT /fichas/{id}/titulos/exibido` `{tipo,id}` ou `{}` | dono ou Mestre | 204; 422 se não é da ficha |
| Dar cadastrado | `POST /fichas/{id}/vantagens` `{vantagemConfigId}` | Mestre | como hoje; jogador 422 |
| Retirar cadastrado | `DELETE /fichas/{id}/vantagens/{fichaVantagemId}` | Mestre | como hoje |

- Para listar o que dá para dar: `GET /api/v1/configuracoes/vantagens?jogoId=` filtrando `tipoVantagem = TITULO`.
  `/vantagens/disponiveis` não traz títulos, nem para o Mestre.
- O título cadastrado também aparece em `GET /fichas/{id}/vantagens` (`tipoVantagem: "TITULO"`, nível 1 de 1, custo 0).
- O primeiro título recebido passa a aparecer (também o dado por classe ou raça). Retirado o exibido, não aparece
  nenhum, mesmo que o Mestre o devolva. O diálogo de criar deve dizer que o avulso não tem efeito.
- Trocar o tipo de/para TITULO com a vantagem em ficha: 409. Importar força custo "0" e 1 nível.

## Publicação
Junto com o FE-38.
