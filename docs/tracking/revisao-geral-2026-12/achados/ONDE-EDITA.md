# ONDE-EDITA · Varredura de UX como Mestre e como jogador (28/12/2026)

**Versão testada:** servidor `ensaio-13` (c3d012b2) e telas `fix/fe-juncao-13` (f70956d4). O código das duas é igual ao de `origin/main`, a versão publicada. Teste local, jogo novo com as regras prontas; produção não foi usada.
**Como:** 390 px primeiro, depois 1440 px, claro e escuro. Prints em `/private/tmp/claude-501/s/713755736772/scratchpad/prints-onde` (o nome entre parênteses é o arquivo).

## Resposta curta à queixa
O sistema explica bem **de onde vem** cada número, mas quase nunca diz **onde mudar**. Nos detalhes que abri na ficha (bônus, aptidão, vida, essência, ameaça, atributo, vantagem, item e habilidade), nenhum leva à regra que os criou. A busca de Configurações, que seria a saída, não acha as palavras escritas na própria ficha. E uma trava importante, a raça de cada classe, não tem onde ser editada.

## Trava
| # | Tela | O que acontece | O que a pessoa esperava | Conserto mais simples |
|---|---|---|---|---|
| T1 | Configurações > Classes e Raças | A classe tem a regra "Só para as raças", que aparece no detalhe, e **nenhum campo para mudar**. O mesmo vale para "Insólita: só o Mestre concede". Em Raças, Humano diz "todas as classes", mas a criação só oferece 4 das 26. (`classe-so-para-racas-1440`, `wiz-1-classes`) | Abrir a classe e escolher as raças; ler em Raças a verdade | Pôr em Editar classe "Só para as raças" (vazio: qualquer raça) e o interruptor "Insólita". O servidor já aceita os dois. Em Raças, contar as classes que ela pode mesmo ter. O campo das raças já estava pedido no FE-201; só o detalhe foi feito |
| T2 | Editar personagem ou NPC já criado > Revisão | **"Voltar e escolher" e "Editar equipamentos" não fazem nada.** O aviso "Falta escolher: grupo 1 de Tenart" fica para sempre, porque a edição tem 5 passos e o de Equipamentos não existe. Igual em 390 e 1440 (`npc-voltar-e-escolher`, `npc-revisao-morto-1440`) | Ir escolher a arma | Sem o passo Equipamentos, levar os dois botões à Mochila da ficha, ou mostrar o passo quando falta escolha. Origem: `ficha-wizard.component.ts:2841` |
| T3 | 22 telas de Configurações | **Cancelar fecha e apaga o que foi digitado, sem perguntar.** Editando, o voltar do celular fez o mesmo nas 21 telas testadas; Esc no computador também, em Habilidades. Só Condições pergunta sempre. Itens pergunta ao criar (visto no código), mas não ao editar | "Descartar as alterações?", como em Condições | Uma peça comum com a pergunta que Condições já usa, quando algo mudou |
| T4 | Editar classe | Duas regras de gravar na mesma janela. Teste: mudei a descrição, removi um bônus e toquei em Fechar. **O bônus saiu na hora e 3 fichas foram recalculadas; a descrição se perdeu calada.** A pergunta de remover não avisa que mexe nas fichas (`classe-remover-bonus`) | Salvar grava tudo; fechar avisa | Já desenhado em UX-CLASSE-NPC (FE-210). Até lá: Fechar pergunta se nome ou descrição mudou, e a remoção diz "As fichas desta classe serão recalculadas" |

