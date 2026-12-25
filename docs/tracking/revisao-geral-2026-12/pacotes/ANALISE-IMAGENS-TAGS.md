# Análise: imagens nos cadastros e tags (2026-12-25)

## Pedidos do dono
- "então vamos colocar imagens. era bom ter imagens para as raças tambem ao detalhar elas, com adescrição delas e tals" (antes: "todos equipamentos itens e etc tem possibilidade de ter imagens, correto?")
- "mas tudo opcional"
- "e eu também quero algo para por tags em itens habilidades, mostros, npcs e etc. para por exemplo, quero buscar os npc da cidade x. quero os npc de não sei onde"

## Decidido
- Imagem: itens/equipamentos e raças, uma por cadastro, opcional. Mecanismo que sirva depois para outros cadastros. Usa o envio que a galeria da ficha já tem (R2 ou pasta local), com os mesmos limites e validação de arquivo.
- Raça: ver detalhe com imagem e descrição, tanto para o Mestre como para o jogador ao escolher a raça na criação. Sem imagem, nada de espaço vazio nem ícone quebrado.
- Tags: itens, habilidades e NPCs (monstro é NPC). Livres, criadas ao digitar, sugeridas a partir das já usadas no jogo, opcionais. Filtrar a lista por uma ou mais tags e achar a tag também pela busca por texto.
- Tags de NPC são só do Mestre/ADMIN: não podem vazar ao jogador ("vilão secreto" é segredo). Sem acesso entre jogos.
- Duplicar jogo leva imagens e tags; apagar ou trocar uma imagem não pode quebrar a cópia.
- ddl-auto=update, sem Flyway: coluna/tabela nova opcional; jogo existente segue igual.
- Celular primeiro (390 px, toque 44 px), claro e escuro, 3 temas, PrimeNG 21.1.1 no padrão.

## Saída
Ler o código e escrever em docs/tracking/revisao-geral-2026-12/pacotes, no formato da seção 6 de ~/.claude/MAESTRI.md: BE-61 (imagens, servidor), BE-62 (tags, servidor), FE-87 (imagens, telas), FE-88 (tags, telas). Cada pacote traz o contrato exato da API, arquivos, trechos relevantes, textos da tela e testes. Dizer quais podem ser feitos ao mesmo tempo sem mexer nos mesmos arquivos. Não escrever código do sistema, não rodar teste, não commitar.
