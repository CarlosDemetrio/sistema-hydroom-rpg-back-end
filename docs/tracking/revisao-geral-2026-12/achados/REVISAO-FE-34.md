# FE-34 · revisão (diapasao) · 38469c0..454134c

**Parecer: AJUSTES** (1 obrigatório, pequeno). O resto está aprovado.

## Ajuste obrigatório
1. **Sorte aceita número fora de −999..999 e grava.**
   `FD/components/ficha-aptidoes-tab/ficha-aptidoes-tab.component.ts:104-107` e `:195-197`.
   `[min]/[max]` do `p-inputnumber` não seguram o que é digitado: o estado vem do `onInput`.
   Provado: digitei 5000 e toquei "Salvar sorte"; saiu `[{"aptidaoConfigId":1,"sorte":5000}]`, o servidor aceitou e a Acrobacia ficou **5003**.
   Pedido: recusar fora da faixa (botão desabilitado com o motivo, como no ajuste) e um teste com 5000.
   O servidor também não limita a sorte (fora deste diff; decidir se vira item de back).

## Menores (não seguram)
- `ficha-ajustes.component.ts:144-147` e `:245`: digitando 5000, o campo passa a mostrar **999** ao perder o foco, mas o estado segue 5000. A tela diz "O valor vai de −999 a 999" com 999 à vista e Salvar fica travado até redigitar. Nada errado é gravado.
- `core/calculo/calculo-ficha.ts:274` e `:302` (lido, não provado na tela): a prévia da distribuição soma a variação sobre o total já cortado em zero. Com bruto negativo (ex.: vida −8) e +3 de Vigor, a prévia mostraria 3 e o servidor 0. Só com ajuste negativo maior que o total.

## Sugestão
- Linha do atributo: "base 0 · nível 4 · outros 0" com total 2 (ajuste −2). A conta ao tocar no número explica, mas a linha parece não fechar. Vale tratar junto da sugestão da aptidão, já aceita.

## Provado (cópia minha, qa-r4.jar, Postgres e Google falso meus; portas 5517, 8317, 8319, 4317)
- Tela igual ao servidor com ajuste nos seis alvos, positivo e negativo: Vida 6, Essência 15, Ameaça 0 (com −50), Vigor 2, B.B.A 14.
- Piso zero com −999: vida 0/0 e essência 0/0 na Sessão do jogador, ao vivo, com o aviso "Sua vida mudou".
- Jogador: cartão sem nenhum botão; POST direto em `/ajustes` dá 403. O diff não cria rota.
- Ao vivo com o diálogo do Mestre aberto e digitado: campos preservados, aviso "Isto mudou em outro lugar"; ao fechar, a lista atualiza. Jogador vê sem recarregar (Vigor 2 → 1).
- Erro do servidor fica no diálogo ("Ajuste não encontrado").
- Voltar do celular fecha diálogo, confirmação e gaveta sem sair da tela.
- Ficha MORTA: Mestre sem Editar/Retirar/Dar, com o motivo; sem botão Sorte; jogador só lê. (ABANDONADA não testei na tela; mesma condição no código.)
- Essência, Aptidões e Ameaça desligadas: somem da lista de ajustes e de "Em quê"; voltam ao religar.
- Dado: faces "3, 4, 1" recusado; payload com nome, faces e reinicia; nível 5 com 3 faces = 1D6 + 1D4 (mesma regra do `DadosVantagemService`). "Meus dados" e cartão de Vantagens conferidos.
- 360 e 390, claro e escuro, Mestre e Jogador (Ficha, Sessão, Vantagens): sem rolagem lateral e sem erro no console. A matriz não é completa: 390 claro e 360 escuro nas abas; diálogos e configuração em parte das combinações.

## Testes
11 arquivos, um por vez pelo `um-teste.sh`: 31+12+8+16+30+27+7+61+19+2+40 = **253/253**. Não rodei a suíte geral, lint nem build.

## Limpeza
Worktree do autor intocada (`454134c`, limpa). Meus processos e o contêiner `diapasao-pg` derrubados.
