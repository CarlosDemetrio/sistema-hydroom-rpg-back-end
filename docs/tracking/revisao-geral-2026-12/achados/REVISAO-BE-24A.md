Garoa (Revisor) · 3a do BE-24A · **APROVADO**
Branch fix/be-partes, 88d3904, árvore limpa. Sem ajuste a pedir. Não editei código.
Completa a REVISAO-BE-24A-PARCIAL.md (o que já estava conferido lá não foi refeito).

## O que faltava
1. **Merge b690f65:** certo. FichaItemService ficou com os dois campos (partesDoJogoService e formulaEvaluatorService); em FichaService só voltou a variável jogoId. O que veio do BE-3 bloco 3 e da carga respeita as partes: a carga nova só é calculada com PESO_CARGA ligada; o saldo de aptidão, que agora pode ser negativo, vira 0 com APTIDOES desligada; o motivo de requisito de aptidão não aparece.
   **Ajuste obrigatório:** entrou. Concluir só valida aptidão com APTIDOES ligada, e o teste prova os dois lados (recusa ligada, conclui desligada).
2. **Asserção retirada (atualizar com aptidão a mais dava erro):** não esconde defeito. O BE-3 passou a deixar salvar quem já devia pontos, e Bloco3IntegrationTest.saldoNegativo prova isso. O total de aptidão vem só do nível, então trocar raça ou classe sozinho não cria dívida. A recusa hoje está em concluir, coberta pelo teste novo.
3. **Testes novos:** as sete chaves da tabela B são desligadas, conferidas e religadas. Exceção: no pré-requisito e no concluir, APTIDOES só é desligada (o religar dela está no teste `aptidoes`). HABILIDADES não tem regra na tabela B; só o efeito é testado.
4. **Não conferido antes:**
   - Ameaça, essência e membros só saem em resumo, preview e estado-combate. FichaResponse e FichaVantagemResponse não trazem nenhum deles.
   - Chave desconhecida dá 400 no PUT e no efeito, com teste.
   - DESFAZER de ação MEMBRO com DANO_MEMBRO desligado: 200, devolve a vida e não toca no membro, como o pacote manda. Lido no código; sem teste próprio.

## Testes que rodei (um por vez, um-teste.sh, sobre 88d3904)
| Classe | Resultado |
|---|---|
| PartesDoJogoIntegrationTest | 15, 0 falhas |
| RegrasJogoControllerTest | 6, 0 falhas |
| FichaItemServiceIntegrationTest | 20, 0 falhas |
| FichaServiceIntegrationTest | 72, 0 falhas |

Não rodei a suíte inteira.

## Para integrar
- Simulei o merge com fix/revisao-geral (3dfc345, já com a aprovação de contas): sem conflito. A branch está atrás dela; falta a suíte depois de integrar.
- Publicar junto com o front novo: o front de fix/revisao-geral quebra no cabeçalho da ficha quando a ameaça vem nula (achado da parcial).

## Observações (não bloqueiam, fora do pacote)
- Golpe em membro desfeito com DANO_MEMBRO desligado: a vida volta, o dano fica gravado no membro. Ao religar, o dano reaparece e não dá mais para desfazer aquela ação; o Mestre corrige pelo dano do membro.
- RESTAURAR e resetar-estado zeram o dano dos membros mesmo com a parte desligada (já na parcial).
- Sugestão: um teste para o DESFAZER de MEMBRO com a parte desligada.
