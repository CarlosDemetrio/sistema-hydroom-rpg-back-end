# Safira · FE-41 entrega 2 (f0762bf..5fa7a27)

## Veredito: UM AJUSTE antes de integrar

### Impede integrar
1. **"Usar" não gasta (ou "Repor" não soma): o id sem resposta sobrevive a outra ação do mesmo item.**
   `stores/ficha-equipamentos.store.ts:202` só apaga a chave `item:valor` que acabou de responder.
   Sequência: "Usar" sem resposta (servidor gravou) → "Repor 5" com sucesso → "Usar": vai o id velho, o servidor devolve o efeito antigo, nada é gasto e a tela diz "Usou 1". Provado por spec em clone meu.
   O mesmo com "Repor N" perdido e um "Repor N" legítimo depois de usar o item.
   Ajuste, no lugar de `if (chave) semResposta.delete(chave);`: ao chegar QUALQUER resposta de ação do item (uso, reposição, desfazer), apagar todas as chaves dele:
   ```ts
   for (const k of semResposta.keys()) if (k.startsWith(`${itemId}:`)) semResposta.delete(k);
   ```
   Falta o teste "usar perdido → repor → usar manda id novo". "Outro item no meio" continua igual.

### Não impede, mas recomendo no mesmo passe
2. **"Usar" pendurado trava o botão** até o navegador desistir ou a tela ser recriada (`ocupados` só sai em next/error). Ajuste, `ficha-equipamentos.store.ts:199`:
   `service.agir(fichaId, acao).pipe(timeout(15_000)).subscribe({` (`timeout` de 'rxjs').
   O estouro cai no `error` atual: "Não foi possível confirmar", mesmo id guardado, mochila relida.
3. **Sem sinal logo após a atualização do app:** `ficha-sessao-tab.component.ts:615` só mostra item com `=== false`. Com estado guardado e sem `itens-sem-catalogo:<ficha>` no aparelho (ou se o GET da mochila falhar), a seção Consumíveis some inteira, sem aviso; antes aparecia. Janela estreita (uma leitura com sinal resolve). Alternativa: enquanto não houver NENHUMA classificação da ficha, mostrar todos. Lido no código, não reproduzido.

### Limites (sem pedir mudança)
- Sair da ficha recria a store e esquece o id: o próximo toque gasta de novo (já declarado). Gasto feito na Sessão ou em outro aparelho também não limpa o id da Mochila; o item 1 não cobre isso: o 1º toque na Mochila reenvia o antigo e o 2º gasta.
- A classificação guardada nunca é relida para id conhecido.

## Conferido sem achado
- Id entre fichas: chave por id de item (único) e store por aba; não cruza.
- Id preso: recusa (200 com motivo) libera; 4xx fica guardado, mas o servidor não gravou, então reenviar aplica normal.
- Última unidade perdida: "Usar" desabilitado, "Tentar de novo" confirma com o mesmo id.
- 401 → login só em usar/repor/desfazer e dar/editar efeito (ficha e catálogo); a releitura nova segue a regra que já valia para leitura calada.
- Item com catálogo: aparece depois de conferido; só some no caso 3.
- Sessão: sem repetição sem fim; no máximo um GET por leitura do estado enquanto houver id desconhecido, um por vez.

## Checks e ambiente
- `um-teste.sh npx vitest run` nos 5 specs tocados + 1 prova minha: 5 arquivos, 161/161 (a prova passa, ou seja, o defeito existe).
- Não rodei build, tsc, lint nem navegador; não subi servidor nem banco. Código do autor intocado.
