# Fivela · FE-29 · passo "Equipamentos" na criação

Branch `fix/fe-kit-inicial` (wt-fekit), commit `c760e06`, base `163b577`. Sem push; `.claude/` e `.mcp.json` intocados.

## Falta uma coisa do pacote (decisão sua)
**O painel de bônus do FE-27 não está no passo.** Ele existe ("Seus bônus"), mas escrito dentro do `step-atributos`, não como componente; o pacote manda parar e reportar nesse caso. Consequência: ao equipar, **Defesa e Bloqueio não aparecem mudando** no passo (só Vida, Essência e Ameaça).
No lugar, no computador usei o resumo lateral que os passos 1 e 3 já têm; no celular, uma linha com os três números.
Proposta: extrair o painel para um componente usado pelos dois passos, sem mudar Atributos na tela.

## O que entrou
- 5 ou 6 passos por chave; kit carregado ao criar e ao abrir; aviso "Saiu o que era de …".
- Escolha e "Começa equipado" gravam em fila; falha volta a tela e oferece repetir.
- Revisão: bloco Equipamentos, "Falta escolher", Concluir travado (NPC não).
- Recusa do concluir: olha só as chaves de `errors` (400 e 422 iguais). Com pendência da ficha e do kit juntas aparecem os dois botões "Corrigir em …".
- Um acréscimo meu: cada bloco diz "Grupo N de <classe>", para casar com o aviso da revisão.

## Checks
- `um-teste.sh npx vitest run` (ficha-form, fichas-api.service, ajuda): 18 arquivos, **352 testes, 0 falhas**.
- eslint dos alterados: ok. `ng build` sozinho: ok (avisos de CommonJS do quill).
- Testes escritos antes do código, mas não os rodei em vermelho antes.
- Specs antigos (passo4, saída, versão, assistente) ganharam só o mock do kit.

`git diff --stat 163b577..c760e06`: 16 arquivos, +1147 −76.

## Gates
- `jev-gate`: `DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum` (1ª rodada RETRY, com o log sem os nomes dos testes).
- `jev-decide gate`: **`COMPLETE conf=0.49 scope_creep=0.62 security=0.11`**, abaixo dos 0,90 do pacote. Revi o diff e não achei excesso a reverter além do resumo lateral e do "Grupo N" acima. **Não considere o portão passado: peça revisão.**

## Tela (servidor, banco e portas próprios, já derrubados)
Prints em `entregas/fivela-prints/`: 390 e 1440, claro e escuro, três temas; 360 claro; revisão; aviso de troca. Sem rolagem lateral.
Não vistos na tela: pular (NPC), chave desabilitada por requisito (só teste) e "Ler tudo" (**sem teste**: nenhum item do kit padrão tem texto longo).

## Para integrar
- `VOLTAR_FECHA` não está nesta base: a confirmação "Pular equipamentos" é a janela nova que precisa dele depois da junção com `fix/fe-voltar-dialogo`.
- `achados/AJUDA.md` (repo do back): falta a chave `criacao.equipamentos` (o spec do front já a lista). Texto: "O que a classe e a raça dão para começar. Escolha um item de cada grupo e marque o que começa equipado." Exemplo: "Uma espada equipada já conta nos seus números; na mochila, só pesa."
- Publicar junto com o BE-14A.
- A `fix/fe-voltar-dialogo` também mexe em `ficha-wizard.component.ts`: conferir esse arquivo na junção.

## Decisões do Orquestrador (24/12, 22:45)
- Extrair o painel "Seus bônus" do step-atributos para um componente usado pelos dois passos, sem mudar Atributos na tela.
- Resumo lateral e "Grupo N de <classe>": aceitos.
