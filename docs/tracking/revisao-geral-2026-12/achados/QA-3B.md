# Teste funcional 3b (QA - Vigia)

## FE-2 · base das telas de configuração e tema (24/12)

Ambiente: http://localhost:4211, Mestre QA, jogo "QA 3B FE2" (criado para o teste), "Jogo Vazio" e "Klayrah QA". Back trocado às 10:41 (BE-1, BE-4, BE-5, BE-7). Prints em `prints/3b/`.

**Veredito: não passou.** Dois ajustes são do FE-2 (R1, R2). O resto do pacote passou.

| Item | Resultado | Print | O que corrigir |
|---|---|---|---|
| Lista em cartões sem rolagem lateral, Editar e Excluir visíveis (390, 360; claro e escuro), 16 telas que usam a base | passou | `390esc-*`, `390cla-*`, `360esc-*`, `360cla-*` | - |
| Subir e descer; reordenar > buscar > limpar > reordenar > F5 (Atributos) | passou; ordem conferida na API | - | F5 ainda volta para `/dashboard` (QA-01, conhecido) |
| Arrastar em 1440 (Atributos) | passou; ordem conferida na API. No celular o arraste não existe, de propósito | - | - |
| Ida ao item criado (Aptidões, 390) | **não passou (R1)** | `390esc-criado-ida-ao-item` | A lista vai para a página 2 e marca a linha, mas não rola: a linha fica em y=2577 numa tela de 844. Falta `scrollIntoView` na linha `.linha-nova` (`base-config-table.component.ts`, só há troca de página em `:542-544`) |
| Rótulo do cartão | **não passou (R2)** | `390cla-atributos`, `390cla-generos` | "Descrição" quebra no meio ("Descri/ção", "Des/cri/ção"). `td[data-label]::before { flex-shrink: 0 }` |
| Diálogo em tela cheia no celular, botões alcançáveis | passou (390x844, botões de 44 px) | `390esc-dialog-novo-aptidao`, `390esc-editar` | - |
| Confirmação de exclusão pequena | passou (226 px de altura) | `390esc-confirmar-excluir` | - |
| Editar com valores preenchidos | passou | `390esc-editar` | - |
| Tentar novamente quando a API falha | passou: não parece lista vazia, um aviso só, recupera (falha provocada em Gêneros) | `390esc-erro-carga` | - |
| Estado vazio | passou: diz o que falta, para que serve e tem o botão | `390cla-vazio-aptidoes`, `390cla-troca-jogo-vazio` | - |
| Trocar de jogo com a tela aberta | passou (lista recarrega) | `390cla-troca-jogo-vazio` | Fechar o diálogo na troca não dá para provocar pela tela: o diálogo cheio cobre o seletor |
| Excluir mostra a mensagem 409 | **não verificado na tela**: o back não devolveu 409 (ver B1) | `390esc-excluir-409` | - |
| Contraste | passou no olho nos dois temas. Medido: etiquetas coloridas de categoria 2,9 a 4,3 (cor escolhida pelo jogo); erro de carga no claro 4,0 | `390cla-categorias-vantagem` | Cosmético |
| 5 telas fora da configuração (Home, Painel, Meus Jogos, Detalhe do jogo, NPCs), claro e escuro | sem regressão visível de cor; há cortes em 390 que não são deste pacote | `*-fora-*` | Detalhe do jogo: botão Excluir cortado. NPCs e Meus Jogos: tabela cortada. Lupa fora do campo (QA-06) |

### UI e UX (sugestões, não reprovam)
- No celular o primeiro item só aparece depois de ~540 px: cabeçalho, seletor do jogo, título repetido ("Atributos" duas vezes) e faixa "Configurando: <jogo>" (o nome do jogo também duas vezes).
- Com busca ativa as setas somem sem explicação (o aviso "Limpe a busca para reordenar" fica no arraste, que não existe no celular).
- O toast translúcido cobre o título e o texto se mistura (QA-05).
- Diálogo de nova aptidão abre já com "Campo obrigatório" em Tipo, antes de tocar (diálogo da tela, FE-10).

### Fora do FE-2, visto no caminho
- B1 (**grave, back**): excluir a classe "Guerreiro", usada pela ficha "Aria QA" (id 6), deu "Classe excluída com sucesso" e a ficha ficou sem classe (`classeId: null`). A decisão registrada é bloquear com a contagem de fichas. A confirmação também não avisa.
- B2 (back, QA-74 conhecido): excluir um tipo de aptidão com aptidões ligadas faz `GET /configuracoes/aptidoes` responder 500 para sempre nesse jogo. Em Vantagens aparecem dois toasts "Erro interno do servidor".
- Coluna "Tipo" de Aptidões mostra "—" em todas, embora a API mande `tipoAptidaoNome`.
- Raridades, Tipos de Item e Itens ainda não usavam cartões na hora deste teste (FE-11, testado à parte).

## Fila do QA: BE-1, BE-4 e BE-7 (24/12, back novo, PostgreSQL)

Feito pela API com a sessão de cada usuário, num jogo descartável ("QA Fila BE", id 7, excluído no fim), salvo onde diz "tela".

| Item | Resultado | Observação |
|---|---|---|
| BE-4 visibilidade de NPC: manter, tirar e devolver jogador | passou | POST `/fichas/9/visibilidade` com `[2,3]`, `[2]`, `[2,3]`; o GET bateu nas três |
| BE-4 editar Intuição | passou | PUT 200 com `min(total / 20, 3)` |
| BE-4 jogo novo com vantagens iniciais de classe | passou | NPC Guerreiro nasce com vantagens de origem `SISTEMA` |
| BE-4 imagem até 10 MB | passou no limite | 9 MB passa do limite e para no envio externo (502 "Não foi possível enviar a imagem agora"), que o ambiente de teste não tem |
| BE-7 foto acima de 10 MB | passou na API (413 "A imagem é grande demais. O limite é 10 MB."); **aviso na tela não verificado** | A galeria não permite o envio em 390 px (ver abaixo) |
| BE-7 item sem quantidade | passou | entra com 1 |
| BE-1 usuários do admin sem busca | passou | 200 com os 4 usuários; a tela lista 4 (tabela de 861 px cortada em 390) |
| BE-1 jogador pede entrada e é aprovado | passou | dois jogadores, PENDENTE para APROVADO |
| BE-1 excluir jogo e entrar de novo | passou (QA-91 resolvido) | Mestre, dois jogadores e admin: `/usuarios/me` 200 |

Visto na fila:
- Galeria da ficha em 390 px (`390-galeria-vazia`): botão, texto e "Adicionar primeira imagem" lado a lado, o último cortado; o formulário de envio abre espremido ao lado. O template usa `flex flex-col` do Tailwind, sem efeito aqui.
- NPC ainda volta com `isNpc: false` na criação e na lista de NPCs (QA-40).

## FE-11 · itens, tipos e raridades (24/12)

Jogos "QA FE11" (novo, id 8) e "Jogo Vazio". Prints `prints/3b/fe11-*`.

**Veredito: passou.** Sobram duas observações de UX.

| Item do roteiro | Resultado |
|---|---|
| Cartões sem rolagem lateral em 390, 360 e 1440 (tabela em 1440), claro e escuro | passou |
| Raridades mostram cor, Sim/Não e faixas | passou |
| Item com peso 1,5, um efeito e um requisito: fechar, recarregar e reabrir | passou, nada se perde |
| Remover pede confirmação (efeito, requisito, item) | passou |
| 3 abas e rodapé cabem em 360 | passou |
| Jogo sem raridade nem tipo leva à tela certa; a máscara não fica presa | passou |
| Excluir raridade ou tipo em uso mostra o motivo | passou |
| Busca em raridades, ordem já preenchida, "Novo Tipo" sem "+", texto da durabilidade | passou |

Limpar Durabilidade não foi testado (é do BE-3).

Observações:
- Em item novo, as abas Efeitos e Requisitos ficam desabilitadas sem explicar por quê, e "Criar Item" fecha o diálogo. Para dar um efeito é preciso achar o item e reabrir. Sugestão: avisar "salve para adicionar efeitos" ou continuar no diálogo em modo de edição.
- Contraste baixo no texto dos filtros "Filtrar por raridade/categoria" no escuro (2,4).
- No jogo "QA 3B FE2" o catálogo responde 500 depois de excluído um tipo de aptidão: é o QA-74 (back), não a tela.

