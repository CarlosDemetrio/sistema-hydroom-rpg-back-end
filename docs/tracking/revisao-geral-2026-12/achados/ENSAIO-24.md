PODE PUBLICAR. Nenhum número errado e nada que trave ou perca dado. Um defeito leve: às vezes os dois dados do d100 param encostados.

# Ensaio 24 · Patativa (QA) · servidor 49b674fb, telas 66693e87
Banco novo, JVM normal, telas na versão de produção. Servidor com 0 ERROR do começo ao fim.

| Item | Resultado | O que vi |
| --- | --- | --- |
| 1. Dados | Passou, com o defeito 1 | Ver abaixo |
| 2. Dar ajuste, voltar e recarregar | Passou, 390 e 1440 | A janela abre com Vida; voltar fecha, recarregar não reabre |
| 2. "Editar" com outra em edição | Passou, 390 e 1440 | Caçador → Kaymer e Atlas → Humano filtram a lista. Escrevi outra busca, repeti a mesma ligação: filtrou de novo |
| 3. Criação, passo 5 | Passou, 390 e 1440 | Equipar só em Couro Batido, Ferramentas de Artesão (dá +1) e na besta depois de escolhida. O resto: "Fica na mochila" |
| 4. Resumo durante ajustes seguidos | Passou | 695 ajustes gravados e 3.666 leituras por duas telas: 0 ERROR. Nas 1.701 em que comparei total e parcelas de bônus e aptidões, todas fecham |
| 5. Tipo de aptidão | Passou, 390 e 1440 | "FISICA": "Já existe um tipo de aptidão com o nome 'FISICA' neste jogo". Mudar só a maiúscula do próprio: aceita |
| 6. Chamada do Mestre | Passou, 390 | Ficha no topo, no meio e no fim: faixa inteira à vista, rolou, e o resultado é o do servidor |
| 7. Fumaça | Passou | Mestre criou o jogo (1440); a 390 o jogador entrou, criou, finalizou e abriu a ficha |

## Dados, em detalhe
- **Página Dados:** as 8 mãos em 15 combinações, 120 jogadas olhadas uma a uma. Sete modelos prontos, cor clara e escura, três temas, claro e escuro, 390 e 1440. Número do dado igual ao escrito em todas; de pé; nada cortado.
- **Mesa online:** as 8 mãos duas vezes, com jogador + jogador e jogador + Mestre. As duas pessoas viram os mesmos números nas 16. Cada uma vê na cor que escolheu.
- **Ficha:** 7 jogadas de d20 com bônus, todas certas. A ficha só rola o dado dos testes; as outras mãos não existem ali.
- **Animação:** 24 jogadas medidas quadro a quadro. Vai parando aos poucos, sem salto no fim. Com o processador 4 vezes mais lento, a maior pausa foi de 0,13 s, na primeira jogada de um tipo de dado.
- **Reduzir movimento:** na página Dados e na ficha o dado aparece já parado. Na mesa não aparece dado, só a linha com o resultado (é assim no código).

## Defeito
**1. d100: a dezena e a unidade param encostadas de vez em quando** (leve, só visual)
- Passos: Dados > d100 > Rolar, várias vezes. Vi em 3 de 120 a 390, e em 1 das 4 imagens de d100 da mesa.
- Esperado: um espaço entre os dois. Visto: as quinas se tocam. Os dois números continuam legíveis.
- Em 4d6, 4d10 e 12d6: 0 de 120 cada. Não rodei a versão anterior para comparar.

## Para o dono decidir
1. **d4:** é o mais difícil de ler. O número certo sai três vezes, pequeno, em volta da ponta, e só o da frente fica de pé. O "1" no tema Runa quase não parece 1. Ver `d4-ampliado.png`.
2. **Cor dos dados:** com a gaveta aberta, o dado de amostra mostra sempre 20, com o total da última jogada escrito embaixo (vi 20 no dado e 18 escrito). Ao fechar, volta o resultado certo.
3. **12d6:** em mais da metade das jogadas os dados param em fileiras certinhas, como numa grade. Está legível, mas parece arrumado.

## Não conferi
- Celular de verdade e Safari: usei Chrome com tela de celular, e o voltar por script.
- Mesa com movimento reduzido na tela do jogador (vi na do Mestre).
- d20 junto com o dado de ascensão, na ficha e na mesa.
- Cópia da produção e imagem nativa.

## Limpeza
Servidor, telas e login falso parados; portas 8561, 8569 e 4561 livres; banco patativa_l24 e cópias apagados. Nenhuma worktree foi mexida. As portas 8291, 8297 e 4391 são de outro agente; não toquei.
Prints em `entregas/patativa-ensaio24-prints/`; os originais em densidade 3 ficam na pasta `densidade3`.
