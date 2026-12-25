# FE-32 · Carteira e "Dinheiro" do Mestre: AJUSTES (1 impede integrar)

Revisado: `dc7a7a8..3203f77`. Servidor: cópia da junção (`43ff016e`), compilada e com banco meus.
Tela: cópia do `dist` do autor, gerado 17 s antes do commit final; conferi nele uma das mudanças desse commit (a do extrato).
Provas e roteiros: `entregas/cunho-provas/`.

## Impede integrar

**1. "Voltar" do celular durante o envio deixa contar duas vezes.**
Provado a 390 (`b5-tocou-atras.png`, `b6-falha.png`): pedi 1, o saldo foi de 5 para 7, com a tela dizendo "Tentar novamente não conta duas vezes".

Como acontece:
1. Tocar em "Ganhar 1" com a rede ruim. O servidor grava, a resposta se perde.
2. Durante o envio, tocar em voltar. A gaveta fica, mas o PrimeNG tira o fundo escuro e a tela de trás volta a aceitar toque.
3. Tocar de novo em "+" (ou em "−"). `abrir()` troca a ação e cria outro `id` com o primeiro envio ainda no ar.
4. A falha do primeiro envio aparece na ação nova. "Tentar novamente" manda o `id` novo.

Pela leitura, com "−" no passo 3 a repetição sai como gasto (não rodei essa variação).
A mesma brecha existe no painel: com o fundo solto, saí da tela no meio do grupo. A ficha que falhou ficou sem o dinheiro e sem nenhum aviso (`v1.png`, `v2.png`).

Correção, as duas partes:
- `shared/voltar-fecha/voltar-fecha.ts:65`: `VoltarFechaGaveta.fechar()` não faz nada se `!this.gaveta.closable`, como o diálogo já respeita. A janela da carteira é a única gaveta do projeto que usa `closable`, então nenhuma outra muda.
- `carteira.component.ts:304`: `abrir()` sai se `enviando()`.
- Teste: voltar durante o envio mantém gaveta e fundo; tocar em "+" durante o envio não troca o `id`.

## Corrigir na mesma passada (pequenos, não impedem)

2. **"Tirar" avisa o contrário.** Ao tirar de alguém, o aviso é "Dinheiro enviado a 1 personagem." (`c-tirar-2.png`). `dashboard-mestre.component.ts:630`.
3. **Sessão vencida não leva ao login.** Sem o cookie, a gaveta mostra só "O servidor não aceitou." e fica ali (`e2-sessao.png`). O serviço pula o interceptor, que é quem trata o 401; `npcs.component.ts:960` já resolve isso à mão. Nada é gravado, então não há perda de dinheiro. Pela leitura, o painel do Mestre faz o mesmo.
4. **"2,5" vira 25.** `lerQuantidade` (`envio.ts:32`) apaga a vírgula. O botão mostra "Ganhar 25 Ouro", mas é fácil não notar. Melhor recusar o que não for inteiro (mantendo "1.000").

## Pode ficar para depois

5. **Valor da moeda mudado com a troca aberta.** A tela prometeu 100 Bronze e entraram 10, porque o Mestre mudou a relação e a Mochila não relê. Raro. Reler ao abrir "Trocar" reduz; fechar de vez exige o servidor conferir o valor esperado.
6. **Moeda excluída com o diálogo aberto.** Nada é gravado, mas o texto é "Moeda com ID 10 não encontrado" e o título vira "Ganhar" sem nome (`f1-excluida.png`).
7. **Extrato:** o último botão do paginador cai para uma segunda linha a 390 (`a3-extrato-3.png`). Pela leitura, a falha de uma página antiga pode cobrir a página atual (`carteira.component.ts:390`, sem a conferência que o sucesso tem).

## Os três pontos que o autor não provou (390)

| Ponto | Resultado |
|---|---|
| Falha no meio do grupo, pedido perdido | Prata de Aria, Bruno e Cora: 5,5,5 → 15,5,15 → 15,15,15. Repetiu só Bruno, com o mesmo `id` |
| Falha no meio, servidor gravou e a resposta se perdeu | 15,15,15 → 25,25,25; repetir não somou |
| "Tirar" 5 com Bruno tendo 3 | 25,3,25 → 20,3,20; "Bruno: Você tem 3 de Prata e precisa de 5."; repetir não mexe nos outros. Só o aviso final está errado (item 2) |
| Extrato com 27 linhas | 3 páginas (10, 10, 7), nenhuma repetida nem faltando |

## O resto do pedido

- **Sem resposta:** aos 16 s segue travado; o prazo é de 20 s. Toque duplo mais repetição: Joia 5 → 4, contou uma vez.
- **Voltar durante envio que dá certo:** a gaveta fecha e o saldo fica certo.
- **Ao vivo:** o Mestre deu 7 de Ouro e a Mochila foi de 5 para 12 sozinha.
- **Ficha morta:** só leitura. **NPC:** o Mestre edita. **Jogo sem moedas:** nada aparece na Mochila.
- **Troca com resto:** diz o múltiplo. **Moeda sem valor:** fora da troca.
- **Resposta de uma ficha em outra:** por leitura, não acontece; trocar de ficha recria a aba.
- **390, 360 e 1440:** sem rolagem lateral, carteira visível sem rolar.
- **Escopo:** diff dentro do pacote.

## Não verifiquei
- Tema claro (as capturas saíram no escuro), o texto "Começa com" na criação de ficha (só li o código) e a suíte.
- Não rodei nenhum spec: as provas são no navegador.
- `FE-32-ENTREGA.md` só tem o `diff --stat`: faltam a saída dos testes, build, eslint e gate. Peça ao autor antes de integrar.

Portas 8277, 8278, 4377 e 5917 e o banco `cunho-pg` derrubados. Nada alterado na worktree do autor.

## Decisões do Orquestrador (25/12, 01:56)
Entram já: 1 a 4, 6 e 7. No 5, só reler ao abrir "Trocar".