## FE-12B · editor de fórmulas em Atributos, 390 px (24/12)

Prints `prints/3b/formula-390-*`.

**Veredito: o editor passou.** A tela ainda salva fórmula que o editor recusa (R3).

| Item | Resultado |
|---|---|
| Claro e escuro, sem corte | passou |
| Botões "Total" e "min( , )" inserem; botões de 44 px ou mais | passou |
| Válidas: `total / 10`, `min(total / 20, 3)`, `TOTAL / 10` | "Fórmula válida" e exemplo em frase com o resultado certo |
| Inválidas: `total +`, `nivel * 2`, `total / 0`, `abc + 1`, `max(total, 5` | cada uma com a sua mensagem em português |
| Ajuda "Como escrever fórmulas" | abre e explica |
| Salvar com fórmula inválida | **não passou (R3)**: com `total +` na tela, "Criar Atributo" segue ativo, dá "criado com sucesso" e o back grava `total +`. É o QA-28, que está no pacote FE-12; o back (400) só recusou a sigla desconhecida (`abc + 1`), não a sintaxe |

Observações: ao abrir, `min( , )` num campo vazio já mostra "Falta um número antes do ,"; "Como escrever fórmulas" tem alvo de toque baixo; Cancelar e Criar ainda ficam no fim da rolagem (QA-14, pacote da tela).

## FE-10 · classes e raças (24/12)

Jogos "QA FE11" (id 8) e "Jogo Vazio". Prints `prints/3b/fe10-*`. Encerrado aqui por causa da prioridade do FE-1.

**Veredito: não passou por 1 item (R4).**

| Item do roteiro | Resultado |
|---|---|
| Classe com bônus, aptidão, pontos, vantagem e equipamento: criar, recarregar e reabrir (390) | passou, nada se perde |
| Raça com bônus −2, classe permitida, pontos e vantagem: criar, recarregar e reabrir (360) | passou |
| Botões de menos e mais com 44 px | **não passou (R4)**: setas empilhadas de 35x21 em "Valor por nível", "Bônus fixo", Nível e pontos (classe e raça). No bônus de atributo da raça, 39x44 |
| 6 abas sem corte a 1440 e roláveis a 360 | passou |
| "Adicionar Equipamento" por cima do diálogo da classe no celular | passou |
| Grupo de escolha a 360 | passou; o grupo é um número, não há campo de nome para testar "nome longo" |
| Jogo vazio leva à tela certa (bônus, aptidões, vantagens), sem máscara presa | passou |
| Remover pede confirmação (bônus) | passou |
| Trocar de jogo com diálogo aberto | não dá para provocar pela tela: o diálogo cobre o seletor |
| Excluir classe em uso | não testado aqui (BE-3); ver B1 |
| Claro e escuro | passou nas abas vistas; 1440 visto só no diálogo da classe, num tema |

Observações: a aba Equipamentos num jogo sem itens não tem o atalho para cadastrar; o toast cobre os campos (QA-05); no celular "Salvar" e "Cancelar" ficam empilhados à esquerda.

## FE-1 · sessão, papéis, menu e troca de jogo (24/12)

### R5 · P0 · no celular e no tablet, o menu trava o app inteiro
- Passos: em 390 ou 360, abrir o menu e tocar em qualquer item (Painel, NPCs, inclusive o da tela atual).
- O que se vê: a tela nova aparece normal, mas **nenhum toque funciona**, nem o cabeçalho, nem o menu. Só recarregando.
- Medido: fica `div.p-drawer-mask.p-overlay-mask-leave-active` por cima de tudo, fundo transparente, `pointer-events: auto`, com a animação de saída já terminada.
- "Fechar menu" e tocar fora fecham direito. O defeito é só quando o app fecha a gaveta: `main-layout.component.ts`, `this.menuAberto.set(false)` no fim da navegação (`p-drawer` do PrimeNG 21.1.1 com `[visible]` trocado de fora).
- Com Esc a gaveta continuou na tela depois de 3 s: conferir junto.
- Print: `prints/3b/fe1-360-mascara-presa.png` (a tela parece normal).
- Aceite: depois de tocar num item, `document.querySelector('.p-drawer-mask')` é nulo e a tela responde.

### R5 repetido depois do a46dcf5 (390 e 360)

**Passou:** o travamento acabou.

| Caso | Resultado |
|---|---|
| Menu principal: item, item da tela atual, "Fechar menu", tocar fora | passou, sem máscara |
| Menu das configurações: item, item atual, tocar fora | passou |
| Detalhe do item (ficha 6): X e "Fechar" | passou |
| Diálogo de criar/editar, confirmação de exclusão, listas, menu do usuário, toast de sucesso | abrem e fecham |
| Ajuda ("?") | não testado: nenhuma tela mostra o "?" ainda |

**R6 · média · Esc nas gavetas** (menu principal, menu das configurações, detalhe do item), tecla enviada pelo portal (`key Escape`, keyCode 27; não é teclado físico):
- Logo depois de abrir, o foco fica no `body` e o Esc não faz nada.
- Com o foco dentro da gaveta, o Esc tira a máscara mas a gaveta continua aberta e cobrindo a tela (menu principal e detalhe do item). Sai tocando no X. Print `fe1-360-r5-esc.png`.
- Afeta teclado, leitor de tela e tablet com teclado; no toque não aparece.

### Roteiro a-k (390 px, tema escuro salvo indicação)

| Item | Resultado | O que se viu |
|---|---|---|
| a. Mestre em A, jogador em B | **passou**, com R8 | Trocar pelos dois lados muda tela, papel e menu; "Gerenciar" e "Entrar" levam certo. Em `/jogador/jogos` a 390 os botões "Gerenciar" e "Entrar" ficam cortados à direita (R8) |
| b. Trocar de jogo em cada tela, rede lenta | passou | Painel, Habilidades e Atributos (config): com a resposta de A atrasada 4 s e troca para B, nada de A aparece. Em NPCs e Prospecções a troca leva ao Painel do jogo novo, sem resto do anterior |
| c. Ver A com B atual e "Jogo e participantes" | passou | Abrir `/mestre/jogos/1` já torna o jogo 1 o atual; cabeçalho e tela batem |
| d. F5 e link direto | passou | 15 rotas com jogo atual; sem jogo e com jogo excluído vai para "Meus jogos" com "Escolha o jogo"; `/mestre/jogos/999` dá 403; rota inexistente dá 404 |
| e. Sessão expirada | **não passou (R7)** | Aviso e tela de login certos; depois de entrar, cai no painel em vez de voltar. "Back fora do ar" não testado (não derrubo o ambiente dos outros) |

- **R7 · média · o destino não é retomado depois do login.** `/mestre/config/racas` ou `/mestre/npcs` ficam em `sessionStorage.REDIRECT_URL`, mas o back redireciona para a raiz (`app.frontend.url`) e só `/oauth2/callback` lê essa chave. A chave ainda fica guardada depois de entrar. Aceite: depois do login, abre a tela pedida.
- **R8 · média · `/jogador/jogos` a 390:** botões "Gerenciar" e "Entrar" cortados na borda do cartão. Print `fe1-390-a-jogos.png`.
- Observação: `/mestre/fichas/6` (ficha do jogo 1) abre com o cabeçalho de outro jogo ("QA FE11"); o link direto para ficha não troca o jogo atual.
- Observação: a ficha a 390 rola de lado e as abas Equipado/Inventário ficam fora da tela (deve ser do FE-4).
| f. ADMIN no celular e banido | **passou na tela, com R9 e R10** | "Voltar ao jogo" volta; há "Painel Admin" no menu do usuário e "Administração" no menu. Banido com sessão aberta: ao recarregar vê "Conta banida" com "Sair" (44 px), e sai |

- **R9 · alta (back, segurança) · conta banida continua usando a API.** Com a sessão do jogador2 aberta, depois do banimento `GET /api/v1/jogos`, `/jogos/meus` e `/usuarios/me` respondem 200. No app, sem F5, as telas seguem carregando. Aceite: 401/403 na próxima chamada. (Só testei leitura. jogador2 foi reativado.)
- **R10 · média · banido que tenta entrar não recebe explicação.** Volta para `/login?error=true` com a tela normal de entrar, sem mensagem. Print `fe1-360-f-banido.png`.

