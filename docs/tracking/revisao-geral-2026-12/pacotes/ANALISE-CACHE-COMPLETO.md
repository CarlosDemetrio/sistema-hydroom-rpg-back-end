# Análise: guardar no aparelho todas as configurações (2026-12-25)
Pedido do dono: "você fez um caching agressivo para todas configurações e padrões do mestre? já que normalmente isso será configurado uma vez e mexido esporadicamente para equilibrar o jogo"

## Como está (lido em a2e1742 e 4e396b01)
- Pacote de regras com versão (`/jogos/{id}/pacote-regras`), guardado em localStorage por pessoa e jogo; abre na hora e confere depois (204 se nada mudou). Toda gravação de configuração soma a versão e avisa pelo canal de eventos (SSE).
- Fora do pacote: itens, raridades, tipos de item, moedas, condições, dificuldades de NPC e possivelmente outros (confirmar todos: faixas de carga, dinheiro inicial, partes ligadas, kits de classe).
- As telas de configuração do Mestre buscam a lista no servidor a cada abertura.
- O servidor não tem cache em memória: monta o pacote do banco sempre que a versão muda para aquele aparelho.

## O que se quer
- Toda configuração do jogo abre na hora, do que está guardado, e se atualiza sozinha só quando mudou. Inclui as telas de configuração do Mestre, com edição sempre sobre dado conferido (não gravar por cima de mudança de outro Mestre).
- Segredo do Mestre (dificuldades, insólitus, tags de NPC) não entra no que vai para o jogador. Trocar de papel ou de conta descarta.
- Cota do localStorage (~5 MB): medir o tamanho real do pacote com o jogo padrão e um catálogo grande de itens; dizer se cabe ou se IndexedDB compensa.
- Decidir, com número, se cache no servidor por jogo+versão+papel vale a pena para 5 a 10 pessoas. Se não valer, não fazer.
- Conferir se TODA gravação das partes que faltam já soma a versão.
- Servidor antigo com telas novas, e o contrário, não podem quebrar.

## Saída
Pacotes BE-63 (se preciso) e FE-89 em docs/tracking/revisao-geral-2026-12/pacotes, formato da seção 6 de ~/.claude/MAESTRI.md. Serão feitos DEPOIS de BE-61/62 e FE-87/88: considerar as branches fix/be-imagens-tags e fix/fe-imagens-tags. O menor caminho que resolve. Não escrever código do sistema.
