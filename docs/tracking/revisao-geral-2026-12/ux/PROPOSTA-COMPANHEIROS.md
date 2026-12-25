# Proposta: companheiros do personagem
Pedido do dono (25/12): "ele é um caçador e tem uma águia, aí tem a ficha da águia". Vale para lobo, montaria, invocação e capanga.
Encaixa em `PROPOSTA-JOGADOR.md` (Sessão do FE-121) e `PROPOSTA-MESTRE.md` (Painel do FE-94 e FE-97, menu do FE-96).

## 1. O caso do começo ao fim
Kael é caçador, nível 3. O jogador é a Ana.
1. O Mestre abre a ficha do Kael, toca em "Ações" e em **Novo companheiro**. Escreve "Íris", tipo "Águia", e os atributos: Agilidade 8, Vigor 4. Toca em "Criar companheiro".
2. Íris nasce pronta, no nível 3 do Kael e com a vida cheia: 7 (Vigor 4 + nível 3, na conta de vida padrão).
3. O Mestre abre a ficha da Íris e põe a habilidade "Garras, 1d6".
4. Na Sessão do Kael, a Ana vê **Companheiros**: "Íris, Águia, Vida 7/7". Toca em "Dano ou cura" e tira 3: 4/7. O Mestre vê na hora.
5. No Painel, Íris aparece recuada embaixo do Kael. O Mestre marca só ela e aplica "Caído".
6. O Mestre dá XP ao grupo. Kael recebe uma vez só e passa ao nível 4. Íris vai junto para o 4 e enche: 8/8.
7. Íris cai em combate e o Mestre a marca como morta. A ficha continua guardada, fora da Sessão.

## 2. O que é um companheiro
**É uma ficha de verdade, curta, ligada a um dono.** Reaproveita a ficha que já existe.

| Caminho | O que custa |
|---|---|
| **Ficha com dono (escolhido)** | Um vínculo novo. Vida, dano, condições, habilidades, imagem, tempo real e uso sem rede já funcionam |
| Cadastro separado | Refazer tudo isso, e manter dois de cada |

O risco do escolhido: as listas de hoje separam só "NPC" de "não NPC". Sem cuidado, a águia contaria como personagem. O BE-77 trata lista por lista.

| Pede ao criar | Não pede |
|---|---|
| Nome, tipo (texto livre: Águia, Lobo, Cavalo), atributos, descrição opcional | Raça, classe, gênero, índole, presença, aparência, kit, dinheiro, pontos a distribuir |

Imagem, habilidades, vantagens, itens e anotações se acrescentam depois, na ficha dele.

## 3. Quem faz o quê
| | Mestre | Jogador dono | Outros jogadores |
|---|---|---|---|
| Criar, duplicar, marcar como morto | sim | não | não |
| Atributos, aptidões e vantagens | sim | **não** | não |
| Vida, essência, habilidades, itens, imagem, anotações, nome | sim | sim | não |
| Ver | sim | sim | não |

Companheiro não tem saldo de pontos. Se o jogador pudesse mexer nos atributos, daria a força que quisesse à águia. Por isso os números são do Mestre.
**NPC também tem companheiro.** Segue a regra de NPC: só o Mestre vê, e cada um tem a sua visibilidade. O jogador que vê o lobo não descobre de quem ele é.
Companheiro não tem companheiro.

## 4. Evolução
- **Padrão: acompanha o dono.** Sobe junto, desce junto se o Mestre corrigir o XP, e ao subir enche vida e essência (BE-75).
- **Alternativa, por jogo: XP próprio.** Só o Mestre dá XP, então isto cobre também "só o Mestre decide".
- "Dar XP ao grupo" nunca inclui companheiro.
- O nível já entra na conta de vida e nas fórmulas. Os atributos mudam pela mão do Mestre ou pelo modelo (parte 7).

## 5. Telas
### Sessão do dono, 390 px (depois de "Para rolar", na ordem do FE-121)
```
Companheiros
Íris                      Vida 4/7
Águia · Nível 3           ▓▓▓▓▓░░░
■ Caído, 2 rodadas
                  [ Dano ou cura ]
----------------------------------
Bruma                    Vida 12/12
Lobo · Nível 3           ▓▓▓▓▓▓▓▓
                  [ Dano ou cura ]
```
Tocar no nome abre a ficha dele. "Dano ou cura" abre a mesma janela que o Mestre usa no Painel. Sem companheiro, o jogador não vê nada; o Mestre cria pelo menu "Ações".

### Sessão do dono, 1280 px
O mesmo bloco, na coluna onde ficar "Para rolar", uma linha por companheiro:
```
Companheiros
Íris   Águia · Nível 3    ▓▓▓▓▓░░░ Vida 4/7    ■ Caído    [ Dano ou cura ]
```

