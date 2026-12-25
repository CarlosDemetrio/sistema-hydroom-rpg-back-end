# Análise de UI/UX e movimento: rolar dados (2026-12-25)
Dono: "pode ter um pequeno botão de dado nessa tabela com animação de d20 rolando o dado e uma aba a parte para rodar qualquer dado e qualquer combinação de dados quiser. quero animação decente e um bom algoritmo de sorting... essa aba é meio a parte do jogo pros jogadores brincarem" ("sorting" = sorteio)
Muda a PROPOSTA-ROLAGEM ("sem sorteio no aplicativo"): agora tem.

## Peça 1: d20 na gaveta do bônus (FE-112)
Botão pequeno de dado junto da tabela. Toca, o d20 rola e para no número; a casa sorteada fica marcada na tabela e o total aparece grande ("14 + 6 = 20"). Rolar de novo com um toque. A tabela continua sendo o principal e segue servindo para dado físico. Usa o dado configurado no jogo (BE-73), não só d20.

## Peça 2: aba "Dados"
- Fora das regras do jogo: não muda ficha, não grava no servidor, não avisa a mesa. Funciona sem rede. No menu do jogador e do Mestre, com ou sem jogo escolhido; desligável por jogo como as outras partes, ligada por padrão.
- Qualquer dado: d2 (moeda), d4, d6, d8, d10, d12, d20, d100 e um dN livre. Qualquer combinação e soma fixa: "2d6 + 1d8 + 3". Montar tocando; escrever a fórmula é atalho, não obrigação.
- Mostra cada dado, a soma e o total. Decidir o que vale entrar: ficar com o maior ou o menor, combinações salvas no aparelho, últimas rolagens. Simples primeiro.
- Limites para não travar o celular; dizer quais. Acima de certo número de dados, animar só alguns ou nenhum.

## Sorteio (obrigatório)
- `crypto.getRandomValues` com rejeição dos valores que sobram (sem `Math.random`, sem resto de divisão puro, que favorece números baixos).
- O resultado é sorteado ANTES; a animação só termina nele. Tocar de novo ou sair no meio não muda nem perde o resultado.
- Teste: a rejeição com gerador falso (caso de borda exato) e distribuição de 1 a N para d6, d20, d100 e um dN estranho com qui-quadrado e semente fixa, sem teste que falhe por azar.

## Animação decente
- Dado com volume, que gira, perde força, quica e assenta de frente para quem olha, com a face certa legível. Nada de número piscando no lugar do dado. Cada tipo com a sua forma.
- Curta: cerca de 1 s no d20 da gaveta (em jogo ninguém espera), um pouco mais solta na aba. Tocar no meio pula para o fim. Rolagens seguidas não ficam todas iguais.
- 60 quadros por segundo em celular mediano. Comparar CSS 3D, canvas próprio e uma biblioteca 3D livre (peso, bateria, licença) e escolher UMA; se for biblioteca, carregada só ao abrir. Peso a mais na abertura do site: zero.
- "Reduzir movimento" do aparelho: resultado direto, sem giro. Leitor de tela ouve só o total. Vibração curta onde existir. Sem som, ou desligado por padrão.
- Combina com os três temas, claro e escuro. Usar as skills de movimento disponíveis (animate, emil-design-eng) como apoio.

## Saída
1. `$S/entregas/demo-dados.html`: abre sozinha, sem rede, com a animação DE VERDADE e o sorteio de verdade, nas duas peças. Medir quadros por segundo com o processador reduzido em 4x e olhar a gravação quadro a quadro.
2. `ux/PROPOSTA-DADOS.md` curta.
3. Pacotes: FE-116 (motor de sorteio, dado animado e aba "Dados", que não depende das outras telas e pode começar já) e FE-117 (botão na gaveta do FE-112); BE-76 se precisar do interruptor. Prontos para construir, decidindo o que puder.

## Prioridade do dono (15:20)
"no geral os dados serão dados reais e muuuuito raramente o dado do sistema vai importar"
- Na gaveta do bônus, quem manda é a tabela de 1 a 20 para o dado físico. O botão do d20 é pequeno e discreto: não abre sozinho, não empurra a tabela, não pede confirmação e não atrasa quem só quer ler o total.
- O resultado do app nunca é tratado como oficial: não fica gravado, não avisa a mesa, não mexe na ficha.
- A aba "Dados" é diversão: fica no fim do menu, sem destaque. Escopo enxuto, com o capricho na animação.