## Confunde
| # | Tela | O que acontece | O que a pessoa esperava | Conserto mais simples |
|---|---|---|---|---|
| C1 | Ficha do Mestre, todas as abas | Tocar em B.B.A, Aparar, Vida, Força mostra a conta e termina ali. Não cita "Dar ajuste" nem a tela da fórmula (`f-mestre-1-sessao-B_B_A`) | Mudar dali | No fim do detalhe, só para o Mestre: **"Ajustar neste personagem"** (abre Dar ajuste preenchido) e **"Mudar a regra do jogo"** (abre a tela certa no item) |
| C2 | Ficha: vantagem, item da mochila, habilidade | O detalhe só tem Revogar, Remover ou "Tirar da ficha". Não leva ao cadastro. O item diz "Do catálogo" sem ligação (`hab-detalhe-mestre`) | "Editar" | "Editar no cadastro", só para o Mestre, com aviso de que vale para todos |
| C3 | Configurações, detalhe dentro de detalhe | Em Raça > Adaptabilidade Humana, o detalhe da vantagem não tem Editar (`raca-detalhe-vantagem`). Em Editar classe, a habilidade só tem Nível e Tirar: o nome não abre (`classe-habilidades`) | Corrigir o texto dali | "Editar" também no detalhe aberto por ligação; nome da habilidade abre a edição |
| C4 | Buscar configuração | **23 de 34 palavras não acham nada**: BBA, vida, ímpeto, dano, ameaça, iniciativa, conflito, influência, sorte, aprovar, d20, efeito, exportar… "Ataque" leva a Habilidades, não a Bônus | Achar pela palavra que está na ficha | Completar `palavras` em `config-telas.ts` e incluir na busca os nomes das partes de Regras do jogo e dos bônus e atributos cadastrados |
| C5 | Painel > Dano ou cura > "Mudar a vida máxima" | Leva a Ficha > Personagem, onde nada fala de vida. É preciso adivinhar "Dar ajuste" e escolher Vida (`painel-vida-max`) | Abrir já o campo | Abrir Dar ajuste com Vida escolhida |
| C6 | Vantagens da ficha e da criação | O que veio da raça aparece como **"Dado pelo Mestre"**. A da classe diz "Da classe Espadart" (`jog-insolitus`) | "Da raça Humano" | Usar a origem de verdade. Origem: `ficha-vantagens-tab.component.ts:956` e `:1017`, `step-vantagens.component.ts:1077` |
| C7 | Convite do jogo | Três textos mandam tocar em **"Pedir para entrar"**, e o jogo novo mostra **"Entrar no jogo"** e entra direto. "Aprove os pedidos aqui" também não acontece | O botão com o nome dito | Trocar o texto conforme "Aprovar quem entra" (`jogo-detail:151` e `:261`, `guia.textos:16`) |
| C8 | Criação > Equipamentos | Um Espadart com Força 1 recebe da classe 9,2 kg com limite 8 e perde 2 de Agilidade. A tela pede "Alivie 1,2 kg", mas não vi como tirar item ali (`wiz-5`) | Tirar um item ou não ser punido pelo kit | Dizer "Você pode tirar itens na Mochila depois de finalizar" ou deixar tirar aqui. Mudar peso ou regra é decisão do dono |
| C9 | Criação > Equipamentos | O interruptor desligado se chama "Na mochila". Parece que o item **não** está na mochila | Saber o que liga | Rótulo fixo "Equipar"; o estado vai no apoio |
| C10 | Editar personagem | Para mudar só o nome não há Salvar no passo 1. "Próximo" já grava, sem dizer; voltar perde o nome. "Sair e continuar depois" fala como se fosse rascunho (`npc-editar-nome`) | Salvar em qualquer passo | Na edição, "Salvar" em todos os passos |
| C11 | Pontos ganhos ao subir | Atributo e aptidão ficam em Níveis; vantagem, em Pontos de vantagem; os extras, em Classes e em Raças. Uma tela não cita a outra | Ver num lugar o que o nível dá | Em Níveis, mostrar os pontos de vantagem do nível, com ligação para a outra tela, e vice-versa |
| C12 | Pontos de vantagem > Novo | Abre sempre no nível 1, que já existe: Criar dá erro (`pv-nivel-repetido`) | O próximo nível livre | Sugerir o primeiro nível sem registro |
| C13 | Tipos de item > "Requer Duas Mãos" | Fora do cadastro e do detalhe, não achei no código nada que use o campo. A ajuda foi escrita e não aparece | Que impeça escudo junto | Dizer "Só informa: não impede equipar" e ligar a ajuda pronta |
| C14 | Novo conflito | "Lutar" fica apagado sem dizer por quê. NPC em rascunho pode ser marcado e o erro diz **"O lado Lado A não tem ninguém de pé"** (`conflito-com-rascunho`) | Saber o que falta | "Escolha ao menos um NPC de cada lado"; rascunho fora da lista ou com "Falta finalizar"; tirar o "lado" repetido |
| C15 | Jogador > Editar, ficha finalizada | Ele troca a própria classe com "Próximo", **sem pergunta**. A vantagem da classe antiga ficou, agora como "Da classe ou raça" (`jog-troca-classe`) | Aviso do que muda | **Pergunta ao dono:** depois de finalizar, o jogador pode trocar raça e classe? Se sim, confirmar antes; se não, travar para ele |
| C16 | Exportar e importar configurações | Só em Meus jogos > Ações. Dentro do jogo, "Mais" tem Editar, Duplicar e Excluir, e Duplicar não está na outra lista | O mesmo menu nos dois | Igualar os dois menus |

