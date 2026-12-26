# FE-207 · Habilidades dentro da classe
Pedido do dono: "ao visualizar/editar as classes não dá para ver as habilidades nem editar quando ganha qual habilidade nem para remover ou adicionar alguma habilidade".
Pasta: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe-habclasse, branch feat/fe-habilidades-na-classe. Só tela: as rotas `/api/jogos/{jogoId}/config/habilidades` (GET, POST, PUT, DELETE) já guardam `classeIds`, `nivelMinimo` e `evoluiDeId`. Se faltar algo no servidor, PARE e reporte.
Arquivos de partida: features/mestre/pages/config/configs/classes-config/classes-config.component.ts, configs/habilidades-config/habilidades-config.component.ts, core/models/habilidade-config.model.ts, shared/components/detalhe.

## Ver
1. No detalhe da classe (Mestre e jogador, onde o detalhe da classe já abre), seção "Habilidades": agrupadas por nível em ordem ("Nível 1", "Nível 5"…), com nome, custo de essência e efeito resumido; tocar abre o detalhe da habilidade. As sem nível ficam no fim, "Sem nível: o Mestre entrega". Classe sem nenhuma diz isso. Habilidade de todas as classes (`classeIds` vazio) não entra nesta lista; uma linha diz quantas são.

## Editar (só Mestre)
2. Na edição da classe, a mesma lista com: trocar o nível em que ganha, adicionar e tirar.
3. Adicionar: abre seleção com busca das habilidades do jogo que a classe não tem, com o nível a definir; e "Criar nova", que usa o formulário de habilidade que já existe, com a classe e o nível preenchidos.
4. Tirar desliga a habilidade desta classe, não apaga. CUIDADO: `classeIds` vazio significa "qualquer classe". Se esta é a única classe dela, tirar NUNCA pode mandar lista vazia: perguntar "Só esta classe usa. Apagar a habilidade do jogo?" e, se sim, usar o DELETE.
5. O nível é da habilidade, não da classe. Se outras classes usam a mesma, avisar antes: "Muda também para Tyler e Lignus."
6. Se outra habilidade evolui da que vai mudar de nível ou sair, avisar qual. O nível da evolução não pode ficar menor que o da anterior.
7. PUT manda sempre o que o modelo exige mandar (custoEssencia ausente APAGA o custo). Mudou no servidor: a lista de habilidades e a da classe mostram o mesmo, sem recarregar.
8. Dizer na tela, em uma linha: fichas que já têm a habilidade continuam com ela; a mudança vale para quem alcançar o nível daqui em diante. Conferir essa frase em HabilidadeProgressaoService (`disponiveis`, `aoAlcancar`) antes de escrever; se não for verdade, escrever o que é.
9. Classe nova, ainda não salva: a seção diz para salvar a classe primeiro.

## Regras
- Ler PADROES-UI (detalhar, ajuda e busca). Celular 390 px primeiro; claro e escuro; PrimeNG no padrão; VOLTAR_FECHA primeiro nos imports.
- Nada além disto. Não tocar em ficha, vantagens nem equipamentos (outro construtor está lá).
- Teste primeiro, em especial os itens 4, 5, 6 e 7; pela fila, só os specs tocados, uma chamada.
- Commits semânticos em português, sem coautoria nem nome de modelo; git add por caminho; sem push.
- Entrega: /private/tmp/claude-501/s/713755736772/scratchpad/entregas/<codinome>-<HHMM>-fe207.md, até 15 linhas.
