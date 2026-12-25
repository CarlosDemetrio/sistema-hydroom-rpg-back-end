# Parecer · telas de uso de itens (FE-41 + FE-42) · Tinteiro

Revisado: `03eab01..f0762bf` (`fix/fe-itens-uso`) contra o servidor `78e7b671` (jar meu).

## Veredito: APROVADO. Nada impede publicar.

Publicar junto com o BE-16A, como já decidido (fórmula sem alvo e dado sem faces agora dão 422).

## O que impede publicar
Nada.

## Não impede, mas vale corrigir (o 1 antes da primeira mesa)

1. **Sinal ruim gasta duas vezes na Mochila.** Com o servidor aplicando e a resposta se perdendo, a tela mostra "Tentar de novo", mas a quantidade fica velha e "Usar" continua ligado. Tocar "Usar" gera id novo: foi de 4 para 2 com uma intenção só, e o "Desfazer" só devolve o último. O Mestre ou o jogador corrige com "Repor".
   `jogador/stores/ficha-equipamentos.store.ts:206-210`. Sugestão: enquanto o uso do item estiver "falhou", o "Usar" dele reenvia o mesmo id (ou fica desligado), e o erro relê a mochila.
2. **A mensagem some junto com o item.** Mestre retira o item enquanto o jogador toca "Usar" na Mochila: o servidor responde "Esse item não está mais na mochila.", a linha some e o texto não aparece em lugar nenhum. O pacote pede que o `motivo` vire mensagem. Na Sessão aparece certo.
   `ficha-equipamentos-tab.component.ts:208` e `:275` (o aviso só existe dentro da linha do item). Sugestão: mostrar no topo da lista quando o item do aviso não existe mais.
3. **Login vencido ao usar ou dar efeito** vira "Confira a conexão" e não leva ao login, porque `SKIP_ERROR_INTERCEPTOR` pula também o 401 (`ficha-item.service.ts:108-114` e os efeitos; `config-api.service.ts`, `addItemEfeito`). Provei o uso na Mochila com o canal de eventos cortado; os dois efeitos conferi só no código.
4. **Aviso velho na Mochila.** Depois de usar na Sessão, a Mochila ainda mostra "Restam 2" com 1 na linha, e o "Desfazer" dele desfaz o uso anterior, não o da Sessão. O mesmo quando outro aparelho usa.

## Para o dono decidir (comportamento como está no pacote ou no servidor)
- Item sem catálogo vem do servidor como consumível, então um "Amuleto da avó" aparece em **Consumíveis** na Sessão, com "Usar" a um toque. Na Mochila segue "Equipar", como foi decidido. Há "Desfazer" na Sessão.
- Na Sessão, toque duplo em "Usar" gasta 2 (cada toque é uma ação, como vida e essência). Na Mochila gasta 1.
- O erro de fórmula `nivel +` chega com texto em inglês do servidor ("Invalid number of operands...").
- Cosmético: a 360, o "Usar" da Sessão encolhe na linha de nome comprido (segue com 44 px de altura).

## O que foi provado (telas, jogador e Mestre em sessões separadas)

| Caso | Resultado |
|---|---|
| Usar e desfazer, Sessão e Mochila | ok |
| Toque duplo | Mochila 1; Sessão 2 (acima) |
| Sem sinal e voltando | Sessão guarda e sobe com o mesmo id; Mochila "Tentar de novo" com o mesmo id |
| Dois aparelhos do jogador e o Mestre | contagens acompanham; desfazer do A depois do uso do B devolve 1 |
| Item que acaba | "Acabou", "Usar" desligado; quem chegou depois vê "Acabou: não há mais Bomba." |
| Mestre retira o item | Sessão sem sinal avisa; Mochila perde a mensagem (achado 2) |
| Fila antiga: vida, essência, membro, sem sinal, desfazer | mesmos números de sempre |
| Efeito próprio: dar, editar, retirar | B.B.A mudou na hora na Sessão e na Ficha do jogador |
| Jogador sem botão de Mestre | ok (sem "Dar efeito", "Editar", "Retirar") |
| Requisito | "Equipar" desligado com o motivo escrito e `aria-describedby`; "Não cumpre mais" deixa tirar; 422 mostra a mensagem e relê |
| Rascunho | sem "Usar" e sem consumíveis |
| Ficha morta (visão do Mestre) | sem "Dar efeito"; a lista segue com "Usar" (não testei se o servidor aceita) |
| Ajuste do Mestre | mesmos seis alvos |
| Mochila | adicionar, equipar, tirar, remover (avisa que os efeitos vão junto); sem a caixa de forçar |
| Cadastro | grupos do "Onde soma", Vida, 422 mantém o digitado, sigla inexistente recusada, dado 1D6 Fogo, sem sinal, efeitos antigos com o problema |

Mochila e Sessão: 390 e 360, claro e escuro, sem rolagem lateral, botões de ação da Mochila e "Usar" com 44 px de altura. Cadastro: as mesmas quatro, rodapé alcançável. Diálogo de efeito e detalhe do Mestre: olhados a 390.

Não provado em tela: 1440 e o registro de desgaste (só spec).

## Checks
- 16 specs, um por vez pela fila: **379 testes, 379 verdes**, incluindo `config-api.service.spec.ts` (46/46), que o autor não rodou.
- Sobre a junção com a 7: `tsc` do app ok, `ng build` ok, eslint nos arquivos trazidos 0 erros (57 avisos).
- `tsc` dos specs falha, em arquivos que o intervalo não mudou e, no `itens-config.component.spec.ts` (linhas 640 e 655), em linhas de commits antigos. Não é desta entrega.

## Junção com `fix/fe-juncao-7` (15f293e)
**Sem conflito.** Base comum `03eab01`, nenhum arquivo em comum, `git merge --no-ff f0762bf` automático. A criação de ficha (passo Equipamentos) não usa as peças de item alteradas, então o "Usar" não vaza para o rascunho. Nada a resolver.

## Observação sobre o servidor
No início da revisão a `wt-canal` (`fix/be-total-cortado`) tinha mudanças não commitadas (`FichaCalculationService`, `PenalidadesTemporarias` apagado, um teste). Testei só o `78e7b671` commitado; se aquilo for entrar na publicação, fica fora deste parecer.

## Ambiente
Clones, banco (`tinteiro-pg`, 5571) e processos próprios (8147, 8149, 4247). A ativação da ficha de prova, os estados rascunho/morta e os efeitos antigos foram gravados direto no meu banco. Não editei o código do autor. Prints em `/private/tmp/claude-501/s/075555083228/scratchpad/provas/`.

## Decisões do Orquestrador (25/12, 00:47)
- Entram já: 1, 2, 3 e 4.
- Item sem catálogo não aparece em Consumíveis na Sessão; "Usar" dele fica no detalhe da Mochila.
- Toque duplo na Sessão gasta 2, como vida e essência: fica. O texto em inglês da fórmula vai no BE-50.
