# Revisão do BE-2 (Revisor - Quartzo, Opus) e decisões do Orquestrador
Impedem integrar:
1. Pré-requisito trava o salvar (FichaValidationService.java:122-152, chamado em :256): Alvo exige A ou B e só B foi comprada; Mestre revoga o requisito; vantagem pré-definida da classe que tem requisito. **Decisão:** requisito se confere só na compra e ao subir de nível; `atualizar` não chama esse método. Testes a, b e c.
2. Excluir aptidão sem uso faz PUT /fichas/{id}/aptidoes dar 500 (FichaService.java:753 e :762), e pontos em aptidão excluída seguem gastos. **Decisão:** findByFichaIdWithConfig nos dois pontos e em FichaResumoService (aptidoesGastas); ponto em aptidão excluída volta ao saldo. Teste.
3. Ficha com raça ou classe excluída comprando vantagem exclusiva de outra dá 500 (FichaVantagemService.java:86 e :134). **Decisão:** findByIdWithRelationships, como em listarDisponiveis.
Entram junto:
5. Concluir a ficha confere também o saldo de pontos de vantagem: 422 com "Faltam N pontos de vantagem: remova ou troque alguma". Trocar raça ou classe com pontos de atributo a mais continua recusado, dizendo quantos tirar.
6. Raça ou classe escolhida depois de criar a ficha, em RASCUNHO: concede as vantagens pré-definidas do nível atual da nova e retira as que vieram da antiga (só as de origem SISTEMA; compradas e do Mestre ficam). Fora do rascunho, como hoje.
7. GET vantagens/disponiveis: 61 consultas com 65 vantagens; buscar os pré-requisitos do jogo de uma vez. Teste do número de consultas não crescer com a quantidade.
Fica como está: 4 (rascunho antigo com vida 1; o Mestre usa "resetar estado").

## Roteiro do QA (PostgreSQL; celular 390 primeiro)
1. Criar ficha, distribuir os 3 pontos, renomear, dar XP até o nível 2, distribuir exatamente o saldo, tentar +1 (recusa com motivo), renomear.
2. Vantagem que exige A ou B: comprar só B, comprar a vantagem, renomear e trocar raça. Tudo salva.
3. Mestre revoga o requisito: a ficha continua salvando; comprar de novo entra no nível 1. Insólitus: jogador não compra; Mestre concede, revoga e concede.
4. Vantagem só de raça, só de classe e das duas: sem escolha, errada e certa. Trocar a raça depois de comprar: irregular, e concluir cita o nome.
5. Ficha ATIVA: dano 5 num membro tira 5 da vida; salvar igual não tira mais; dano igual à vida do membro mostra perdido; com vida 3, dano 5 e desfazer volta a 3. Repetir em NPC.
6. Zerar essência e vida, mexer em atributo e equipar item: não voltam sozinhas.
7. Dois anéis iguais +1: soma 2; desequipar um: 1; equipar de novo: 2.
8. Com ficha já criada: criar atributo, aptidão e bônus novos e distribuir neles; excluir uma aptidão sem uso e salvar outra.
9. NPC: aplicar dificuldade alta e salvar. Duplicar ficha com itens e descrição: tudo vem, vida e essência cheias.
10. Comprar Riqueza no nível 1 custa 5; editar uma fórmula com nivel salva.

## Conferência final (Quartzo): aprovado
Acrescentar ao roteiro: em rascunho, classe A > B > A conferindo a lista e o saldo; trocar com atributo a mais (recusa) e ver que as vantagens não mudaram; comprar algo que a outra classe dá de graça e trocar. Até o BE-3, não excluir vantagem que é requisito de outra.
