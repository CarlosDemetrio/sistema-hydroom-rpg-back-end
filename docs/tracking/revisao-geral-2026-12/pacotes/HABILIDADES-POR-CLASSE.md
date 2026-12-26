# FICHA BE-124 / FE-196 · Habilidades por classe, com progressão
Pedido (dono, 26/12): "Vamos fazer a carga das habilidades. Quero que crie habilidades para cada uma das classes e faça uma progressão das habilidades. Pode usar o D&D como referência e outras coisas."
Hoje `HabilidadeConfig` só tem nome, descrição, dano/efeito, custo de essência, Badalares e tags. Não sabe classe, nível nem o que evolui de quê; jogo novo nasce sem nenhuma.

## Estrutura (pacotes BE-124 e FE-196)
1. Cada habilidade ganha, tudo opcional: classes (vazio = qualquer uma), nível mínimo, "evolui de" (habilidade anterior). Sem ciclo. Entra em duplicar, exportar, importar, pacote de regras e conexão de IA.
2. Evolução: a nova **substitui** a anterior na ficha (não vira lista de versões), com o histórico de qual era.
3. Ao chegar no nível, a ficha mostra "Habilidade nova disponível" e o que ela faz. Quem põe na ficha: opção nas Regras do jogo, "sozinha ao subir de nível" ou "o Mestre entrega". Padrão: o jogador vê e adiciona a que já alcançou, sem custo de pontos; o Mestre vê tudo e pode dar fora do nível.
4. Aba Habilidades: as que tem, as próximas da classe com o nível em que chegam, e a escada de cada uma (mesmo jeito da progressão das vantagens, FE-195). Mestre: filtro por classe e nível no cadastro; detalhar, ajuda e busca (PADROES-UI).
5. Trocar de classe: avisa o que não é da classe nova; não apaga sozinho.
6. Jogo novo nasce com o conteúdo, desligável como as outras partes. Jogo existente: "Trazer habilidades prontas" na tela de Habilidades, com escolha por classe, sem duplicar nome e sem mexer nas do Mestre.

## Conteúdo
1. Para **cada classe do padrão**: 3 linhas de habilidade que combinem com o papel dela, cada linha com 4 degraus. Níveis de chegada espalhados de 1 a 35, para que quase sempre haja algo novo a cada 2 ou 3 níveis. Mais 1 habilidade final no nível 35.
2. Uma linha de ataque ou ação principal, uma de defesa, apoio ou truque, uma que só aquela classe tem.
3. Cada degrau: nome, o que faz em até 2 frases, dano/efeito em número ou dado, custo de essência, alcance e duração quando houver, qual bônus se joga (B.B.A, B.B.M, etc.) e tags. O degrau muda algo que se sinta na mesa, não só +1.
4. Conta com o sistema daqui: d20 + bônus, 1 é falha crítica, 20 é acerto crítico, redução de dano por Vigor e Sabedoria, essência e vida reais de um personagem de cada nível (calcular com as fórmulas padrão nos níveis 1, 10, 20 e 35, para custo e dano não ficarem bobos nem absurdos).
5. D&D e outros jogos servem de **referência de ideia e ritmo**. Texto e nomes próprios nossos, em português; não copiar nem traduzir descrição de livro, não usar nome registrado.
6. Só usar classe, bônus, aptidão e condição que existem no padrão. Nada que dependa de regra que o sistema não tem.
7. Não chamar Badalares de habilidade.
