# 3a · rodapé e menu de passos (d8edb4b, 51cfd2e) e Atributos (13b8c03): AJUSTES (1)

Testado numa cópia do 51cfd2e (a worktree tem trabalho não commitado das Vantagens, que não olhei). Os dois ajustes de texto do rodapé ainda não vieram.

## 1. MÉDIO · o menu do celular desliga passos já feitos
`ficha-wizard.component.ts`, `menuDePassos` e `passos` (`feito` = `i + 1 < maiorVisto`, memória só desta abertura).
No navegador a 360 e 390:
- recarregar no passo 1, com a ficha inteira preenchida: os 5 itens desligados, o menu não leva a lugar nenhum;
- da Revisão para Atributos: "5. Revisão" desligado, são 3 toques em Próximo para voltar (o mais alto alcançado nunca conta como feito).
Pelo código, retomar rascunho ou editar ficha pronta abre no passo 2 e só libera o 1. No computador e nas bolinhas de antes esses passos seguem clicáveis.
Sugestão: no menu, liberar até `numero <= maiorVisto()` (sem mexer no visto do stepper), e `maiorVisto.set(5)` ao abrir ficha que não é RASCUNHO. O que vale num rascunho retomado depois de recarregar é decisão sua ou do dono: o pacote diz "só volta a passos já feitos".

## O resto está certo
- Rodapé: 56 px sem aviso a 360/390; sem rolagem lateral; gatilho do menu 190x44; Dividir e Zerar 44 px. Com "Rascunho salvo" e rótulo quebrado chega a 100 px, já conhecido.
- Menu: vai pelo mesmo irPara (grava antes, respeita compra e gravação); voltar do navegador depois de um salto anda um passo.
- 13b8c03: "Continuar aqui" secundário e cores pelos tokens `--app-vida`/`--app-essencia`, que existem nos dois temas.
- Specs: casca 58, passo 4 3, saída 7, rodapé 4, barra 15, distribuidor 21, todos verdes; tsc ok. Não rodei lint nem build.

## Menor, não bloqueia
- O cartão de resumo ao lado (1440) mostra Vida e Essência sem cor, enquanto a barra de saldo mostra colorido.
- Os testes do menu olham só `menuDePassos()`; nenhum monta o gatilho e o `p-menu` do template.
