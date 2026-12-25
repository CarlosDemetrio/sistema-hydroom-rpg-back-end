# Tessela · parecer FE-29 passo Equipamentos (04b3ff9..b65917a + c760e06) — APROVADO

Nenhum ajuste obrigatório.

## Visto na tela (390, servidor eece9019, banco e portas meus)
- Jogador do começo ao fim: 6 passos, escolher, equipar os três, Concluir, ficha ATIVA; em edição volta a 5 passos.
- Painel x servidor: Defesa 1 -> 3, Bloqueio 3 -> 5, iguais ao preview; a lista "Os 9 bônus" também.
- Grupo sem escolha: Concluir travado com o motivo; "Voltar e escolher" leva ao passo.
- Item que não pode equipar (requisito Força 5): chave desligada, "Precisa de Força 5".
- Trocar classe: aviso "Saiu o que era de Guerreiro", kit do Arqueiro já na revisão, mesmo sem passar pelo passo. (Troca de raça: não testada na tela.)
- Voltar do celular: fecha a gaveta de bônus e a confirmação sem sair do passo; depois recua um passo.
- Gravação abortada: tela volta ao salvo, "Tentar novamente" grava. Dois toques rápidos: o último vence.
- NPC (rascunho criado pela API): pular, voltar a escolher, pular, Concluir; ATIVA, kit pulado, mochila vazia.
- Claro (jogador) e escuro (NPC), sem rolagem lateral.
- Atributos contra 04b3ff9: texto e imagem IDÊNTICOS, pixel a pixel, a 390 claro, 390 escuro e 1440 claro, com 2 pontos em Vigor.

## Testes (um por vez, pela fila)
fichas-api 34, wizard-passo4 3, wizard 124, saida 11, versao 6, step-atributos 18, step-equipamentos 10, step-revisao 16, ajuda.textos 4. 0 falhas.

## Conflito com fix/fe-juncao-6 (d30a844)
Um só: `ficha-wizard.component.spec.ts`. `ficha-wizard.component.ts` junta sozinho; `tsc -p tsconfig.app.json` do resultado: ok.
Resolver ficando com OS DOIS blocos, o de HEAD primeiro. O `});});` do fim é partilhado: apagar os marcadores e, no lugar do `=======`, escrever
```
  });
});

```
Arquivo já resolvido: /private/tmp/claude-501/s/730920094575/scratchpad/junta/src/app/features/jogador/pages/ficha-form/ficha-wizard.component.spec.ts

## Sugestões (não bloqueiam)
1. O aviso de troca diz que saiu "Kit de Aventureiro", mas o Arqueiro também dá um (outro equipamentoId). Segue o pacote (compara origem+id); para quem lê, parece que perdeu.
2. NPC criado pela gaveta de NPCs com todos os campos conclui na hora: recebe só os fixos, nunca vê o passo nem escolhe os grupos (lido no código, não testado na tela). Fora do pacote; decisão do dono.

## Para integrar
- Publicar junto com o BE-14A: abrir qualquer ficha no assistente agora pede o kit.
- Falta a chave `criacao.equipamentos` no achados/AJUDA.md.
