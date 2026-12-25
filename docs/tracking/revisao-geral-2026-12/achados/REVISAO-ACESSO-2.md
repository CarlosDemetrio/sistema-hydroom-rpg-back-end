# Zênite · acesso junto do tempo real (tela f0dedfc, servidor b6f951fb)

## APROVADO, tela e servidor. Uma decisão para o dono (abaixo).

## Servidor
A exceção de `/api/v1/eventos` não abre nada: responde 401 sem corpo e **não chama o resto da cadeia**, então não nasce canal. Só o caminho exato escapa do encerramento; variação (barra no fim, maiúsculas, `%65`) cai no 401 com código e perde a sessão; `;`, `//` e `..` são 400 antes. Depois de bater no canal, `GET/POST /api/v1/jogos` e `/api/public/health` seguem recusados. A sessão que sobra só serve para receber a recusa.
- Canal **já aberto** antes do bloqueio: não mudou. Fica até 55 min com pulso; eventos de jogo não chegam (destinatários excluem conta banida); só o `participantes` sobre a própria pessoa, se um Mestre mexer nela.
- Sondas: 4 classes + 14 variações = **52 testes, 0 falhas**.

## Tela
- **Bloqueio 1: resolvido.** `textoNaoSalvo()` é lido antes do `limpar()`, aparece na tela com Copiar, e o HTML vira texto puro. Lido no código; o teste do autor usa um diário falso, e a prova de tela dele usou 403 simulado.
- **Item 8, linha a linha: tudo feito** (lados das duas telas; 403 antes do retorno silencioso; `relerDeFora` deixa a sonda decidir; `bloqueada` em tempo-real e regras; canal no servidor; chave repetida removida).
- **Junção: nada se perdeu.** Comparei com 2b0041c e e2cb9c4: as únicas linhas que sumiram são as substituídas de propósito (assinatura do erro na ficha, o aviso do 403, `CHAVE_ULTIMO`).
- Sondas e specs sobre f0dedfc: **12 arquivos, 115 ok, 0 falhas** (rajada na ficha, painel e detalhe; regras entre contas; sessão expirada; banido no canal não vira "sessão expirada" nem reabre).

## Decisão do dono: fila de outra pessoa no mesmo aparelho
Você pediu "a de outra pessoa nunca some". **Com a junção, some:** quando outra conta entra, `conferirDono` apaga `sessao:*` e `regras:*` da anterior (services/auth.service.ts), inclusive o que ficou sem enviar depois de sessão vencida ou saída por inatividade. É o que o pacote do FE-20 pede, e eu aprovei lá; o meu "outra pessoa: OK" de zenite-2045 valia só para o FE-57 sozinho. Se a regra é nunca apagar, o ajuste é apagar só `regras:*` na troca (a chave da fila já leva o id). Bloqueio e "Sair" seguem como estão.

## Sugestão
- O texto salvo na tela some ao recarregar ou sair, sem perguntar (limite que o autor declarou).

## Não rodei
tsc, lint, build, suíte geral, prova na tela. O jev-gate do autor ficou em ESCOPO por medir a junção inteira. Sondas em entregas/sondas-zenite-juncao/.

## Decisão do Orquestrador (24/12, 21:03)
Na troca de conta no mesmo aparelho apaga-se só `regras:*`; a fila `sessao:*` de quem era fica guardada (a chave já leva o id) e sai quando a pessoa voltar. Bloqueio e "Sair" seguem apagando a própria. Outra conta nunca vê nem envia essa fila.
