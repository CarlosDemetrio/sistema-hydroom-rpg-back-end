# ANÁLISE · Renascimento e ascensão
Pedido do Mestre da mesa, trazido pelo dono em 25/12, nas palavras dele:
> Geralmente a escala de poder aqui é a seguinte: temos os níveis de um a trinta e cinco. Teoricamente aí acaba o up, só que aí nós começamos os renascimentos. Que é quando você passa por algum tipo de treinamento dentro do jogo e aí você mantém os pontos da base, mantém os pontos que estão em outros e aí reinicia o ganho dos pontos em nível. E aí cê pode fazer isso acho que é cinco vezes, e depois do renascimento tem a ascensão, que é basicamente o mesmo processo; o que muda são as vantagens que abrem e possíveis recursos que você consegue. Só que isso depende da campanha: pra campanhas longas eu uso esse esquema; pra uma campanha relativamente curta, aí realmente só os níveis básicos já funcionam. Essa campanha atual, por exemplo, que já tem mais de dois anos, usa todos esses processos que eu te falei.

## O que já existe (Orquestrador)
- `Ficha.renascimentos` (contador; soma em Vida, Essência e Ameaça), `NivelConfig.permitirRenascimento`, categoria "Vantagem de Renascimento" com 11 vantagens cuja descrição diz "Requer 1 (ou 2) Renascimento", sem requisito de verdade.
- `FichaAtributo` já separa base, nível e outros: as mesmas colunas que o Mestre cita.
- Não existe a ação de renascer. Não existe ascensão. `docs/analises/BA-NIVEIS-PROGRESSAO.md` e o glossário falam de renascimento a partir do nível 31.

## Entregar
1. **Regra proposta, configurável e desligável por jogo** (parte nova; campanha curta desliga e nada aparece): etapas em ordem (Renascimento até 5, depois Ascensão até N), nível em que cada uma abre, o que volta e o que fica. Avaliar uma lista de "etapas de progressão" em vez de dois recursos fixos, só se não complicar a tela.
2. Efeito exato do ato em cada número: nível, XP, pontos de atributo na coluna nível, base, outros, limitador, aptidões, vantagens e pontos de vantagem, vida, essência, títulos, itens. Um exemplo calculado, antes e depois, com ficha nível 35.
3. Requisito de vantagem por renascimento e por ascensão, de verdade, junto do motor de requisitos do BE-64; ligar as 11 que já existem.
4. **Quem já está no meio:** a campanha tem mais de dois anos. O Mestre precisa cadastrar personagem que já renasceu 3 vezes ou já ascendeu, com os pontos certos, sem repetir o caminho.
5. Fluxo na tela: o Mestre concede, com prévia do que muda, e pode desfazer; o que o jogador vê no celular; histórico. Vida e essência enchem, como no subir de nível (BE-75). Companheiros acompanham? NPC criado já renascido?
6. Encaixe com o que está em construção: BE-73/75/76/79/80, BE-64, FE-111, FE-120, FE-147, exportar, duplicar, IA (BE-68 a 71).
7. Dúvidas que só o Mestre responde: poucas, cada uma com o padrão que será usado se ninguém responder.
Saída: `ANALISE-RENASCIMENTO-RESULTADO.md` nesta pasta e os pacotes BE-88 em diante e FE-149 em diante.
