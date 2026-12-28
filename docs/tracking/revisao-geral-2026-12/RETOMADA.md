# Retomada · pausa de 28/12, 9h35, volta às 13h

**No ar:** lote 18 (servidor bad45c95, telas 035780e2). Nada a meio caminho em produção.

**Ordem ao voltar**
1. Lote 19 (servidor 49348078, telas 43adc070): Imburana termina o ensaio (ração, Voltar do navegador, "Editar equipamentos"). Um defeito leve achado: depois de "Descartar", o primeiro Voltar não anda. Decidir: consertar antes ou publicar e consertar no lote 20. Publicar pela receita do REGISTRO.
2. Mesa online: Juazeiro (BE-142B quase pronto, depois BE-141C); Carnaúba (FE-217C, falta a tela); Buriti (FE-218A, falta conferir). Depois FE-218B, etapa 0 e QA com 3 contas. Atenção do FE-217C: a chamada não traz a situação, e "Agora não" volta ao recarregar.
3. Lote 20: FE-221 já em fix/fe-juncao-14 (f773954d); falta o FE-210 com os ajustes (Graviola). Testar a junção e ensaiar.
4. Com o dono: as quatro regras da escolha de habilidades; validação do balanceamento pelo Mestre.

A escuta das entregas está desligada: religar.

# Buriti · FE-218A · pausa

Commit: 231907e7 "wip: pausa" em feat/fe-218a-mestre (worktree wt-fe-mesa-mestre). Sem push.

Pronto (escrito):
- mesa-no-painel.component.ts + spec (coluna/gaveta, Rolar com "Quem rola", mostrar, anular, mesas anteriores, encerrar, dado)
- dashboard-mestre: ação "Abrir mesa online", coluna com @defer, mais 4 testes no spec atual
- rolar-na-mesa: texto "À vista: todos veem os dados e o bônus." quando o Mestre escolhe "Todos"
- npm run -s tipos: sem erro (antes do ajuste final dos specs)

Última rodada completa: 144 de 147. Falhavam 2 do dashboard (@defer em teste) e "anular exige motivo" (redesenho no teste).
Ajuste dos 3 já no commit (deferBlockBehavior Playthrough; detectChanges duplo), mas NÃO conferido: a rodada foi interrompida.

Falta: rodar os specs, eslint, servidor de pé e conferência na tela (390 e 1440, claro e escuro, dois navegadores), prints, jev-gate, entrega.

Próximo passo exato: na worktree, scripts/qa/testar.sh (do repo principal) com mesa-no-painel.component.spec.ts,
dashboard-mestre.component.spec.ts e rolar-na-mesa.component.spec.ts.

De pé: nada. Não criei banco, cópia do servidor nem navegador.

# Carnaúba · FE-217C (pausa)
Pronto: código e testes do FE-217C + "natural"/"Número da sorte!" na peça do dado.
Commit: 96951bb3 (feat/fe-217c-jogador), sem push. Árvore limpa, não houve "wip".
Checks: 16 specs/247 testes pela fila; npm run -s tipos 0.
Falta: eslint dos arquivos mexidos; ver na tela (390, depois 1440, claro/escuro); jev-gate; entrega.
Próximo passo exato:
1. Subir de novo: jar em /private/tmp/claude-501/s/713755736772/scratchpad/wt-be-ver217c/target (porta 8391, banco qa_217c),
   google-falso com PORTA=8399, ng serve --configuration qa --port 4391 --proxy-config /private/tmp/claude-501/s/777610993476/scratchpad/proxy.json
2. ATENÇÃO, resolver antes: (a) PUT /fichas/1/status ATIVA deu 400 (ficha em RASCUNHO; a linha
   só aparece com ficha ATIVA: completar com altura em cm e o item do kit da classe);
   (b) no tela.mjs a página do jogador caiu ("Page crashed") esperando a linha: investigar se é
   o Chrome do teste ou a ficha em si. Depois: node /private/tmp/claude-501/s/777610993476/scratchpad/tela.mjs (lib.mjs e seed*.mjs ao lado).
3. Conferir: dado sobre tela e gavetas sem tapar o botão principal, mesmas faces nos dois,
   total só depois de parar, teclado no dado físico, nome longo, barra de baixo.
Ficou de pé: nenhum processo meu. Guardados: cópia /private/tmp/claude-501/s/713755736772/scratchpad/wt-be-ver217c (worktree destacada
em 23e731b4) e banco qa_217c no rpg-qa-postgres (container não mexido).
Para a entrega, lacuna do contrato: chamada não tem "situacao"; "Agora não" volta ao recarregar.

# Pausa - Builder FE Graviola (FE-210 ajustes, até 13h)
Worktree: scratchpad/wt-fe-classe, branch feat/fe-classe-por-nivel. Commit: 4b26b066 "wip: pausa" (sem push).
Base: 5c7c2797 (merge de fix/fe-juncao-13, sem conflito).
## Pronto no código (tsc do app sem erro na última conferência)
- Itens 1 a 12 da tarefa (REV-FE-210 1-9 + título com o nome, "?" no lugar certo, links na cor do tema).
- Testes novos de 1 a 5 escritos antes e vistos falhar (classes); raça tem os de 1 e 4.
## Falta
- Rodar os testes depois do último ajuste das specs (a rodada foi interrompida pela pausa).
  Rodada anterior: 266/271; as 5 falhas eram das specs (faltava registrar irPara/ajudas e abrir o Adicionar para o "?").