| g. Primeiro acesso | **passou** (jogador) | Sem jogo: convite "Encontrar jogo"; pendente: "Aguardando aprovação"; aprovado: "Atualizar", "Entrar" sem F5 leva a "Minhas Fichas". "Mestre sem jogo" não testado (não há usuário assim no ambiente) |
| h. Menu | **não passou (R6, R11)** | Fecha ao navegar. Ao fechar, o foco vai para o `body`, não volta ao botão |
| i. Seletor | passou no que deu | Enter abre com o foco em "Encontrar jogo"; "Criar jogo" alcançável por Tab; nome longo cortado com reticências a 360, sem rolagem. Leitor de tela não testado |
| j. Configurações | passou | Contagens e "Falta para criar fichas" certas no jogo vazio; 5 entradas e saídas em menos de um minuto: 50 chamadas, nenhum 429; "Voltar ao jogo" funciona |
| k. Avisos | **não passou (R12)** | Opacos e no topo; o de sucesso some sozinho |

- **R11 · média · girar o tablet com a gaveta aberta prende a camada escura.** Abrir o menu a 820x1180 e girar para 1180x820: a gaveta some (`lg:hidden`), a máscara fica e nada responde até recarregar. Print `fe1-1180-h-girado.png`.
- **R12 · média · aviso de erro a 360/390 cobre o seletor e o menu** e fica até tocar no X.
- **R13 · baixa · detalhe do jogo a 390 rola de lado** (416 px) e "Excluir" fica cortado.
- Claro: cabeçalho, menu, painel, detalhe do jogo (360/390) e seletor (1440) legíveis. O resto do roteiro foi visto no escuro.

## FE-18 · base do celular, login e perfil (24/12)

| Item | Resultado | O que se viu |
|---|---|---|
| a. Login e perfil no celular | **passou** | Botão do Google visível sem rolar a 360x640 e 390x844; e-mail de 60 caracteres (trocado só na tela) quebra sem rolagem lateral; salvar o nome sem rede mantém o texto e avisa |
| Telas curtas sem rolagem nova | passou | Login, perfil a 390x844 e lista vazia (360x800, 390x844). Perfil a 360x640 rola, pelo tamanho do conteúdo |
| b. iPhone deitado (844x390) | parcial | Sem área segura (não há simulador). Diálogo: botões alcançáveis rolando. No login o botão fica a 412 px, abaixo da dobra |
| c. Rodapé acima do indicador | não testado | Precisa de aparelho ou simulador |
| d. Teclado aberto | não testado | Precisa de aparelho |
| e. Sessão da ficha a 360 | **não passou** | A página tem 653 px de largura; o botão "+" de vida e essência fica cortado. Print `fe1-360-18-sessao.png` (a ficha toda é assim; deve ser do FE-4) |
| f. Tablet 1024x768 | parcial | Tabela, paginador e diálogo cabem. O portal não emula toque (`pointer: coarse` falso): não dá para validar os 44 px; com mouse os botões têm 35x35 |
| g. Computador | passou | Painel, menu lateral e seletor a 1440 normais |
| h. Cabeçalhos de cache | não testado | Só depois de publicar |

## FE-19 · R1, R2 e o guia (B e D) (24/12)

| Item | Resultado |
|---|---|
| R1: item criado que cai na página 2 (390) | **passou**, vai à página e rola até ele |
| R2: rótulo "Descrição" no cartão | **passou** |
| Buscar no celular: "Limpe a busca para reordenar" | passou |
| Guia 1: abre na home; tocar fora não fecha; X, Esc e Fechar levam ao painel; recarregar não reabre | passou (360) |
| Guia 2: botões "Ir" e voltar do navegador | passou para o Mestre com jogo; não testados sem jogo aprovado |
| Guia 3: outro usuário vê o próprio guia | passou; navegação privada não testada |
| Guia 4: avatar > Primeiros passos, de outra tela e da home | passou; como administrador não testado |
| Guia 5: 44 px | **não passou (R14)**: os "Ir" têm 33x44 |
| 7: troca de papel, voltar, link direto, 403 | passou |
| 8: sem rede, navegar | passou: fica na tela pedida e avisa |
| 6: gavetas fechando e navegando em 0,1 s; ajuda em diálogo | não testado (o "?" ainda não aparece) |

- **R14 · baixa · botões "Ir" do guia com 33 px de largura** (pedido: 44).
- Criei a aptidão "Zzz QA R1" no jogo 1 (dado de teste).

## FE-8 · fichas, jogos e habilidades do jogador (24/12)

390 px, tema escuro, jogador2. Sem rolagem lateral em Jogos, Fichas e Habilidades.

| Item | Resultado |
|---|---|
| Pedir para entrar: a tela sobe até o cartão em "Meus jogos" com "Aguardando" | **passou** |
| a. Sem jogo aprovado: dois blocos; recarregar mantém | passou |
| b. Toque duplo (um pedido só), cancelar (Voltar e Sim), pedir de novo | passou |
| c. Recusado, aprovado com a aba aberta, banido sem botão, cancelar em cartão velho | passou |
| d. Aprovado sem ficha: convite; voltar do navegador | passou |
| e. Rascunho "Continuar", tocar a ficha, menu Editar; morta e abandonada no fim sem menu | passou |
| f. NPC com e sem acesso | **não passou (R15)** |
| g. Trocar de jogo com rede lenta; sem conexão e 500 com "Tentar novamente" | passou |
| h. 11 fichas com nomes longos: busca; "Nova ficha" não cobre a última | passou (10+ jogos abertos não testado, há 6) |
| i. Habilidades: só leitura, descrição longa quebra, ajuda abre e fecha | passou |

- **R15 · média (back) · o jogador não vê NPC nenhum em "Minhas fichas".** NPC 21 visível e liberado para o jogador2: `GET /fichas/21` responde 200, mas `GET /jogos/8/fichas` devolve ao jogador só as fichas dele (`FichaService.listar`), e `/jogos/8/npcs` é 403. A tela está preparada para o NPC, mas ele nunca chega.
- **R16 · baixa · depois de recarregar, o cartão "Aguardando" perde o nome do Mestre** (fica só "0 jogadores").
- Observações: cancelar pedido já aprovado mostra o texto do back sem acentos ("Não é possível cancelar solicitacao participante com status APROVADO"); a ficha aberta (477 px) e o assistente (413 px) rolam de lado; "Editar" abre uma tela chamada "Criar Personagem"; botões medidos com 39 px com mouse (o toque não é emulado aqui).
- Claro em 360 e 1440: Jogos e Fichas legíveis, sem rolagem lateral (Habilidades vista em 360).
- Dados de teste no jogo 8: fichas 10 a 20 do jogador2, NPCs 21 e 22, uma habilidade.

## FE-9 · vantagens (24/12, parcial: interrompido pela prioridade do BE-2)

- Passo 1 **passou** (390): criar para todos, só raça e raça + classe; frase ("Só Humano que também seja Guerreiro."), etiqueta, filtros por raça e classe (mantidos corretos após recarregar) e setas de reordenar somem com busca ou filtro.
- Observação: ao criar, "Salvar" mantém o diálogo aberto; o desenho não diz. Confirmar se é intencional.
- Observação: as seções "Efeitos" e "Outros pré-requisitos" têm 28 px de altura com mouse (passo 8 pede 44; toque não emulado).
- Passos 2 a 4 e 6 a 9: **não testados**. Passo 5 fora (BE-3). Jogo 8: vantagens "QA9 Raca" e "QA9 Ambos".

## BE-2 · regras da ficha (24/12, pela API, jogo "QA BE2" id 10)

| Roteiro | Resultado |
|---|---|
| 1. Criar, distribuir, XP até o nível 2, saldo exato, +1, renomear | **passou**: +1 dá 422 com "Retire 1" (atributo) e o motivo (aptidão); renomear sempre salva |
| 2. Vantagem que exige A ou B: só B, comprar, renomear, trocar raça | passou |
| 3. Mestre revoga o requisito; comprar de novo no nível 1; insólitus (jogador não compra nem concede; Mestre concede, revoga, concede) | passou |

- **R17 · ALTA · raça com penalidade trava o salvar de atributos.** A API devolve `outros` = bônus de raça (Atlas: Inteligência −3) e o `PUT /fichas/{id}/atributos` com esse valor responde **500**. A tela antiga devolve o que recebeu (`ficha-wizard.component.ts:721`). Fichas 24, 26 e 27 falham; a mesma chamada sem `outros` dá 200 e preserva o bônus.
- **R18 · média · valor negativo dá 500 em vez de 400** (`AtualizarAtributoRequest` tem `@Min(0)`; `GlobalExceptionHandler` não trata `HandlerMethodValidationException`). É a causa do R17 (o arquivo é antigo: não sei se o R17 já ocorria antes do BE-2).
- **R19 · alta · jogador grava "sorte" e "classe" de aptidão:** `sorte=99, classe=99` aceito, total 198. Não sei se é de antes do BE-2.
- Observação: ao subir para o nível 2 com a ficha cheia, a vida fica 2/3 e a essência 1/2.

