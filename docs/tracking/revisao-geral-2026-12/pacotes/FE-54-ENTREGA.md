# Dobradiça · FE-54 + FE-59 · entregue com ressalva no gate

Commit `1edba2d` em fix/fe-voltar-dialogo (sobre be6520f), sem push. 54 arquivos, +556 −18.
`jev-decide gate`: **COMPLETE 0,73** (abaixo de 0,90), scope_creep 0,58, security 0,07. Reli o diff: fora das
linhas de import só há app.config, o Diário e o menu (main-layout). Peça a 3a antes de integrar.

## O que muda para quem usa
Com diálogo, gaveta ou confirmação aberta, o voltar fecha só o de cima e fica na tela. O voltar seguinte age na tela.
Fechar pelo X, Esc ou botão não deixa "voltar" vazio. Sem o X do PrimeNG (editor do Diário, Novo NPC), vale o botão
"Fechar" da tela, que já pergunta antes de perder texto. Ocupado (salvando, comprando): o voltar não faz nada.
FE-59: menu lateral fecha no "Continuar aqui"; Diário trata o segundo voltar.

## Como (src/app/shared/voltar-fecha/)
- Diretiva em p-dialog, p-drawer e p-confirmDialog (`VOLTAR_FECHA` no imports de 44 componentes) e um serviço só.
- Uma entrada de histórico, mesmo endereço, por sobreposição aberta.
- `EstrategiaDeRota` (app.config): navegar com algo aberto escreve por cima da entrada.
- `voltar-fecha.cobertura.spec.ts` reprova tela nova com diálogo sem a diretiva.
- Não cobre p-menu popup nem p-popover (não são tela cheia).

## Checks
- 76 arquivos das pastas tocadas: 1490 testes verdes. `ng build` ok. eslint 0 erros, 34 avisos.
- Sem a diretiva, 4 dos 6 testes com Router e histórico reais falham.
- **Erro meu:** a lista de specs saiu vazia no zsh e rodei a suíte geral uma vez: 2877 ok, 48 falhas. 47 eram meu
  serviço com Router falso (corrigido, os 3 arquivos passam); 1 é o calculo-ficha.casos, que na worktree pede CASOS_CALCULO.

## Navegador real a 390 px (Chromium, API própria com o jar de wt-jar)
Passou: criação (Detalhes; Esc, Fechar e um passo por vez), menu (voltar e item), Nova Raça, confirmar excluir,
Diário (pergunta, segundo voltar, Continuar, Descartar), adicionar imagem, adicionar item, Jogos (cancelar pedido),
guia de primeiros passos, "Sair da criação?" (só com toques: segundo voltar fecha a pergunta e fica).
Não existe "entrar com código" na tela de Jogos; usei "Cancelar pedido".
Prints: /private/tmp/claude-501/s/330702141133/scratchpad/prova/a-*.png. Portas 4397, 8197, 8198 e 5479 derrubadas.

## Não provado
- Celular de verdade. O Chrome pode pular no gesto de voltar entradas criadas sem toque (guia que abre sozinho,
  diálogo que recusa fechar e regrava a entrada); `history.back()` do teste não reproduz isso. **Testar no Android.**
- Sub-diálogo de Raças com pendência: não exercitei no navegador.

## Sobra conhecida
Navegar com **dois** diálogos empilhados substitui só a entrada de cima: sobra um voltar que não faz nada.
Sugestão: tratar se aparecer um caminho real que faça isso.

## Junção com o commit da Cadarço
Em ficha-wizard e nos passos só mexi nas linhas de import.