### Ficha do companheiro
```
390                                1280
←  Íris                  Nível 3   ←  Íris                    ♥ 4 Vida, de 7  ⋮
   Águia · de Kael >           ⋮      Águia · companheiro de Kael >
```
"de Kael" leva ao dono, e "voltar" também. As abas são as mesmas. Somem aparência, "Distribuir pontos" e, acompanhando o dono, "Conceder XP".

### Painel do Mestre
```
390                                1280
[ ] Kael                           [ ] Kael   Nv 3 · Ana    ▓▓▓ Vida 20/22    +XP  Dano ou cura
    Nv 3 · Ana                        [ ] Íris   Águia      ▓▓░ Vida 4/7           Dano ou cura
    Vida 20/22                     [ ] Dara   Nv 3 · Bia    ▓▓▓ Vida 18/18    +XP  Dano ou cura
    [ ] Íris · Águia
        Vida 4/7
```
"Personagens (2)" continua contando só personagens. "Todos" e "Dar XP ao grupo" não pegam companheiro. Marcar Íris serve para condição; "Avançar rodada" já a inclui.

### Minhas fichas
Dentro do cartão do Kael, uma linha por companheiro: "Íris · Águia >".

## 6. O que acontece quando…
| Situação | O que acontece |
|---|---|
| O companheiro morre | O Mestre marca. Sai da Sessão, fica em "Fora de jogo". Não volta, como toda ficha morta |
| O dono morre ou é abandonado | O companheiro **não** muda. Se está ativo, vira linha própria no Painel, com "Companheiro de Kael" |
| O jogador sai ou é banido | As duas fichas ficam no jogo, com o Mestre, como hoje |
| Perde a vantagem que deu o companheiro | Nada muda sozinho. O Mestre decide |
| Duplicar o personagem | A cópia vai sem os companheiros, e a janela avisa |
| Duplicar o companheiro | Mais um igual, do mesmo dono. Só o Mestre. Serve para "três lobos" |
| Duplicar ou exportar o jogo | Vão as regras e os modelos. Fichas não vão, como hoje |
| Excluir um NPC com companheiros | Vão junto, e a confirmação diz os nomes |
| O Mestre desliga a parte | Somem das telas e continuam guardados, acompanhando o nível. Ligar traz de volta |

## 7. Tamanho das entregas
**Primeira versão, resolve o caçador e a águia:** o Mestre cria à mão, o jogador usa na Sessão, sobe de nível junto, Painel e regras.

**Segunda:** modelos do Mestre. Cadastra "Lobo" uma vez, com atributos e quanto cada um cresce por nível, e usa em qualquer ficha. O jogo começa sem modelo nenhum: os números são do Mestre.

**Depois, sem pacote:** classe, raça ou vantagem entregar o companheiro sozinha; jogador pedir e o Mestre aprovar; IA criar modelos (MCP); habilidades no modelo; passar companheiro para outro dono.

## 8. Regras do jogo
| Opção | Padrão | Escolhas |
|---|---|---|
| Companheiros | ligada | ligar, desligar |
| Como evoluem | acompanham o nível do dono | ou XP próprio |
| Limite por personagem | sem limite | 1 a 20; mortos e abandonados não contam |

O nome da parte não é configurável: aparece em muitas frases. O **tipo** é livre, e é o que a mesa lê.

## 9. Ordem de construção
| | Pacote | O que entrega | Depende de |
|---|---|---|---|
| 1 | BE-77 | Vínculo, criação, listas e permissões | — |
| 2 | BE-79 | Acompanhar o nível do dono | BE-75, BE-77 |
| 3 | BE-80 | Regras: ligar, evolução, limite | BE-76, BE-79 |
| 4 | FE-140 | Sessão do dono, ficha do companheiro, Minhas fichas | BE-77, FE-120, FE-121 |
| 5 | FE-141 | Criar, editar e duplicar | FE-140 |
| 6 | FE-142 | Painel do Mestre | FE-140, FE-94, FE-97 |
| 7 | FE-143 | Opções em Regras do jogo | BE-80, FE-124 |
| 8 | BE-81 | Modelos (segunda versão) | BE-80 |
| 9 | FE-144 | Tela de modelos e criar a partir de um | BE-81, FE-96, FE-141 |

**Não publicar o BE-77 sem o BE-79:** a águia nasceria no nível do dono e pararia ali.
O número BE-78 já é de outro pacote.

## 10. O que não muda
Personagens, NPCs, contagens, "Dar XP ao grupo", cálculos, a vantagem Capangas e fichas existentes. Nenhuma ficha atual vira companheiro.

## 11. Decidido aqui, sem pergunta em aberto
Tudo o que mexe na regra do jogo ficou configurável, com o padrão mais simples.
**Só se o dono quiser mudar depois:** a vantagem Capangas criar a ficha do capanga sozinha a cada nível. Hoje ela só diz "+1 aliado", e aqui continua assim.