### BE-2, itens 4 a 10 e acréscimo

| Roteiro | Resultado |
|---|---|
| 4. Só raça, só classe, as duas: sem escolha, errada, certa; trocar raça depois | **passou**: motivos claros; vira irregular e concluir cita os nomes |
| 5. Dano por membro, salvar igual, membro perdido, ficha e NPC | **passou, menos o desfazer (R20)** |
| 6. Vida e essência zeradas não voltam (atributo, equipar, renomear) | passou |
| 7. Dois anéis +1: 2, 1, 2 | passou |
| 8. Atributo, aptidão e bônus criados depois; excluir aptidão com e sem pontos | passou, com R22; os pontos da excluída voltam ao saldo |
| 9. NPC forte salva; duplicar traz itens, descrição, vantagens, vida e essência cheias | passou |
| 10. Riqueza no nível 1 custa 5; editar fórmula com `nivel` salva | passou |
| Classe A > B > A no rascunho; atributo a mais recusa ("Retire 1") sem mexer nas vantagens | passou |

- **R20 · média · desfazer dano com pouca vida devolve a mais.** Vida 3, dano 5 (vai a 0), dano de volta a 0 mandando só `membros`: fica 5, não 3 (ficha e NPC). Fica certo se o cliente mandar também `vidaAtual=3`: a tela nova precisa fazer isso ou o back guardar o que de fato tirou.
- **R21 · média · a API aceita `vidaAtual` acima do total** (999/43, pelo jogador).
- **R22 · média · ficha existente não mostra atributo, aptidão nem bônus novos ao abrir**; só depois de uma gravação (ex.: renomear).
- Observação: comprei "Concentracao" como Guerreiro (3 pontos) e troquei para Monge, que a dá de graça: continua paga. É o que a regra "compradas ficam" diz; confirmar se o dono quer assim.
- Só pela API: as telas antigas da ficha não foram usadas. Dados no jogo 10.

## FE-3 · visibilidade do NPC (24/12, interrompido pela prioridade do NPC)

390 px, jogo "QA BE2", NPC 32.

| Item | Resultado |
|---|---|
| a. Dois liberados + global: salvar e reabrir mantém; o NPC está na lista dos jogadores e abre | passou (o R15 está corrigido no back; lista conferida pela API) |
| b. Ligar e desligar o global sem salvar: seleção intacta, Salvar travado | passou |
| c. Um, trocar, nenhum: conferido por jogador (200/403) | passou |
| d. Rede lenta trava os campos; corte ao salvar não grava; corte ao abrir explica e "Tentar novamente" funciona | passou |
| Liberado sem ficha aparece "(sem ficha neste jogo)" | passou |
| e, f, g e abas novas da ficha | não testados ainda |

- Observação: com global ligado e ninguém liberado, o NPC aparece na lista e abrir dá 403 (é a decisão do FE-3).
- O back aceita uma sessão por usuário: entrar de novo com a mesma conta derruba a outra ("Sua sessão expirou").

## R17, R18, R19 · reteste (back novo): passaram

API e tela: ficha Atlas (Inteligência −3) salva atributos no assistente e no NPC novo; `outros` negativo ecoado dá 200; base −1 dá 400 "base não pode ser negativo"; jogador mandando sorte/classe 99 não muda nada e não zera o que o Mestre pôs.

## NPC novo (FE-13 bloco 1), jogo "QA BE2"; 390 claro, 360 escuro, 1440 claro e escuro

| Roteiro | Resultado |
|---|---|
| 1 e 2. Criar com raça, classe, dificuldade (40), detalhes e visibilidade | **passou**: Ativo, valores gravados iguais aos da tela; o valor editado vale mesmo trocando raça e classe |
| Fórmulas, abas novas da ficha, dano (vida 36/41 salva) | passou |
| 4. Raça com classe permitida (Anakarys/Mago) | passou |
| 5. Configuração falha: explica, trava o Criar, "Tentar novamente" mantém o nome | passou |
| 6. Falha nos atributos e no concluir: avisa, tentar de novo não duplica, "Abrir a ficha" | passou |
| 7. Visibilidade para o jogador (lista, liberar, esconder os números) | passou |
| 9. Lista, falha com "Tentar novamente", excluir com confirmação | passou; "Continuar" cai no R23 |
| 10. Trocar de jogo | passou |
| 3 (jogo sem raça/classe/atributos) e 8 (30 atributos) | não testados |
| **Editar** | **falhou (R23)** |
| **Duplicar** | cópia certa; **diálogo quebrado (R24)** |

- **R23 · alta · "Editar" e "Continuar" do NPC abrem o assistente do jogador:** "Pontos utilizados 273 / 0, limite por atributo 10", botões de mais travados. O Mestre só consegue baixar atributo (e baixar grava). Esperado: editar o NPC sem as regras de pontos, como na criação. Print `fe1-390-npc-editar.png`.
- **R24 · média · "Duplicar Ficha" em 390:** rótulo, texto e campo na mesma linha; campo com 78 px e conteúdo com 786 px de largura. Print `fe1-390-npc-duplicar.png`.
- Baixa: o X do formulário de NPC fica no meio do cabeçalho; o "Criar NPC" desabilitado quebra em 79x50; o formulário não mostra o bônus ou a penalidade da raça (Atlas +8/−3 só aparece na ficha).
- A cópia de um NPC nasce em Rascunho e invisível (o original era Ativo e visível).
- Ainda não há tela para cadastrar dificuldade (FE-16); cadastrei "Alta QA" pela API no jogo 10.

## FE-13 bloco 2 · telas do Mestre e admin (390 claro; admin em 360 escuro)

| Roteiro | Resultado |
|---|---|
| 1. Criar jogo > detalhe com Próximos passos; nome longo sem espaços quebra sem rolar | passou (vazio sem nenhum jogo e rede lenta não testados) |
| 2. Editar e limpar a descrição (conferido na API) | passou; o formulário não tem datas e salvar volta à lista, não ao detalhe |
| 3. Aprovar com toque duplo (um envio), recusar cancelando e confirmando, contagem sem o Mestre | passou |
| 4. Banir, desbanir, remover, filtro vazio | passou |
| 5. `?aba=fichas`; excluir o jogo atual (texto diz o que se perde; fica sem jogo atual) | passou |
| 6. Mestre que é jogador em outro jogo | lista passou; **link direto `/mestre/jogos/9` dá 403 sem atalho para a visão de jogador** (R25, baixa) |
| 7. Prospecções (5): confirmar, reverter, falha com "Tentar novamente", troca de jogo | passou (não testado com 50); confirmar e reverter agem sem confirmação |
| 8. Admin: busca, própria linha, promover, rebaixar, banir, desbanir, diálogo cheio no escuro | passou (4 usuários, sem página 2) |

- Observação: promover a Administrador troca o papel padrão para Mestre, e rebaixar não devolve "Jogador" (voltei pelo diálogo).

## FE-22 · barra de ações fixa no celular: passou

| Roteiro | Resultado |
|---|---|
| 1. Minhas fichas com 0, 2 e 11: um só botão de criar; com 2 não rola; a última linha fica acima da barra (390, 360x640, 844x390) | passou |
| 2. Atributos, Classes, Itens, Tipos de item cheios: um só "Novo", paginação visível acima da barra | passou (listas vazias não testadas) |
| 3. Sair para Jogos: sem barra nem espaço sobrando | passou |
| 5 e 6. Filtro sem resultado: "Limpar filtros" no vazio e em "Mais"; Esc fecha e o foco volta | passou |
| 7. Diálogo e gaveta de configurações cobrem a barra; 2 avisos ficam no alto | passou |
| 8. Girar com "Mais" aberta: fecha, sem máscara, texto mantido | passou |
| 10. 1280 px sem barra | passou |
| 4 (teclado) e 9 (área segura) | o portal não simula; falta aparelho real |

- A 844 px as telas de configuração voltam ao botão no cabeçalho; Minhas fichas mantém a barra.

