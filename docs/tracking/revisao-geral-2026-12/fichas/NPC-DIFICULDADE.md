# FICHA NPC-DIFICULDADE · Gerar NPC por nível, etapa e dificuldade

**Pedidos do dono, 26/12:**
- "e a dificuldade dos npcs precisa de um calculo mais completo considerando lvl, quantidade de ascensoes e etc. se a campnaha todo mundo tem em média 3 ascencoes, não faz sentido ter npc com só 1"
- "nem é forca do grupo, ele deve poder gerar qualquer dificuldade vezes ascencoes e nivel"

**Interpretação (vale a segunda mensagem):** o Mestre escolhe três coisas livres, **nível**, **etapa** (quantos renascimentos ou ascensões) e **dificuldade**, e o sistema calcula o NPC para qualquer combinação. Nada depende das fichas dos jogadores.

**A responder na análise**
1. Como a dificuldade funciona hoje, no servidor e nas telas, e o que sai para nível 1, 10, 20 e 35 sem renascimento, com 1, 3 e 5, e na ascensão. Com números.
2. Quanto um personagem de verdade tem em cada combinação de nível e etapa: pontos acumulados de atributo e vantagem, vida, essência, Glória. Medir com o motor de cálculo, não chutar.
3. Fórmula: o personagem daquele nível e etapa é a base, e a dificuldade multiplica. Explicável numa frase. Tabela da grade inteira de exemplo.
4. Configurável e desligável pelo Mestre, com bom padrão. Dificuldades já cadastradas não quebram; NPC existente não muda.
5. Tela em 390 e 1440: escolher os três, ver o resultado antes de criar e ajustar à mão.
6. Regras já dadas: 35 níveis, 5 renascimentos, depois a ascensão; NPC renasce só pela mão do Mestre. Respostas da mesa sobre ascensão ainda pendentes: apontar o que depende delas e fazer o resto não depender.

**Fora:** média, sugestão ou qualquer leitura do grupo.
**Não mudar:** NPC existente, contas da ficha, permissões.

**Terceira mensagem do dono:** "deveria ter tabela por ascencao e por nivel".
O cálculo sai de uma **tabela nível x etapa** que o Mestre vê e edita nas configurações, já preenchida de fábrica com os números medidos. A dificuldade escolhida multiplica a linha da tabela. São 35 níveis por várias etapas: propor como preencher sem digitar tudo (a fábrica calcula; o Mestre muda uma célula ou uma linha e pode voltar ao padrão) e como ler isso em 390.

**Quarta mensagem do dono:** "e nem precisa gerar o npc, gera os valores e o mestre decide se é aquilo mesmo ou aumenta ou diminui algo."
O sistema **não cria** o NPC. Escolhidos nível, etapa e dificuldade, ele **preenche os valores** no formulário de NPC; o Mestre aceita, aumenta ou diminui cada um e só então salva, pelo caminho que já existe. Trocar a escolha depois de mexer à mão não pode apagar o ajuste sem avisar. Procurar a solução menor: o servidor só precisa guardar a tabela e devolver os valores.