- eslint, ng build, emendar o wip num commit com mensagem de verdade.
- Tela com servidor de verdade (cópia --detach de wt-be-juncao + banco temporário no rpg-qa-postgres),
  390/1440 claro e escuro, passos 1-5, classe e raça do jogo novo; conferir a navegação do item 4 e do "Editar".
- Gate e entrega em entregas/graviola-<HHMM>-FE-210-ajustes.md com prints.
## Próximo passo exato
Na worktree: testar.sh com os specs de classes-config e racas-config, config-troca-de-jogo.spec.ts e detalhe-classe.spec.ts.
## De pé
Nada meu: nenhum processo, banco ou cópia do servidor criado nesta rodada.

# Imburana · ensaio 19 · PAUSADO, ainda sem veredito
Servidor 49348078 e telas 43adc070, sobre cópia da produção tirada hoje. Sem commit (QA), nenhum código mudado, nada publicado.
## Pronto
- **A:** 2 subidas com 0 ERROR; 96 tabelas iguais, fora a coluna nova `so_do_mestre`, vazia nas 2 imagens. Depois, 798 ERROR "Origens não fecham", todos da ficha 7, onde plantei números falsos por SQL.
- **B1:** 509 endereços lidos como jogador, com e sem liberação: 0 vazamento (o Mestre, no controle, vê 12). Resumo, atributos, vida, condições e títulos: 403. Telas nos 4 formatos: só nome e imagens. Ficha e companheiro do jogador abrem.
- **B2:** envio comum e "Só para o Mestre" nos 4 formatos; a escondida some da lista do jogador, dá 404 no endereço direto e não gera aviso a ele. O interruptor não aparece em ficha de jogador.
- **B3:** criar até Finalizar nos 4 formatos. Editar: Salvar no meio, perguntas do Voltar e do Sair, Descartar devolve os valores. "Editar equipamentos" abre a Mochila (jogador, 4 formatos).
- **B4:** Mestre edita ficha de jogador e NPC pelo mesmo caminho, 4 formatos, até a revisão.
## Defeito confirmado (sem perda de dado)
Editar > passo 2 > mudar Força > Voltar > Descartar: o valor volta, mas a tela fica no passo 2; só o segundo Voltar anda. 12 de 12 (jogador, Mestre e NPC). Com "Salvar" anda. Causa provável: o diálogo aberto põe uma entrada no histórico (`voltar-fecha.service.ts`) e o `historyGo(-1)` do assistente só gasta essa entrada.
## Falta
- **B5, ração:** nada medido; meu script leu errado a resposta de `/fichas/{id}/itens`.
- "Voltar" do navegador com mudança, a 390: a pergunta não apareceu e a tela ficou no passo 2. Uma tentativa; não sei se é defeito ou script.
- Revisão do Mestre, fichas 15 e 21 (cópias) e NPCs: sem "Editar equipamentos". Ver se é por não terem itens; repetir na ficha 11 como Mestre.
## Próximo passo exato
Em `/private/tmp/claude-501/s/637607789720/scratchpad/e19`: subir `google.mjs` (PORTA=8518), `ng serve` na 4519 com `proxy.json` e `./subir.sh sub3.log`; refazer `./login.sh u4 u5 u6` (um por vez); corrigir a leitura de itens em `fim.mjs`, rodar os 3 pontos acima, entregar e limpar.
## Ficou
Parados: servidor (8519), telas (4519), login falso (8518) e navegadores. Ficaram: banco `imburana_l19` no rpg-qa-postgres (cópia da produção) e a pasta `e19` (jar, scripts, prints; `usuarios.json` e `*.ck` têm dados de contas reais). Apago os dois no fim do ensaio.

# Pausa · Juazeiro · 09:35

Worktree `scratchpad/wt-be-mesa`, branch `feat/be-142-mestre`, sem push.

## Pronto
- BE-142A: commit `540c9be5`, gate PRONTO/OPUS, H2 211/0 e PostgreSQL 47/0. Entrega: `entregas/juazeiro-0930-be142a.md`.
- BE-142B: código e testes no commit `401abc51` ("wip: pausa"). H2 219/0 (mesmas classes do 142A + MesaDanoTest).
  Vermelho antes do código: MesaDanoTest 7/7 e MesaSegredoTest 1 falha (404 em /mesa/danos).

## Falta
- BE-142B: PostgreSQL, gate, trocar a mensagem do commit e entrega.
- BE-141C (imagem dos colegas): não começado.

## Próximo passo exato
1. `/private/tmp/claude-501/s/450064790147/scratchpad/pg.sh MesaDanoTest MesaPedidoTest MesaSegredoTest MesaJogadaIntegrationTest MesaOnlineTest`
2. `git commit --amend -m "feat(mesa): dano pela mesa, com desfazer"`; jev-gate com a parte "## 6." do ONLINE-1.md e --base HEAD~1; entrega juazeiro-HHMM-be142b.md.
3. BE-141C: teste `controller/MesaImagemIntegrationTest` primeiro (parte "## 4." do ONLINE-1.md).

## Para a entrega do 142B
Dano sem jogada não aparece na leitura da mesa (o pacote só liga dano a jogada). Texto novo: "Dano não encontrado." (404).

## O que ficou de pé
Nenhum processo, servidor ou navegador meu. Bancos temporários: apagados. Fica só `pg.sh` e `pacote-142a.md`/`crit-142a.txt` na pasta `/private/tmp/claude-501/s/450064790147/scratchpad`.

