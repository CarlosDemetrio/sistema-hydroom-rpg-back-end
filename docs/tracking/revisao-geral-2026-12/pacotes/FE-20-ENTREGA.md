# Eco · FE-20 tempo real na tela · hash 09e87ce

Worktree wt-fe20, branch fix/fe-tempo-real. Sem push. Já com merge da fix/revisao-geral (0453a4e).

**Publicar o back primeiro** (BE-9 B+C). Sem /pacote-regras as regras não carregam, e sem X-Cliente-Id no CORS o navegador barra as chamadas.

## Commits
- a1f7f76 feat(tempo-real): canal de eventos e regras guardadas
- 378a294 feat(tempo-real): telas releem quando outra pessoa mexe
- 09e87ce merge da revisão geral

Meu diff sobre 0453a4e: 33 arquivos, +1341 −272.

## Checks (depois do merge)
- vitest, só o que mexi: 31 arquivos, 552 testes, 0 falhas. tsc e build ok (aviso antigo do quill-delta).
- eslint nos meus arquivos, antes do merge: acusou 1 erro (variável sem uso), corrigido; não repeti o lint depois.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,81 a 0,87). A 1ª rodada deu RETRY porque faltavam o arquivo de critérios e os nomes dos testes no log.
- jev-decide gate: **COMPLETE conf=0,47**, scope_creep=0,45, security=0,26. Abaixo dos 0,90. Peço revisão.
- Não rodei a suíte inteira.

## Prova na tela (390 px, Mestre e jogador juntos, claro e escuro), ANTES do merge
Back próprio (cópia do wt-be9b no 5fee350), banco temporário rpg_fe20, portas 8197, 8198 e 4237; tudo derrubado e o banco apagado.
- Dano e XP do Mestre aparecem no jogador em cerca de 2 s; o toque do jogador aparece no painel do Mestre.
- O próprio toque não relê a ficha (eco ignorado).
- Com anotação aberta, o XP não mexe na tela nem apaga o texto; ao fechar, atualiza. A faixa com "Atualizar" (44 px) foi provada com um campo injetado fora de janela.
- Regra mudada pelo Mestre: uma busca do pacote e a ficha relida.
- Rede volta: o canal reabre e relê. Sair: sem novas conexões, regras e fila apagadas.
- Banido: a ficha vira "Ficha indisponível" na hora.
- Sem rolagem lateral nem erro de página.
Prints em /private/tmp/claude-501/s/713755736772/scratchpad/entregas/prints-eco/.

**Não provei na tela:** nada depois do merge; conta pendente; escondido por mais de 30 s (só teste); listas de fichas, habilidades e detalhe do jogo; queda de 60 s do servidor (só teste).

## Decisões minhas, para conferir
- Telas fora da lista do pacote foram editadas: era o que o "tempo real na tela" pedia.
- Saída automática por inatividade e "Sair" da tela de espera **não** apagam a fila da Sessão (é a mesma pessoa voltando). Saída manual apaga e, havendo fila, pergunta antes.
- Um canal por aba, não por aparelho; aba escondida fecha em 30 s. O back já limita a 10 por conta.
- "Aprovado/banido" também relê /usuarios/me, para os papéis não ficarem velhos.
- No merge: os três conflitos ficaram com os dois lados.

## Não fiz (sugestões)
- Menu de configuração contar pelo pacote (item 8 do FE-1): continua com as chamadas próprias.
- regrasDeCalculo() está pronta e testada, mas level-up e assistente ainda montam as suas.
- Passo de vantagens do assistente não escuta o canal.
- A faixa fica no topo da ficha: quem rolou a tela não a vê.
