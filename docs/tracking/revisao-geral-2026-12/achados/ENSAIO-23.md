PODE PUBLICAR, com 2 defeitos leves novos: nenhum perde dado gravado nem trava a tela. O "0 ERROR" não foi atingido (2 linhas, ver "Servidor").

# Ensaio 23 · Azulão (QA) · servidor d4e7a467, telas 8ce0f5ea
Banco novo, jogo novo, JVM normal, telas na versão de produção. "4 formatos" = 390 com toque e 1440, claro e escuro.

| Item | Resultado | O que vi |
| --- | --- | --- |
| 1. Ajustar pelo número | Passou, 4 formatos | Atributo, bônus, vida e essência abrem preenchidos e salvam (Vigor 2→5, Defesa 1→4, Vida 6→9, Essência 3→6). "Mudar a regra" leva a Atributos ou Bônus já buscado, ou a Regras do jogo. O jogador dono não vê os botões (390 e 1440), nem forçando o endereço |
| 2. Mudar a vida máxima | **Não passou em um caso** | Abre com Vida escolhida. Cancelar, X e Esc não reabrem. Voltar do navegador: defeito 1 |
| 3. Editar no cadastro | **Não passou em um caso** | Vantagem, item e habilidade vão ao cadastro já buscado (390 e 1440). Com mudança não salva, Classes e Raças perguntam antes; em Classes, "Continuar editando" guarda o digitado. Outra classe: defeito 2 |
| 4. Origem da vantagem | Passou, 390 e 1440, Mestre e jogador | Raça, classe, Mestre e comprada com o texto certo. Insólita da raça: "Da raça Atlas" |
| 5. Equipar | Passou na ficha, 390 e 1440 | Cantil, corda, ração, poção e tocha sem Equipar. A 390: ração 6→5, poção 2→1, arco e gibão equipam. Item sem categoria mostra Equipar. Ver observação 1 |
| 6. Busca | Passou, 390 e 1440 | ataque, vida, dano, sorte, exportar, convite, B.B.A, BBM, Percepção, Astúcia e AST acham a tela certa |
| 7. Jogos | Passou, 390 e 1440 | Mesmo menu dentro e fora; duplicar pelos dois lados. Exportar e importar dentro do jogo (390): FISICA/MENTAL num jogo novo deixou só Física e Mental, com 24 aptidões |
| 8. NPCs e Conflito | Passou, 390 e 1440 | Nome abre a ficha; Ações com Editar e Excluir; rascunho desligado com "Falta finalizar"; aviso de lado vazio; "Lado A venceu" |
| 9. Mesa online | Passou | Banido do jogo e da aplicação fora de Chamar (390 e 1440). "Todos" chama só os outros. Pela API com um banido junto: 422. Avatar deles para outro jogador: 200 antes, 403 depois; o Mestre segue vendo |
| 10. Ordem das listas | Passou | 15 leituras de cada lista e 5 recargas na tela, depois de incluir fora de ordem e mudar valores: uma ordem só. Jogo novo com Física e Mental |
| Fumaça | Passou | Mestre criou o jogo (1440); a 390 o jogador entrou, criou, finalizou, abriu a ficha e gastou ração (3→2) |

## Defeitos
**1. "Voltar" do navegador fecha o Dar ajuste, mas recarregar o reabre** (leve; 5 de 5, 390 e 1440)
- Passos: Painel > Dano ou cura > Mudar a vida máxima > voltar do navegador > recarregar.
- Esperado: não reabrir. Visto: a janela fecha, o endereço continua com `ajustar=VIDA`, e recarregar abre a janela de novo, em branco. Cancelar limpa. Nada é gravado.
- Recarregar com a janela aberta também a reabre.
- No lote 22: não existia; o `ajustar` é deste lote.

**2. Com uma classe em edição, "Editar" em outra classe não chega nela** (leve; 4 de 4, 390 e 1440). É o caso que faltava conferir.
- Passos: Classes > Ações de Caçador > Editar > Sentidos Aguçados > Kaymer > Editar.
- Esperado: Classes buscando Kaymer. Visto: a edição fecha, o endereço vira `?busca=Kaymer`, mas a lista não filtra (se já havia busca, fica a antiga).
- Fora da edição funciona: detalhe de Caçador > Atlas > Guerreiro Atlas > Editar abre a edição do Guerreiro Atlas.
- No lote 22: o botão "Editar" em detalhe aberto por ligação não existia.

## Servidor
- **2 ERROR no uso normal**, no mesmo instante: "Origens não fecham na ficha 3: Defesa tem total 1 e as parcelas somam 4". Foi ao salvar um ajuste com a mesma ficha aberta em outra tela.
- Forçando leituras durante a gravação, repeti: 69 de 282 leituras vieram com total e parcelas diferentes (mais 69 ERROR, provocados por mim). O valor final fecha.
- Nenhum outro tipo de ERROR. O código dessa conta não mudou no lote; não rodei o lote 22 para ver o mesmo erro lá.

## Observações, já eram assim no lote 22 (pelo código)
1. **Na criação, passo 5, o "Equipar" ainda aparece** em Saco de Dormir, Pederneira, Cantil e Mochila. O lote só mudou a mochila da ficha.
2. Editando classe ou raça, tocar numa vantagem e em "Editar" abre Vantagens sem buscar por ela.
3. Importar entre dois jogos com as mesmas moedas avisa "Não foi possível converter os preços". A 390, o aviso verde cobre parte desse texto por alguns segundos.

## Não conferi
- Aparelho real, Safari e o gesto de voltar: usei Chrome com tela de celular e o voltar por script.
- Ligação de uma raça em edição para outra raça; em Raças, se "Continuar editando" guarda o digitado.
- Equipar e gastar a 1440 (só vi os botões); item antigo de verdade (usei um criado só na ficha).
- O lote 22 rodando, cópia da produção e imagem nativa.

## Limpeza
Servidor, telas e login falso parados; portas 8551, 8559 e 4551 livres; banco azulao_l23 e cópias apagados. As duas worktrees seguem nos mesmos commits. Há navegadores sem janela de outra sessão (380670119812) abertos; não mexi.
Prints em `entregas/azulao-ensaio23-prints/`.