## Reprovado pelo dono · "Meus Jogos" e o fundo azul (24/12)

Eu tinha passado essa tela no bloco 2 sem apontar nada disso: erro meu.

- **R26 · alta · texto sem a fonte do app:** o cartão é um `<button>` que não herda a fonte: `system-ui` em vez de Inter, nome do jogo com 11px, menor que a descrição (12,25px). `features/mestre/pages/jogos-list/jogos-list.component.ts`. Conferir outros botões usados como cartão.
- **R27 · alta · espaço jogado fora:** em 390 cada jogo ocupa 134px, com "Editar/Excluir" numa linha própria; em 1440 é uma faixa larga quase vazia, texto miúdo num canto e ações no outro. Dono: "ridículo, é bug".
- **R28 · alta · fundo azul em degradê:** `--app-bg-gradient` (`styles.css:55`, `theme-colors.ts:73`), no app inteiro. Dono: "muito feio". Precisa de decisão de UI/UX (paleta e fundo), não de remendo.
- Print: `fe1-1440-jogos-fonte.png`.

## FE-19 E · volta após login, gavetas, avisos e guia

| Roteiro | Resultado |
|---|---|
| a. Sessão expira em Raças: volta à tela, recarregar fica, raiz leva ao painel; outra conta cai no painel dela | passou |
| b. Link direto para ficha com `?aba` sem sessão volta a ela | passou; cancelar no login e tentar de novo **não testado** |
| c. Menu aberto a 820 px, girar e voltar: fecha sem máscara | passou |
| d. Menu: Tab, Esc, foco volta ao botão | passou; no formulário "Novo" o Esc fecha mas o foco cai no conteúdo, não no botão (baixa) |
| e. Recusas seguidas a 360x640 e 640x360: avisos dentro da tela | passou (2 avisos, não 4 diferentes) |
| f. Primeiros passos aberto pelo menu em NPCs: fechar fica em NPCs | passou |
| Guia aberto numa ficha e em Jogos | não testado |

## Portão de design (critérios da FICHA) · reprovações vistas até aqui

- **Listas de configuração (Atributos e iguais), 390:** título "Atributos" repetido (barra e cartão) e duas setas/voltar no alto (critério 1); cartão em volta da tela inteira, com faixa "Configurando" dentro (3); cada registro vira lista rótulo/valor com o mesmo peso, o nome não se destaca (2). Print `fe1-360-avisos4.png`.
- **Meus Jogos, 390 e 1440:** 1, 2 e 5 (R26, R27).
- **Ficha (cabeçalho), 390:** Editar, Duplicar, Resetar, Deletar e Visibilidade com o mesmo peso, "Deletar" junto da ação principal (1, 6); vida e essência menores que os rótulos das abas (2). Print `fe1-390-3-visib.png`.
- **Novo NPC, 1440:** atributos recolhidos numa coluna e o resto vazio (5). Print `fe1-1440-light-npc-form.png`.
- **Duplicar Ficha, 390:** 4 e 5 (R24).
- **Primeiros passos, 390:** "Fechar" é o botão mais forte, acima das ações dos passos (1); texto miúdo (2). Print `fe1-390-guia.png`.

## FE-19 C · ajuda em classes, raças e itens: passou (360)

- "?" 44x44 em Classes, Raças, Itens, Raridades e Tipos de item; texto e exemplo abrem sem rolagem lateral (Raridades: só o botão conferido).
- Efeito do item, "Valor Fixo": menos e mais 44x44; −2 pelo botão grava ("Efeito adicionado"); efeito de teste removido depois.
- Observação: o cartão do efeito mostra "Bônus em Atributo +1 / −2" sem dizer qual atributo.

## FE-3 · restante (e, f, g, abas)

| Item | Resultado |
|---|---|
| e. Jogo sem jogador aprovado: explica, "Ver participantes", Salvar travado | passou |
| f. Conceder XP: soma (600+600+1800=3000), sobe ao nível 2, sem erro 400 | passou; na subida saem 2 avisos ("XP concedido" e "Nível 2!"), o roteiro pede um (baixa) |
| g. Ficha de outro jogo por link, com o outro ativo | **falhou (R29)** |
| Abas novas (resumo, atributos) abrem sem erro | passou |
| h | depende do FE-4A |

- **R29 · média · botões de Mestre em jogo onde sou só jogador:** jogo 10 ativo (sou Mestre), abrir `/mestre/fichas/52` (jogo 9, sou jogador): aparecem Deletar, Conceder XP, Conceder Insólitus, Conceder Dado e Resetar (Mestre). Os botões seguem o jogo ativo, não o da ficha. O caso inverso mostra os botões de Mestre corretamente. `/jogador/fichas/52` com o 10 ativo cai em `/mestre/dashboard`.

## FE-9 · passos 2 a 4 e 6 a 9 (390)

| Passo | Resultado |
|---|---|
| 2. Trocar a raça, voltar para Todos, reabrir e recarregar | passou |
| 3. Rede lenta: Salvar travado; fechar e abrir outra não perde nada | passou ("Salvar e criar outro" não testado) |
| 4. Efeito e pré-requisito não adicionados: Salvar, Fechar, X e Esc avisam e mantêm | passou |
| 6. Falha ao adicionar pré-requisito e repetir (um só gravado); raças falham e "Tentar novamente" | passou |
| 7. Insólitus sem fórmula; `5 / 2` vira custo 3 na lista | passou |
| 8. Sem rolagem lateral; cabeçalhos "Efeitos", "Outros pré-requisitos" e "Mais opções" com 28 px | **falhou** nos 44 px (baixa); teclado não simulável |
| 9. Reordenação recusada em Classes volta à ordem do servidor | passou |

- Observação: na vantagem nova os pré-requisitos só aparecem depois de salvar (o aviso explica).
- Dados criados no jogo 8: "QA9 Req", "QA9 Insolito", "QA9 Metade".

## BE-3 · blocos 1 e 2 (servidor das 13:33): passam, com R30 e R31

API, jogo novo "QA BE3" (12).

| Roteiro | Resultado |
|---|---|
| Bloco 1, itens 1 a 4: excluir o que está em uso recusa dizendo onde; sem uso exclui e a ficha abre e salva; revogar e excluir | passou |
| 5 e 6. Sigla em fórmula não troca; sigla repetida recusada; só maiúscula salva; exclusiva como requisito salva | passou |
| 7 e 8. Fórmula nova aparece na ficha sem editar; recadastrar gênero e dificuldade | passou |
| (b) NPC: liberado vê com nível e abre; sem liberação vê sem nível e dá 403 | passou |
| (c) Limpar valor, durabilidade, subcategoria, faixas, mínimo e máximo | passou |
| (d) Salvar item, tipo, raridade e atributo pela tela sem mexer; reordenar | passou |
| (e) Raça com penalidade salva; sorte e classe do jogador ignoradas | passou |
| (f) Ficha morta não ganha atributo criado depois | passou, **menos R31** |
| (g) Raridade usada numa ficha: recusa com o nome | passou |
| R21 (999 grava o total) e R22 (atributo, aptidão e bônus novos na ficha sem gravar) | passou |
| (a) | só depois do bloco 3 |

- **R30 · média · criar vantagem pela API sem `tipoVantagem` dá 409** (grava nulo). A tela manda o campo e cria normalmente (conferido).
- **R31 · baixa · ficha morta muda quando se altera o nível:** `pontosAtributo` do nível 1 +5 levou os disponíveis da ficha morta de 4 para 9.
- Observação: no PUT, campo omitido agora apaga (mandar só o nome limpa valor, subcategoria, faixas, mínimo e máximo). As telas mandam tudo; quem usar a API precisa saber.

## Tooltips e ajuda (pedido do dono, 24/12)

- **R32 · média · a ajuda do "?" abre com uma moldura colada no texto:** o foco vai para o bloco inteiro (`.ajuda-conteudo`, contorno de 2px na cor de destaque) sem respiro interno; parece caixa selecionada. No computador e na gaveta do celular. Prints `fe1-1440-tt-ajuda2.png` e `fe1-390-tt-ajuda2.png`. Esperado: respiro interno e contorno só na navegação por teclado.
- Tooltips de "Editar" e "Excluir" (1440): com o mouse entrando e saindo aparecem um por vez e somem. Vi os dois juntos, um cortando o outro, só com o ponteiro simulado do portal; se acontece com mouse de verdade, **não confirmado**.

