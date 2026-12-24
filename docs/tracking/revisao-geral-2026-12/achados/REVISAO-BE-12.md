# 3a do back · fix/be-textos-padrao (e9d0436, 88af580, 8bb072e)
(Regravado: o original, candeia-1712.md, foi substituído em lidas/ pelo parecer da tarja, de mesmo nome.)

**APROVADO.** Sem ajuste obrigatório; nada mandado ao Bornal.

## Textos (e9d0436): só mudou texto
- Comparação antes/depois de DefaultVantagensProvider, DefaultItensProvider e DefaultProspeccoesProvider: o código fora das strings é idêntico, mesma quantidade de literais (566, 262, 14). Sigla em string, número, custo, nível e ordem não mudaram; nenhuma fórmula de custo ou de efeito entre os literais alterados (li os 145).
- Nomes acentuados: nenhum nome antigo sobra como literal em `src/` do back; no front, sem uso dos que procurei como chave.
- "Requer" saiu de VDM, VDV e VAEC: os três têm pré-requisito em getPreRequisitos (VCFM, VTEN, VAA).
- Cosmético: um efeito ficou "+0.5x" (Inteligência de Nyck) e o outro "+0,5x".

## Subpasta (88af580)
- Excluir já leva filhas e anotações para a raiz: a pasta restaurada volta vazia.
- Mesmo nome em outra pasta mãe: a busca filtra por ficha e mãe, não restaura a errada.
- Raiz: não restaura, cria outra (mãe nula não colide na unique).
- Excluídas sob uma mãe excluída ficam presas nela e não atrapalham.
- Consultas nativas: não conferi no PostgreSQL (só H2).

## Carga (8bb072e)
- Fórmula vazia, inválida, com outra variável, divisão por zero, NaN ou infinito: 0 com log, sem 500.
- FOR renomeado ou inexistente: 0 (sem limite), como antes.
- Jogo já criado com total * 3: mesma carga de antes.
- O Ímpeto da Força só muda em DefaultAtributosProvider; jogos novos mostram 8x também no ímpeto da ficha, que é o esperado.

## Para o dono saber (não são ajustes; seguem o pacote)
- Resultado 0 significa "sem limite": Força 0 carrega sem limite (já era assim), e uma fórmula como `total * 8 - 20` com Força 1 também.
- Jogo em que o Mestre já tinha editado ou apagado a fórmula de FOR passa a ter a carga dessa fórmula (antes era sempre x 3).

Testes (um por vez, pela fila): TextosPadraoIntegrationTest 5/5, AnotacaoPastaServiceIntegrationTest 16/16.