## Incomoda
| # | Tela | O que acontece | Conserto mais simples |
|---|---|---|---|
| I1 | Revisão da ficha | "Masculino · Bom · Bom": não diz qual é índole e qual é presença | "Índole Bom · Presença Bom", como na ficha |
| I2 | NPCs | Tocar no nome não abre a ficha; "Excluir" em vermelho em cada linha; sem "Editar" no menu (`mestrenpcs-390-claro`) | Nome abre; Excluir e Editar em Ações (PADROES-UI, 5) |
| I3 | Mochila | Cantil, Pederneira, Mochila e Saco de Dormir têm "Equipar" sem dar nada | Só oferecer em item que tenha efeito ou se vista |
| I4 | Mochila do Mestre | "Precisa do nível 3. **Você** está no 2", falando do personagem; o mesmo em "Você tem 4 pontos" | Para o Mestre, "O personagem está no 2" |
| I5 | Pontos de vantagem | Os títulos são "Editar Configuração" e "Novo Nível com Pontos" | "Editar pontos do nível 1" e "Novo nível" |
| I6 | Aptidões | "FISICA" e "MENTAL", sem acento e em maiúsculas | Corrigir no conteúdo pronto |
| I7 | Resultado do conflito | "Lado A **venceram**" | "Lado A venceu" |
| I8 | Alterar tipo de usuário | "Role padrão" ao lado de "Tipo de usuário"; o botão é "Confirmar" | "Papel: Jogador ou Mestre"; "Salvar papel" |
| I9 | Listas paginadas | Número da página com 13,3 px (mínimo do padrão: 14) | Ajustar o tamanho |
| I10 | Ajuda de Vantagens | "Depois de comprada, o jogador não desfaz": no rascunho ele desfaz | "Depois de finalizar, só o Mestre desfaz" |

## Gosto, não é defeito
- Índole e Presença têm opções de mesmo nome ("Bom", "Neutro"); nomes diferentes ajudariam.
- A lista de Atributos mostra a fórmula crua ("ímpeto total * 8"); uma frase com exemplo seria mais leve.
- "Painel" no menu e "Sessão" no título são a mesma tela.
- Em NPCs, no celular, três botões largos ocupam o topo antes da lista.
- Nível e "Humano · Espadart" na ficha não são tocáveis; o jogador poderia reler a classe dali.

## Se eu quiser mudar isto, onde é?
Toques contados a partir da ficha aberta. "Sim" quer dizer que a tela mostra o caminho.

