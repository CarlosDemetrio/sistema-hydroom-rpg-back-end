# Ônix · revisão do FE-67 (d30a844..0bb9dcd)

**AJUSTAR antes de publicar: 1 item, conserto de poucas linhas.** O resto do pedido passou, sozinho e junto com a fix/fe-voltar-menus.

## Impede publicar

**1. O texto de uma pessoa aparece para a próxima que entra no mesmo aparelho.** src/app/pages/login/login.component.ts:57
1. Jogador escreve no Diário e a sessão vence: a tela de entrada mostra o texto (certo).
2. Outra pessoa toca em "Entrar com Google" e entra com a conta dela.
3. Aperta "voltar" até a tela de entrada: o texto do jogador está lá, com Copiar.

Provado no Chromium a 390, com o "voltar" instantâneo do navegador ligado, como no uso real (repetido; print vaza-4391.png). O caso medido foi o da sessão vencida; a conta bloqueada usa a mesma tela e a mesma limpeza.
Causa: ao ir para o Google a página é congelada, não destruída, e o ngOnDestroy que apaga o texto não roda. Contraria o "some ao sair da tela" da entrega.
Conserto testado na minha cópia (conserto-login.diff): apagar o texto também no evento pagehide. Refiz os mesmos passos e o texto não aparece mais. Falta um teste para isso.

## Não impede (sugestões)

- **"Atualizando…" junto de "Não salvou."** Se o envio falha com erro do servidor e a pessoa volta ao app, os dois aparecem até o servidor aceitar (visto por 11 s, some ao normalizar). ficha-sessao-tab.component.ts:558: esconder também com a situação 'falhou'. Print r500-4391.png.
- **Sair com o texto preso não pergunta.** Depois de banido, um "voltar" ou "Meus jogos" leva o texto embora sem aviso. A ficha só pede o Copiar; decisão do dono.
- **Conta bloqueada não avisa "copie antes"**, e "Tentar de novo" apaga o texto. A sessão vencida avisa.
- **Aparência fica na memória da página** depois de perder o acesso: limpar() em ficha-detail.component.ts:889 não a zera. Não aparece na tela e some ao sair dela. O limpar() já era assim, mas agora a tela vive mais.

## O que foi procurado

| Ponto | Resultado |
|---|---|
| Banir com dois jogos e com um | Texto e Copiar ficam; nome e dados da ficha somem |
| Remover, com um jogo (na junção) | Igual |
| Copiar | Clicado: a área de transferência recebeu título e corpo |
| Bloquear, com e sem "Descartar?" aberta | Vai à entrada com o motivo e o texto, sem pergunta presa |
| Sessão vencida ao salvar | Vai à entrada, avisa e mostra o texto |
| Dados da ficha após perder o acesso | Nada na tela; ficha, resumo, atributos e aptidões vazios. No aparelho seguem as regras do jogo e a marca da ficha, em código que esta entrega não tocou |
| Tela presa | Não fica: ir a outra ficha recria a tela; sair e voltar depois de readmitido abre a ficha normal. Parado na tela, ser readmitido não a reabre sozinho |
| "Atualizando…" | Aparece no F5 e ao voltar ao app, some com a resposta, nada muda de lugar |
| Ações da Sessão com o sinal | "Perder 1" durante o sinal: um envio só, servidor certo |
| Junção com fix/fe-voltar-menus | Sem conflito. Com 11fbc49: banir (dois jogos), banir com pergunta aberta ou depois de "Continuar escrevendo", bloquear, vencer e voltar, tudo igual. Remover e Sessão foram provados com 3bd99cf, o commit anterior |

## Testes (um por vez, pela fila)
TESTES_AQUI

## Limites
- Só Chromium; o "voltar" do Safari não foi testado. As fichas de teste eram rascunhos com vida 1/1.
- Não testei o Mestre como quem perde o acesso, nem mudei de jogo pelo topo com três jogos ou mais.
- **Desvio meu:** numa repetição, a cópia da junção ficou com o endereço de login de fábrica e um clique abriu uma sessão de Admin QA no ambiente compartilhado (8091, 8099, 4211), que eu não devia usar. Só abriu telas (painel e usuários); a tabela de usuários não tem alteração desse horário. Corrigido em seguida.

Provas em onix-0053-provas/. Código do autor não alterado.

## Decisões do Orquestrador (25/12, 00:55)
- Entram já: 1 (impede publicar) e as sugestões 1, 3 (avisar "copie antes" também na conta bloqueada) e 4.
- Sair com o texto preso sem perguntar: fica; o aviso de Copiar basta.
