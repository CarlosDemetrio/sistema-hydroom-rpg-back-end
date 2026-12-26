# Linhagens dos códices do dono (26/12, 17:46)
Segue `CLASSES-DO-MUNDO.md` no estilo e na regra "os documentos dele são cadastro e molde".
**Palavras do dono:** "mais ai. bota agentes para analisar, montar tudo bonitinho e etc".

**Fontes (fora do repositório, ler inteiras):** parte A: `local/CODICE-HERDADO-1.txt`; parte B: `local/CODICE-HERDADO-2.txt` e `local/CODICE-3.txt`. São códices de fichas de personagens de alto nível, com linhagens completas.

## O que fazer
1. **Cada linhagem é um conjunto próprio** (como uma classe insólita que só o Mestre concede): nome, de onde vem, atributo e estilo, estágios e habilidades. Não inventar linhagem nem completar até 13.
2. **Todas as habilidades entram com o nome dele**, com tipo, custo, alcance, duração, ativação, limite, como resistir, efeito, preço e os graus de evolução que o texto der. O que o próprio códice chama de "Proposta" ou "ND" continua marcado assim: nunca vira fato.
3. **Duas colunas de número:** o original e o adaptado à escala de hoje, quando o original passar do teto (absorver 100%, controle absoluto, anulação sem teste). Não apagar o original: linhagem é para personagem que já passou por renascimentos, e quem decide a faixa é ele.
4. **Moldes:** listar até 10 ideias de regra destes códices que servem para habilidades comuns (ex.: gastar o que foi absorvido em cura, escudo ou retaliação).
5. Repetição entre códices, ou com Spiritia e as classes do mundo: avisar, não fundir.

## Cuidados
- **Nada de nome de personagem ou de jogador** no que se escreve, nem no nome dos arquivos. Trocar por "o portador" ou "o herdeiro".
- **O que o códice marca como consulta do Mestre ou segredo de campanha fica separado**, em `local/linhagens-<a|b>-so-mestre.md`, e na entrega só se diz que existe. A página de revisão está pública.
- Tudo é gravado em `local/` (fora do git): `linhagens-<a|b>.json` (formato dos `mundo-*.json` mais `linhagem`, `estagio`, `efeitoOriginal`). Não tocar em `mundo-*`, `spiritia-*` nem `cla-*`. Sem commit, sem testes, sem subagentes.

## Entrega
Uma por linhagem, no formato `### Nome (Linhagem)`: Fantasia, Baseada em, Mecânica central, tabela, texto. Na última, as perguntas ao dono (no máximo 6) e a lista de moldes.
