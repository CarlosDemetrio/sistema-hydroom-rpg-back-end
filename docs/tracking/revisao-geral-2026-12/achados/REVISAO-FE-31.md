# Parecer FE-31 · moedas no lado do Mestre (3900f67..053f611)

**AJUSTAR antes de integrar (1 item, correção já escrita pelo autor, falta o commit).**

## Impede integrar
1. A menor moeda perde a relação guardada. Em 053f611, `moedas-config.component.ts:294` manda `relacao: 1` ao editar a
   primeira (nome ou cor bastam). O servidor guarda a relação antiga (ex.: 100) para quando ela voltar a subir
   (BE-52); o PUT a apaga e, desfeita a reordenação, o valor não volta.
   A correção na árvore de trabalho está certa (`relacao ?? 1`, e "tem valor" decidido por `valorBase`);
   o spec de moedas passa com ela: 13/13. Falta commitar. Não rodei tsc nem build sobre ela.

## Não impede, recomendo corrigir
2. `moedas-config.component.ts:297` manda no PUT o `ordemExibicao` de `items()`. Depois de reordenar, `items()` só
   muda quando a releitura chega: se o Mestre salvar antes, ou se ela falhar, o PUT volta a moeda à posição antiga
   e os valores mudam sem aviso. Correção: não mandar `ordemExibicao` no PUT (ausente, o servidor mantém; o mapper
   ignora nulo) e ajustar o teste. Visto no código, não reproduzido.
3. Excluir uma moeda do meio (ou desligar "Tem valor fixo") muda quanto as de cima valem: sem a Prata, 1 Ouro
   passa de 10.000 para 100 Bronze, também no saldo de quem tem Ouro. A confirmação só diz que não dá para desfazer.
   Sugiro uma frase na confirmação (o pacote só pede o aviso no reordenar).

## Miúdos (sugestão)
- Os prints `5-*-aviso-*` mostram "Ficou sem adicionar"; o código diz "Não foi salvo" quando só há dinheiro.
  Pelo código está certo, mas o print é antigo e nenhum teste cobre o título.
- Salvar a classe ou raça com dinheiro pendente avisa "falta adicionar: Dinheiro inicial"; o verbo seria "salvar".
  Com dinheiro e aparência pendentes juntos, manda tocar em "Adicionar", que nenhum dos dois tem.
- Publicação: o servidor vai antes. Sem `/configuracoes/moedas`, todo o apoio da tela de Itens falha junto.

## Conferido, sem achado
Reordenar manda id e ordem da lista inteira e não grava com busca. Dinheiro inicial grava no dono certo, manda a
lista sem zeros, não salva sem ter carregado, e resposta atrasada de outro registro é ignorada. Jogo sem moedas
(estado vazio e link). Recusa de exclusão mostra o texto do servidor (interceptor e print). Diálogo, confirmação e
menu têm VOLTAR_FECHA. 390 e 360 px: pelos prints do autor, sem corte; não abri navegador.

Estado ao fechar: HEAD 053f611 feat(dinheiro): dinheiro inicial nas telas de classe e raça; sem commit: moeda-config.model.ts moedas-config.component.spec.ts moedas-config.component.ts 

## Decisões do Orquestrador (25/12, 02:09)
Entram 1, 2, 3 e os dois miúdos de texto.
