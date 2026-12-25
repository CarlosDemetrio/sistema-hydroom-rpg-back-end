# Alidade · teto da vida e da essência atuais (0c4cdc48, fix/be-total-cortado)

**APROVADO. Nada impede publicar.** O caso do achado (28/28, 22/22, 28/28) está corrigido e nenhum total mudou.

## O que procurei
| Risco | Resultado |
|---|---|
| Resto da primeira passada na segunda | Não há. A segunda zera e refaz tudo o que a primeira escreve; as origens nascem de novo |
| Excesso de peso diferente entre as duas | A primeira não avalia; a segunda avalia uma vez só, com a mesma Força de antes |
| Positivo e negativo juntos | Certo: +5 e -3 em Força dão 32 de total e 38 de teto; tirar o +5 dá 22 e 28; tirar o -3 volta a 28/28 |
| Vida atual que não pode curar | Certo: com 0 de vida, pôr a penalidade, recalcular em massa e tirá-la mantém 0 |
| Restaurar durante a penalidade | Mostra 22/22 e, sem ela, 28/28 |
| Ficha morta | O recálculo em massa não toca nela; de volta a ativa, os números saem certos e ela não cura |
| Prévia e massa x gravado | Força, Agilidade, vida e essência iguais; as parcelas somam o total; a prévia não altera o gravado |

## Como provei
- **Sorteio, 20.000 fichas:** cálculo de 78e7b671 contra o de 0c4cdc48, com raça, classe, vantagens, itens, fórmulas
  (inclusive as que caem quando o atributo sobe e divisão por zero), ajustes dos dois sinais e excesso de peso.
  Os campos calculados nasciam sujos de propósito.
  - Todos os números e origens iguais aos do cálculo antigo, fora teto e atual.
  - O teto sempre igual ao total de um cálculo separado sem as penalidades (nunca abaixo do total).
  - Fora do rascunho, o atual nunca subiu. Em rascunho, a vida perdida foi mantida.
  - Rodar de novo não mudou nada.
  - Alcance: 14.038 fichas em excesso de peso, 6.278 com teto da vida acima do total, 527 com teto da vida diferente do antigo.
- **Pelos serviços (H2):** os 19 testes da classe do autor e 4 meus, 23/23.

## Pode vir depois
1. **Já existia, só li:** com penalidade ativa, `PUT /vida` que informa a vida grava no máximo o total reduzido
   (`FichaVidaService.atualizarVida`; a essência, igual). Mandar 22 com 28 guardados perde os 6 quando a penalidade sai.
   Curar ou ferir pela Sessão também parte do número mostrado (`somarVida`). Vale para qualquer penalidade, não só por fórmula.
   Se for a regra desejada, nada a fazer.
2. Fora do rascunho, a ficha que já perdeu vida por este defeito não se recupera sozinha, como a entrega avisa.
   O Mestre precisa restaurar.
3. O comentário "Nenhuma delas tem cascata nem coleção" em `RecalculoFichasService` segue desatualizado.

## Limites
- Não subi servidor nem PostgreSQL: a prova pelos endpoints é a da entrega, que não repeti.
- Não medi o custo da segunda passada no recálculo em massa.
- Suíte geral não rodada (é sua).

Trabalhei em cópia; nenhum processo ou porta ficou aberto e nada foi editado na cópia do autor.
