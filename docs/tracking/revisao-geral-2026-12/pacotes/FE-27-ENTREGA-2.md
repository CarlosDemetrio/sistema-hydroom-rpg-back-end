# Cadarço · criação, parte 2 (Vantagens, menu, Próximo, voltar) · wt-fe27, fix/fe-wizard-passos, sem push

Commits: de2f23c, 88f8405 (Vantagens), df0c331, 5901a88 (menu + Próximo), 3f136e2 (cores), b3a8e2d (roteador). Enviados à Ampulheta.
Prints: entregas/prints-cadarco-vantagens/ (390 e 1440, claro e escuro). Nas capturas "inteira" o rodapé fixo aparece no meio: é da captura de página inteira.

## Feito
- Vantagens por categoria, com descrição, o que dá e motivo do bloqueio.
- Menu libera até o passo alcançado, inclusive; rascunho com o "Quem é" completo libera os 5 (só ele tem campo obrigatório no servidor); ficha não rascunho libera todos.
- "Próximo"/"Concluir" só desligam em espera; faltando algo, o toque avisa, leva ao ponto e não avança.
- Voltar: canceledNavigationResolution 'computed'. No Chrome: voltar um passo, "Continuar aqui", segundo voltar com a pergunta aberta, avançar e recarregar, todos certos.
- Saída do Diário: a guarda está em fix/fe-ficha-casca (não neste ramo); a Bainha testou a mesma opção lá. Há teste genérico de tela com guard. Configurações não têm guarda de rota. CONFERIR o Diário depois de integrar.
- Vigia (passo 2 com ponto marcado caindo em Minhas fichas): não reproduzi nem antes nem agora; com o conserto, voltou um passo nos dois caminhos testados. Causa provável: a entrada apagada depois de uma saída recusada.

## Checks
vitest dos tocados em execução única (87/87 antes do roteador; saida+casca+passo4 77/77 depois), ng build, tsc e eslint sem erros. Suíte geral não rodada.

## Diferenças do desenho
Seletor de categoria mantido; "Mostrar mais" saiu; "B.B.A 9 → 10" e evolução de dados por nível de fora (dado não está na tela); "um erro, um aviso" (FE-17) não feito; "Subir" desligado com motivo não feito.

## A seguir
Os três do QA-FE-27: sessionStorage, voltar depois de Concluir (o do Vigia está acima).
