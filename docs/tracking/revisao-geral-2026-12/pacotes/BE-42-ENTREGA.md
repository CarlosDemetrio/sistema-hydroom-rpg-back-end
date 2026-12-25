# BE-42 · limites de XP, renascimentos, nível de atributo e dano

Commit `bca46a2e` na `fix/be-limites-xp`, sobre o BE-50, sem push. 4 arquivos, sem migração.

| Campo | Faixa | Mensagem (400) |
|---|---|---|
| XP editado e XP concedido (na soma) | 0 a 999.999.999.999 | "O XP vai de 0 a 999.999.999.999" |
| Renascimentos | 0 a 999.999 | "Os renascimentos vão de 0 a 999.999" |
| Nível de atributo | 0 a 999.999 | "O nível do atributo vai de 0 a 999.999" |
| Dano por membro | 0 a 999.999 | "O dano no membro vai de 0 a 999.999" |

- Tirar XP segue como hoje: pela edição da ficha, até zero. Conceder continua com mínimo de 1.
- Valor antigo acima do limite abre e salva o resto, mesmo reenviado pela tela. Só valor novo fora da faixa é recusado.
- Ficha com XP antigo acima do limite não recebe mais XP até ser corrigida.
- Corrigido junto, por ser o mesmo estouro: curar um membro com dano antigo enorme zerava a vida.

**Provas:** vermelho 6 de 6 no código antigo; verde 267 testes, 21 classes, 0 falhas, numa execução só.
Os testes rodam em H2; não houve prova em PostgreSQL. A suíte geral não foi rodada.

**jev-gate:** `DECISAO=PRONTO REVISAO=RAPIDA RISCOS=nenhum`. A primeira passada, com o log bruto do Maven, deu RETRY
(`testes_falharam=0,62`, sem nenhuma falha no log); repeti com as linhas de resultado.

**Não mexido, fica como sugestão:**
- Atributo `base` de NPC segue sem máximo e pode estourar do mesmo jeito.
- O dano somado pelas ações de sessão (até 100.000 por ação) pode passar de 999.999 com o tempo; não dá erro.
