# RESULTADO · Renascimento e ascensão
Analista - Fênix, 25/12. Lido em `wt-be-nivel` (ca76a4e9), `wt-be-companheiros` e `wt-ajuste`. Nada foi executado: os números do exemplo saem das fórmulas do código e da tabela padrão.

## 1. O que o Mestre disse, e como foi lido
| Palavras dele | Leitura | Certeza |
|---|---|---|
| "níveis de um a trinta e cinco. Teoricamente aí acaba o up" | O ciclo vai do 1 ao último nível da tabela | alta |
| "passa por algum tipo de treinamento dentro do jogo" | Quem concede é o Mestre. Não é automático nem botão do jogador | alta |
| "mantém os pontos da base, mantém os pontos que estão em outros" | As colunas base e outros não mudam | alta |
| "reinicia o ganho dos pontos em nível" | A coluna nível zera; o personagem volta ao nível 1 e ganha de novo | **média: dúvida 1** |
| "acho que é cinco vezes" | Limite 5, configurável | média |
| "depois do renascimento tem a ascensão, que é basicamente o mesmo processo" | Mesmo ato, contado à parte, depois dos renascimentos | alta |
| "o que muda são as vantagens que abrem e possíveis recursos" | Requisito de vantagem por ascensão. "Recursos" não foi explicado | **dúvida 5** |
| "pra uma campanha relativamente curta, só os níveis básicos" | Dá para desligar, e aí nada aparece | alta |

## 2. Regra proposta
1. **Uma parte do jogo, "Renascimento e ascensão", ligada por padrão.** Desligada: some o ato, o texto e, da lista de compra, a vantagem que exige isso. Quem nunca renasceu não vê diferença nenhuma.
2. **Dois limites:** até 5 renascimentos e até 1 ascensão. De 0 a 20; ascensão 0 desliga só ela.
3. **Quando abre:** o nível atual tem "Permite renascimento" marcado. Isso já existe na tabela de níveis (padrão: 31 a 35) e hoje não faz nada. Não se cria outro campo.
4. **Ordem:** a ascensão abre quando os renascimentos chegam ao limite, nos mesmos níveis.
5. **O ato é do Mestre**, com prévia, motivo opcional e desfazer.

**Lista livre de etapas: avaliada e recusada.** Pediria cadastro novo, ordem, vínculo em cada requisito, contagem por etapa na ficha, exportar, duplicar e mais uma tela, para uma terceira etapa que ninguém pediu. Dois contadores usam o `Ficha.renascimentos` que já existe, e o requisito fica igual ao de nível ("tipo e quantidade").

## 3. Efeito em cada número
| Número | Ao renascer ou ascender | Por quê |
|---|---|---|
| Nível | volta a 1 | reinicia o ciclo |
| XP | volta a 0, com lançamento no histórico | o nível sai sempre do XP: sem zerar, o próximo XP devolveria o nível 35 |
| Atributo, coluna base | fica | palavras do Mestre |
| Atributo, coluna nível | zera | palavras do Mestre |
| Atributo, coluna outros | fica, sozinha: é calculada de raça, vantagens e itens | palavras do Mestre |
| Pontos de atributo | base guardada + tabela do nível novo | senão a ficha nasceria devendo |
| Pontos de atributo não gastos | somem; a prévia avisa | eram da coluna nível |
| Limitador | o do nível novo; só barra quem sobe, como hoje | sem regra nova |
| Aptidões | ficam; os pontos do ciclo novo somam | só têm base |
| Vantagens | ficam, inclusive as de raça e classe por nível | alimentam "outros" |
| Pontos de vantagem | os já ganhos ficam; os do ciclo novo somam | é o que paga as vantagens que abrem (dúvida 2) |
| Vida, essência | +1 por renascimento e +1 por ascensão; enchem se "Subir de nível recupera" estiver ligada | a soma do renascimento já existe; "o mesmo processo" |
| Ameaça | idem na soma | ver "defeito" abaixo |
| Títulos, itens, dinheiro, condições, prospecção, ajustes do Mestre | ficam | item equipado continua equipado; para equipar de novo vale o requisito |
| Companheiros | acompanham o nível do dono, então também voltam ao 1; não renascem | é a regra do BE-79, sem mudança |

**Defeito achado:** `FichaAmeaca.renascimentos` nunca é preenchido fora de teste. A ameaça mostra a parcela, mas soma sempre 0, ao contrário do que o glossário diz. O BE-88 corrige; muda **um teste existente** (`FichaCalculationServiceTest`, ameaça 5 → 6). Ficha com 0 renascimentos não muda.