| O que está na ficha | Só neste personagem | Para o jogo todo | A tela mostra? |
|---|---|---|---|
| Vida, essência, ameaça | Ficha > Personagem > Dar ajuste | Regras do jogo > Cálculos da ficha (vida e essência) | não |
| B.B.A e outros bônus | Dar ajuste ou Anotar Glória | Bônus > fórmula; Classes > Bônus por nível | não |
| Atributo | Distribuir pontos ou Dar ajuste | Atributos; Raças > Bônus em atributos | em parte |
| Aptidão | Distribuir pontos ou Dar ajuste | Aptidões; Classes > Aptidões | em parte |
| Nível e XP | Conceder XP; Histórico > Corrigir | Níveis | só o do personagem |
| Vantagem | Vantagens > abrir > Revogar | Vantagens | não |
| Habilidade | Ações > Tirar da ficha | Habilidades; Classes > Habilidades | não |
| Item: efeito, peso, preço | Detalhe > Dar efeito | Catálogo de itens | só o efeito |
| Limite e penalidade de carga | sem caminho direto | Atributos > ímpeto da Força; Regras do jogo > Peso e carga | não |
| Parte do corpo | sem caminho direto | Membros do corpo | não |
| Dinheiro | Mochila > Ganhar ou Gastar | Moedas | sim |
| Raça e classe | Ações > Editar > passo 1 | Raças; Classes (**sem o campo de raças: T1**) | em parte |
| Regras da luta | não se aplica | Regras do jogo > Conflitos > Ajustar as regras da luta | não |

## Pacotes de conserto (sem arquivo em comum)
| Pacote | Resolve | Arquivos |
|---|---|---|
| **1. Classe e raça** (junto do FE-210) | T1, T4 e, em T3 e C3, a parte destas telas | `classes-config/`, `racas-config/`, `detalhe-classe.ts`, `detalhe-raca.ts` |
| **2. Cadastros sem perder texto** | T3 nas outras telas, C11, C12, C13, I5, I9, I10 | os demais `configs/*-config/`, a peça comum da pergunta, `ajuda.textos.ts` |
| **3. Do número à edição** | C1, C2, C6 (ficha), resto de C3, I3, I4 | `ficha-detail/`, `detalhe-gaveta.component.ts` |
| **4. Criar e editar personagem** | T2, C6 (criação), C8, C9, C10, C15, I1 | `ficha-form/` |
| **5. Caminhos e mesa** | C4, C5, C7, C14, C16, I2, I7, I8 | `config-telas.ts`, `config-sidebar`, `jogo-detail`, `jogos-list`, `guia.textos.ts`, `npcs/`, `conflitos/`, `dashboard/`, `admin/`; no servidor, a frase do conflito |

**Ordem sugerida:** 4 (botões mortos), 1, 2, 3, 5.
**Cuidados:** o pacote 5 usa `npcs/`, o mesmo do FE-209: não rodar juntos. C5 precisa que o pacote 3 aceite abrir Dar ajuste já preenchido. I6 é conteúdo pronto do servidor, fora dos cinco.

## O que funciona bem
Criar e finalizar ficha, criar NPC por dificuldade, dar XP e subir de nível, comprar vantagem, dar dinheiro, bloquear item sem o nível e rodar uma luta: tudo foi até o fim. Nas 17 telas do Mestre e 6 do jogador medidas, nenhuma rolou para o lado, e em 390 px nenhum botão ficou com menos de 40 px.

## Não visto
- Badalares (desligados por padrão), renascimento e companheiros a fundo, regras da influência, IA, impressão e imagens.
- Aplicar o resultado da luta nas fichas; item que exige atributo (só testei nível); NPC revelado visto pelo jogador.
- Aparelho de verdade: 390 px foi simulado no navegador. No claro em 390 e no escuro em 1440 medi e fotografei as telas; os fluxos completos foram feitos quase todos no escuro em 390.