## FE-12C · 13 telas simples (parcial, parado em 14:01 a pedido)

| Roteiro | Resultado |
|---|---|
| 1. Criar, reabrir com todos os campos, apagar a descrição (390): Gêneros, Atributos, Aptidões | passou |
| 9 (parte). Tipos de aptidão a 360 com a identidade nova: lista e formulário sem corte, quebra ou rolagem | passou |
| Demais telas e itens 2 a 8, 10 e o roteiro extra | **não testados** (o dono está usando o 4211) |

## Roteiro preparado · criação de personagem com os pontos do dono (não executado)

Preparado sem abrir o app. 390 primeiro, depois 360 e 1440; claro e escuro. Conta de jogador. Recarregar antes.

**Preparação (pela conta do Mestre, quando liberado):** jogo com raça que dá e tira (Atlas: Força +8, Inteligência −3), classe com bônus, vantagem Insólitus, vantagem exclusiva, vantagem com descrição longa e efeito com sigla e com dado que evolui, vantagem bloqueada por requisito, e nível 1 com pontos de atributo, aptidão e vantagem.

### A. Bônus evidente (FE-5D), passo Atributos e Aptidões
| # | Passo | Esperado |
|---|---|---|
| A1 | Atlas, 0 pontos em Força | número grande é o total (8); o campo com − e + mostra só os pontos da pessoa (0), com rótulo que não confunde |
| A2 | Pôr 2 pontos | total 10 e barra com dois trechos de cores diferentes, na hora; legenda uma vez no alto |
| A3 | Origem | "Raça +8" por extenso; classe e vantagens separadas só se o dado existir, senão "Outros +N" |
| A4 | Inteligência (−3) | trecho próprio na cor de perda, total −3 escrito; não some nem vira barra vazia |
| A5 | Limite | chegar ao limite do nível: o bônus não gasta ponto nem limite; a escala é igual em todas as linhas |
| A6 | Atributo sem bônus | nenhum texto vazio ("total 0", "Outros 0") |
| A7 | Aptidões e NPC | sem valores informados a linha fica como antes; nada quebrado |
| A8 | Cores | o valor vai escrito (cor nunca é o único sinal); 3:1 entre trechos e com o fundo nos dois temas |
| A9 | Salvar, voltar ao passo e recarregar | pontos e totais iguais; na ficha, o mesmo total |

### B. Passo de Vantagens (FE-27)
| # | Passo | Esperado |
|---|---|---|
| B1 | Abrir o passo | cada cartão mostra, sem toque: nome, custo, descrição legível e, à parte, "O que dá" |
| B2 | Descrição longa | corta com "Ler tudo"; abrir e fechar |
| B3 | Siglas e dado | primeira vez por extenso, "Bônus Base de Ataque (B.B.A)"; dado do nível 1 e do próximo |
| B4 | Efeito neste personagem | "B.B.A 9 → 10" só se o dado existir; anotar se ficou de fora |
| B5 | Botões e saldo | Comprar pesa mais que Detalhes; bloqueada diz o que falta; saldo sempre visível |
| B6 | Comprar | custo descontado, um aviso só, descrição continua visível; subir de nível da vantagem |
| B7 | Comparar com o cadastro | o texto do cartão bate com a descrição e os efeitos configurados pelo Mestre |

### C. Vantagens e navegação (FE-27)
| # | Passo | Esperado |
|---|---|---|
| C1 | Jogador e Insólitus | não aparece para comprar; recebida aparece "Dado pelo Mestre" |
| C2 | Mestre e Insólitus | com cadeado e o motivo |
| C3 | Barra "Próximo" | visível em todos os passos, larguras e no fim da rolagem; não cobre a última linha |
| C4 | Categorias | acordeão com a contagem do que dá para comprar; abertas: "Exclusivas do seu personagem" e as com compra; resto fechado |
| C5 | Busca | abre só as categorias com resultado; limpar volta ao estado anterior |
| C6 | Comprar com categorias abertas à mão | continuam abertas |
| C7 | Voltar do navegador do passo 5 | recua um passo por vez (4, depois 3), sem perder o digitado nem o comprado; endereço com `?passo=` |
| C8 | Recarregar no passo 3 | mesmo passo, mesma ficha |
| C9 | Voltar no passo 1 | sai para Minhas fichas |
| C10 | `?passo=6` sem ter liberado | cai no último liberado |
| C11 | Voltar durante uma compra em andamento | a trava vale; não duplica nem perde |
| C12 | Erro numa compra (rede cortada) | um aviso só, não dois |

Na passagem de layout (identidade nova, letra maior): texto cortado, botão com quebra de linha e rolagem lateral a 390 e 360 em todos os passos.

## Rodada de 24/12 após liberação (front c8d482d para a Mochila; 62cf9a4 nos itens 1 a 3 · BE-11)

| # | Item | Resultado |
|---|---|---|
| 1 | Mesma conta em dois clientes (portal + um segundo pela API, não um segundo navegador) | **passou**: os dois seguem logados, a saída do segundo não derruba o portal, sem SyntaxError no console |
| 2 | Listas da criação (Gênero, Raça, Classe, Índole, Presença) a 390 e 1440, claro e escuro | **passou**: lista inteira na tela, por cima do cartão, Esc fecha só a lista (criação não testada além disso) |
| 3 | Meus Jogos novo, 390 e 1440, claro e escuro | **passou**: destaque do jogo atual, busca (com e sem resultado), menu Ações, confirmação de excluir (cancelada), última linha não coberta, sem rolagem lateral |
| 4 | Mochila (FE-7A), a a h | **passou**, ver abaixo |

Mochila: a) vazia, um só "Adicionar item", sem erro no console; b) catálogo com quantidade 3 e nota, raridade restrita com "Só o Mestre", toque duplo cria um, peso muda na hora; c) equipar e tirar com toque duplo; d) cancelar mantém, confirmar remove com um aviso; e) Mestre gasta até 0 no item equipado (desequipa, "Quebrado", não equipa), restaura, cria item próprio; f) rede cortada ao adicionar mantém o digitado; g) barra não aparece no Resumo; h) 23 itens, última linha livre a 390, 360 e 1440.
**Não testado:** jogo sem raridade e sem item; limite de peso.

Observação (fora do FE-7A): no cabeçalho da ficha o Mestre ainda vê "Deletar", e a regra é que ficha não se apaga (INCONS-02). Não cliquei.

## FE-12C · fechamento (390, claro)

| Roteiro | Resultado |
|---|---|
| 1. Criar, reabrir e apagar descrição nas 13 | passou (categorias, índoles, presenças, prospecção, tipos, bônus, membros, pontos, níveis, somados a gêneros, atributos, aptidões) |
| 2. Rede lenta: criar outro + cancelar, abrir outro antes da resposta, salvar/cancelar/reabrir, trocar de jogo | passou |
| 3. Enter duas vezes; 5 gêneros em série | passou (um só registro, ordem em sequência, foco no nome); ver R33 |
| 4. Jogo vazio, lista com servidor fora e "Tentar novamente", bônus sem atributos | passou |
| 5. Fórmulas | passou; o servidor não deixa apagar sigla em uso e diz onde |
| 6. Mínimo/máximo, -5, limpar mínimo, nível 36, número travado na edição, limite 0 (vira 1) | passou; ver R35 |
| 7. Reordenar, editar logo depois, ordem recusada | passou (volta à ordem salva); ver R34 |
| 8. Categoria: cor, excluir, excluir com vantagens | passou |
| 10. Trocar de jogo com diálogo aberto | passou |
| 9. Teclado real do celular, "Mais opções"/renascimento e cada "?" | **não testado** por inteiro |

- **R33 · baixa:** Enter duas vezes cria um só registro, mas mostra "Sucesso" e logo "Atenção · Preencha todos os campos obrigatórios" (3 de 3 vezes em Gêneros).
- **R34 · baixa:** ordem recusada gera dois avisos para um erro ("Sem conexão" e "Erro ao salvar a ordem").
- **R35 · baixa:** atributo com máximo menor que mínimo: "Salvar" fica ligado e o aviso diz "Preencha todos os campos obrigatórios"; a mensagem certa só está no campo.

Dados: no teste da exclusão meu seletor apagou o atributo **Astúcia** do jogo 12 (QA BE3, de teste).

## FE-26 · topo único na configuração (d3ccfaf, 390 e 1440, claro) · passou

