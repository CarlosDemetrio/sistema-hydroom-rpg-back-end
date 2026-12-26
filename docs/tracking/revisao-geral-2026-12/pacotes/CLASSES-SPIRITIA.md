# Classes de Spiritia e habilidades livres (26/12)
Segue `CLASSES-DO-MUNDO.md` (estilo, tetos, "nenhuma habilidade vale só um ataque comum", só RPG de mesa como referência). Aqui está o que é próprio deste lote.

**Fontes (fora do repositório, ler inteiras):** `local/CLASSES-AVALORYAN.txt`, `local/CLASSES-AVALORYAN-EVOLUCOES.txt`, `local/CLASSES-OBLIVIONUMBRIA.txt`, `local/CLASSES-OBLIVIONUMBRIA-EVOLUCOES.txt`. As de EVOLUÇÕES mostram as mesmas classes já evoluídas: servem para ver até onde cada habilidade cresce.

**Palavras do dono:** "quero que pegue principalmente as habilidades deles, pois muitas são habilidades básicas que daria para incluir ai"; "essas classes, marque como classes de Spiritia. todas insolitus, mas as habilidades, 90% podemos liberar para todos".

## O que fazer
1. **8 classes insólitas, marcadas como de Spiritia, sem raça fixa:** Enirah, Lignus, Venumbra, Warlock, Hydroarcanis, Kyrie, Tryfler (Avaloryan) e Ceifador Sombrio (Oblivionumbria). Só o Mestre concede. Usar o título do documento ("o Mestre de Runas"). O documento quase não conta a história delas: apresentação curta, tirada do que as habilidades mostram; o que for além é proposta marcada.
2. **Todas as habilidades do documento entram, com o nome e a ideia dele** (corrigir só ortografia). Não inventar habilidade para completar 13: a classe fica com as que o documento dá. Truques também entram, como habilidades simples de nível 1.
3. **Cerca de 90% das habilidades (sem contar as transformações) são livres: qualquer personagem pode ter**, sem classe nem raça. Cada classe de Spiritia também mostra as suas.
4. **Exclusivas da classe:** Ressurrectio Nexus (Enirah); Desafio da Morte, Foice Ancestral, Exílio de Matrioska e Punição Vingativa (Ceifador); Desmantelar (Kyrie). As transformações Dracônicas e o Fulgor Celestial também são exclusivas: **não escrever agora**, só listar com o que fazem (dão +15 a +20 em tudo e +150 a +175 de dano; ficam com a rodada do Sangue Real). Se achar que outra não serve para todos, proponha com o motivo, sem passar de 10%.
5. **Evolução por nível:** uma habilidade só, com os graus no texto e o nível de personagem em que cada grau chega (ex.: "Grau 2, no nível 8: …"). Não criar um registro por grau. Manter a quantidade de graus do documento quando couber.
6. **Números na escala de hoje.** Os do documento são de outra escala. Porcentagem da vida máxima, imunidade total, divisor de dano, reflexo de 75% e controle sem teste viram valores dentro dos tetos. Listar em uma tabela curta: habilidade, número do documento, número proposto, motivo.
7. **Energia:** força estática e força espiritual viram custo de essência por enquanto. Guardar no campo extra `energia` (`estatica` ou `espiritual`) qual era, para não se perder se o aplicativo ganhar as duas.
8. **Repetições:** o mesmo truque em duas classes (Aura de Yarun) entra uma vez. Se já houver habilidade quase igual nas classes do mundo, avisar.
9. O bônus "+10 em atributos" e "+10 vantagens" de cada classe: **não aplicar**; registrar como pergunta.
10. Escrever em arquivos próprios: `pacotes/spiritia-classes.json` e `pacotes/spiritia-habilidades.json`, no mesmo formato dos `mundo-*.json`, com `origem`, `referencia`, `energia` e `livre` (true/false). **Não tocar em `mundo-*.json`**, que são da Cambuí.
11. Não rodar testes nem criar commit.

## Entrega
Dois arquivos, no formato da Cambuí (`### Nome (Spiritia)`, Fantasia, Baseada em, Mecânica central, tabela, texto da classe), para a página de revisão: primeiro Enirah, Lignus, Venumbra e Warlock; depois Hydroarcanis, Kyrie, Tryfler e Ceifador. Na tabela, uma coluna "Quem pode": Todos ou Só a classe. No segundo, a contagem de livres e exclusivas, a tabela de ajustes de número e as perguntas ao dono.
Modelo: `scratchpad/entregas/lidas/*cambui-1738-hankraz.md`.
