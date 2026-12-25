# Turmalina · revisão do BE-20B (títulos no servidor), 0c4cdc48..a458094e

**APROVADO. No código do servidor, nada impede publicar.** Impedem, fora dele, os dois pontos abaixo.

## Impede publicar
1. **Não publicar o servidor antes do FE-38.** A tela dele ainda não tem commit: em `wt-fe-titulos` só há specs alterados e a pasta nova `ficha-titulos/`.
   Sem ela, ninguém consegue dar título pela tela, e o editor atual de vantagens não conhece `TITULO`. Se o Mestre abrir um Insólitus e depois um título,
   `vantagens-config.component.ts` (`setupInsolitusEffect`) troca o tipo para `VANTAGEM`. Ao salvar com custo "0", o título fora de ficha vira vantagem grátis para o jogador.
   Li isso no código da tela, não reproduzi no navegador.
2. **O merge com `fix/be-npc-visivel` (d4926071) conflita** em `FichaController` (4 trechos) e `FichaResponse` (1). Como resolver:
   - `FichaResponse`: ficam `avatarImagemId` e `titulo`; `soNomeEImagem`, `comAcessoAosNumeros`, `comAvatar` e `comTitulo` levam os dois adiante.
   - `FichaController`: um só `responder(fichas, montar)`, que aplica avatar e título. `listar` tem de passar por ele: ficar com o trecho do NPC como está
     faz a lista sair sem título.
   - Fiz esse merge numa cópia minha: compila, `FichaTituloIntegrationTest` 11/11 e 35 testes de NPC verdes. O NPC sem números sai só com nome, imagem e título, como decidido.
   - Rode `FichaTituloIntegrationTest` depois do merge real: `tituloNasRespostas` cobre a lista.

## Corrigir depois (não impede)
1. **Aviso ao vivo do NPC falta no título cadastrado.** `FichaVantagemService.java:174` e `:356` avisam com `Parte.VANTAGENS`, que não chega ao jogador que vê o NPC.
   Dar o primeiro título ou retirar o exibido muda o nome na lista dele sem aviso; só aparece ao reler. Reproduzido na retirada. O avulso e a troca do exibido avisam certo.
   Ajuste: quando for título, mandar também `Parte.FICHA`. Na ficha de jogador o dono recebe o aviso.
2. **Título de classe retirado pelo Mestre volta pela cópia.** O dono duplica a ficha, troca de classe no rascunho da cópia, volta, e recebe o título com o efeito (B.B.A 0 → 1).
   Na ficha original não volta. A causa é anterior (`copiarSubRegistros` não copia a retirada) e vale para toda vantagem de classe ou raça.

## Para saber
- **Ficha morta:** o Mestre dá título e o dono troca o exibido. Hoje o dono também muda o nome de ficha morta, então é coerente. Itens e ajustes recusam; se quiser igual, é decisão do dono.
- **Classe ou raça podem dar título**, se o Mestre configurar. No rascunho, o jogador ganha ou perde esse título ao trocar de classe.
- **Pacote de regras** leva a configuração dos títulos ao jogador. Não abre compra: o assistente atual descarta o que não vem em `/disponiveis`, e o servidor recusa com 422.
- Entrega, texto: "não aparece nenhum, mesmo que o Mestre o devolva" só vale com outro título na ficha. Se for o único, volta a aparecer (`aoReceber`, contagem = 1).

## O que conferi
| Quem | Ver | Criar / excluir avulso | Dar / retirar cadastrado | Escolher |
|---|---|---|---|---|
| Dono | 200 | 403 / 403 | 422 / 403 | 204 |
| Outro jogador, Mestre de outro jogo, conta de fora | 403 | 403 / 403 | 403 / 403 | 403 |
| Os mesmos, NPC escondido (já com o merge) | 404 | – | – | 404 |
| Jogador, NPC visível sem números | 403 | – | – | 403 |

- Subir nível de título: 400. Escolher avulso excluído: 422. Excluir avulso por outra ficha: 404. Nome vazio ou com 101 letras: 400. Tipo inválido: 400.
- **Efeito:** entra e sai do B.B.A ao dar, retirar e trocar de classe. Título negativo coberto pelo teste do autor.
- **Exportar, importar e duplicar jogo:** tipo, categoria e efeitos vão, e o efeito aponta para o bônus do jogo novo. Duplicar ficha leva títulos e escolha.
- **Configuração:** em jogo antigo, custo "5" e 3 níveis viram "0" e 1. Em uso: excluir dá 409, trocar o tipo dá 409.
- **Banco antigo (PostgreSQL 16 próprio):** criado e povoado pelo jar de 0c4cdc48, com o CHECK antigo de tipo posto à mão. O jar novo subiu, criou `ficha_titulos` e as duas colunas,
  removeu o CHECK, manteve as fichas e gravou `TITULO`.
- **`fix/be-dinheiro`:** ainda sem commit. Pelo que está na pasta agora, o choque é uma linha em `FichaService.duplicar`, onde cada um acrescenta a sua cópia: ficam as duas.
  `ConfigExportImportService` aplica sem choque. Conferir de novo quando ele fechar.
- **`fix/revisao-geral`:** merge sem conflito.

## Testes
Pela fila, lista conferida: 11 de títulos, 35 de NPC e 4 sondas minhas, sem falha no fim. Todos rodaram sobre o merge com o NPC, não sobre a branch pura;
a sonda do banco antigo usou o jar de a458094e. As primeiras rodadas da sonda falharam por erro meu nela, já corrigido. A suíte geral não rodei. Não refiz as 4 falhas de FichaAparencia.
Nada alterado nas worktrees dos autores. Portas 5733, 8477 e 8478 e o container derrubados.

## Decisões do Orquestrador (25/12, 01:10)
- Servidor dos títulos só publica junto com o FE-38. O editor que troca o tipo sozinho foi para o FE-38.
- Aviso ao vivo do título cadastrado em NPC e título de classe que volta pela cópia: BE-51.
- Ficha morta: título continua como está.