Topo com menu (390), jogo e conta fixo ao rolar; tema dentro do menu da conta a 390. Gaveta fecha com Esc e devolve o foco a "Abrir menu". Trocar de jogo de Mestre recarrega a tela; escolher jogo em que sou Jogador vai para "Minhas fichas" sem aviso de erro e sem tela de Mestre no caminho. Sem rolagem lateral.
Baixa: a 1440 o botão de tema não tem nome acessível e mede 40×40. Escuro: fica na passada do FE-28.

## FE-6A · aba Sessão nova (front d3ccfaf + 8091 com BE-10B) · passou no funcional, com 3 achados

Como foi feito: Jogador na tela do portal; Mestre como segundo cliente pela API (e na tela no extra 1); "segunda aba" num quadro da mesma página; rede cortada, resposta perdida, erro 500 e lentidão simulados no navegador (não derrubei servidor). Fichas 60 (ficou morta) e 61, jogo 12.

| Roteiro | Resultado |
|---|---|
| 1, 2 sem rede com duas abas | passou: 13 nas duas e no servidor |
| 3 Mestre muda enquanto o jogador está sem rede | passou: 13; braço com 5 e vida 13; 16→6→+5 = 11 |
| 4, 5 Desfazer, inclusive a mesma ação nas duas abas | passou: conta uma vez, braço volta |
| 6 três toques sem rede e recarregar | passou: entram uma vez (recarga, não fechamento do navegador) |
| 7 resposta perdida, Mestre muda no meio | passou: conta uma vez, sem pergunta; essência também |
| 8 erro 500 | passou: tentativas em cerca de 2, 5, 15 e 30 s; "Não salvou · Tentar" |
| 9 ficha morta | passou: "Não entrou: −5 de vida. Esta ficha está morta…" |
| 10 sessão expirada e outra conta | passou: entra uma vez; a outra conta não envia a fila |
| 12 Curar, Mais, Restaurar só do Mestre, cancelar | passou |
| 13 toques simultâneos (60 → 40), 14 XP durante o toque | passou |
| Extras 1, 2, 5, 6, 7 | passou (6: valor limitado a 100000, toque pendente não se perde) |
| Extra 4 jogador tirado do jogo sem rede | **falhou**, ver R36 |

- **R36 · alta (segurança, virou BE-25):** jogador banido ou removido do jogo continua lendo e gravando a própria ficha (`GET` ficha/estado/minhas, `POST sessao/acoes`, `PUT vida` = 200). Na tela, o toque guardado entrou depois do banimento. Retestar com banido, removido, pendente e desbanido.
- **R37 · média:** celular deitado (844×390): o cabeçalho fixo da ficha ocupa quase a tela toda; sobra uma faixa de uns 40 px para a Sessão. Print `fe1-6a-844-dark.png`.
- **R38 · baixa:** a 360 o botão "Outro…" da essência sai cortado. Print `fe1-6a-360-light.png`.

Visual 360/390/1440 claro e escuro: sem rolagem lateral, toques com 44 px ou mais, nada abaixo de 14 px.
**Não testado:** 11 (liga/desliga do dano por membro, BE-6), NPC visto por jogador, extra 3 (desequipar item que dá vida), fonte do aparelho aumentada, iPhone com teclado.
Observação: abrir ficha sem acesso mostra "Verifique sua conexão" em vez de dizer que não há permissão.

## FE-4C · vantagens e subir de nível (390 e 1440, claro e escuro) · passou no roteiro, com 1 defeito alto

Passou: distribuir atributos e aptidões, "Voltar" e seguir (nada some); Esc durante o salvamento não fecha; toque duplo em "Subir" e em "Comprar" manda um pedido só e sobe um nível; saldo fixo no alto ao rolar; números alinhados; aba do NPC mostra "sem limite".

- **R39 · alta:** em ficha recém-aberta o botão "N atrib. + N apt. para distribuir" **não faz nada**. Só funciona depois de visitar a aba Atributos (o diálogo exige `atributos().length > 0`, `ficha-detail.component.ts:387`). Reproduzir: abrir `/jogador/fichas/61` e tocar no botão.
- **R40 · média:** no NPC o cabeçalho ainda mostra "4 atrib. + 3 apt. para distribuir" (NPC não deveria ter saldo). Print `fe1-390-4c-npc.png`.
- **R41 · baixa:** a 390, "Comprar vantagem" quebra em duas linhas na barra do Mestre.

## FE-7B · Diário (390, 360 e 1440, claro e escuro) · passou

Passou: escrever e salvar (toque duplo cria uma), campos vazios explicam, fechar com texto pergunta, erro ao salvar mantém o texto, pasta e subpasta, excluir pasta e anotação com confirmação, anotação só do Mestre invisível ao jogador (tela e API), envio de imagem falha e o reenvio leva o mesmo arquivo e título.

- **R42 · baixa:** quando o envio falha a mensagem diz "A foto continua aqui", mas ao lado do botão está "Nenhum arquivo escolhido".
- **R43 · média:** para o Mestre o editor oferece "Tipo: Jogador | Mestre", e a anotação que ele cria como "Jogador" **não aparece para o jogador** (o jogador só vê as que ele mesmo escreveu e as de Mestre liberadas). O rótulo dá a entender o contrário.

## FE-14 · painel do Mestre (390, 360 e 1440, claro e escuro) · passou

Passou: aprovar, recusar (com confirmação), pedir de novo; prospecção confirmar (toque duplo manda um só) e devolver (sem rede dá um aviso e o item fica); XP individual com toque duplo soma uma vez; resposta perdida não soma em dobro; com a releitura também perdida, "Tentar de novo" reconhece que chegou e não reenvia; mesmo valor duas vezes soma as duas; grupo com um personagem fora da vista entrega aos dois; 70 s sem rede: faixa "Sem conexão, última leitura às…", nenhum aviso em cascata.

- **R44 · baixa:** com resposta perdida o painel mostra "Erro · Sem conexão" junto de "Sucesso"; e, sem releitura, diz "Não foi para: …" embora o XP tenha chegado (o "Tentar de novo" corrige).
- **R45 · baixa (configuração):** o cadastro aceita um nível com XP menor que o do nível anterior. No jogo de teste, o nível 38 com 5 XP (criado por mim) fez o personagem saltar do nível 1 ao 38 com 25 XP.

## FE-28 entrega 1 · cores e fontes (passada rápida, 390 e 1440, claro e escuro)

Varredura automática de contraste e de azul, mais conferência dos prints (Mestre: painel, jogos, jogo, NPCs, prospecções, 5 telas de configuração, ficha; Jogador: fichas, jogos, habilidades, criação passo 1, ficha, perfil). **Não** passei por todas as telas de configuração nem pelas de Admin. Fontes e tema aplicados; sem elemento sem estilo.

- **R46 · baixa:** sobra azul nas etiquetas "info" (papel "Jogador" no topo, "Nv.", "NPC", tipo de conta no perfil), nos dois temas.
- **R47 · média:** contraste baixo no tema claro: "Resetar Estado" 2,8:1 e "Deletar" 3,8:1 no cabeçalho da ficha; "Excluir" do NPC 3,1:1 (mínimo 4,5:1).
- Anotado, sem número: a 390 os rótulos dos passos da criação ficam colados e cortados, e faltam acentos ("Identificacao", "Raca", "Indole"). A criação está em correção.

## FE-25 · listas de configuração e Minhas fichas (cfab317)


Passou: todo dado com nome/valor legível; sem título repetido nem "Configurando:"; sem rolagem lateral; Ações por toque (44 px) e teclado (Enter, setas, Esc devolve o foco); subir/descer por toque e teclado e arrastar a 1440 gravam e ficam depois de recarregar, inclusive atravessando a página 1→2; com busca ligada some subir/descer e avisa "Limpe a busca para reordenar"; busca só com mais de 8; criar, "Criar e abrir outro" (limpa o campo), duplo toque em Salvar cria um só; excluir confirma (Esc cancela); Minhas fichas cabe a 360 e o menu Ações funciona; R33 corrigido (Enter 2x cria um só, sem aviso falso).

Sobras:
1. R34 (baixa): ordem recusada ainda mostra dois avisos ("Sem conexão" + "Erro ao salvar a ordem"); a tela volta certo.
2. R35 (baixa): máximo < mínimo mostra a mensagem certa no campo, mas o aviso ainda diz "Preencha todos os campos obrigatórios".
3. R48 (baixa, novo): depois de subir/descer pelo teclado, o foco pula para o X do aviso de sucesso, não volta ao item movido.