**Cuidado com a coluna base.** Subir de nível grava em "nível", mas o assistente de edição grava em "base". Quem distribuiu pontos de nível pelo assistente levaria tudo. Por isso a prévia mostra a base de cada atributo e o Mestre pode baixá-la antes de confirmar.

### Exemplo: Kael, nível 35, tabela padrão
Sem pontos de raça e classe, para a conta caber. Raça dá Vigor +2; vantagens dão 10 de vida; itens dão 3 de ameaça.

| | Antes | Depois do 1º renascimento |
|---|---|---|
| Nível / XP | 35 / 640.000 | 1 / 0 |
| Vigor (base + nível + outros) | 2 + 40 + 2 = **44** | 2 + 0 + 2 = **4** |
| Sabedoria | 1 + 20 + 0 = **21** | 1 + 0 + 0 = **1** |
| Força | 0 + 42 + 0 = **42** | 0 + 0 + 0 = **0** |
| Pontos de atributo | 105 ganhos, 105 usados | 3 guardados + 3 do nível 1 = 6; 3 usados, **3 livres** |
| Limitador | 120 | 10 |
| Pontos de aptidão | 35 ganhos, 30 usados | 35 + 1 = 36; 30 usados, **6 livres** |
| Pontos de vantagem | 53 ganhos, 50 usados | 53 + 6 = 59; 50 usados, **9 livres** |
| Vida | 44 + 35 + 10 = **89** | 4 + 1 + 10 + 1 = **16**, cheia |
| Essência | ⌊65 / 2⌋ + 35 = **67** | ⌊5 / 2⌋ + 1 + 1 = **4**, cheia |
| Ameaça | 35 + 3 = **38** | 1 + 3 + 1 = **5** |

De volta ao 35, Kael tem 108 pontos de atributo (eram 105), 70 de aptidão e 106 de vantagem. **A queda no dia é grande, e o ganho do ciclo vem quase todo das vantagens.** Vale mostrar esta tabela ao Mestre: é o jeito mais rápido de responder às dúvidas 1 e 2.

## 4. Vantagens que exigem renascimento
- Dois tipos novos de requisito, `RENASCIMENTO` e `ASCENSAO`, com quantidade. Valem para vantagem e, pelo BE-64, para aptidão.
- **Jogo novo:** as 11 já nascem com o requisito (10 pedem 1; Previsão em Combate pede 2).
- **Jogo que já existe:** nada muda sozinho. Em Regras do jogo, "Exigir o que a descrição já diz" mostra as vantagens cujo texto traz "Requer N Renascimento" e quantos personagens já as têm; o Mestre confirma. Quem já comprou mantém, mas só sobe de nível nela cumprindo.
- Depois de renascer, vantagem comprada por quem tinha nível 20 ou Vigor 20 **não** aparece como irregular. Para subir o nível dela, vale o requisito de hoje.
- Sugestão, sem pacote: o CSV antigo diz que Ação em Cadeia pede também Ataque Adicional; o texto do sistema não diz.

## 5. Quem já está no meio
O Mestre abre a ficha e usa **"Já renasceu antes"**: informa quantos renascimentos e ascensões, e confere base e nível de cada atributo. O sistema calcula os pontos de aptidão e vantagem dos ciclos passados (cada um até o nível 35, com raça e classe) e o Mestre pode corrigir. Caminho completo: criar a ficha, dar o XP do ciclo atual, "Já renasceu antes". Vale para NPC, sem a parte de pontos.

## 6. Telas
**Ficha, menu Ações (só Mestre):** "Renascer" ou "Fazer ascender", só quando o próximo passo existe. Nível ainda fechado: não aparece no menu; a parte Personagem diz "Renasce a partir do nível 31". Também "Já renasceu antes" e, depois de um ato, "Desfazer renascimento".

```
390 px, ocupa a tela
┌──────────────────────────────┐
│ Renascer                   × │
│ Kael, 1º renascimento de 5   │
│                              │
│ Nível           35 → 1       │
│ Vida            89 → 16 cheia│
│ Essência        67 → 4  cheia│
│ Ameaça          38 → 5       │
│ Para distribuir              │
│ 3 atributo, 6 aptidão,       │
│ 9 vantagem                   │
│                              │
│ Base que fica                │
│ Vigor      44 → 4    [−] 2 [+]
│ Sabedoria  21 → 1    [−] 1 [+]
│ Força      42 → 0    [−] 0 [+]
│                              │
│ Ficam: vantagens, aptidões,  │
│ itens, títulos e dinheiro.   │
│ Íris também volta ao nível 1.│
│ Motivo (opcional) [        ] │
├──────────────────────────────┤
│ [       Renascer Kael      ] │
│           Cancelar           │
└──────────────────────────────┘
```
1280 px: diálogo de 38rem, na mesma ordem.

