# 3a · FE-50 · reconferência de 4364c21 (merge 9816d01) · Revisor - Bitola

**APROVADO.** Os 4 itens do parecer estão resolvidos. Nada a pedir ao Postigo.

1. **Lista geral:** a página vem inteira, então linhas e paginador batem. Pendente aparece com "Aguardando", sem Banir nem Desbanir. O vazio voltou a aparecer sempre que a lista está vazia. Conferido nos prints de 390 px (claro antes, escuro depois de aprovar).
2. **Recusada:** ramo BANIDO removido; o teste agora cobre o 401 que o servidor dá.
3. **Testes que faltavam:** `listarPendentes` (status, página, tamanho, busca) e o rótulo do cabeçalho com 2 e 0 pendentes.
4. **Aprovar sem piscar:** muda só a linha, o bloco e a contagem, sem ligar `loading`; o bloco é relido para completar quando há mais de 50.

Rodei, um por vez: admin-api 16, admin-usuarios 32, aguardando 8, header 20, todos verdes; `tsc` do app sem erro. Junta limpa com a fix/revisao-geral. Não rodei o lint nem os 263 citados pelo Postigo.
