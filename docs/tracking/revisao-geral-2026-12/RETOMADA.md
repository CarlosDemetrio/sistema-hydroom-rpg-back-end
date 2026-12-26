# Retomada · 26/12/2026 18:05

**NO AR (lote 11):** servidor main `4f610080`, telas main `d4641612`. Volta: imagem `ficha-api-volta:08bede5f`, cópia do banco `ficha-20261226-200153Z.dump`, telas `c2c73f4b`. Suíte do servidor: 275 grupos, só as 13 falhas conhecidas (BE-129 A). Tudo juntado em `fix/revisao-geral` nos dois repositórios.

**Conteúdo escrito e na página de revisão, nada no jogo ainda:** 38 classes e 456 habilidades (`mundo-*`, `spiritia-*`, `cla-*` em `pacotes/`). Linhagens: 8 conjuntos e 69 habilidades, só em `local/` e na página privada.

**Em construção, com testes na fila (2ª publicação):**
- Gameleira: BE-129 A (`feat/be-classes-raca`, junto do BE-126, que não vai ao ar antes de trocar o conteúdo recusado). BE-120 e BE-121 entregues, falta revisar e juntar.
- Juazeiro: BE-125 itens por raridade (`feat/be-itens-raridade`).
- Paineira: FE-193 cena e grupos. Angico: FE-194 conflito. Marupiara: fichas vazias para imprimir.
- Sem builder: FE-198, FE-201 (rever), BE-129 B e C, BE-130 (memória da suíte), importação de Spiritia, clã e linhagens.

**Espera o dono:** nome do clã, se as 12 voltam e quem pode; limite de habilidades livres (sugerido 1 a cada 5 níveis); linhagens para qualquer personagem ou não. O resto está na aba Perguntas das páginas.

**Depois:** Sangue Real (BE-128/FE-202), BE-116/FE-188, BE-117/FE-189, FE-190, BE-123.

**Lição:** suíte que para no meio parece sucesso; conferir se todos os grupos têm relatório novo.

---

# Retomada · 26/12/2026 16:00

**NO AR (lote 10):** servidor `08bede5f`, telas `c2c73f4b`. Volta: servidor `a6cc52b3` + telas `f3946ec6`, só enquanto não houver lançamento de XP do tipo RENASCIMENTO; depois, consertar para a frente.

**Lote 11 em andamento** (fichas em `pacotes/LOTE-11.md`)
- Junções: servidor `fix/be-juncao-11` (wt-be-juncao), telas `fix/fe-juncao-11` (wt-ajuste). BE-122/FE-195 dentro; falta QA no navegador.
- BE-119 pronto em `feat/be-dano-parte`, em revisão (Pitangueira). FE-192 em construção (Paineira).
- BE-124 em construção (Umbuzeiro); depois FE-196.
- FE-197, sobras do QA, em construção (Angico).
- BE-120, FE-193, BE-121, FE-194: pacotes sendo escritos (Baobá).
- Sem pacote ainda: BE-116/FE-188, BE-117/FE-189, FE-190, BE-123.

**Lição:** a suíte tem de ser contada pelo log inteiro (`<<< FAILURE` e `<<< ERROR`), não pelo resumo cortado.

**Perguntas ao dono:** jogo novo cobra cada nível de vantagem; só o Mestre edita e exclui habilidades do cadastro.

---

# Retomada (pausado em 26/12, 09:45)

**No ar:** servidor a6cc52b3, telas f3946ec6 (lote 9). Origem: servidor `fix/revisao-geral`; telas `fix/revisao-geral` = `fix/fe-juncao-7` (b66141bd). Todo o código aprovado está no ar.

**QA parou antes do fim, a pedido.** Não visto no navegador pelo Vigia: tema claro; 390 px em preços e NPC; modelo de companheiro, equipamentos da criação (ícone das armas ao rolar) e nome do NPC; tag em habilidade; fumaça (mudar vida, criar personagem, exportar e importar). Roteiro em `fichas/QA-LOTE-9.md`.

**Parado até o dono pedir:** Optimus UI + Angular 22 (FE-130 fase 2), Grafana, guias com prints, wiki, IA, fila menor do REGISTRO.

**Espera o dono:** respostas do Mestre sobre ascensão (22 perguntas), Glória média por renascimento (usado 5), primeira página do wiki, duas configurações do BE-97 no Coolify.

**Sobras:** worktrees wt-ajuste, wt-fe-imagens, wt-fe-npc, wt-suite, wt-be-renascimento (tudo integrado) e wt-be-ia-npc (93 arquivos pendentes: olhar antes de retirar). Ambiente de teste desligado. Terminais Vigia e Cais abertos e parados.