**Jogador no celular:** o topo segue "Nível 1"; em Personagem, "1 renascimento". Ao renascer: "Kael renasceu" e a faixa de pontos de hoje, "Você tem 3 pontos de atributo, 6 de aptidão e 9 de vantagem para usar." O histórico de XP ganha a linha "1º renascimento · nível 35 → 1".

**Regras do jogo:** interruptor no grupo Personagem; ligado, abre os dois limites, a frase "Abre nos níveis 31 a 35" com ligação para Níveis, e o botão das vantagens.

**Desfazer:** só o último ato, sem prazo. Devolve nível, base, coluna nível e contador; o XP ganho depois soma ao de antes. O que foi distribuído em atributo no ciclo novo volta a ser como era. Aptidão e vantagem compradas depois ficam, e a prévia avisa se faltar ponto.

## 7. Encaixe com o que está em construção
**Nada do que está sendo feito agora precisa mudar**, por isso não houve aviso.

| Pacote | Encaixe |
|---|---|
| BE-75 | Fica igual. O BE-89 acrescenta um método ao `RecuperacaoDoNivel`: hoje descer de nível não enche. Precisa estar aprovado antes |
| BE-73, BE-76 | Mesmo molde de regra; `RENASCIMENTO` entra no fim de `ParteDoJogo`, **depois** de `COMPANHEIROS` (BE-80) |
| BE-79 | Sem mudança. O BE-89 chama `acompanharDono` no fim |
| BE-81 | `crescer` já trata descer |
| BE-64 | Vem antes do BE-91, que acrescenta dois tipos ao avaliador único |
| BE-86 | Usar a consulta nova de Mestre aprovado |
| BE-68 a 71 (IA) | Renascer não é proposta de IA. O requisito novo entra nas propostas de vantagem, com teste no BE-91 |
| BE-63, FE-89 (cache) | O pacote de regras leva os dois limites; quem vier depois ajusta |
| FE-111, FE-147 | Sem mudança: as parcelas vêm do servidor |
| FE-120 | Antes do FE-150: o texto entra na parte Personagem |
| FE-124 | Mesma tela de Regras; o FE-149 vem depois |
| Exportar, duplicar jogo | Levam a regra e os requisitos |
| Duplicar ficha | Leva contadores e pontos guardados; não leva o desfazer |

## 8. Dúvidas para o Mestre
| # | Pergunta | Se ninguém responder | Se a resposta for outra |
|---|---|---|---|
| 1 | Ao renascer, os pontos que estavam na coluna nível somem e são ganhos de novo, ou ficam somados no personagem? | Somem | BE-92 |
| 2 | Os pontos de vantagem e de aptidão são ganhos de novo a cada ciclo, somando aos que já tinha? | Sim, somam | BE-92 |
| 3 | Quantas ascensões existem? Precisa ter feito os 5 renascimentos antes? | 1, e precisa dos 5 | só trocar o limite; tirar a ordem é ajuste pequeno |
| 4 | Pode renascer já no 31, como está na tabela, ou só no 35? | A partir do 31 | desmarcar na tabela |
| 5 | Que recursos a ascensão dá (pontos, item, poder)? | Nada automático: o Mestre entrega o que quiser | pacote novo, depois de saber |

A 1 e a 2 mudam a força do personagem. **Vale perguntar antes de publicar**; a construção pode começar, porque o resto não depende delas.

## 9. Ordem
| | Pacote | O que entrega | Depende de |
|---|---|---|---|
| 1 | BE-88 | Regra, contadores e pontos guardados | BE-75, BE-80, BE-86 |
| 2 | BE-89 | Renascer, ascender, prévia, desfazer, histórico | BE-88, BE-79 |
| 3 | BE-90 | Já renasceu antes | BE-89 |
| 4 | BE-91 | Requisito de vantagem e as 11 | BE-88, BE-64 |
| 5 | FE-149 | Regras do jogo e requisito no cadastro | BE-91, FE-96, FE-124 |
| 6 | FE-150 | Renascer, desfazer e o que o jogador vê | BE-89, FE-120 |
| 7 | FE-151 | Já renasceu antes, personagem e NPC | BE-90, FE-150 |
| — | BE-92 | Só se a resposta 1 ou 2 mudar o padrão | resposta do Mestre |

BE-90 e BE-91 podem andar juntos. **Publicar o servidor junto do FE-150:** a tela de hoje não conhece o lançamento de renascimento no histórico.
