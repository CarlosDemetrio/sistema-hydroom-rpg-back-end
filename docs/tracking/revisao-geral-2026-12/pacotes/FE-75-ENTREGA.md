# FE-75 · dano, cura e essência pelo painel

**Commit:** fab8388 em fix/fe-painel-vida (sobre b781a89). Sem push.

```
dashboard-mestre.component.spec.ts  |  29 +-
dashboard-mestre.component.ts       |  41 ++-
painel-vida.component.spec.ts       | 145 ++++++++++
painel-vida.component.ts            | 291 +++++++++++++++++++++
4 files changed, 493 insertions(+), 13 deletions(-)
```

**Checks**
- Vermelho antes: spec do painel-vida sem o componente; teste novo do painel sem o botão (1 falha, 45 verdes).
- Fim, numa execução (painel-vida, dashboard-mestre, voltar-fecha.cobertura): 3 arquivos, 57/57.
- tsc app sem erro; spec sem erro nos arquivos tocados. ng build ok. eslint 0 erros, 2 avisos no spec (funções vazias do matchMedia falso).
- jev-decide gate: COMPLETE conf=0.92 scope_creep=0.2 security=0.04
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum

**Navegador** (qa-p6.jar, Postgres/portas próprios, tudo derrubado)
- 390, 360 e 1440, claro e escuro: sem rolagem lateral, botões com 44 px, campo 16 px no celular.
- Resposta perdida depois de gravar: "Tentar de novo" mandou o corpo idêntico; vida desceu 5 uma vez só (26 → 21).
- Desfazer voltou a 26. Membro (Tronco) enviou MEMBRO. Essência 10 → 8. "Voltar" do celular fecha o diálogo sem sair do painel.
- Jogador com a ficha aberta viu "Sua vida mudou: 26 → 21" sem recarregar.
- Recusa do servidor e partes desligadas: cobertas só por teste, não no navegador.

**Para o revisor**
- Um commit só, não um por item: os 4 itens são o mesmo componente.
- Envio por `fichaItemService.agir`, como manda o pacote, e não pela fila guardada no aparelho que o dano da rodada usa. Do painel das condições vieram o mesmo id no reenvio, o motivo da recusa e o voltar do celular.
- Consequência: fechar o diálogo sem resposta descarta o id; a tela avisa "Se fechar, confira a ficha antes de enviar de novo".
- "Desfazer" fica 10 s no aviso.
- No cartão, "XP" e "Dano ou cura" foram para uma linha própria no celular (o nome longo não cabia ao lado).

**Sugestão (não feita):** o aviso do jogador diz "Sua vida mudou: 26 → 21"; a FICHA cita "O Mestre deu 5 de dano".
