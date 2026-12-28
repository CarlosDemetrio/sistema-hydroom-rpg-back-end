# PACOTE BE-137 · Itens prontos pedem atributo no lugar do nível

Dono, 28/12: "vai fazer mais sentido os requisitos de atributos do que os de nivel" · "pode trocar. se ficar muito ruim o mestre vai vendo e balanceando".
Hoje (jogo 2): 317 itens, 210 com nível, 33 com atributo, 177 só com nível.

Branch feat/be-item-por-atributo, a partir de ensaio-13. Não mexer nos arquivos dos lotes em construção (balanceamento, kit antigo).

1. Conteúdo de fábrica (itens do catálogo e itens de classe e raça): todo item com `nivelMinimo` > 1 perde o nível e ganha requisito ATRIBUTO:
   - arma pesada ou de duas mãos: FOR; armadura pesada e escudo: VIG; arma leve, arco, arremesso, armadura leve e média: AGI; arma comum: FOR;
   - cajado, tomo, varinha e item de magia: INT, ou SAB quando o texto ou o efeito for de cura, proteção, fé ou natureza;
   - joia, acessório e item de classe: o atributo do que o item faz ou do papel da classe;
   - item que já pede atributo: fica o mesmo atributo.
   Valor = o nível de hoje (nível 20 vira 20). Se já pedia mais que isso, fica o maior. Um atributo só por item.
   Item simples, consumível, comida, luz, roupa e ferramenta: sem requisito.
   CLASSE e RACA continuam. Use só siglas que o jogo padrão tem.
2. Jogos atuais, uma vez só, com marca própria no molde das cargas anteriores: muda só o item cujo nível E requisitos ainda são iguais aos de fábrica. Item criado ou editado pelo Mestre não muda. Jogo sem o atributo da sigla: não mexer no item.
3. Ninguém perde item: quem está com item equipado e não cumpre o requisito novo continua com ele equipado; confirme como o código trata hoje e não desequipe.
4. `nivelMinimo` continua existindo para o Mestre; só não vem mais nos prontos. Importar e exportar iguais.
5. Teste primeiro: catálogo de fábrica sem nenhum nível > 1; toda sigla existe; jogo atual muda uma vez; item editado fica; equipado continua; segunda subida não muda nada.
Entrega: além do normal, tabela de 15 exemplos (item, raridade, antes, depois) e a contagem por atributo.
