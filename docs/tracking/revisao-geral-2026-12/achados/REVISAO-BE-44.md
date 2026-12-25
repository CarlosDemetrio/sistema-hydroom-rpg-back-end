# BE-44 (1c44aedb) · parecer 3a (Cântaro) — APROVADO
Complementa cantaro-2352.md (BE-16A), que saiu com esta parte pendente.

- **Nenhum total mudou:** as mesmas 44 fichas recalculadas no PostgreSQL com d5993ba0 (mais a junção 0bf74a3a) e com 1c44aedb,
  com ajustes de -60 a +19 em vida e essência: 2.200 linhas iguais (vida, essência, ameaça, bônus, atributos, membros,
  aptidões), 57 delas cortadas em zero.
- **NPC:** com ajuste de -777 em vida e essência, o Mestre vê total 0 e bruta -776; o jogador a quem foi revelado vê 0 e bruta 0,
  sem parcelas; sem revelação, 403. Na própria ficha o jogador vê a bruta negativa.
- `TotalCortadoEmZeroIntegrationTest` 5/5.
- Os ajustes 1 e 2 do BE-16A valem também aqui: a branch está em cima dela.

BE-16A, testes existentes já verdes na cópia com a junção: FichaItemUso 9, FichaItemEfeito 7, FichaItemRequisito 4,
ItemEfeitoService 5, ItemConfigService 24, ForaDoJogo 12, RecalculoEmMassa 3 (tem desvantagem), KitInicial 19.
ExcessoDePeso e ConfigExportImport seguem na fila; só escrevo de novo se falharem.
Meu PostgreSQL já foi derrubado.
