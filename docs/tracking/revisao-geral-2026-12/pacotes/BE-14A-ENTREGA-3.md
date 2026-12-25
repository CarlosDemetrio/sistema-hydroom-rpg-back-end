# BE-14A · ajustes da revisão

`fix/be-kit-inicial` (wt-kit) em `b258460c`, sem push. `fix/revisao-geral` trazida por merge (`5fe0344e`), sem conflito.

| Commit | Item |
|---|---|
| `4138c25c` | 1: equipar, desequipar, durabilidade e remover travam a ficha antes de ler o item |
| `b1ac9c42` | 2: item quebrado não é equipado pelo kit; `podeEquipar=false`, motivo "Item quebrado" |
| `90fc781c` | 3: com duas opções entregues no grupo, vale o `FichaItem` mais recente (`reconciliar` e `escolhidoId`) |
| `f8aac855` | cópia de ficha fora do rascunho (e cópia da cópia) não recebe nem cobra kit |
| `b258460c` | testes: rota do kit na varredura de quem saiu do jogo; H2 próprio no teste de concorrência |

## Verificação
- Antes das correções: os 7 testes novos vermelhos (4 de concorrência, um por ação; 3 das sondas).
- Execução final na fila, sobre o merge: **29 classes, 370 testes, 0 falhas**. Antes dela houve rodadas vermelhas na fila (compilação do commit 4, corpo de rota e sobra de dados do meu teste), todas corrigidas.
- PostgreSQL 16.13 próprio (removido depois): o teste de duas transações, apontado temporariamente para ele, **falha 4/4 sem a correção e passa 4/4 com ela**.
- Banco criado pela versão anterior: sobe sem erro de DDL, `fichas.kit_fechado` criada anulável, ficha antiga abre e salva.

## JSON
**Nenhum campo novo nem removido.** Muda o conteúdo:
- `motivos` pode trazer `"Item quebrado"` (com `podeEquipar=false`).
- Cópia de ficha concluída: `GET /kit-inicial` devolve `temKit=false`, listas vazias. Os itens copiados viram itens comuns da Mochila (mesmo nome e equipado).

## Falha da minha primeira entrega
`ForaDoJogoIntegrationTest` estava vermelho desde `38ebb68c`: exige um corpo para cada rota nova e eu não o incluí nas execuções (a revisão rodou só 3 classes). Corrigido em `b258460c`; a rota do kit recusa quem saiu do jogo. Se a suíte geral não rodou desde então, rode antes de integrar.

## Portão (não passou limpo)
- `jev-gate`: os 4 critérios ≥ 0,94, mas `DECISAO=ESCOPO REVISAO=SONNET` (escopo 0,72).
- `jev-decide gate`: `COMPLETE conf=0.88 scope_creep=0.52 security=0.86`, abaixo de 0,90.
- Reli o diff de produção: tudo corresponde a um dos 4 itens; nada a reverter. Pela regra, segurança ≥ 0,80 pede revisão Opus; não criei subagente.

## Ponto que ficou (não mudei)
No item 3, "mais recente" é o último que entrou na ficha. Se o Mestre **criar** um fixo, o jogador salvar e só depois o Mestre juntar esse fixo a um grupo já escolhido, o fixo novo vence a escolha. Só se resolve gravando a escolha à parte.

## Decisão do Orquestrador
- O ponto que ficou (fixo novo depois juntado ao grupo) é aceito: caso raro, só em rascunho, o jogador troca de novo.
