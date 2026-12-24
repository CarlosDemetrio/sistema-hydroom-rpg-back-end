# 3a · BE-3-AJUSTES (Estribo): APROVADO
Conferido: 18bec72..bde636a (5 commits) e o merge be4fc7a (fix/revisao-geral, f811195, em fix/be-config-em-uso).

## Itens
- P1-1, pontos de vantagem no número de um excluído: certo. API responde 200 (antes 500).
- P1-2, limitador só barra quando sobe: certo. Renomear e baixar 200; subir 15 para 16 acima do teto 400.
- P2, XP menor em ficha ativa: certo, 200. Troca de classe que deixaria a ficha ativa devendo continua recusada.
- Teste que faltava (ficha ATIVA devendo que renomeia): agora existe e acusa a sabotagem.
- Totais no concluir: calculados uma vez.
- Nada fora do pacote. Tirar a consulta de NivelConfig de validarERecalcular é consequência do P1-2.

## Merge be4fc7a
Conflito só em FichaResumoService: mantém o saldo negativo e as origens. Resolução certa, conferida por leitura. A diferença para a revisao-geral nesse arquivo são só os três Math.max retirados.

## Provas minhas (cópias, pela fila)
- Sobre o merge: Bloco3 7, Revisao3a 3, TrocaEmRascunho 2, todos verdes, mais as minhas sondas pela API.
- 5 sabotagens, 5 pegas (sobre bde636a): cobrar sempre o saldo; nunca cobrar; limitador sempre; limitador nunca; nivel = -id.
- Não rodei sobre o merge: FichaCalculation, FichaAtualizacaoDirecta e a suíte. O Estribo informa 148/148 em resumo, revisão, cálculo e origens. Uma rodada minha sobre bde636a ainda está na fila; só escrevo de novo se ela falhar.

## Para saber, sem ajuste
Consultas por pedido, já com o merge: renomear ficha ativa 58 > 49; concluir 15 > 11; GET resumo 14 > 22. Os ajustes não mexem no resumo; o aumento chegou com o merge (origens dos números, BE-13).

## Falta
Suíte inteira (sua) e 3b. O BE-25 também mexe em FichaService: conferir atualizar, completar e atualizarAtributos nesse merge.
