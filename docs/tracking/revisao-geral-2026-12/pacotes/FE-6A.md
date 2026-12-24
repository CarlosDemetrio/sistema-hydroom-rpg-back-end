# PACOTE FE-6A · Modo sessão: salva sozinho e aguenta sem rede
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe6a (branch fix/fe-sessao-jogo, com node_modules; já tem FE-3, FE-4B, FE-21 e o componente do FE-22). BE-2 integrado no back (fix/revisao-geral).
Regras comuns, verificação e entrega: as do cabeçalho de [FE-6](FE-6.md) e a [FICHA](../FICHA.md) (testes um por vez, pela fila). Se algo não bater, PARE e reporte.
Desenho: [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir do texto antigo de FE-6.md, vale o desenho.
Arquivos do pacote e seus specs (não toque em outros): JD/components/ficha-sessao-tab/** (inclui o novo fila-sessao.service.ts e seu spec).
Em todos: J07 (Tailwind vira PrimeFlex), J70 (um toast só), J73 (acentos). O detalhe de cada ID está em FE-6.md e achados/.

## Desenho: TELAS-2 parte 2 (inteira)
Itens: J06 (membros vêm de `estado-combate`), J38, J39; MB-40 a MB-43; QA-63, QA-65, QA-98.
Sai o botão "Salvar estado" (pedido do dono: salvar sozinho). Saída `estadoAlterado`. Dano em membro sai também da vida total, numa ação só (D-N1).
Teste primeiro, na fila: (1) dez −1 geram um PUT; (2) servidor mudou de 18 para 12 com −5 pendente resulta 7; (3) resposta perdida não aplica duas vezes; (4) sem rede a fila persiste e sobrevive à recriação do serviço; (5) desfazer devolve a variação efetiva.
Pronto quando: aceites 2.5, specs verdes, build limpo, gate COMPLETE ≥ 0,90.

## Dano por membro (D-N1, dono, 24/12) · TELAS-2 2.2
- Dano no membro soma no membro e sai da vida total numa ação só; desfazer devolve os dois. Dano geral não toca em membro. Membro com dano >= vida: "Perdido" em destaque.
- Regras do jogo por `GET /api/v1/jogos/{id}/regras` (BE-6): `usaDanoPorMembro` e `danoMembroAfetaVidaTotal`; sem o endpoint ou com erro, as duas ligadas.
- `PUT /vida` leva o valor final de vida e essência (já descontado). O contrato depende do BE-2 (TELAS-2 2.2): confirme no código antes; se o back descontar por cima do `vidaAtual` enviado, PARE.
- Teste primeiro: (6) 5 no braço com vida 14 gera um PUT com braço 5 e vida 9, e o reenvio não muda; (7) desfazer volta braço 0 e vida 14; (8) dano igual à vida do membro mostra "Perdido"; (9) desconto desligado não muda a vida; (10) dano por membro desligado mostra só vida e essência, sem "Onde?", e o PUT não leva `membros`; desligar com a gaveta aberta a fecha na próxima leitura. Esboço em TELAS-2 2.2.

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- `sessao.vida`, `sessao.essencia`, `sessao.membros`, `sessao.combate`. Valor: `atributoVida`. Só nos títulos.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Fila em `sessao:<usuarioId>:<fichaId>` (a saída apaga). Totais por `core/calculo` (FE-21).
- Depois do FE-20: o sinal `ficha/estado` ou 'tudo' relê o estado; o polling de 30 s (MB-40 a 42) só roda com `conectado()` falso.

Ao usar core/calculo (FE-21): custoBase nulo até o BE-6; preencher snapshot.rascunho (o preview não traz); atributoVidaId e atributoEssenciaId são os ids de VIG e SAB até o BE-6.

Do FE-18: setas do p-inputnumber empilhado têm uns 22 px no toque; nas telas novas, usar buttonLayout horizontal ou deixar sem setas.

## Ações fixas no celular (FE-22)
Barra: "Aplicar dano" e "Curar"; em "Mais" essência e, para o Mestre, "Restaurar tudo". A linha de salvamento de TELAS-2 2.2 vira o `[estado]` desta barra (com vida, essência e "Desfazer"), não uma segunda barra. Esboço em FE-22. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

Do QA (FE-18 e): a aba Sessão a 360 px rola de lado (653 px de largura). Aceite: sem rolagem lateral a 360, 390 e com a fonte do aparelho aumentada.

Do QA do BE-2 (R20): desfazer dano manda membros E vidaAtual de antes do dano; só com membros, vida 3 com dano 5 volta como 5. Teste: vida 3, dano 5, desfazer: 3.

---

# Ajuste depois da revisão 3a (24/12): a ação é aplicada no servidor
**Esta seção vale sobre tudo o que está acima e sobre TELAS-2 2.3 onde divergir** (em especial o `PUT /vida`, `{ base, alvo }`, ler antes de gravar e a pergunta de conflito).
Depende de: [BE-10](BE-10.md) integrado (contrato lá). Mesma worktree e branch. Antes: trazer a fix/revisao-geral.
Arquivos: `JD/components/ficha-sessao-tab/**` e, só para tipos, `core/models/ficha.model.ts`. Nada além.

**Objetivo:** o aparelho guarda o que a pessoa tocou, com um id; quem faz a conta é o servidor. Repetir, atrasar ou mandar de duas abas nunca conta duas vezes.

**Não mudar:** desenho, textos e disposição da tela, fora os citados aqui; barra, gaveta, diálogo e ajuda; `abrir(fichaId)`, `aplicar`, `desfazer`, `estado`, `situacao` e `pendentes` da fila, que o FE-14 vai usar.

## Como fica a fila
```ts
interface Acao { id: string; tipo: 'VIDA'|'ESSENCIA'|'MEMBRO'|'DESFAZER'; valor?: number; membroId?: number; alvo?: string; nome?: string }  // nome do membro: só para o texto, não vai no envio
```
1. **O toque guarda o pedido, sem corte:** −5 é −5, mesmo com 3 na tela. `aplicar` recebe o `Toque` de hoje e continua devolvendo o membro que ficou perdido. Toque sem efeito na tela (vida já em 0 e dano, por exemplo) **também é enviado**: o servidor pode ter outro valor. Exceção: "Curar o membro" sem dano fica desabilitado.
2. **Uma chave do localStorage por ação:** `sessao:<usuarioId>:<fichaId>:acao:<id>`. Tocar cria a chave, confirmar remove. Nunca se regrava a lista inteira, então uma aba não apaga a da outra. O id é o que o código já gera (`Date.now()` em base 36 + sorteio), com um contador de 3 dígitos no meio: ordenar pelo id dá a ordem dos toques. Não usar `crypto.randomUUID`, que não existe fora de https.
   A chave `sessao:<usuarioId>:<fichaId>` fica com `visto`, `lidoEm`, `salvoEm`, `regras`, `ficha` e a pilha de desfazer; vale a última aba que gravou, porque nada disso altera número no servidor.
3. **Recarregar a lista do aparelho** antes de cada envio e no evento `storage` com o prefixo da ficha. Ação que esta aba tinha guardado e sumiu de lá foi confirmada por outra aba: sai da memória. Com o armazenamento bloqueado ou cheio, a ação vive só na memória e não sai por esse motivo.
4. **Envio:** 800 ms depois do último toque, `POST /fichas/{id}/sessao/acoes` com as pendentes, em ordem, até 50 por vez. **Sem GET antes.** Um envio por vez. Sem pendência, `ler()` faz o GET `estado-combate` de hoje.
5. **Resposta:** gravar `visto = estado` **antes** de remover as chaves das ações respondidas; guardar o efeito real na pilha de desfazer; ação com `motivo` sai da fila e vai para o aviso do item 9. Restando pendência, novo envio.
6. **Erro:** status 0, tempo esgotado, 408, 429 e 5xx repetem o **mesmo** lote, com os mesmos ids, em 2, 5, 15 e 30 s. A contagem só volta a zero quando o POST responde 200. 401 como hoje. Outro 4xx: item 9.
7. **Limite de tempo:** `timeout(15_000)` do rxjs em todas as chamadas da fila (GET, POST, regras e ficha), tratado como status 0. Nada de "Salvando…" preso.
8. **O que a tela mostra:** `estado` = `visto` com as pendentes aplicadas em ordem, cada uma cortada em 0..total, com as regras conhecidas. É a única conta do aparelho, nunca vai no envio, e a resposta a substitui. O DESFAZER usa o efeito real do alvo, se já veio, ou o que esta simulação deu a ele.
   **Desfazer** sempre põe uma ação DESFAZER na fila, mesmo se o alvo ainda não saiu do aparelho; não apaga nada localmente. Sai da pilha ao tocar. Ação confirmada com efeito todo zero também sai da pilha. O botão mostra o efeito real quando conhecido ("Desfazer −3 de vida").
9. **Recusa** (`p-message severity="error"`, no lugar das duas mensagens de hoje):
   - Ação com `motivo`: "Não entrou: dano de 5 em Braço direito. <motivo>" e **[Entendi]**. O número já é o do servidor.
   - 4xx no lote: situação `recusada`, tela com o valor do servidor **sem** as pendentes, botões de mudança desabilitados e "Não foi salvo: −5 de vida, −1 de essência. <mensagem do servidor>" com **[Tentar de novo]** e **[Descartar]**. A lista usa o `descrever` que já existe.
10. **Restaurar tudo** (só Mestre, depois da confirmação): espera a chamada em andamento, manda as pendentes e `RESTAURAR` no mesmo POST e limpa a pilha de desfazer. `RESTAURAR` **não vai para o localStorage nem se repete sozinho**: em falha, a mensagem de hoje e uma leitura. Senão, um "Restaurar" perdido poderia curar todo mundo uma hora depois. Sem conexão, segue desabilitado com o motivo.
11. **Quem pode tocar:** os botões só aparecem com `estado.podeEditar === true` e `canEdit(ficha)`. Enquanto não se sabe, números sem botões. `podeEditar` vem em toda leitura e resposta: a morte no meio aparece no ciclo seguinte. `lerFicha()` se repete no ciclo até responder uma vez (traz o `jogoId` das regras).
12. **Regras:** `lerRegras` com 404 usa as duas ligadas; qualquer outro erro mantém a última lida. Regra velha só afeta o número provisório.

## O que sai do código atual (`fila-sessao.service.ts`)
`Valores`, `Envio`, `soma`, `somaMembro`, `somar`, `confere`, `alvoEBase`, `_envio`, `doEnvio`, `conflito`, `mudancaEmConflito`, `aplicarConflito`, `reconciliar` (sobra só guardar o estado lido e avisar mudança externa), `confirmar`, a situação `'conflito'`, o `PUT /vida`, o `POST /resetar-estado` e o sufixo `-volta`.
Em `ficha-sessao-tab.component.ts`: a mensagem de conflito, "Não confirmado." e o ramo de conflito em `desfaz`.
Em `ficha.model.ts`: entram `podeEditar?: boolean` em `FichaEstadoCombate` e os tipos do BE-10. `AtualizarVidaDto` fica (o `FichasApiService` a usa).

## Os achados da revisão
| Achado | Vira |
|---|---|
| G1 duas abas dobram o dano | **back**: id repetido não aplica |
| G2 uma aba apaga a fila da outra | **front**: itens 2 e 3 |
| G3 dano e cura cortados pelo valor velho | **back** faz o corte; **front** manda o pedido inteiro (item 1) |
| G4 desfazer cura demais | **back**: desfaz o efeito real, uma vez |
| M1 500 repete a cada 2 s | **front**: item 6 |
| M2 chamada pendurada | **front**: item 7 |
| M3 morta com a aba aberta; leitura que não se repete | **back** recusa e devolve `podeEditar`; **front**: item 11 |
| M4 pergunta de conflito confusa | **deixa de existir** |
| M5 recusa mostra número não salvo e não diz o que descarta | **front**: item 9 |
| M6 erro passageiro religa as regras | **front**: item 12; e o **back** aplica a regra de verdade |
| B1 "Restaurar tudo" ignorado durante uma leitura | **front**: item 10 |
| B2 "✓ Salvo" com a leitura falhando | **front**: última leitura falhou sem pendência → "Última leitura às HH:MM" |
| B3 "O Mestre mudou sua vida" | **front**: "Sua vida mudou: 18 → 12." (Mestre: "A vida mudou: …") |
| B4 Enter aplica dano com os dois botões | **front**: com `modo` nulo, Enter não faz nada |
| Limite: resposta perdida e o Mestre devolve 5 | **back**: o id resolve |

## Testes a escrever primeiro
Sondas em `/private/tmp/claude-501/s/713755736772/scratchpad/sondas-fe6a` (`sonda-fila.spec.ts`, `sonda-tela.spec.ts`). Levar para os specs do pacote, trocando `PUT /vida` por `POST /sessao/acoes`; o arquivo de sonda não entra no commit.

| Sonda | Destino |
|---|---|
| S1 duas abas | vira: as duas mandam o **mesmo id** (o "conta uma vez" é o teste 1 do BE-10); uma terceira leitura mostra 13 |
| S2 aba não apaga a fila | vira, como está |
| S3, S3b, S3c valor velho na tela | viram: o corpo leva `valor` −5, +5 e MEMBRO −5 sem corte; a tela passa ao `estado` da resposta (13, 11, 13) |
| S4 desfazer | vira: manda DESFAZER com o `alvo`; o 3 vem da resposta (número provado no BE-10) |
| S5 500 repetido | vira, até 6 POSTs em 60 s, todos com o mesmo lote de ids |
| S6 chamada pendurada | vira: depois de 15 s, novo envio com os mesmos ids |
| S9 regras com 500 | vira, mais um caso com 404 |
| S10 leitura 403 com pendência | vira, com o 403 no POST: mostra 18 e o texto do item 9 |
| S11 restaurar durante leitura | vira: sai depois da leitura |
| S12 401 e volta | vira: mesmo id depois do login |
| S13 toque depois da recusa | vira: botões desabilitados até escolher |
| S14 resposta perdida e Mestre devolve | vira: o reenvio leva o mesmo id (número no BE-10, teste 2) |
| S7, S8 texto do conflito | saem; conferir que "Aplicar −" não existe mais |
| T1 morta no meio | vira, com `podeEditar: false` na leitura |
| T2 ficha não lida | vira e passa a afirmar: relê a ficha no ciclo e não mostra botões antes (hoje a sonda só imprime) |
| T3 "Salvo" com leitura falhando | vira |

Novos: ordem dos ids com vários toques no mesmo milissegundo; evento `storage` que remove ação confirmada por outra aba sem mostrar valor errado; `motivo` numa ação do meio não prende as outras; `RESTAURAR` não aparece no localStorage; Enter com `modo` nulo.
Dos specs atuais: (1), (4), (5) a (10), "toque durante o envio", "outro usuário" e "armazenamento cheio" ficam, com o endereço novo. (2), (3) e (3b) passam a conferir o mesmo id no reenvio. Saem (3c), (3d), "desfazer antes de gravar não chama o PUT", "desfazer e depois conflito" e o teste de tela do conflito.

## Verificação
Um por comando, pela fila: os dois specs da pasta; depois eslint nos arquivos alterados e `ng build`.
Pronto quando: tudo verde, roteiro abaixo passando na simulação do builder, gate COMPLETE ≥ 0,90. Se algo não bater, PARE e reporte.
Entrega: hashes, diff --stat, saída dos comandos, veredito do gate.

## Roteiro do QA (3b)
390x844, repetindo em 360x800 e deitado, claro e escuro, com o back real.
1. Vida 18, API parada: −5, "Não salvou". Abrir a ficha numa 2ª aba. Religar a API. Esperado: 13 nas duas.
2. Modo avião, duas abas abertas, −5 na aba 1, fechar a aba 1, religar. Esperado: 13.
3. Jogador vê 3, sem rede; o Mestre cura para 18; jogador −5; religar. Esperado: 13. Repetir com 5 no braço: braço com 5 de dano, vida 13. Repetir com 16 na tela, Mestre põe 6, jogador +5: 11.
4. Jogador vê 10, sem rede; o Mestre põe 3; jogador −5; religar: 0. Desfazer. Esperado: 3.
5. Vida 3, 5 no braço, Desfazer. Esperado: vida 3, braço como antes. Desfazer a mesma ação nas duas abas: conta uma vez.
6. Modo avião, três toques, fechar o navegador, reabrir com rede: entra uma vez.
7. Cortar a resposta do envio (não o envio) e o Mestre mudar a vida antes da nova tentativa, inclusive devolvendo o mesmo tanto. Esperado: o toque conta uma vez, **sem pergunta nenhuma**. Repetir com essência e com o desconto desligado (este, com o BE-6).
8. API com erro 500 por 1 minuto: tentativas em 2, 5, 15 e 30 s; ao voltar, conta uma vez.
9. Mestre marca a ficha como morta com a aba do jogador aberta: os botões somem em até 30 s; toque antes disso diz que não entrou, e por quê.
10. Sessão expirada com fila: login e volta, entra uma vez. Outra conta no aparelho: não vê nem envia a fila.
11. Com o BE-6: desligar o dano por membro e depois só o desconto, com a gaveta aberta. A vida segue a regra nova.
12. Curar, Aplicar dano, "Mais" (essência; "Restaurar tudo" só para o Mestre, cancelar e confirmar, também durante uma leitura), NPC visto por jogador, fonte do aparelho aumentada, iPhone com o teclado aberto.
13. Mestre e jogador tocando −1 ao mesmo tempo, 10 vezes cada, vida 100: 80 nos dois aparelhos.
14. Jogador −5 enquanto o Mestre dá XP ou equipa item na mesma ficha: o dano não some.

Da revisão do BE-10: `motivo` com efeito diferente de zero é "entrou em parte": mostrar só o motivo, sem "Não entrou". Com efeito zero: "Não entrou: <motivo>". Pendência no aparelho com mais de 25 dias é descartada com aviso, sem enviar (o servidor limpa os ids aos 30). RESTAURAR vindo de outro aparelho limpa a pilha de desfazer deste.