Fora deste commit (é a segunda passada, não contei como defeito): Itens e Tipos de Item ainda com lápis/lixeira soltos. Menor: "Mais opções" no diálogo tem 41 px de altura.
Não testado: teclado de celular de verdade; uma por uma, as ações de todas as 14 listas (testei a fundo Gêneros; Atributos só o editar).
Criei e apaguei gêneros "ZV" no jogo 12.

## FE-4A · ficha nova


PASSOU (print = achados/prints/3b/fe1-4a-<nome>.png)
- Cinco abas e barra embaixo, claro (m-390-light-*, j-light-*) e escuro (m-390-dark-*, j-dark-*): nada cortado nem coberto pela barra; sem rolagem lateral.
- Saldo negativo: "Retire 3 pontos", botão "Ajustar pontos", diálogo abre (neg-ficha, neg-dialogo). SIMULADO no navegador: a 8091 devolve 0 em vez de negativo (GET /api/v1/fichas/{id}/resumo). Não cliquei em Concluir.
- Prospecção e botões de Mestre pelo jogo DA FICHA, nos dois sentidos, com conta comum que é Mestre num jogo e jogadora no outro (papel-12-64, 9-61, 12-61, 9-64). Obs.: a conta ADMIN vê botões de Mestre em qualquer jogo (ficha-business.service.ts:308), mas o servidor nega (403); decisão antiga P-03 diz que admin não tem atalho em jogos.
- Jogador com acesso a NPC: só o resumo, sem abas nem menu (j-npc, j-npc-dark).
- Visibilidade do NPC: diálogo salva, painel lateral a 1440 atualiza (npc-visib, npc-visib-1440).
- Restaurar: confirma e volta vida, essência e membros (restaurar, restaurado).
- R39 (distribuir no 1º toque), R24 (Duplicar em tela cheia, duplicar), R37 (deitado nada de cabeçalho preso), R29 corrigidos. 360x640: vida e botões sem rolar (360x640).

DEFEITOS
ALTA 1. Aba Ficha tem ~1.900 px em branco depois do fim (ficha-y1600/y2200/y2800, ficha-fim2). Página 3894 px, último texto em 1993. A lista das 25 aptidões, com a sanfona FECHADA, fica invisível mas ocupa altura (.p-accordioncontent-content, 1901 px). Igual a 390 e 1440. Arquivo: ficha-aptidoes-tab.component.ts (p-accordion); cortar o excedente quando fechada.
ALTA 2. Diário: com "Nova anotação" aberta e texto digitado, Voltar do celular troca para a aba Sessão e o texto se perde sem perguntar; sair da ficha também. É critério do pacote ("Do Diário"), a nota da parte 1 marca como não feito.

FEIO OU CONFUSO
Média: "Comprar vantagem" quebra em duas linhas a 390 quando há "Conceder Insólitus" (R41, m-390-light-vantagens).
Média: saldo negativo mostra o mesmo aviso duas vezes, um embaixo do outro (neg-ficha).
Média: "Ajustar pontos" abre com o título "Sessao QA 2 chegou ao nível 20" e um passo numerado "1"; parece subida de nível (neg-dialogo).
Baixa: Visibilidade com dois títulos ("Visibilidade do NPC" e "Visibilidade para Jogadores"), "?" já nasce com aro de foco (R32), Salvar solto no meio em vez de rodapé; a 1440 o painel lateral repete o diálogo atrás.
Baixa: faixa "Rascunho." sozinha não diz o que falta, e o jogador a vê num NPC.
Baixa: "Sua mochila está vazia" aparece para o Mestre, na ficha de outra pessoa.
Baixa: Diário repete "Anotações" no seletor e no título logo abaixo.
Baixa: deitado (844x390) o topo ocupa a primeira tela quase toda antes da vida (deitado).

NÃO TESTADO: falha ao carregar atributos/aptidões ("Tentar novamente"), Imagens do Diário, marcar morto/abandonado, excluir NPC, concluir ajuste negativo, celular de verdade.
Vi uma vez, sem reproduzir: menus do topo abertos e aba errada em prints que meu script não abriu; alguém pode ter usado o portal.

DADOS que mexi (jogo 12 e 9): criei as fichas 62, 63, 64; ficha 61 restaurada (vida cheia); nível 1 do jogo 12 mudei e devolvi (3 pontos); visibilidade do NPC B devolvida.

## FE-27 · casca da criação


1 voltar (tela e celular) recua um passo: PASSOU, Jogador e NPC. Vi UMA vez o voltar do celular, no passo 2 com ponto marcado, cair em "Minhas fichas"; não reproduzi em 4 tentativas.
2 sair com algo por gravar: PASSOU (voltar e menu perguntam; "Continuar aqui" mantém; recarregar avisa).
3 sessão que cai: volta no MESMO passo, PASSOU (sessão derrubada por logout).
4 toque duplo e rede lenta: PASSOU (Próximo 2x com POST atrasado criou um só; Concluir 2x concluiu uma vez; Criar NPC 2x criou um).
5 recarregar no meio: PASSOU no passo (ficha e passo voltam).
6 personagem inteiro: PASSOU (passos 1 a 5, vira Ativa e abre na Sessão).
Etiquetas em Jogos, Participantes e ficha, claro e escuro: PASSOU, sem o azul antigo (R46 resolvido nessas telas).

DEFEITOS
Média: o que não foi gravado se perde quando a sessão cai ou a página recarrega: pontos marcados no passo aberto; e, no passo 1 antes de criar, nome, raça e classe. Na queda de sessão não há aviso.
Baixa: depois de Concluir, o voltar do celular reabre o passo 5 do assistente (vira "Editar personagem").
Baixa (fora da casca): no diálogo "Novo NPC", o voltar do celular sai da tela em vez de fechar o diálogo.

Ainda não chegou, não contei: menu de passos (o passo 5 fica fora da tela a 360 e cortado a 390), rodapé novo (botões em duas linhas), Vantagens por categoria.
Não testado: gesto de voltar em celular de verdade; expiração natural da sessão.

Prints: achados/prints/3b/fe1-27-*.png e fe1-27-tag-*.png.
Limpeza: apaguei os 2 NPCs (68, 69). As fichas de jogador 65, 66 e 67 ("QA3B ...") o servidor não deixa apagar (400) e continuam no jogo 12.

## FE-4A · reteste (48d5383)


Alta 1, vazio na aba Ficha: CORRIGIDA (página 2122 px, texto até 1993; abrir e fechar as aptidões não deixa sobra).
Alta 2, Diário: CORRIGIDA (voltar e sair perguntam "Descartar anotação?"; "Continuar escrevendo" mantém o texto; recarregar avisa).
Médias: CORRIGIDAS ("Comprar vantagem" em uma linha; um aviso só de saldo negativo, agora com -2 real do servidor; título "Ajustar pontos de <nome>").
Baixas: CORRIGIDAS a visibilidade (um título, sem aro no "?", Salvar no rodapé, sem duplicar a 1440), o texto do Rascunho, "A mochila está vazia" e o título repetido do Diário.
SOBRA (baixa): deitado (844x390) o topo ainda ocupa a primeira tela inteira antes da vida.
XP: jogador não muda (API: PUT /xp e PUT ficha com xp dão 403; tela sem botão); Mestre muda (210310 para 210320 pela tela). PASSOU.

Não testado: gesto de voltar em celular de verdade. Depois de vários "voltar" seguidos com o editor aberto, o portal saiu do app sem o aviso nativo (o beforeunload está armado; o portal é que não mostra).
Prints: achados/prints/3b/fe1-r4a-*.png. Não criei nada; ficha 61 ganhou 10 XP; nível 1 do jogo 12 e ficha 62 mudados e devolvidos.

PASSAGEM para quem seguir
- Pendentes: reteste de banido/removido/pendente/desbanido (R36, o back novo trata "quem saiu"); aprovação de contas novas; partes do jogo; FE-27 menu de passos, rodapé e Vantagens quando chegarem; R34, R35, R48 (listas); R33 corrigido.
- Relatos: achados/QA-3B.md e entregas/vigia-*.md. Scripts: /private/tmp/claude-501/s/297596540677/scratchpad (api.sh entrar <conta>, w.sh, be.py para API).
- Jogo 12 "QA BE3": sobraram fichas QA3B 65-67 e QA4A 62-64. Mestre é jogador no jogo 9.
