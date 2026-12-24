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
